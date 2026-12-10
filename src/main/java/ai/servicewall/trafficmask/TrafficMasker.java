package ai.servicewall.trafficmask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Masks sensitive data in HTTP traffic: URL, headers, cookies and bodies (JSON, XML, form,
 * multipart, text; gzip and deflate too).
 *
 * <p>Two methods find sensitive data:
 * <ol>
 *   <li><b>Key rules</b> - the key of a value (JSON key, XML element or attribute, parameter,
 *       cookie or header name) selects a {@link MaskStrategy}. A rule on a key also applies to all
 *       values below it. Exclusions keep values unchanged.</li>
 *   <li><b>Content detection</b> - values without a rule are searched for {@link SensitiveType}s
 *       and custom patterns.</li>
 * </ol>
 *
 * <p>{@link #mask(HttpTraffic)} masks the response and keeps the request unchanged by default.
 * Two independent switches change this: {@link Builder#maskRequest(boolean)} and
 * {@link Builder#maskResponse(boolean)}. The other methods ({@link #maskUrl}, {@link #maskBody} and
 * so on) always mask, because the caller chooses what to give them.
 *
 * <p>An instance is immutable and thread-safe: make one and share it. No method throws on bad
 * input; data that cannot be parsed is searched as text.
 *
 * <pre>{@code
 * TrafficMasker masker = TrafficMasker.builder()
 *         .field("$.data.customer.remark", MaskStrategies.full())
 *         .exclude("orderNo")
 *         .build();
 * HttpTraffic safe = masker.mask(traffic);
 * }</pre>
 */
public final class TrafficMasker {

    private static final TrafficMasker DEFAULT = builder().build();

    private final MaskEngine engine;
    private final boolean maskRequest;
    private final boolean maskResponse;

    private TrafficMasker(MaskEngine engine, boolean maskRequest, boolean maskResponse) {
        this.engine = engine;
        this.maskRequest = maskRequest;
        this.maskResponse = maskResponse;
    }

    /** A shared instance with the built-in rules and detectors. It masks responses, not requests. */
    public static TrafficMasker defaults() {
        return DEFAULT;
    }

    public static Builder builder() {
        return new Builder();
    }

    // ---- whole exchange -------------------------------------------------------------------------

    /**
     * Masks an exchange. The response (headers and body) is masked if {@link Builder#maskResponse}
     * is on (default); the request (URL, headers and body) is masked if {@link Builder#maskRequest}
     * is on (default off). The other part is copied unchanged. Bodies are read by their
     * {@code Content-Type} and {@code Content-Encoding}; if a body changes, a {@code Content-Length}
     * header is set to the new length. If both switches are off, the same instance is returned.
     */
    public HttpTraffic mask(HttpTraffic traffic) {
        if (traffic == null || (!maskRequest && !maskResponse)) {
            return traffic;
        }
        HttpTraffic.Builder b = traffic.toBuilder();
        if (maskRequest) {
            b.url(maskUrl(traffic.getUrl()));
            maskMessage(traffic.getRequestHeaders(), traffic.getRequestBody(), true, b);
        }
        if (maskResponse) {
            maskMessage(traffic.getResponseHeaders(), traffic.getResponseBody(), false, b);
        }
        return b.build();
    }

    /** True if {@link #mask(HttpTraffic)} masks the request. */
    public boolean isMaskRequest() {
        return maskRequest;
    }

    /** True if {@link #mask(HttpTraffic)} masks the response. */
    public boolean isMaskResponse() {
        return maskResponse;
    }

    private void maskMessage(Map<String, List<String>> headers, byte[] body, boolean request, HttpTraffic.Builder b) {
        Map<String, List<String>> masked = maskHeaders(headers);
        byte[] maskedBody = maskBody(body, HttpTraffic.firstHeader(headers, "Content-Type"),
                HttpTraffic.firstHeader(headers, "Content-Encoding"));
        if (maskedBody != body && maskedBody != null) {
            for (Map.Entry<String, List<String>> e : masked.entrySet()) {
                if (e.getKey().equalsIgnoreCase("Content-Length")) {
                    e.setValue(Collections.singletonList(String.valueOf(maskedBody.length)));
                }
            }
        }
        if (request) {
            b.requestHeaders(masked).requestBody(maskedBody);
        } else {
            b.responseHeaders(masked).responseBody(maskedBody);
        }
    }

    // ---- parts ----------------------------------------------------------------------------------

    /** Masks a full URL or a request target such as {@code /api/user?phone=13812345678}. */
    public String maskUrl(String url) {
        return UrlMasker.mask(engine, url);
    }

    /** Masks a query string without the leading {@code ?}: {@code a=1&b=2}. */
    public String maskQueryString(String query) {
        return query == null ? null : FormMasker.mask(engine, query, java.nio.charset.StandardCharsets.UTF_8,
                Collections.<String>emptyList(), 0);
    }

    /** Masks one header value. {@code Authorization}, {@code Cookie}, {@code Set-Cookie} and URL headers are parsed. */
    public String maskHeader(String name, String value) {
        return HeaderMasker.mask(engine, name, value);
    }

    /** Returns a new map with masked values; order and case of names stay. */
    public Map<String, List<String>> maskHeaders(Map<String, ? extends List<String>> headers) {
        if (headers == null) {
            return null;
        }
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (Map.Entry<String, ? extends List<String>> e : headers.entrySet()) {
            List<String> values = e.getValue();
            if (values == null) {
                out.put(e.getKey(), null);
                continue;
            }
            List<String> masked = new ArrayList<>(values.size());
            for (String v : values) {
                masked.add(e.getKey() == null ? v : maskHeader(e.getKey(), v));
            }
            out.put(e.getKey(), masked);
        }
        return out;
    }

    /**
     * Masks a body. The format comes from {@code contentType} (for example
     * {@code application/json; charset=GBK}); without it, the format is found from the content.
     * Binary content is returned unchanged.
     */
    public String maskBody(String body, String contentType) {
        return engine.maskBody(body, ContentType.parse(contentType), Collections.<String>emptyList());
    }

    /** Masks raw body bytes. Returns the same array if nothing changed. */
    public byte[] maskBody(byte[] body, String contentType) {
        return engine.maskBody(body, ContentType.parse(contentType), Collections.<String>emptyList());
    }

    /**
     * Masks raw body bytes that can be compressed ({@code gzip}, {@code deflate}). The result is
     * compressed again with the same encoding. A body in an encoding that is not supported
     * ({@code br}, {@code zstd}), or larger than the decompression limit, is returned unchanged.
     */
    public byte[] maskBody(byte[] body, String contentType, String contentEncoding) {
        if (body == null || body.length == 0 || BodyCodec.isIdentity(contentEncoding)) {
            return maskBody(body, contentType);
        }
        byte[] plain = BodyCodec.decompress(body, contentEncoding, engine.maxDecompressedBytes);
        if (plain == null) {
            return body;
        }
        byte[] masked = maskBody(plain, contentType);
        return masked == plain ? body : BodyCodec.compress(masked, contentEncoding);
    }

    /** Masks JSON text. Text that is not JSON is searched as plain text. */
    public String maskJson(String json) {
        return maskBody(json, "application/json");
    }

    public String maskXml(String xml) {
        return maskBody(xml, "application/xml");
    }

    /** Masks {@code application/x-www-form-urlencoded} text (UTF-8). */
    public String maskForm(String form) {
        return maskBody(form, "application/x-www-form-urlencoded");
    }

    /** Masks sensitive content found in free text (log lines, messages). Key rules do not apply. */
    public String maskText(String text) {
        return text == null ? null : engine.detect(text);
    }

    /**
     * Masks one value of a named field, for records in your own format (for example a database
     * column or a log field). Key rules apply first, then content detection.
     */
    public String maskValue(String fieldName, String value) {
        if (value == null) {
            return null;
        }
        List<String> path = fieldName == null ? Collections.<String>emptyList()
                : Collections.singletonList(fieldName);
        return engine.maskByAction(engine.resolve(path), value, path, 0);
    }

    // ---- builder --------------------------------------------------------------------------------

    public static final class Builder {

        private final List<RuleSet.Rule> exclusions = new ArrayList<>();
        private final List<RuleSet.Rule> rules = new ArrayList<>();
        private boolean defaultRules = true;
        private final Map<SensitiveType, MaskStrategy> types = new EnumMap<>(SensitiveType.class);
        private final List<Detector> customDetectors = new ArrayList<>();
        private boolean detectValues = true;
        private boolean maskAllCookieValues;
        private int maxNestedDepth = 3;
        private int maxDecompressedBytes = 32 * 1024 * 1024;
        private boolean maskRequest;
        private boolean maskResponse = true;

        private Builder() {
            for (SensitiveType t : SensitiveType.values()) {
                if (t.isEnabledByDefault()) {
                    types.put(t, t.defaultStrategy());
                }
            }
        }

        /**
         * Masks the request in {@link TrafficMasker#mask(HttpTraffic)}: URL, request headers and
         * request body (default off). The other methods do not read this switch.
         */
        public Builder maskRequest(boolean mask) {
            this.maskRequest = mask;
            return this;
        }

        /**
         * Masks the response in {@link TrafficMasker#mask(HttpTraffic)}: response headers and
         * response body (default on). The other methods do not read this switch.
         */
        public Builder maskResponse(boolean mask) {
            this.maskResponse = mask;
            return this;
        }

        /**
         * Masks the field with the strategy. {@code nameOrPath} is a key name ({@code idCard}) or a
         * path ({@code user.phone}, {@code $.data.list[*].phone}); see {@link KeyMatcher#path(String)}.
         * Your rules come before the built-in rules, in the order you add them.
         */
        public Builder field(String nameOrPath, MaskStrategy strategy) {
            return field(KeyMatcher.of(nameOrPath), strategy);
        }

        public Builder field(KeyMatcher matcher, MaskStrategy strategy) {
            rules.add(new RuleSet.Rule(notNull(matcher, "matcher"), FieldAction.mask(notNull(strategy, "strategy"))));
            return this;
        }

        /** Never masks the field or the values below it (for example {@code traceId}, {@code orderNo}). Exclusions come before all rules. */
        public Builder exclude(String nameOrPath) {
            return exclude(KeyMatcher.of(nameOrPath));
        }

        public Builder exclude(KeyMatcher matcher) {
            exclusions.add(new RuleSet.Rule(notNull(matcher, "matcher"), FieldAction.KEEP));
            return this;
        }

        /** Turns the built-in key rules on or off (default on). The README lists them. */
        public Builder useDefaultRules(boolean use) {
            this.defaultRules = use;
            return this;
        }

        /** Turns a content detector on, with its default strategy. */
        public Builder enable(SensitiveType type) {
            return enable(type, type.defaultStrategy());
        }

        /** Turns a content detector on with a given strategy. */
        public Builder enable(SensitiveType type, MaskStrategy strategy) {
            types.put(notNull(type, "type"), notNull(strategy, "strategy"));
            return this;
        }

        public Builder disable(SensitiveType type) {
            types.remove(type);
            return this;
        }

        /** Adds a content detector. Every match of {@code regex} is masked with the strategy. */
        public Builder detect(String name, String regex, MaskStrategy strategy) {
            return detect(name, Pattern.compile(regex), strategy);
        }

        public Builder detect(String name, Pattern pattern, MaskStrategy strategy) {
            customDetectors.add(new Detector(notNull(name, "name"), notNull(pattern, "pattern"), null, null,
                    notNull(strategy, "strategy")));
            return this;
        }

        /** Turns all content detection on or off (default on). Key rules still apply. */
        public Builder detectValues(boolean detect) {
            this.detectValues = detect;
            return this;
        }

        /** Masks the value of every cookie, not only cookies that match a rule (default off). */
        public Builder maskAllCookieValues(boolean maskAll) {
            this.maskAllCookieValues = maskAll;
            return this;
        }

        /** How deep JSON or XML inside string values is parsed (default 3, 0 = never). */
        public Builder maxNestedDepth(int depth) {
            if (depth < 0) {
                throw new IllegalArgumentException("depth must be >= 0");
            }
            this.maxNestedDepth = depth;
            return this;
        }

        /** Largest decompressed body size; larger compressed bodies are not changed (default 32 MiB). */
        public Builder maxDecompressedBytes(int bytes) {
            if (bytes <= 0) {
                throw new IllegalArgumentException("bytes must be > 0");
            }
            this.maxDecompressedBytes = bytes;
            return this;
        }

        public TrafficMasker build() {
            List<RuleSet.Rule> all = new ArrayList<>(exclusions);
            all.addAll(rules);
            if (defaultRules) {
                all.addAll(DefaultRules.create());
            }
            List<Detector> detectors = new ArrayList<>();
            if (detectValues) {
                detectors.addAll(customDetectors);
                for (Map.Entry<SensitiveType, MaskStrategy> e : types.entrySet()) {
                    detectors.add(Detector.builtIn(e.getKey(), e.getValue()));
                }
            }
            return new TrafficMasker(new MaskEngine(new RuleSet(all), detectors, maskAllCookieValues,
                    maxNestedDepth, maxDecompressedBytes), maskRequest, maskResponse);
        }

        private static <T> T notNull(T v, String name) {
            if (v == null) {
                throw new IllegalArgumentException(name + " must not be null");
            }
            return v;
        }
    }
}
