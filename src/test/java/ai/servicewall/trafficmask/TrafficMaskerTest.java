package ai.servicewall.trafficmask;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrafficMaskerTest {

    private final TrafficMasker masker = TrafficMasker.defaults();

    private static final String REQ_BODY = "{\"mobile\":\"13812345678\",\"password\":\"abc\"}";
    private static final String RESP_BODY = "{\"code\":0,\"data\":{\"realName\":\"张三\",\"idCard\":\"110101199003071233\","
            + "\"token\":\"eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.abcdefghij\"}}";
    private static final String MASKED_RESP_BODY = "{\"code\":0,\"data\":{\"realName\":\"张*\",\"idCard\":\"110***********1233\","
            + "\"token\":\"eyJh****ghij\"}}";

    private static HttpTraffic exchange() throws IOException {
        return HttpTraffic.builder()
                .method("POST")
                .url("https://api.example.com/login?phone=13812345678")
                .requestHeader("Content-Type", "application/json; charset=UTF-8")
                .requestHeader("Content-Length", String.valueOf(REQ_BODY.getBytes(StandardCharsets.UTF_8).length))
                .requestHeader("Cookie", "SESSION=abcdef")
                .requestBody(REQ_BODY)
                .status(200)
                .responseHeader("Content-Type", "application/json")
                .responseHeader("Content-Encoding", "gzip")
                .responseHeader("Set-Cookie", "SESSION=abcdef; Path=/")
                .responseBody(gzip(RESP_BODY.getBytes(StandardCharsets.UTF_8)))
                .build();
    }

    @Test
    void defaultMasksTheResponseOnly() throws IOException {
        HttpTraffic traffic = exchange();
        assertFalse(masker.isMaskRequest());
        assertTrue(masker.isMaskResponse());

        HttpTraffic masked = masker.mask(traffic);

        assertEquals(traffic.getUrl(), masked.getUrl());
        assertEquals(traffic.getRequestHeaders(), masked.getRequestHeaders());
        assertSame(traffic.getRequestBody(), masked.getRequestBody());
        assertEquals("SESSION=******; Path=/", masked.getResponseHeader("set-cookie"));
        assertEquals(MASKED_RESP_BODY, new String(gunzip(masked.getResponseBody()), StandardCharsets.UTF_8));
        assertEquals(200, masked.getStatus());
        assertEquals("POST", masked.getMethod());
    }

    @Test
    void maskRequestSwitch() throws IOException {
        HttpTraffic traffic = exchange();
        HttpTraffic masked = TrafficMasker.builder().maskRequest(true).build().mask(traffic);

        assertEquals("https://api.example.com/login?phone=138****5678", masked.getUrl());
        assertEquals("SESSION=******", masked.getRequestHeader("cookie"));
        String body = "{\"mobile\":\"138****5678\",\"password\":\"******\"}";
        assertEquals(body, masked.getRequestBodyAsString());
        assertEquals(String.valueOf(body.length()), masked.getRequestHeader("Content-Length"));
        assertEquals(MASKED_RESP_BODY, new String(gunzip(masked.getResponseBody()), StandardCharsets.UTF_8));
        // The original is not changed.
        assertEquals(REQ_BODY, traffic.getRequestBodyAsString());
    }

    @Test
    void maskResponseSwitch() throws IOException {
        HttpTraffic traffic = exchange();
        HttpTraffic masked = TrafficMasker.builder().maskRequest(true).maskResponse(false).build().mask(traffic);

        assertEquals("https://api.example.com/login?phone=138****5678", masked.getUrl());
        assertEquals("{\"mobile\":\"138****5678\",\"password\":\"******\"}", masked.getRequestBodyAsString());
        assertEquals(traffic.getResponseHeaders(), masked.getResponseHeaders());
        assertSame(traffic.getResponseBody(), masked.getResponseBody());
    }

    @Test
    void bothSwitchesOffReturnTheSameInstance() throws IOException {
        HttpTraffic traffic = exchange();
        TrafficMasker off = TrafficMasker.builder().maskResponse(false).build();
        assertSame(traffic, off.mask(traffic));
        assertNull(off.mask(null));
    }

    @Test
    void partMethodsIgnoreTheSwitches() {
        TrafficMasker off = TrafficMasker.builder().maskRequest(false).maskResponse(false).build();
        assertEquals("/a?phone=138****5678", off.maskUrl("/a?phone=13812345678"));
        assertEquals("SESSION=******", off.maskHeader("Cookie", "SESSION=abcdef"));
        assertEquals("{\"pwd\":\"******\"}", off.maskBody("{\"pwd\":\"x\"}", "application/json"));
    }

    @Test
    void charsetFromContentType() {
        Charset gbk = Charset.forName("GBK");
        byte[] body = "{\"姓名\":\"张三\",\"msg\":\"电话13812345678\"}".getBytes(gbk);
        byte[] out = masker.maskBody(body, "application/json;charset=GBK");
        assertEquals("{\"姓名\":\"张*\",\"msg\":\"电话138****5678\"}", new String(out, gbk));
    }

    @Test
    void charsetIsGuessedWithoutContentType() {
        Charset gb = Charset.forName("GB18030");
        byte[] body = "{\"姓名\":\"张三\"}".getBytes(gb);
        assertEquals("{\"姓名\":\"张*\"}", new String(masker.maskBody(body, null), gb));
    }

    @Test
    void cutUtf8CharacterAtTheEndIsKept() {
        byte[] full = "{\"phone\":\"13812345678\",\"x\":\"中".getBytes(StandardCharsets.UTF_8);
        byte[] cut = Arrays.copyOf(full, full.length - 1);
        byte[] out = masker.maskBody(cut, "application/json");
        byte[] expectedHead = "{\"phone\":\"138****5678\",\"x\":\"".getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(expectedHead, Arrays.copyOf(out, expectedHead.length));
        assertEquals(cut.length, out.length);
        assertEquals(cut[cut.length - 1], out[out.length - 1]);
    }

    @Test
    void binaryAndUnchangedBodiesAreTheSameArray() {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0, 0, '1', '3', '8', '1', '2', '3', '4', '5', '6', '7', '8'};
        assertSame(png, masker.maskBody(png, "image/png"));
        assertSame(png, masker.maskBody(png, null));
        byte[] json = "{\"a\":1}".getBytes(StandardCharsets.UTF_8);
        assertSame(json, masker.maskBody(json, "application/json"));
    }

    @Test
    void formatIsFoundWithoutContentType() {
        assertEquals("{\"pwd\":\"******\"}", masker.maskBody("{\"pwd\":\"x\"}", null));
        assertEquals("<a><pwd>******</pwd></a>", masker.maskBody("<a><pwd>x</pwd></a>", null));
        assertEquals("pwd=******&a=1", masker.maskBody("pwd=x&a=1", ""));
        assertEquals("hello 138****5678", masker.maskBody("hello 13812345678", "text/plain"));
    }

    @Test
    void multipart() throws IOException {
        byte[] file = {(byte) 0xff, (byte) 0xd8, '1', '3', '8', '1', '2', '3', '4', '5', '6', '7', '8', 0};
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        b.write(("--XyZ\r\n"
                + "Content-Disposition: form-data; name=\"password\"\r\n\r\n"
                + "abc\r\n"
                + "--XyZ\r\n"
                + "Content-Disposition: form-data; name=\"profile\"\r\n"
                + "Content-Type: application/json\r\n\r\n"
                + "{\"mobile\":\"13812345678\",\"city\":\"上海\"}\r\n"
                + "--XyZ\r\n"
                + "Content-Disposition: form-data; name=\"avatar\"; filename=\"a.jpg\"\r\n"
                + "Content-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        b.write(file);
        b.write(("\r\n--XyZ\r\n"
                + "Content-Disposition: form-data; name=\"list\"; filename=\"users.csv\"\r\n"
                + "Content-Type: text/csv\r\n\r\n"
                + "name,phone\n张三,13812345678\r\n"
                + "--XyZ--\r\n").getBytes(StandardCharsets.UTF_8));
        byte[] body = b.toByteArray();

        byte[] out = masker.maskBody(body, "multipart/form-data; boundary=XyZ");

        ByteArrayOutputStream e = new ByteArrayOutputStream();
        e.write(("--XyZ\r\n"
                + "Content-Disposition: form-data; name=\"password\"\r\n\r\n"
                + "******\r\n"
                + "--XyZ\r\n"
                + "Content-Disposition: form-data; name=\"profile\"\r\n"
                + "Content-Type: application/json\r\n\r\n"
                + "{\"mobile\":\"138****5678\",\"city\":\"上海\"}\r\n"
                + "--XyZ\r\n"
                + "Content-Disposition: form-data; name=\"avatar\"; filename=\"a.jpg\"\r\n"
                + "Content-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        e.write(file);
        e.write(("\r\n--XyZ\r\n"
                + "Content-Disposition: form-data; name=\"list\"; filename=\"users.csv\"\r\n"
                + "Content-Type: text/csv\r\n\r\n"
                + "name,phone\n张三,138****5678\r\n"
                + "--XyZ--\r\n").getBytes(StandardCharsets.UTF_8));
        assertArrayEquals(e.toByteArray(), out);
    }

    @Test
    void unsupportedOrBrokenEncodingIsUnchanged() {
        byte[] body = "{\"pwd\":\"x\"}".getBytes(StandardCharsets.UTF_8);
        assertSame(body, masker.maskBody(body, "application/json", "br"));
        assertSame(body, masker.maskBody(body, "application/json", "gzip"));
        assertEquals("{\"pwd\":\"******\"}", new String(
                masker.maskBody(body, "application/json", "identity"), StandardCharsets.UTF_8));
    }

    @Test
    void decompressionLimit() throws IOException {
        byte[] big = new byte[2 * 1024 * 1024];
        Arrays.fill(big, (byte) 'a');
        byte[] gz = gzip(big);
        TrafficMasker m = TrafficMasker.builder().maxDecompressedBytes(1024 * 1024).build();
        assertSame(gz, m.maskBody(gz, "text/plain", "gzip"));
    }

    @Test
    void failingCustomStrategyGivesFixedMask() {
        TrafficMasker m = TrafficMasker.builder().field("x", v -> {
            throw new IllegalStateException("bug");
        }).build();
        assertEquals("{\"x\":\"******\"}", m.maskJson("{\"x\":\"secret\"}"));
    }

    @Test
    void threadSafe() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < 2000; i++) {
                final int n = i;
                results.add(pool.submit(() -> masker.maskJson(
                        "{\"id\":" + n + ",\"phone\":\"13812345678\",\"note\":\"a@b.com\"}")));
            }
            for (int i = 0; i < results.size(); i++) {
                assertEquals("{\"id\":" + i + ",\"phone\":\"138****5678\",\"note\":\"***@b.com\"}",
                        results.get(i).get());
            }
        } finally {
            pool.shutdown();
        }
    }

    @Test
    void largeJsonIsFastEnough() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < 50_000; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append("{\"id\":").append(i).append(",\"name\":\"item").append(i)
                    .append("\",\"mobile\":\"13812345678\",\"desc\":\"some text without data\"}");
        }
        String json = sb.append(']').toString();
        masker.maskJson(json); // warm up
        long t = System.nanoTime();
        String out = masker.maskJson(json);
        long ms = (System.nanoTime() - t) / 1_000_000;
        assertTrue(out.contains("138****5678") && !out.contains("13812345678"));
        assertTrue(ms < 3_000, "took " + ms + " ms for " + json.length() + " chars");
    }

    private static byte[] gzip(byte[] data) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(bos)) {
            gz.write(data);
        }
        return bos.toByteArray();
    }

    private static byte[] gunzip(byte[] data) throws IOException {
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(data))) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int r;
            while ((r = in.read(buf)) > 0) {
                bos.write(buf, 0, r);
            }
            return bos.toByteArray();
        }
    }
}
