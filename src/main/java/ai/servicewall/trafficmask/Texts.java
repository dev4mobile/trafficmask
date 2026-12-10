package ai.servicewall.trafficmask;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.Charset;

/** Escape, unescape and percent-encoding helpers. All are lenient: bad input never throws. */
final class Texts {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private Texts() {
    }

    // ---- JSON ------------------------------------------------------------------------------

    /** Content of a JSON string without the quotes. Bad escapes are kept as they are. */
    static String jsonUnescape(String s, int from, int to) {
        boolean escaped = false;
        for (int k = from; k < to; k++) {
            if (s.charAt(k) == '\\') {
                escaped = true;
                break;
            }
        }
        if (!escaped) {
            return s.substring(from, to);
        }
        StringBuilder sb = new StringBuilder(to - from);
        int i = from;
        while (i < to) {
            char c = s.charAt(i);
            if (c != '\\' || i + 1 >= to) {
                sb.append(c);
                i++;
                continue;
            }
            char e = s.charAt(i + 1);
            switch (e) {
                case '"':
                case '\\':
                case '/':
                    sb.append(e);
                    i += 2;
                    break;
                case 'b':
                    sb.append('\b');
                    i += 2;
                    break;
                case 'f':
                    sb.append('\f');
                    i += 2;
                    break;
                case 'n':
                    sb.append('\n');
                    i += 2;
                    break;
                case 'r':
                    sb.append('\r');
                    i += 2;
                    break;
                case 't':
                    sb.append('\t');
                    i += 2;
                    break;
                case 'u':
                    int cp = i + 6 <= to ? parseHex(s, i + 2, i + 6) : -1;
                    if (cp >= 0) {
                        sb.append((char) cp);
                        i += 6;
                    } else {
                        sb.append(c);
                        i++;
                    }
                    break;
                default:
                    sb.append(c);
                    i++;
            }
        }
        return sb.toString();
    }

    static void jsonEscape(String s, StringBuilder out) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    out.append("\\\"");
                    break;
                case '\\':
                    out.append("\\\\");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                case '\b':
                    out.append("\\b");
                    break;
                case '\f':
                    out.append("\\f");
                    break;
                default:
                    if (c < 0x20 || c == ' ' || c == ' ') {
                        out.append("\\u").append(HEX[c >> 12 & 0xf]).append(HEX[c >> 8 & 0xf])
                                .append(HEX[c >> 4 & 0xf]).append(HEX[c & 0xf]);
                    } else {
                        out.append(c);
                    }
            }
        }
    }

    // ---- XML -------------------------------------------------------------------------------

    static String xmlUnescape(String s) {
        int amp = s.indexOf('&');
        if (amp < 0) {
            return s;
        }
        StringBuilder sb = new StringBuilder(s.length());
        sb.append(s, 0, amp);
        int i = amp;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '&') {
                int semi = -1;
                for (int k = i + 1, end = Math.min(s.length(), i + 13); k < end; k++) {
                    if (s.charAt(k) == ';') {
                        semi = k;
                        break;
                    }
                }
                if (semi > i + 1) {
                    String ent = s.substring(i + 1, semi);
                    int cp = entity(ent);
                    if (cp >= 0) {
                        sb.appendCodePoint(cp);
                        i = semi + 1;
                        continue;
                    }
                }
            }
            sb.append(c);
            i++;
        }
        return sb.toString();
    }

    private static int entity(String e) {
        switch (e) {
            case "lt":
                return '<';
            case "gt":
                return '>';
            case "amp":
                return '&';
            case "quot":
                return '"';
            case "apos":
                return '\'';
            default:
                if (e.length() > 1 && e.charAt(0) == '#') {
                    try {
                        int cp = (e.charAt(1) == 'x' || e.charAt(1) == 'X')
                                ? Integer.parseInt(e.substring(2), 16)
                                : Integer.parseInt(e.substring(1));
                        return Character.isValidCodePoint(cp) ? cp : -1;
                    } catch (NumberFormatException ex) {
                        return -1;
                    }
                }
                return -1;
        }
    }

    static String xmlEscape(String s) {
        StringBuilder sb = null;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            String rep;
            switch (c) {
                case '<':
                    rep = "&lt;";
                    break;
                case '>':
                    rep = "&gt;";
                    break;
                case '&':
                    rep = "&amp;";
                    break;
                case '"':
                    rep = "&quot;";
                    break;
                case '\'':
                    rep = "&apos;";
                    break;
                default:
                    rep = null;
            }
            if (rep != null && sb == null) {
                sb = new StringBuilder(s.length() + 16);
                sb.append(s, 0, i);
            }
            if (sb != null) {
                if (rep != null) {
                    sb.append(rep);
                } else {
                    sb.append(c);
                }
            }
        }
        return sb == null ? s : sb.toString();
    }

    // ---- URL -------------------------------------------------------------------------------

    /** Percent-decodes; {@code +} becomes a space. Returns {@code null} if the input is not valid. */
    static String urlDecode(String s, Charset charset) {
        if (s.indexOf('%') < 0 && s.indexOf('+') < 0) {
            return s;
        }
        try {
            return URLDecoder.decode(s, charset.name());
        } catch (IllegalArgumentException | UnsupportedEncodingException e) {
            return null;
        }
    }

    static String urlEncode(String s, Charset charset) {
        try {
            return URLEncoder.encode(s, charset.name());
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    // ---- misc ------------------------------------------------------------------------------

    static int parseHex(String s, int from, int to) {
        int v = 0;
        for (int i = from; i < to; i++) {
            int d = Character.digit(s.charAt(i), 16);
            if (d < 0) {
                return -1;
            }
            v = v << 4 | d;
        }
        return v;
    }

    static boolean isBlank(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isWhitespace(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    /** First character that is not white space, or {@code 0}. */
    static char firstNonSpace(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!Character.isWhitespace(c) && c != '﻿') {
                return c;
            }
        }
        return 0;
    }

    static boolean looksLikeJsonContainer(String s) {
        char c = firstNonSpace(s);
        if (c != '{' && c != '[') {
            return false;
        }
        for (int i = s.length() - 1; i >= 0; i--) {
            char e = s.charAt(i);
            if (!Character.isWhitespace(e)) {
                return (c == '{' && e == '}') || (c == '[' && e == ']');
            }
        }
        return false;
    }
}
