package dev.blaauwendraad.masker.json.util;

import dev.blaauwendraad.masker.json.config.JsonMaskingConfig;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

class JsonPathTestUtilsTest {

    @Test
    void shouldNotReturnAmbiguousJsonPaths() {
        String json = "{\"a\":[{\"b\":{\"key1\":1,\"key2\":2}},[{\"key1\":1,\"key2\":2}]]}";

        Set<String> jsonPaths = JsonPathTestUtils.transformToJsonPathKeys(Set.of("key1", "key2", "key3", "key4"), json);

        Assertions.assertThat(jsonPaths).isNotEmpty();
        Assertions.assertThatCode(() ->
                        JsonMaskingConfig.builder().maskJsonPaths(jsonPaths).build())
                .doesNotThrowAnyException();
    }
}
