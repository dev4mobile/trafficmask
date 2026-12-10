package ai.servicewall.trafficmask;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Masks one HTTP header value. Some headers have a known structure and get special handling. */
final class HeaderMasker {

    private HeaderMasker() {
    }

    static String mask(MaskEngine engine, String name, String value) {
        if (value == null || value.isEmpty() || name == null) {
            return value;
        }
        String trimmed = name.trim();
        List<String> path = Collections.singletonList(trimmed);
        FieldAction action = engine.resolve(path);
        if (action.keep) {
            return value;
        }
        switch (trimmed.toLowerCase(Locale.ROOT)) {
            case "authorization":
            case "proxy-authorization":
                return maskAuthorization(action, value);
            case "cookie":
                return maskCookies(engine, value);
            case "set-cookie":
            case "set-cookie2":
                return maskSetCookie(engine, value);
            case "referer":
            case "location":
            case "content-location":
            case "x-original-url":
            case "x-rewrite-url":
                return UrlMasker.mask(engine, value);
            default:
                return engine.maskByAction(action, value, path, 0);
        }
    }

    /** Keeps the scheme ({@code Bearer}, {@code Basic}, ...) and masks the credentials. */
    private static String maskAuthorization(FieldAction action, String value) {
        FieldAction credential = action.isDetect() ? FieldAction.mask(MaskStrategies.token()) : action;
        String v = value.trim();
        int sp = v.indexOf(' ');
        if (sp <= 0) {
            return credential.applyStrategy(v);
        }
        String secret = v.substring(sp + 1).trim();
        return v.substring(0, sp) + ' ' + (secret.isEmpty() ? secret : credential.applyStrategy(secret));
    }

    /** {@code Cookie: a=1; b=2}. */
    private static String maskCookies(MaskEngine engine, String value) {
        StringBuilder out = new StringBuilder(value.length());
        int start = 0;
        while (true) {
            int semi = value.indexOf(';', start);
            int end = semi < 0 ? value.length() : semi;
            out.append(maskCookiePair(engine, value.substring(start, end)));
            if (semi < 0) {
                break;
            }
            out.append(';');
            start = semi + 1;
        }
        return out.toString();
    }

    /** {@code Set-Cookie: name=value; Path=/; HttpOnly}: only the first pair holds data. */
    private static String maskSetCookie(MaskEngine engine, String value) {
        int semi = value.indexOf(';');
        if (semi < 0) {
            return maskCookiePair(engine, value);
        }
        return maskCookiePair(engine, value.substring(0, semi)) + value.substring(semi);
    }

    private static String maskCookiePair(MaskEngine engine, String pair) {
        int eq = pair.indexOf('=');
        if (eq < 0) {
            return engine.detect(pair);
        }
        String name = pair.substring(0, eq).trim();
        String rawValue = pair.substring(eq + 1);
        if (name.isEmpty() || rawValue.trim().isEmpty()) {
            return pair;
        }
        List<String> path = Collections.singletonList(name);
        FieldAction action = engine.resolve(path);
        if (action.keep) {
            return pair;
        }
        String value = rawValue.trim();
        boolean quoted = value.length() >= 2 && value.charAt(0) == '"' && value.charAt(value.length() - 1) == '"';
        if (quoted) {
            value = value.substring(1, value.length() - 1);
        }
        String masked;
        if (action.isDetect() && engine.maskAllCookieValues) {
            masked = FieldAction.mask(MaskStrategies.token()).applyStrategy(value);
        } else {
            masked = engine.maskByAction(action, value, path, 0);
        }
        if (masked.equals(value)) {
            return pair;
        }
        return pair.substring(0, eq + 1) + (quoted ? '"' + masked + '"' : masked);
    }
}
