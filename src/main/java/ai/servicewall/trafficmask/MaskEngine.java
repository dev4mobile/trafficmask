package ai.servicewall.trafficmask;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Shared core: rules, detectors and body dispatch. Immutable and thread-safe. */
final class MaskEngine {

    final RuleSet rules;
    private final Detector[] detectors;
    final boolean maskAllCookieValues;
    private final int maxNestedDepth;
    final int maxDecompressedBytes;

    MaskEngine(RuleSet rules, List<Detector> detectors, boolean maskAllCookieValues, int maxNestedDepth,
               int maxDecompressedBytes) {
        this.rules = rules;
        this.detectors = detectors.toArray(new Detector[0]);
        this.maskAllCookieValues = maskAllCookieValues;
        this.maxNestedDepth = maxNestedDepth;
        this.maxDecompressedBytes = maxDecompressedBytes;
    }

    FieldAction resolve(List<String> path) {
        return rules.resolve(path);
    }

    /** Masks sensitive content found in free text. Returns the same instance if nothing was found. */
    String detect(String text) {
        if (detectors.length == 0 || text.isEmpty()) {
            return text;
        }
        Detector.Hints hints = new Detector.Hints(text);
        String result = text;
        for (Detector d : detectors) {
            if (d.mayMatch(hints)) {
                result = d.apply(result);
            }
        }
        return result;
    }

    String maskByAction(FieldAction action, String value, List<String> path, int depth) {
        if (action.keep || value.isEmpty()) {
            return value;
        }
        if (!action.isDetect()) {
            return action.applyStrategy(value);
        }
        return maskFree(value, path, depth);
    }

    /** A value without a rule: it can hold nested JSON or XML, or sensitive text. */
    private String maskFree(String value, List<String> path, int depth) {
        if (depth < maxNestedDepth) {
            if (Texts.looksLikeJsonContainer(value)) {
                String r = JsonMasker.mask(this, value, path, depth + 1);
                if (r != null) {
                    return r;
                }
            } else if (looksLikeXml(value)) {
                return XmlMasker.mask(this, value, path, depth + 1);
            }
        }
        return detect(value);
    }

    // ---- bodies -------------------------------------------------------------------------------

    byte[] maskBody(byte[] body, ContentType ct, List<String> basePath) {
        if (body == null || body.length == 0 || ct.kind == ContentType.Kind.BINARY) {
            return body;
        }
        if (ct.kind == ContentType.Kind.MULTIPART && ct.boundary != null) {
            byte[] r = MultipartMasker.mask(this, body, ct.boundary, ct.charset, basePath, 0);
            if (r != null) {
                return r;
            }
        }
        if (ct.kind == ContentType.Kind.UNKNOWN && !BodyCodec.looksLikeText(body)) {
            return body;
        }
        BodyCodec.Decoded decoded = BodyCodec.decode(body, ct.charset);
        String masked = maskText(decoded.text, ct.kind, decoded.charset, basePath, 0);
        return masked.equals(decoded.text) ? body : decoded.encode(masked);
    }

    String maskBody(String body, ContentType ct, List<String> basePath) {
        if (body == null || body.isEmpty() || ct.kind == ContentType.Kind.BINARY) {
            return body;
        }
        if (ct.kind == ContentType.Kind.MULTIPART && ct.boundary != null) {
            Charset cs = ct.charset != null ? ct.charset : StandardCharsets.UTF_8;
            byte[] r = MultipartMasker.mask(this, body.getBytes(cs), ct.boundary, cs, basePath, 0);
            if (r != null) {
                return new String(r, cs);
            }
        }
        return maskText(body, ct.kind, ct.charset != null ? ct.charset : StandardCharsets.UTF_8, basePath, 0);
    }

    /** @param charset charset of percent-encoded bytes in form data */
    String maskText(String text, ContentType.Kind kind, Charset charset, List<String> basePath, int depth) {
        if (text.isEmpty()) {
            return text;
        }
        switch (kind) {
            case JSON: {
                String r = JsonMasker.mask(this, text, basePath, depth);
                return r != null ? r : detect(text);
            }
            case XML:
                return XmlMasker.mask(this, text, basePath, depth);
            case FORM:
                return FormMasker.mask(this, text, charset, basePath, depth);
            case BINARY:
                return text;
            default:
                return sniffAndMask(text, kind == ContentType.Kind.UNKNOWN, charset, basePath, depth);
        }
    }

    /** Text or unknown content: find the format from the content. */
    private String sniffAndMask(String text, boolean unknown, Charset charset, List<String> basePath, int depth) {
        char c = Texts.firstNonSpace(text);
        if (c == '{' || c == '[') {
            String r = JsonMasker.mask(this, text, basePath, depth);
            if (r != null) {
                return r;
            }
        } else if (unknown && c == '<') {
            return XmlMasker.mask(this, text, basePath, depth);
        } else if (unknown && looksLikeForm(text)) {
            return FormMasker.mask(this, text, charset, basePath, depth);
        }
        return detect(text);
    }

    private static boolean looksLikeXml(String s) {
        if (Texts.firstNonSpace(s) != '<') {
            return false;
        }
        for (int i = s.length() - 1; i >= 0; i--) {
            char c = s.charAt(i);
            if (!Character.isWhitespace(c)) {
                return c == '>';
            }
        }
        return false;
    }

    /** {@code a=1&b=2} without spaces or line breaks. */
    private static boolean looksLikeForm(String s) {
        int eq = s.indexOf('=');
        if (eq <= 0) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c) || c == '"' || c == '{' || c == '<') {
                return false;
            }
        }
        return true;
    }
}
