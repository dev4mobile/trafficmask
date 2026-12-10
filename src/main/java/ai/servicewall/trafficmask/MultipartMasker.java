package ai.servicewall.trafficmask;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Masks {@code multipart/*} bodies on the byte level: binary parts (files) are copied byte for byte,
 * text parts are masked by their own content type, and the part name is the key.
 */
final class MultipartMasker {

    private static final Pattern NAME = Pattern.compile("(?i)(?:^|;)\\s*name\\s*=\\s*(?:\"([^\"]*)\"|([^;\\s]+))");
    private static final byte[] CRLF_CRLF = {'\r', '\n', '\r', '\n'};
    private static final byte[] LF_LF = {'\n', '\n'};
    private static final byte[] LF = {'\n'};
    private static final Pattern FILENAME = Pattern.compile("(?i)(?:^|;)\\s*filename\\*?\\s*=");

    private MultipartMasker() {
    }

    /** @return the masked body, or {@code null} if no boundary was found */
    static byte[] mask(MaskEngine engine, byte[] body, String boundary, Charset defaultCharset,
                       List<String> basePath, int depth) {
        byte[] delim = ("--" + boundary).getBytes(StandardCharsets.ISO_8859_1);
        int pos = indexOf(body, delim, 0);
        if (pos < 0) {
            return null;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(body.length + 64);
        out.write(body, 0, pos);
        int n = body.length;
        while (true) {
            int afterDelim = pos + delim.length;
            if (startsWith(body, afterDelim, "--")) {
                out.write(body, pos, n - pos);
                break;
            }
            int lineEnd = indexOf(body, LF, afterDelim);
            if (lineEnd < 0) {
                out.write(body, pos, n - pos);
                break;
            }
            int headersStart = lineEnd + 1;
            out.write(body, pos, headersStart - pos);

            int headersEnd;
            int bodyStart;
            if (startsWith(body, headersStart, "\r\n")) {
                headersEnd = headersStart;
                bodyStart = headersStart + 2;
            } else if (startsWith(body, headersStart, "\n")) {
                headersEnd = headersStart;
                bodyStart = headersStart + 1;
            } else {
                int crlf = indexOf(body, CRLF_CRLF, headersStart, body.length);
                int lf = indexOf(body, LF_LF, headersStart, crlf >= 0 ? crlf + 2 : body.length);
                if (crlf >= 0 && (lf < 0 || crlf < lf)) {
                    headersEnd = crlf;
                    bodyStart = crlf + 4;
                } else if (lf >= 0) {
                    headersEnd = lf;
                    bodyStart = lf + 2;
                } else {
                    out.write(body, headersStart, n - headersStart);
                    break;
                }
            }
            String headers = new String(body, headersStart, headersEnd - headersStart, StandardCharsets.UTF_8);

            int next = indexOf(body, delim, bodyStart);
            int partEnd;
            if (next < 0) {
                partEnd = n;
            } else {
                partEnd = next;
                if (partEnd > bodyStart && body[partEnd - 1] == '\n') {
                    partEnd--;
                    if (partEnd > bodyStart && body[partEnd - 1] == '\r') {
                        partEnd--;
                    }
                }
            }
            out.write(body, headersStart, bodyStart - headersStart);
            byte[] masked = maskPart(engine, headers, body, bodyStart, partEnd, defaultCharset, basePath, depth);
            if (masked == null) {
                out.write(body, bodyStart, partEnd - bodyStart);
            } else {
                out.write(masked, 0, masked.length);
            }
            if (next < 0) {
                break;
            }
            out.write(body, partEnd, next - partEnd);
            pos = next;
        }
        return out.toByteArray();
    }

    /** @return the masked part, or {@code null} to copy it unchanged */
    private static byte[] maskPart(MaskEngine engine, String headers, byte[] body, int from, int to,
                                   Charset defaultCharset, List<String> basePath, int depth) {
        if (to <= from) {
            return null;
        }
        String name = null;
        boolean file = false;
        ContentType ct = ContentType.NONE;
        for (String line : headers.split("\r?\n")) {
            int colon = line.indexOf(':');
            if (colon <= 0) {
                continue;
            }
            String h = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
            String v = line.substring(colon + 1).trim();
            if (h.equals("content-disposition")) {
                Matcher m = NAME.matcher(v);
                if (m.find()) {
                    name = m.group(1) != null ? m.group(1) : m.group(2);
                }
                file = FILENAME.matcher(v).find();
            } else if (h.equals("content-type")) {
                ct = ContentType.parse(v);
            }
        }
        ContentType.Kind kind = ct.kind;
        if (kind == ContentType.Kind.BINARY || (file && kind == ContentType.Kind.UNKNOWN)) {
            return null;
        }
        byte[] part = new byte[to - from];
        System.arraycopy(body, from, part, 0, part.length);
        if (kind == ContentType.Kind.UNKNOWN && !BodyCodec.looksLikeText(part)) {
            return null;
        }

        List<String> path = new ArrayList<>(basePath);
        if (name != null && !name.isEmpty()) {
            path.add(name);
        }
        FieldAction action = path.size() > basePath.size() ? engine.resolve(path) : FieldAction.DETECT;
        if (action.keep) {
            return null;
        }
        if (kind == ContentType.Kind.MULTIPART && ct.boundary != null) {
            return mask(engine, part, ct.boundary, defaultCharset, path, depth + 1);
        }
        BodyCodec.Decoded decoded = BodyCodec.decode(part, ct.charset != null ? ct.charset : defaultCharset);
        String text = decoded.text;
        String masked = action.isDetect()
                ? engine.maskText(text, kind, decoded.charset, path, depth)
                : action.applyStrategy(text);
        return masked.equals(text) ? null : decoded.encode(masked);
    }

    static int indexOf(byte[] hay, byte[] needle, int from) {
        return indexOf(hay, needle, from, hay.length);
    }

    /** First match that ends at or before {@code limit}. */
    static int indexOf(byte[] hay, byte[] needle, int from, int limit) {
        outer:
        for (int i = Math.max(0, from), last = Math.min(hay.length, limit) - needle.length; i <= last; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (hay[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    private static boolean startsWith(byte[] b, int at, String s) {
        if (at < 0 || at + s.length() > b.length) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            if (b[at + i] != (byte) s.charAt(i)) {
                return false;
            }
        }
        return true;
    }
}
