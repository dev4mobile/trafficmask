package demo;

import ai.servicewall.trafficmask.HttpTraffic;
import ai.servicewall.trafficmask.TrafficMasker;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** 采集每次请求的流量，脱敏后交给 sink（日志、Kafka、审计等）。 */
public class TrafficAuditFilter extends OncePerRequestFilter {

    private final TrafficMasker masker;
    private final Consumer<HttpTraffic> sink;

    public TrafficAuditFilter(TrafficMasker masker, Consumer<HttpTraffic> sink) {
        this.masker = masker;
        this.sink = sink;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        ContentCachingRequestWrapper req = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper resp = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(req, resp);
        } finally {
            // 先取出缓存的 body，再写回客户端：copyBodyToResponse() 会清空缓存
            byte[] requestBody = req.getContentAsByteArray();
            byte[] responseBody = resp.getContentAsByteArray();
            resp.copyBodyToResponse();

            HttpTraffic traffic = HttpTraffic.builder()
                    .method(req.getMethod())
                    .url(fullUrl(req))
                    .requestHeaders(requestHeaders(req))
                    .requestBody(requestBody)
                    .status(resp.getStatus())
                    .responseHeaders(responseHeaders(resp))
                    .responseBody(responseBody)
                    .build();
            sink.accept(masker.mask(traffic));
        }
    }

    private static String fullUrl(HttpServletRequest req) {
        String query = req.getQueryString();
        return query == null ? req.getRequestURL().toString()
                : req.getRequestURL() + "?" + query;
    }

    private static Map<String, List<String>> requestHeaders(HttpServletRequest req) {
        Map<String, List<String>> headers = new LinkedHashMap<>();
        for (String name : Collections.list(req.getHeaderNames())) {
            headers.put(name, Collections.list(req.getHeaders(name)));
        }
        return headers;
    }

    private static Map<String, List<String>> responseHeaders(HttpServletResponse resp) {
        Map<String, List<String>> headers = new LinkedHashMap<>();
        for (String name : resp.getHeaderNames()) {
            headers.put(name, new ArrayList<>(resp.getHeaders(name)));
        }
        // Tomcat 的 getHeaderNames() 可能不含 Content-Type，SDK 要用它判断 body 格式
        boolean hasContentType = false;
        for (String name : headers.keySet()) {
            hasContentType |= "Content-Type".equalsIgnoreCase(name);
        }
        if (!hasContentType && resp.getContentType() != null) {
            headers.put("Content-Type", Collections.singletonList(resp.getContentType()));
        }
        return headers;
    }
}
