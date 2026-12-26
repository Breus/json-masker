package dev.blaauwendraad.masker.json;

import dev.blaauwendraad.masker.json.config.JsonMaskingConfig;
import java.io.IOException;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class EscapedCharactersTest {
    @ParameterizedTest
    @MethodSource("escapedCharactersFile")
    void escapedCharacters(JsonMaskerTestInstance testInstance) {
        JsonMaskerTestUtil.assertJsonMaskerApiEquivalence(
                testInstance.jsonMasker(), testInstance.input(), testInstance.expectedOutput());
    }

    private static Stream<JsonMaskerTestInstance> escapedCharactersFile() throws IOException {
        return JsonMaskerTestUtil.getJsonMaskerTestInstancesFromFile("test-escaped-characters.json").stream();
    }

    @ParameterizedTest
    @MethodSource("escapedKeys")
    void shouldMaskEscapedKey(String targetKey, String escapedKey) {
        JsonMasker jsonMasker = JsonMasker.getMasker(
                JsonMaskingConfig.builder().maskKeys(targetKey).build());

        JsonMaskerTestUtil.assertJsonMaskerApiEquivalence(
                jsonMasker, "{\"" + escapedKey + "\": \"secret\"}", "{\"" + escapedKey + "\": \"***\"}");
    }

    @ParameterizedTest
    @MethodSource("escapedKeys")
    void shouldAllowEscapedKey(String targetKey, String escapedKey) {
        JsonMasker jsonMasker = JsonMasker.getMasker(
                JsonMaskingConfig.builder().allowKeys(targetKey).build());
        String json = "{\"" + escapedKey + "\": \"allowed\"}";

        JsonMaskerTestUtil.assertJsonMaskerApiEquivalence(jsonMasker, json, json);
    }

    private static Stream<Arguments> escapedKeys() {
        return Stream.of(
                Arguments.of("a/b", "a\\/b"),
                Arguments.of("a\"b", "a\\\"b"),
                Arguments.of("a\\b", "a\\\\b"),
                Arguments.of("a\bb", "a\\bb"),
                Arguments.of("a\fb", "a\\fb"),
                Arguments.of("a\nb", "a\\nb"),
                Arguments.of("a\rb", "a\\rb"),
                Arguments.of("a\tb", "a\\tb"),
                Arguments.of("/", "\\/"),
                // an escaped backslash followed by characters that would form an escape sequence on their own
                Arguments.of("a\\/b", "a\\\\/b"),
                Arguments.of("a\\u0041", "a\\\\u0041"));
    }

    @ParameterizedTest
    @MethodSource("escapedKeysNotMatchingTarget")
    void shouldNotMaskKeyThatDiffersAfterUnescaping(String targetKey, String escapedKey) {
        JsonMasker jsonMasker = JsonMasker.getMasker(
                JsonMaskingConfig.builder().maskKeys(targetKey).build());
        String json = "{\"" + escapedKey + "\": \"value\"}";

        JsonMaskerTestUtil.assertJsonMaskerApiEquivalence(jsonMasker, json, json);
    }

    private static Stream<Arguments> escapedKeysNotMatchingTarget() {
        return Stream.of(
                Arguments.of("a/b", "a\\\\/b"),
                Arguments.of("a\\/b", "a\\/b"),
                Arguments.of("anb", "a\\nb"),
                Arguments.of("a\\A", "a\\\\u0041"));
    }

    @ParameterizedTest
    @MethodSource("escapedJsonPathKeys")
    void shouldMaskEscapedKeyInJsonPath(String targetJsonPath, String escapedKey) {
        JsonMasker jsonMasker = JsonMasker.getMasker(
                JsonMaskingConfig.builder().maskJsonPaths(targetJsonPath).build());

        JsonMaskerTestUtil.assertJsonMaskerApiEquivalence(
                jsonMasker,
                "{\"" + escapedKey + "\": {\"nested\": \"secret\"}}",
                "{\"" + escapedKey + "\": {\"nested\": \"***\"}}");
    }

    private static Stream<Arguments> escapedJsonPathKeys() {
        return Stream.of(Arguments.of("$.a/b.nested", "a\\/b"), Arguments.of("$.a\"b.nested", "a\\\"b"));
    }
}
