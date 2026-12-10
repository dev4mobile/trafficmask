package ai.servicewall.trafficmask;

import java.nio.charset.StandardCharsets;
import java.util.Collections;

/**
 * Masks a full or relative URL: the password in the user info, path segments, matrix parameters
 * ({@code ;jsessionid=...}), the query string and the fragment.
 */
final class UrlMasker {

    private UrlMasker() {
    }

    static String mask(MaskEngine engine, String url) {
        if (url == null || url.isEmpty()) {
            return url;
        }
        String fragment = null;
        String rest = url;
        int hash = rest.indexOf('#');
        if (hash >= 0) {
            fragment = rest.substring(hash + 1);
            rest = rest.substring(0, hash);
        }
        String query = null;
        int q = rest.indexOf('?');
        if (q >= 0) {
            query = rest.substring(q + 1);
            rest = rest.substring(0, q);
        }

        StringBuilder out = new StringBuilder(url.length() + 16);
        String path = rest;
        int schemeEnd = rest.indexOf("://");
        if (schemeEnd > 0 && isScheme(rest, schemeEnd)) {
            int authStart = schemeEnd + 3;
            int pathStart = rest.indexOf('/', authStart);
            if (pathStart < 0) {
                pathStart = rest.length();
            }
            out.append(rest, 0, authStart).append(maskAuthority(rest.substring(authStart, pathStart)));
            path = rest.substring(pathStart);
        }
        out.append(maskPath(engine, path));
        if (query != null) {
            out.append('?').append(FormMasker.mask(engine, query, StandardCharsets.UTF_8,
                    Collections.<String>emptyList(), 0));
        }
        if (fragment != null) {
            out.append('#').append(fragment.indexOf('=') >= 0
                    ? FormMasker.mask(engine, fragment, StandardCharsets.UTF_8, Collections.<String>emptyList(), 0)
                    : engine.detect(fragment));
        }
        String result = out.toString();
        return result.equals(url) ? url : result;
    }

    static String maskPath(MaskEngine engine, String path) {
        if (path.isEmpty()) {
            return path;
        }
        StringBuilder out = new StringBuilder(path.length());
        int start = 0;
        while (true) {
            int slash = path.indexOf('/', start);
            int end = slash < 0 ? path.length() : slash;
            out.append(maskSegment(engine, path.substring(start, end)));
            if (slash < 0) {
                break;
            }
            out.append('/');
            start = slash + 1;
        }
        return out.toString();
    }

    private static String maskSegment(MaskEngine engine, String segment) {
        if (segment.isEmpty()) {
            return segment;
        }
        int semi = segment.indexOf(';');
        if (semi < 0) {
            return engine.detect(segment);
        }
        StringBuilder out = new StringBuilder(segment.length());
        out.append(engine.detect(segment.substring(0, semi)));
        for (String param : segment.substring(semi + 1).split(";", -1)) {
            out.append(';').append(FormMasker.maskPair(engine, param, StandardCharsets.UTF_8,
                    Collections.<String>emptyList(), 0));
        }
        return out.toString();
    }

    private static String maskAuthority(String authority) {
        int at = authority.lastIndexOf('@');
        if (at < 0) {
            return authority;
        }
        String userInfo = authority.substring(0, at);
        int colon = userInfo.indexOf(':');
        if (colon < 0) {
            return authority;
        }
        return userInfo.substring(0, colon + 1) + MaskStrategies.FIXED_MASK + authority.substring(at);
    }

    private static boolean isScheme(String s, int end) {
        if (!Character.isLetter(s.charAt(0))) {
            return false;
        }
        for (int i = 1; i < end; i++) {
            char c = s.charAt(i);
            if (!(Character.isLetterOrDigit(c) || c == '+' || c == '-' || c == '.')) {
                return false;
            }
        }
        return true;
    }
}
