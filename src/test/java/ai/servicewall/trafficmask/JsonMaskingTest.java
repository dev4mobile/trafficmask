package ai.servicewall.trafficmask;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class JsonMaskingTest {

    private final TrafficMasker masker = TrafficMasker.defaults();

    @Test
    void keyRulesKeepFormatting() {
        String in = "{\n  \"userName\" : \"zhangsan\",\n  \"password\":\"p@ss\\\"w0rd\",\n"
                + "  \"mobile\": \"13812345678\", \"idCard\":\"110101199003071233\", \"age\": 30, \"vip\": true\n}";
        String out = "{\n  \"userName\" : \"zhangsan\",\n  \"password\":\"******\",\n"
                + "  \"mobile\": \"138****5678\", \"idCard\":\"110***********1233\", \"age\": 30, \"vip\": true\n}";
        assertEquals(out, masker.maskJson(in));
    }

    @Test
    void numberValueBecomesString() {
        assertEquals("{\"phone\":\"138****5678\",\"n\":13812345.5}",
                masker.maskJson("{\"phone\":13812345678,\"n\":13812345.5}"));
        assertEquals("[\"138****5678\",1,null]", masker.maskJson("[13812345678,1,null]"));
    }

    @Test
    void ruleOnContainerAppliesToChildren() {
        TrafficMasker m = TrafficMasker.builder().field("bankInfo", MaskStrategies.full()).build();
        assertEquals("{\"bankInfo\":{\"bank\":\"****\",\"list\":[\"**\",\"***\"]},\"x\":\"ok\"}",
                m.maskJson("{\"bankInfo\":{\"bank\":\"ICBC\",\"list\":[\"ab\",123]},\"x\":\"ok\"}"));
    }

    @Test
    void pathRulesAndExclusions() {
        TrafficMasker m = TrafficMasker.builder()
                .field("$.data.remark", MaskStrategies.fixed("[hidden]"))
                .exclude("orderNo")
                .exclude("debug")
                .build();
        String in = "{\"data\":{\"remark\":\"r\",\"orderNo\":\"6222021234567890128\",\"debug\":{\"phone\":\"13812345678\"}},"
                + "\"remark\":\"keep\"}";
        String out = "{\"data\":{\"remark\":\"[hidden]\",\"orderNo\":\"6222021234567890128\",\"debug\":{\"phone\":\"13812345678\"}},"
                + "\"remark\":\"keep\"}";
        assertEquals(out, m.maskJson(in));
    }

    @Test
    void userRulesComeBeforeDefaults() {
        TrafficMasker m = TrafficMasker.builder().field("mobile", MaskStrategies.keep(0, 4)).build();
        assertEquals("{\"mobile\":\"*******5678\"}", m.maskJson("{\"mobile\":\"13812345678\"}"));
    }

    @Test
    void detectionInUnknownFieldsAndKeys() {
        assertEquals("{\"msg\":\"联系 138****5678\",\"138****5678\":1}",
                masker.maskJson("{\"msg\":\"联系 13812345678\",\"13812345678\":1}"));
    }

    @Test
    void escapesAreHandled() {
        // \u0031 is "1": the value is 13812345678 after unescaping.
        assertEquals("{\"note\":\"line1\\nline2 138****5678\"}",
                masker.maskJson("{\"note\":\"line1\\nline2 \\u00313812345678\"}"));
        assertEquals("{\"realName\":\"张*\"}", masker.maskJson("{\"realName\":\"\\u5f20\\u4e09\"}"));
    }

    @Test
    void nestedJsonInString() {
        String in = "{\"payload\":\"{\\\"password\\\":\\\"secret\\\",\\\"tel\\\":\\\"13812345678\\\"}\"}";
        String out = "{\"payload\":\"{\\\"password\\\":\\\"******\\\",\\\"tel\\\":\\\"138****5678\\\"}\"}";
        assertEquals(out, masker.maskJson(in));
    }

    @Test
    void truncatedJsonIsMasked() {
        assertEquals("{\"items\":[{\"phone\":\"138****5678\"},{\"password\":\"******",
                masker.maskJson("{\"items\":[{\"phone\":\"13812345678\"},{\"password\":\"abc"));
        assertEquals("{\"ok\":tr", masker.maskJson("{\"ok\":tr"));
    }

    @Test
    void notJsonFallsBackToText() {
        assertEquals("<html>138****5678</html>", masker.maskJson("<html>13812345678</html>"));
        assertEquals("cb({\"phone\":\"138****5678\"})", masker.maskJson("cb({\"phone\":\"13812345678\"})"));
    }

    @Test
    void ndjson() {
        assertEquals("{\"pwd\":\"******\"}\n{\"pwd\":\"******\"}\n",
                masker.maskJson("{\"pwd\":\"a\"}\n{\"pwd\":\"b\"}\n"));
    }

    @Test
    void unchangedJsonIsSameInstance() {
        String s = "{\"a\":1,\"b\":[true,false,null,\"x\"]}";
        assertSame(s, masker.maskJson(s));
    }

    @Test
    void deepNestingDoesNotOverflow() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 100_000; i++) {
            sb.append('[');
        }
        sb.append("\"13812345678\"");
        for (int i = 0; i < 100_000; i++) {
            sb.append(']');
        }
        String out = masker.maskJson(sb.toString());
        assertEquals(sb.toString().replace("13812345678", "138****5678"), out);
    }
}
