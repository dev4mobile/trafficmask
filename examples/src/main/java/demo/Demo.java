package demo;

import ai.servicewall.trafficmask.HttpTraffic;
import ai.servicewall.trafficmask.TrafficMasker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** 运行手册里的全部示例，打印手册中引用的输出。 */
public class Demo {

    static final String JWT = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dozjgNryP4J3jVmNHl0w5N_XgL0n3I9PlFUP0THsR8U";

    public static void main(String[] args) throws Exception {
        quickStart();
        parts();
        title("pretty JSON + custom rules");
        Pretty.main(args);
        gzip();
        filter();
        logback();
    }

    static void title(String t) {
        System.out.println();
        System.out.println("===== " + t + " =====");
    }

    static final String ORDER_JSON = "{\n"
            + "  \"orderNo\": \"202612100001\",\n"
            + "  \"customer\": {\n"
            + "    \"name\": \"张三\",\n"
            + "    \"idCard\": \"110101199003071233\",\n"
            + "    \"phone\": \"13812345678\",\n"
            + "    \"address\": \"北京市朝阳区建国路88号\"\n"
            + "  },\n"
            + "  \"payment\": {\"cardNo\": \"6222021234567890128\", \"amount\": 199.00},\n"
            + "  \"remark\": \"发票寄到 zhangsan@example.com\"\n"
            + "}";

    static void quickStart() {
        title("quickStart: defaults (response only)");
        HttpTraffic traffic = HttpTraffic.builder()
                .method("GET")
                .url("https://api.example.com/v1/orders/202612100001?mobile=13812345678")
                .requestHeader("Authorization", "Bearer " + JWT)
                .requestHeader("Cookie", "JSESSIONID=8F3A2C1B9D7E; theme=dark")
                .status(200)
                .responseHeader("Content-Type", "application/json; charset=UTF-8")
                .responseHeader("Set-Cookie", "SESSION=a1b2c3d4e5f6; Path=/; HttpOnly")
                .responseBody(ORDER_JSON)
                .build();
        HttpTraffic safe = TrafficMasker.defaults().mask(traffic);
        System.out.println("url           = " + safe.getUrl());
        System.out.println("Authorization = " + safe.getRequestHeader("Authorization"));
        System.out.println("Cookie        = " + safe.getRequestHeader("Cookie"));
        System.out.println("Set-Cookie    = " + safe.getResponseHeader("Set-Cookie"));
        System.out.println("responseBody  =");
        System.out.println(safe.getResponseBodyAsString());
        System.out.println("orig unchanged= " + traffic.getResponseBodyAsString().equals(ORDER_JSON));

        title("quickStart: maskRequest(true)");
        HttpTraffic both = TrafficMasker.builder().maskRequest(true).build().mask(traffic);
        System.out.println("url           = " + both.getUrl());
        System.out.println("Authorization = " + both.getRequestHeader("Authorization"));
        System.out.println("Cookie        = " + both.getRequestHeader("Cookie"));
        System.out.println("same response = " + both.getResponseBodyAsString().equals(safe.getResponseBodyAsString()));
    }

    static void parts() {
        title("parts");
        TrafficMasker m = TrafficMasker.defaults();
        System.out.println(m.maskUrl("https://admin:S3cret@api.example.com/users/13812345678/profile?email=zhangsan%40example.com#access_token=abcDEF123456"));
        System.out.println(m.maskQueryString("username=zs&password=123456&idNo=110101199003071233"));
        System.out.println(m.maskHeader("Authorization", "Basic YWRtaW46UzNjcmV0"));
        System.out.println(m.maskHeader("X-Forwarded-For", "10.1.2.3"));
        System.out.println(m.maskHeader("X-User-Phone", "13812345678"));
        System.out.println(m.maskJson("{\"list\":[{\"mobile\":13812345678,\"realName\":\"李小龙\"}],\"traceId\":\"a1b2c3\"}"));
        System.out.println(m.maskXml("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body>"
                + "<user idCard=\"110101199003071233\"><name>张三</name><tel>13812345678</tel></user></soap:Body></soap:Envelope>"));
        System.out.println(m.maskForm("username=zs&password=123456&mobile=13812345678"));
        System.out.println(m.maskText("用户 13812345678 下单，身份证 110101199003071233，卡号 6222021234567890128"));
        System.out.println(m.maskValue("customer_name", "张三丰"));
        System.out.println(m.maskValue("remark", "请联系 13812345678"));
        byte[] same = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
        System.out.println("same array: " + (m.maskBody(same, "application/json") == same));
    }

    static void gzip() throws IOException {
        title("gzip");
        byte[] plain = "{\"mobile\":\"13812345678\"}".getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(bos)) {
            gz.write(plain);
        }
        byte[] gzBody = bos.toByteArray();
        HttpTraffic t = HttpTraffic.builder().method("GET").url("/api/me").status(200)
                .responseHeader("Content-Type", "application/json")
                .responseHeader("Content-Encoding", "gzip")
                .responseHeader("Content-Length", String.valueOf(gzBody.length))
                .responseBody(gzBody).build();
        HttpTraffic safe = TrafficMasker.defaults().mask(t);
        System.out.println("Content-Length " + t.getResponseHeader("Content-Length") + " -> " + safe.getResponseHeader("Content-Length")
                + " (actual " + safe.getResponseBody().length + ")");
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(safe.getResponseBody()))) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[256];
            int n;
            while ((n = in.read(buf)) > 0) {
                o.write(buf, 0, n);
            }
            System.out.println("gunzip -> " + new String(o.toByteArray(), StandardCharsets.UTF_8));
        }
    }

    static void filter() throws Exception {
        title("filter");
        final List<HttpTraffic> captured = new ArrayList<>();
        TrafficAuditFilter f = new TrafficAuditFilter(TrafficMasker.defaults(), captured::add);
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/customers/1001");
        req.setQueryString("mobile=13812345678");
        req.addHeader("Authorization", "Bearer " + JWT);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        HttpServlet servlet = new HttpServlet() {
            @Override
            protected void service(HttpServletRequest r, HttpServletResponse s) throws IOException {
                s.setContentType("application/json;charset=UTF-8");
                s.getWriter().write("{\"id\":1001,\"realName\":\"张三\",\"mobile\":\"13812345678\","
                        + "\"idCard\":\"110101199003071233\"}");
            }
        };
        f.doFilter(req, resp, new MockFilterChain(servlet));
        HttpTraffic t = captured.get(0);
        System.out.println(t.getMethod() + " " + t.getUrl() + " -> " + t.getStatus());
        System.out.println("request unchanged = " + (t.getUrl().equals("http://localhost/api/customers/1001?mobile=13812345678")
                && t.getRequestHeader("Authorization").equals("Bearer " + JWT)));
        System.out.println("response = " + t.getResponseBodyAsString());
        System.out.println("client got original = " + resp.getContentAsString().contains("张三"));
    }

    static void logback() {
        title("logback");
        Logger log = LoggerFactory.getLogger("demo.OrderService");
        log.info("用户 {} 提交订单，身份证 {}", "13812345678", "110101199003071233");
    }
}
