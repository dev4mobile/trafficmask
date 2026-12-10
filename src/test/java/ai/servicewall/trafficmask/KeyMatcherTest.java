package ai.servicewall.trafficmask;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyMatcherTest {

    private static boolean matches(KeyMatcher m, String... path) {
        List<String> p = Arrays.asList(path);
        return m.matches(p, KeyMatcher.normalize(path[path.length - 1]));
    }

    @Test
    void nameIgnoresCaseAndSeparators() {
        KeyMatcher m = KeyMatcher.name("id_card");
        assertTrue(matches(m, "idCard"));
        assertTrue(matches(m, "ID-CARD"));
        assertTrue(matches(m, "Id.Card"));
        assertFalse(matches(m, "idCardNo"));
    }

    @Test
    void containsAndEndsWith() {
        assertTrue(matches(KeyMatcher.contains("token"), "X-Auth-Token"));
        assertTrue(matches(KeyMatcher.endsWith("phone"), "contactPhone"));
        assertFalse(matches(KeyMatcher.endsWith("phone"), "phoneModel"));
    }

    @Test
    void regexUsesRawKey() {
        KeyMatcher m = KeyMatcher.regex("ext_\\d+");
        assertTrue(matches(m, "ext_12"));
        assertFalse(matches(m, "EXT_12"));
    }

    @Test
    void pathMatching() {
        KeyMatcher suffix = KeyMatcher.path("user.phone");
        assertTrue(matches(suffix, "data", "user", "phone"));
        assertTrue(matches(suffix, "user", "phone"));
        assertFalse(matches(suffix, "data", "phone"));

        KeyMatcher anchored = KeyMatcher.path("$.data.list[*].phone");
        assertTrue(matches(anchored, "data", "list", "phone"));
        assertFalse(matches(anchored, "x", "data", "list", "phone"));

        KeyMatcher star = KeyMatcher.path("$.data.*.phone");
        assertTrue(matches(star, "data", "a", "phone"));
        assertFalse(matches(star, "data", "a", "b", "phone"));

        KeyMatcher globstar = KeyMatcher.path("order.**.phone");
        assertTrue(matches(globstar, "order", "phone"));
        assertTrue(matches(globstar, "order", "a", "b", "phone"));
    }

    @Test
    void ofChoosesNameOrPath() {
        assertTrue(matches(KeyMatcher.of("phone"), "a", "b", "PHONE"));
        assertFalse(matches(KeyMatcher.of("$.phone"), "a", "phone"));
        assertThrows(IllegalArgumentException.class, () -> KeyMatcher.of(" "));
        assertThrows(IllegalArgumentException.class, () -> KeyMatcher.path("$"));
    }
}
