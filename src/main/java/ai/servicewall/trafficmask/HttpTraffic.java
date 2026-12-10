package ai.servicewall.trafficmask;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One HTTP exchange: a request and, if known, its response. Immutable; build it with
 * {@link #builder()}. Header names keep their case and order; header lookups ignore case.
 *
 * <p>Body arrays are not copied, for speed: do not change an array after you give it to the
 * builder or after you get it from a getter.
 */
public final class HttpTraffic {

    private final String method;
    private final String url;
    private final Map<String, List<String>> requestHeaders;
    private final byte[] requestBody;
    private final int status;
    private final Map<String, List<String>> responseHeaders;
    private final byte[] responseBody;

    private HttpTraffic(Builder b) {
        this.method = b.method;
        this.url = b.url;
        this.requestHeaders = freeze(b.requestHeaders);
        this.requestBody = b.requestBody != null ? b.requestBody : encode(b.requestBodyText, b.requestHeaders);
        this.status = b.status;
        this.responseHeaders = freeze(b.responseHeaders);
        this.responseBody = b.responseBody != null ? b.responseBody : encode(b.responseBodyText, b.responseHeaders);
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        Builder b = new Builder().method(method).url(url).status(status);
        b.requestHeaders(requestHeaders).requestBody(requestBody);
        b.responseHeaders(responseHeaders).responseBody(responseBody);
        return b;
    }

    public String getMethod() {
        return method;
    }

    public String getUrl() {
        return url;
    }

    public Map<String, List<String>> getRequestHeaders() {
        return requestHeaders;
    }

    /** First value of a request header (name case is ignored), or {@code null}. */
    public String getRequestHeader(String name) {
        return firstHeader(requestHeaders, name);
    }

    public byte[] getRequestBody() {
        return requestBody;
    }

    /** Request body decoded with the charset of its {@code Content-Type} (UTF-8 if none). Compressed bodies are not decoded. */
    public String getRequestBodyAsString() {
        return asString(requestBody, requestHeaders);
    }

    /** Response status code, or {@code 0} if there is no response. */
    public int getStatus() {
        return status;
    }

    public Map<String, List<String>> getResponseHeaders() {
        return responseHeaders;
    }

    public String getResponseHeader(String name) {
        return firstHeader(responseHeaders, name);
    }

    public byte[] getResponseBody() {
        return responseBody;
    }

    public String getResponseBodyAsString() {
        return asString(responseBody, responseHeaders);
    }

    @Override
    public String toString() {
        return "HttpTraffic{" + method + ' ' + url + " -> " + status + '}';
    }

    static String firstHeader(Map<String, List<String>> headers, String name) {
        for (Map.Entry<String, List<String>> e : headers.entrySet()) {
            if (e.getKey() != null && e.getKey().equalsIgnoreCase(name) && e.getValue() != null
                    && !e.getValue().isEmpty()) {
                return e.getValue().get(0);
            }
        }
        return null;
    }

    private static String asString(byte[] body, Map<String, List<String>> headers) {
        if (body == null) {
            return null;
        }
        return new String(body, charsetOf(headers));
    }

    private static byte[] encode(String text, Map<String, List<String>> headers) {
        return text == null ? null : text.getBytes(charsetOf(headers));
    }

    private static Charset charsetOf(Map<String, List<String>> headers) {
        Charset cs = ContentType.parse(firstHeader(headers, "Content-Type")).charset;
        return cs != null ? cs : StandardCharsets.UTF_8;
    }

    private static Map<String, List<String>> freeze(Map<String, List<String>> headers) {
        Map<String, List<String>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : headers.entrySet()) {
            copy.put(e.getKey(), Collections.unmodifiableList(new ArrayList<>(e.getValue())));
        }
        return Collections.unmodifiableMap(copy);
    }

    public static final class Builder {
        private String method;
        private String url;
        private final Map<String, List<String>> requestHeaders = new LinkedHashMap<>();
        private byte[] requestBody;
        private String requestBodyText;
        private int status;
        private final Map<String, List<String>> responseHeaders = new LinkedHashMap<>();
        private byte[] responseBody;
        private String responseBodyText;

        private Builder() {
        }

        public Builder method(String method) {
            this.method = method;
            return this;
        }

        /** Full URL ({@code https://host/path?query}) or request target ({@code /path?query}). */
        public Builder url(String url) {
            this.url = url;
            return this;
        }

        /** Adds a request header value. */
        public Builder requestHeader(String name, String value) {
            add(requestHeaders, name, value);
            return this;
        }

        /** Replaces all request headers. */
        public Builder requestHeaders(Map<String, ? extends List<String>> headers) {
            replace(requestHeaders, headers);
            return this;
        }

        public Builder requestBody(byte[] body) {
            this.requestBody = body;
            this.requestBodyText = null;
            return this;
        }

        /** Body text; it is encoded with the charset of the request {@code Content-Type} (UTF-8 if none). */
        public Builder requestBody(String body) {
            this.requestBodyText = body;
            this.requestBody = null;
            return this;
        }

        public Builder status(int status) {
            this.status = status;
            return this;
        }

        public Builder responseHeader(String name, String value) {
            add(responseHeaders, name, value);
            return this;
        }

        public Builder responseHeaders(Map<String, ? extends List<String>> headers) {
            replace(responseHeaders, headers);
            return this;
        }

        public Builder responseBody(byte[] body) {
            this.responseBody = body;
            this.responseBodyText = null;
            return this;
        }

        public Builder responseBody(String body) {
            this.responseBodyText = body;
            this.responseBody = null;
            return this;
        }

        public HttpTraffic build() {
            return new HttpTraffic(this);
        }

        private static void add(Map<String, List<String>> map, String name, String value) {
            if (name == null) {
                throw new IllegalArgumentException("header name must not be null");
            }
            for (Map.Entry<String, List<String>> e : map.entrySet()) {
                if (e.getKey().equalsIgnoreCase(name)) {
                    e.getValue().add(value);
                    return;
                }
            }
            List<String> values = new ArrayList<>(1);
            values.add(value);
            map.put(name, values);
        }

        private static void replace(Map<String, List<String>> map, Map<String, ? extends List<String>> headers) {
            map.clear();
            if (headers == null) {
                return;
            }
            for (Map.Entry<String, ? extends List<String>> e : headers.entrySet()) {
                if (e.getKey() == null || e.getValue() == null) {
                    continue; // HttpURLConnection puts the status line under a null key
                }
                for (String v : e.getValue()) {
                    add(map, e.getKey(), v);
                }
            }
        }
    }
}
