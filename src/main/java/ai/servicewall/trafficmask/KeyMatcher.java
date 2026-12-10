package ai.servicewall.trafficmask;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Selects fields by their key: a JSON key, an XML element or attribute name, a query or form
 * parameter name, a multipart part name, a cookie name or a header name.
 *
 * <p>Name matchers compare <em>normalized</em> keys: lower case, without {@code _ - .} and spaces.
 * So {@code KeyMatcher.name("id_card")} matches {@code idCard}, {@code ID-CARD} and {@code id_card}.
 */
public abstract class KeyMatcher {

    KeyMatcher() {
    }

    /**
     * @param path        raw keys from the root to the current field (arrays are not in the path); never empty
     * @param normalizedKey the normalized form of the last key
     */
    abstract boolean matches(List<String> path, String normalizedKey);

    /** The normalized key is equal to the normalized {@code name}. */
    public static KeyMatcher name(String name) {
        final String n = normalize(requireText(name));
        return new KeyMatcher() {
            @Override
            boolean matches(List<String> path, String key) {
                return key.equals(n);
            }

            @Override
            public String toString() {
                return "name(" + n + ")";
            }
        };
    }

    /** The normalized key contains the normalized {@code part}. */
    public static KeyMatcher contains(String part) {
        final String n = normalize(requireText(part));
        return new KeyMatcher() {
            @Override
            boolean matches(List<String> path, String key) {
                return key.contains(n);
            }

            @Override
            public String toString() {
                return "contains(" + n + ")";
            }
        };
    }

    /** The normalized key ends with the normalized {@code suffix}. */
    public static KeyMatcher endsWith(String suffix) {
        final String n = normalize(requireText(suffix));
        return new KeyMatcher() {
            @Override
            boolean matches(List<String> path, String key) {
                return key.endsWith(n);
            }

            @Override
            public String toString() {
                return "endsWith(" + n + ")";
            }
        };
    }

    /** The whole raw (not normalized) key matches the regular expression. */
    public static KeyMatcher regex(String regex) {
        return regex(Pattern.compile(requireText(regex)));
    }

    /** The whole raw (not normalized) key matches the pattern. */
    public static KeyMatcher regex(final Pattern pattern) {
        if (pattern == null) {
            throw new IllegalArgumentException("pattern must not be null");
        }
        return new KeyMatcher() {
            @Override
            boolean matches(List<String> path, String key) {
                return pattern.matcher(path.get(path.size() - 1)).matches();
            }

            @Override
            public String toString() {
                return "regex(" + pattern.pattern() + ")";
            }
        };
    }

    /**
     * A path of keys separated by {@code .}. Array indexes such as {@code [0]} or {@code [*]} are
     * ignored, because arrays are not part of the path.
     * <ul>
     *   <li>{@code user.phone} - a {@code phone} key directly in a {@code user} object, at any depth;</li>
     *   <li>{@code $.data.user.phone} - the same, but {@code data} must be at the root;</li>
     *   <li>{@code *} matches one key, {@code **} matches zero or more keys:
     *       {@code $.data.*.phone}, {@code order.**.phone}.</li>
     * </ul>
     */
    public static KeyMatcher path(String path) {
        String p = requireText(path).trim();
        boolean anchored = false;
        if (p.equals("$")) {
            throw new IllegalArgumentException("path must name at least one key: " + path);
        }
        if (p.startsWith("$.")) {
            anchored = true;
            p = p.substring(2);
        }
        List<String> segments = new ArrayList<>();
        for (String s : p.split("\\.")) {
            String seg = s.replaceAll("\\[[^\\]]*]", "").trim();
            if (seg.isEmpty()) {
                if (s.trim().isEmpty()) {
                    throw new IllegalArgumentException("empty key in path: " + path);
                }
                continue;
            }
            segments.add(seg.equals("*") || seg.equals("**") ? seg : normalize(seg));
        }
        if (segments.isEmpty()) {
            throw new IllegalArgumentException("path must name at least one key: " + path);
        }
        if (!anchored && !segments.get(0).equals("**")) {
            segments.add(0, "**");
        }
        final String[] pattern = segments.toArray(new String[0]);
        final String text = path;
        return new KeyMatcher() {
            @Override
            boolean matches(List<String> keys, String key) {
                return matchPath(pattern, 0, keys, 0);
            }

            @Override
            public String toString() {
                return "path(" + text + ")";
            }
        };
    }

    /** {@link #path(String)} if the text contains {@code .} or starts with {@code $}, else {@link #name(String)}. */
    public static KeyMatcher of(String nameOrPath) {
        String s = requireText(nameOrPath).trim();
        return s.indexOf('.') >= 0 || s.startsWith("$") ? path(s) : name(s);
    }

    private static boolean matchPath(String[] pattern, int pi, List<String> keys, int ki) {
        if (pi == pattern.length) {
            return ki == keys.size();
        }
        String seg = pattern[pi];
        if (seg.equals("**")) {
            for (int k = ki; k <= keys.size(); k++) {
                if (matchPath(pattern, pi + 1, keys, k)) {
                    return true;
                }
            }
            return false;
        }
        if (ki == keys.size()) {
            return false;
        }
        if (!seg.equals("*") && !seg.equals(normalize(keys.get(ki)))) {
            return false;
        }
        return matchPath(pattern, pi + 1, keys, ki + 1);
    }

    static String normalize(String key) {
        StringBuilder sb = null;
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            boolean drop = c == '_' || c == '-' || c == '.' || c == ' ';
            boolean upper = c >= 'A' && c <= 'Z';
            if (sb == null && (drop || upper || c > 0x7f)) {
                sb = new StringBuilder(key.length());
                sb.append(key, 0, i);
            }
            if (sb != null && !drop) {
                sb.append(upper ? (char) (c + 32) : c);
            }
        }
        if (sb == null) {
            return key;
        }
        // Non-ASCII letters (for example full-width Latin) are lowered the normal way.
        return sb.toString().toLowerCase(Locale.ROOT);
    }

    private static String requireText(String s) {
        if (s == null || s.trim().isEmpty()) {
            throw new IllegalArgumentException("key must not be empty");
        }
        return s;
    }
}
