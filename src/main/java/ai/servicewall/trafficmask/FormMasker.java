package ai.servicewall.trafficmask;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

/** Masks {@code a=1&b=2} text: URL query strings and {@code application/x-www-form-urlencoded} bodies. */
final class FormMasker {

    private FormMasker() {
    }

    static String mask(MaskEngine engine, String s, Charset charset, List<String> basePath, int depth) {
        if (s.isEmpty()) {
            return s;
        }
        StringBuilder out = new StringBuilder(s.length() + 16);
        boolean changed = false;
        int start = 0;
        int n = s.length();
        while (true) {
            int amp = s.indexOf('&', start);
            if (amp < 0) {
                amp = n;
            }
            String pair = s.substring(start, amp);
            String masked = maskPair(engine, pair, charset, basePath, depth);
            changed |= masked != pair;
            out.append(masked);
            if (amp >= n) {
                break;
            }
            out.append('&');
            start = amp + 1;
        }
        return changed ? out.toString() : s;
    }

    /** Returns the same instance if nothing changed. */
    static String maskPair(MaskEngine engine, String pair, Charset charset, List<String> basePath, int depth) {
        if (pair.isEmpty()) {
            return pair;
        }
        int eq = pair.indexOf('=');
        if (eq < 0) {
            String decoded = Texts.urlDecode(pair, charset);
            String value = decoded == null ? pair : decoded;
            String masked = engine.detect(value);
            return masked.equals(value) ? pair : Texts.urlEncode(masked, charset);
        }
        String rawName = pair.substring(0, eq);
        String rawValue = pair.substring(eq + 1);
        String name = Texts.urlDecode(rawName, charset);
        if (name == null) {
            name = rawName;
        }
        List<String> path = new ArrayList<>(basePath.size() + 1);
        path.addAll(basePath);
        path.add(name);
        FieldAction action = engine.resolve(path);
        if (action.keep || rawValue.isEmpty()) {
            return pair;
        }
        String value = Texts.urlDecode(rawValue, charset);
        boolean decoded = value != null;
        if (!decoded) {
            value = rawValue;
        }
        String masked = engine.maskByAction(action, value, path, depth);
        if (masked.equals(value)) {
            return pair;
        }
        return rawName + '=' + (decoded ? Texts.urlEncode(masked, charset) : masked);
    }
}
