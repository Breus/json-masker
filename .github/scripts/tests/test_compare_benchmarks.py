"""
Snapshot test for compare_benchmarks.py.

The fixtures and expected output live in tests/fixtures/:
  main.txt            — JMH output from a main run
  pr.txt                — JMH output from a PR run
  expected_comment.md   — committed snapshot of the script's expected output

If this test fails because the script output changed intentionally, update the
snapshot by running:

    python3 .github/scripts/compare_benchmarks.py \\
        --main-sha e3a00f208b781fc6946043d4527921f6d0e8f1f4 \\
        --pr-sha fa40aadbc0f7285ea77472d3a4e65adb3de865d4 \\
        --base-ref main \\
        --threshold 3.0 \\
        .github/scripts/tests/fixtures/main.txt \\
        .github/scripts/tests/fixtures/pr.txt \\
        > .github/scripts/tests/fixtures/expected_comment.md

(Run from the repository root.)
"""

import pathlib
import sys
import unittest

# Allow importing compare_benchmarks from the parent scripts directory.
_SCRIPTS_DIR = pathlib.Path(__file__).parent.parent
sys.path.insert(0, str(_SCRIPTS_DIR))

import compare_benchmarks  # noqa: E402

_FIXTURES = pathlib.Path(__file__).parent / "fixtures"

MAIN_SHA = "e3a00f208b781fc6946043d4527921f6d0e8f1f4"
PR_SHA = "fa40aadbc0f7285ea77472d3a4e65adb3de865d4"
BASE_REF = "main"
THRESHOLD = 3.0


class CompareBenchmarksTest(unittest.TestCase):
    maxDiff = None

    def test_comment_matches_snapshot(self) -> None:
        main_raw, main_results = compare_benchmarks.parse_results(
            str(_FIXTURES / "main.txt")
        )
        pr_raw, pr_results = compare_benchmarks.parse_results(
            str(_FIXTURES / "pr.txt")
        )

        actual = compare_benchmarks.build_comment(
            main_raw=main_raw,
            pr_raw=pr_raw,
            main_results=main_results,
            pr_results=pr_results,
            main_sha=MAIN_SHA,
            pr_sha=PR_SHA,
            base_ref=BASE_REF,
            threshold=THRESHOLD,
        )

        expected = (_FIXTURES / "expected_comment.md").read_text(encoding="utf-8")

        self.assertEqual(
            actual,
            expected,
            "Script output no longer matches the committed snapshot.\n"
            "If this change is intentional, update the snapshot by running:\n\n"
            "    python3 .github/scripts/compare_benchmarks.py \\\n"
            f"        --main-sha {MAIN_SHA} \\\n"
            f"        --pr-sha {PR_SHA} \\\n"
            f"        --base-ref {BASE_REF} \\\n"
            f"        --threshold {THRESHOLD} \\\n"
            "        .github/scripts/tests/fixtures/main.txt \\\n"
            "        .github/scripts/tests/fixtures/pr.txt \\\n"
            "        > .github/scripts/tests/fixtures/expected_comment.md\n\n"
            "(Run from the repository root.)",
        )


if __name__ == "__main__":
    unittest.main()
