package dev.blaauwendraad.masker.json.util;

import dev.blaauwendraad.masker.json.path.JsonPath;
import dev.blaauwendraad.masker.json.path.JsonPathParser;
import dev.blaauwendraad.masker.randomgen.RandomJsonGenerator;
import java.util.AbstractMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

public class JsonPathTestUtils {

    /**
     * Transforms an input set of keys into a set of JSONPath keys for a given json. The input set of keys are assumed
     * not to be jsonpath keys already. If a key from the input set does not exist in the json, then a path from the
     * down-left most key in the json is used as a prefix to the key.
     *
     * <p>Given that the input will expand to much larger set of JSONPaths, which would lead to skewed benchmarks, only
     * a subset of JSONPaths is returned that has at most as many paths as there are incoming keys, and that contains no
     * ambiguous combinations.
     *
     * @param keys a set of keys to be transformed into jason path keys. Assumed not to be jsonpath keys already.
     * @param json a target json.
     * @return a set of JSONPath keys transformed from <code>keys</code>.
     */
    public static Set<String> transformToJsonPathKeys(Set<String> keys, String json) {
        JsonNode root = new JsonMapper().readTree(json.toLowerCase());
        JsonPathParser jsonPathParser = new JsonPathParser();
        Set<String> transformedTargetKeys = new HashSet<>();
        for (String targetKey : keys.stream().map(String::toLowerCase).toList()) {
            Deque<Map.Entry<String, JsonNode>> stack = new ArrayDeque<>();
            stack.push(new AbstractMap.SimpleEntry<>("$", root));
            while (!stack.isEmpty()) {
                Map.Entry<String, JsonNode> curr = stack.pop();
                String candidateKey = curr.getKey() + "." + targetKey;
                if (jsonPathParser.tryParse(candidateKey) == null) {
                    continue;
                }
                if (curr.getValue() instanceof ObjectNode currObject) {
                    currObject.forEachEntry((key, child) -> {
                        if (key.equals(targetKey)) {
                            transformedTargetKeys.add(candidateKey);
                        }
                        stack.push(new AbstractMap.SimpleEntry<>(curr.getKey() + "." + key, child));
                    });
                } else if (curr.getValue() instanceof ArrayNode currArray) {
                    currArray
                            .values()
                            .forEach(child -> stack.push(new AbstractMap.SimpleEntry<>(curr.getKey() + "[*]", child)));
                }
                if (stack.isEmpty()) {
                    // the key does not exist
                    transformedTargetKeys.add(candidateKey);
                }
            }
        }
        List<String> allKeys = disambiguate(new ArrayList<>(transformedTargetKeys));
        Collections.shuffle(allKeys, new Random(RandomJsonGenerator.STATIC_RANDOM_SEED));
        return selectUnambiguous(allKeys, keys.size(), jsonPathParser);
    }

    /**
     * Selects the first JSONPath keys that can be used together in one masking configuration. A key that is ambiguous
     * in combination with the already selected keys, such as <code>$.a[*].b</code> and <code>$.a[*][*].c</code>, is
     * skipped.
     */
    private static Set<String> selectUnambiguous(List<String> jsonPathKeys, int limit, JsonPathParser jsonPathParser) {
        Set<String> selectedKeys = new HashSet<>();
        Set<JsonPath> selectedJsonPaths = new HashSet<>();
        for (String jsonPathKey : jsonPathKeys) {
            if (selectedKeys.size() == limit) {
                break;
            }
            JsonPath jsonPath = jsonPathParser.parse(jsonPathKey);
            selectedJsonPaths.add(jsonPath);
            try {
                jsonPathParser.checkAmbiguity(selectedJsonPaths);
                selectedKeys.add(jsonPathKey);
            } catch (IllegalArgumentException e) {
                selectedJsonPaths.remove(jsonPath);
            }
        }
        return selectedKeys;
    }

    /**
     * Disambiguates the input list of jsonpath keys.
     *
     * <p>If two keys <code>$.a.b</code> and <code>$.a</code> are present, the more specific <code>$.a.b</code> will be
     * chosen.
     *
     * @param jsonPathKeys the input list of jsonpath keys
     * @return disambiguated set of jsonpath keys
     */
    public static List<String> disambiguate(List<String> jsonPathKeys) {
        Set<String> disambiguated = new HashSet<>(jsonPathKeys);
        Collections.sort(jsonPathKeys);
        for (int i = 1; i < jsonPathKeys.size(); i++) {
            String current = jsonPathKeys.get(i - 1);
            String next = jsonPathKeys.get(i);
            if (next.indexOf(current) == 0 && !next.equals(current) && next.charAt(current.length()) == '.') {
                disambiguated.remove(current);
            }
        }
        return new ArrayList<>(disambiguated);
    }
}
