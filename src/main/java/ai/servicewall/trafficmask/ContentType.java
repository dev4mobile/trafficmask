package ai.servicewall.trafficmask;

import java.nio.charset.Charset;
import java.util.Locale;

/** Parsed {@code Content-Type} header value. */
final class ContentType {

    enum Kind { JSON, XML, FORM, MULTIPART, TEXT, BINARY, UNKNOWN }

    static final ContentType NONE = new ContentType("", null, null);

    final String mime;
    /** Declared charset, or {@code null}. */
    final Charset charset;
    final String boundary;
    final Kind kind;

    private ContentType(String mime, Charset charset, String boundary) {
        this.mime = mime;
        this.charset = charset;
        this.boundary = boundary;
        this.kind = kindOf(mime);
    }

    static ContentType parse(String header) {
        if (header == null || header.trim().isEmpty()) {
            return NONE;
        }
        String[] parts = header.split(";");
        String mime = parts[0].trim().toLowerCase(Locale.ROOT);
        Charset charset = null;
        String boundary = null;
        for (int i = 1; i < parts.length; i++) {
            String p = parts[i].trim();
            int eq = p.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = p.substring(0, eq).trim().toLowerCase(Locale.ROOT);
            String val = unquote(p.substring(eq + 1).trim());
            if (key.equals("charset")) {
                try {
                    charset = Charset.forName(val);
                } catch (RuntimeException e) {
                    charset = null;
                }
            } else if (key.equals("boundary") && !val.isEmpty()) {
                boundary = val;
            }
        }
        return new ContentType(mime, charset, boundary);
    }

    private static Kind kindOf(String mime) {
        if (mime.isEmpty()) {
            return Kind.UNKNOWN;
        }
        if (mime.contains("json")) {
            return Kind.JSON;
        }
        if (mime.contains("xml")) {
            return Kind.XML;
        }
        if (mime.equals("application/x-www-form-urlencoded")) {
            return Kind.FORM;
        }
        if (mime.startsWith("multipart/")) {
            return Kind.MULTIPART;
        }
        if (mime.startsWith("text/") || mime.contains("javascript") || mime.contains("ecmascript")
                || mime.contains("graphql") || mime.contains("yaml") || mime.contains("csv")
                || mime.equals("application/sql") || mime.equals("application/x-sh")) {
            return Kind.TEXT;
        }
        return Kind.BINARY;
    }

    private static String unquote(String s) {
        if (s.length() >= 2 && s.charAt(0) == '"' && s.charAt(s.length() - 1) == '"') {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }
}
