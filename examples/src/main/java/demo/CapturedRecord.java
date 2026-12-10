package demo;

import java.util.List;
import java.util.Map;

/** 代表接入方自己的采集数据结构（网关日志、流量镜像、探针等）。 */
public class CapturedRecord {
    public String method;
    public String url;
    public Map<String, List<String>> requestHeaders;
    public byte[] requestBody;
    public int status;
    public Map<String, List<String>> responseHeaders;
    public byte[] responseBody;
}
