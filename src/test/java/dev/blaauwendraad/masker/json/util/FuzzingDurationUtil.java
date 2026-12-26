package dev.blaauwendraad.masker.json.util;

import java.time.Duration;

public class FuzzingDurationUtil {
    public static final Duration TOTAL_TEST_DURATION_SECONDS = Duration.ofSeconds(30);

    /**
     * Determines the time limit for an individual test so that all tests of a fuzzing test class together take
     * {@link #TOTAL_TEST_DURATION_SECONDS}.
     */
    public static long determineTestTimeLimit(long numberOfTests) {
        return TOTAL_TEST_DURATION_SECONDS.toMillis() / numberOfTests;
    }
}
