package demo;

import ai.servicewall.trafficmask.HttpTraffic;
import ai.servicewall.trafficmask.TrafficMasker;

/** 采集管道：拿到原始流量 -> 转成 HttpTraffic -> 脱敏 -> 再写回自己的结构。 */
public class PipelineExample {

    // 默认只脱敏响应。请求也要脱敏时：TrafficMasker.builder().maskRequest(true).build()
    private static final TrafficMasker MASKER = TrafficMasker.defaults();

    public static CapturedRecord maskRecord(CapturedRecord raw) {
        HttpTraffic safe = MASKER.mask(HttpTraffic.builder()
                .method(raw.method)
                .url(raw.url)
                .requestHeaders(raw.requestHeaders)
                .requestBody(raw.requestBody)
                .status(raw.status)
                .responseHeaders(raw.responseHeaders)
                .responseBody(raw.responseBody)
                .build());

        CapturedRecord out = new CapturedRecord();
        out.method = safe.getMethod();
        out.url = safe.getUrl();
        out.requestHeaders = safe.getRequestHeaders();
        out.requestBody = safe.getRequestBody();
        out.status = safe.getStatus();
        out.responseHeaders = safe.getResponseHeaders();
        out.responseBody = safe.getResponseBody();
        return out;
    }
}
