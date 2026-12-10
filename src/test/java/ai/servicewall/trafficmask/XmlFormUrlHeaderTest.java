package ai.servicewall.trafficmask;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class XmlFormUrlHeaderTest {

    private final TrafficMasker masker = TrafficMasker.defaults();

    // ---- XML ----

    @Test
    void soapRequest() {
        String in = "<?xml version=\"1.0\"?>\n"
                + "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                + "<soap:Body><ns:Open xmlns:ns=\"urn:x\"><ns:mobile>13812345678</ns:mobile>"
                + "<ns:Password><![CDATA[a<b&c]]></ns:Password>"
                + "<user idCard=\"110101199003071233\" type='1'/>"
                + "<!-- 13812345678 in a comment stays -->"
                + "<note>call 13812345678 &amp; more</note></ns:Open></soap:Body></soap:Envelope>";
        String out = "<?xml version=\"1.0\"?>\n"
                + "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                + "<soap:Body><ns:Open xmlns:ns=\"urn:x\"><ns:mobile>138****5678</ns:mobile>"
                + "<ns:Password><![CDATA[******]]></ns:Password>"
                + "<user idCard=\"110***********1233\" type='1'/>"
                + "<!-- 13812345678 in a comment stays -->"
                + "<note>call 138****5678 &amp; more</note></ns:Open></soap:Body></soap:Envelope>";
        assertEquals(out, masker.maskXml(in));
    }

    @Test
    void xmlRuleOnParentElement() {
        TrafficMasker m = TrafficMasker.builder().field("customer", MaskStrategies.full()).build();
        assertEquals("<r><customer><a>***</a><b x=\"**\"/></customer><c>ok</c></r>",
                m.maskXml("<r><customer><a>abc</a><b x=\"yz\"/></customer><c>ok</c></r>"));
    }

    @Test
    void truncatedXml() {
        assertEquals("<r><phone>138****5678</phone><pwd>******", masker.maskXml("<r><phone>13812345678</phone><pwd>abc"));
    }

    // ---- form / query / URL ----

    @Test
    void formBody() {
        assertEquals("username=zhangsan&password=******&mobile=138****5678&remark=%E5%BC%A0+138****5678",
                masker.maskForm("username=zhangsan&password=abc%21&mobile=13812345678&remark=%E5%BC%A0+13812345678"));
    }

    @Test
    void formValueWithJson() {
        assertEquals("data=%7B%22pwd%22%3A%22******%22%7D&x=1",
                masker.maskForm("data=%7B%22pwd%22%3A%22abc%22%7D&x=1"));
    }

    @Test
    void url() {
        assertEquals("https://admin:******@api.example.com/v1/users/138****5678/orders;jsessionid=******"
                        + "?access_token=******&page=1&email=z***%40example.com#id_token=******",
                masker.maskUrl("https://admin:secret@api.example.com/v1/users/13812345678/orders;jsessionid=ABC123"
                        + "?access_token=abc&page=1&email=zhangsan%40example.com#id_token=xyz"));
        assertEquals("/api?q=a&&b", masker.maskUrl("/api?q=a&&b"));
        assertEquals("/api?pwd=******&bad=%zz", masker.maskUrl("/api?pwd=%zz&bad=%zz"));
    }

    // ---- headers ----

    @Test
    void headers() {
        String jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dozjgNryP4J3jVmNHl0w5N_XgL0n3I9PlFUP0THsR8U";
        assertEquals("Bearer eyJh****sR8U", masker.maskHeader("Authorization", "Bearer " + jwt));
        assertEquals("Basic ******", masker.maskHeader("authorization", "Basic dXNlcjpwYXNz"));
        assertEquals("******", masker.maskHeader("X-Api-Key", "k-123"));
        assertEquals("JSESSIONID=******; theme=dark; uid=138****5678",
                masker.maskHeader("Cookie", "JSESSIONID=ABC123; theme=dark; uid=13812345678"));
        assertEquals("token=\"******\"; Path=/; HttpOnly",
                masker.maskHeader("Set-Cookie", "token=\"abc\"; Path=/; HttpOnly"));
        assertEquals("https://x.com/a?phone=138****5678", masker.maskHeader("Referer", "https://x.com/a?phone=13812345678"));
        assertEquals("Mozilla/5.0", masker.maskHeader("User-Agent", "Mozilla/5.0"));
    }

    @Test
    void cookieOptionsAndExclusions() {
        TrafficMasker m = TrafficMasker.builder().maskAllCookieValues(true).exclude("theme").build();
        assertEquals("a=******; theme=dark", m.maskHeader("Cookie", "a=1; theme=dark"));
        TrafficMasker keepAuth = TrafficMasker.builder().exclude("Authorization").build();
        assertEquals("Bearer abc", keepAuth.maskHeader("Authorization", "Bearer abc"));
    }

    @Test
    void headerMap() {
        Map<String, List<String>> h = new LinkedHashMap<>();
        h.put(null, Collections.singletonList("HTTP/1.1 200 OK"));
        h.put("X-Auth-Token", Arrays.asList("t1", "t2"));
        h.put("Accept", Collections.singletonList("*/*"));
        Map<String, List<String>> out = masker.maskHeaders(h);
        assertEquals(Collections.singletonList("HTTP/1.1 200 OK"), out.get(null));
        assertEquals(Arrays.asList("******", "******"), out.get("X-Auth-Token"));
        assertEquals(Collections.singletonList("*/*"), out.get("Accept"));
    }

    @Test
    void maskValueForOwnRecords() {
        assertEquals("张**", masker.maskValue("customer_name", "张三丰"));
        assertEquals("138****5678", masker.maskValue("remark", "13812345678"));
        assertEquals("abc", masker.maskValue(null, "abc"));
    }
}
