package dev.blaauwendraad.masker.json;

import java.io.IOException;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.util.DefaultLocale;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

final class TargetKeyCaseSensitivityTest {
    @ParameterizedTest
    @MethodSource("caseSensitivityFile")
    void caseSensitivityInTargetKeys(JsonMaskerTestInstance testInstance) {
        JsonMaskerTestUtil.assertJsonMaskerApiEquivalence(
                testInstance.jsonMasker(), testInstance.input(), testInstance.expectedOutput());
    }

    @Test
    @DefaultLocale("tr-TR")
    void caseInsensitiveMatchingIsIndependentOfDefaultLocale() {
        JsonMaskerTestUtil.assertJsonMaskerApiEquivalence(
                JsonMasker.getMasker(Set.of("id", "IBAN")),
                "{\"id\":\"a\",\"ID\":\"b\",\"iban\":\"c\",\"IBAN\":\"d\"}",
                "{\"id\":\"***\",\"ID\":\"***\",\"iban\":\"***\",\"IBAN\":\"***\"}");
    }

    private static Stream<JsonMaskerTestInstance> caseSensitivityFile() throws IOException {
        return JsonMaskerTestUtil.getJsonMaskerTestInstancesFromFile("test-case-sensitivity.json").stream();
    }
}
