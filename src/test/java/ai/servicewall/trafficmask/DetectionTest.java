package ai.servicewall.trafficmask;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class DetectionTest {

    private final TrafficMasker masker = TrafficMasker.defaults();

    @Test
    void phone() {
        assertEquals("call 138****5678 now", masker.maskText("call 13812345678 now"));
        assertEquals("+86138****5678", masker.maskText("+8613812345678"));
        assertEquals("手机号：138****5678。", masker.maskText("手机号：13812345678。"));
        // Longer digit runs are not phone numbers.
        assertEquals("order 1381234567890", masker.maskText("order 1381234567890"));
    }

    @Test
    void idCardNeedsValidCheckDigit() {
        assertEquals("id 110***********002X", masker.maskText("id 11010519491231002X"));
        assertEquals("id 110101199003071234", masker.maskText("id 110101199003071234"));
    }

    @Test
    void bankCardNeedsLuhn() {
        assertEquals("card 622202*********0128", masker.maskText("card 6222021234567890128"));
        assertEquals("card 411111******1111", masker.maskText("card 4111111111111111"));
        assertEquals("card 6222021234567890127", masker.maskText("card 6222021234567890127"));
        // Millisecond timestamps start with 1 and are not bank cards.
        assertEquals("ts 1712345678907", masker.maskText("ts 1712345678907"));
    }

    @Test
    void emailAndJwt() {
        assertEquals("mail z***@corp.example.cn ok", masker.maskText("mail zhangsan@corp.example.cn ok"));
        String jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dozjgNryP4J3jVmNHl0w5N_XgL0n3I9PlFUP0THsR8U";
        assertEquals("Bearer eyJh****sR8U", masker.maskText("Bearer " + jwt));
    }

    @Test
    void ipv4IsOffByDefault() {
        assertEquals("from 10.1.2.3", masker.maskText("from 10.1.2.3"));
        TrafficMasker m = TrafficMasker.builder().enable(SensitiveType.IPV4).build();
        assertEquals("from 10.1.*.*", m.maskText("from 10.1.2.3"));
        assertEquals("version 1.2.3.4.5", m.maskText("version 1.2.3.4.5"));
    }

    @Test
    void customDetectorAndStrategyOverride() {
        TrafficMasker m = TrafficMasker.builder()
                .detect("employeeId", "EMP\\d{6}", MaskStrategies.keep(3, 0))
                .enable(SensitiveType.PHONE, MaskStrategies.hash("k", 8))
                .disable(SensitiveType.EMAIL)
                .build();
        assertEquals("EMP****** a@b.com", m.maskText("EMP123456 a@b.com"));
        assertEquals(MaskStrategies.hash("k", 8).mask("13812345678"), m.maskText("13812345678"));
    }

    @Test
    void detectionCanBeTurnedOff() {
        TrafficMasker m = TrafficMasker.builder().detectValues(false).build();
        String s = "13812345678";
        assertSame(s, m.maskText(s));
        assertEquals("{\"phone\":\"138****5678\",\"x\":\"13812345678\"}",
                m.maskJson("{\"phone\":\"13812345678\",\"x\":\"13812345678\"}"));
    }

    @Test
    void unchangedTextIsSameInstance() {
        String s = "nothing sensitive here 12345";
        assertSame(s, masker.maskText(s));
    }

    @Test
    void longInputIsFast() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 200_000; i++) {
            sb.append("a.");
        }
        sb.append('@');
        long t = System.nanoTime();
        masker.maskText(sb.toString());
        long ms = (System.nanoTime() - t) / 1_000_000;
        // A regex with bad backtracking would take minutes here.
        org.junit.jupiter.api.Assertions.assertTrue(ms < 5_000, "took " + ms + " ms");
    }
}
