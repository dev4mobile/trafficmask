package ai.servicewall.trafficmask;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaskStrategiesTest {

    @Test
    void builtInStrategies() {
        assertEquals("138****5678", MaskStrategies.phone().mask("13812345678"));
        assertEquals("+86 138****5678", MaskStrategies.phone().mask("+86 13812345678"));
        assertEquals("010-****5678", MaskStrategies.phone().mask("010-12345678"));
        assertEquals("*****", MaskStrategies.phone().mask("12345"));
        assertEquals("110***********1233", MaskStrategies.idCard().mask("110101199003071233"));
        assertEquals("622202*********0128", MaskStrategies.bankCard().mask("6222021234567890128"));
        assertEquals("z***@example.com", MaskStrategies.email().mask("zhangsan@example.com"));
        assertEquals("***@example.com", MaskStrategies.email().mask("z@example.com"));
        assertEquals("张**", MaskStrategies.name().mask("张三丰"));
        assertEquals("张*", MaskStrategies.name().mask("张三"));
        assertEquals("北京市朝阳区******", MaskStrategies.address().mask("北京市朝阳区建国路88号"));
        assertEquals("******", MaskStrategies.fixed().mask("p@ssw0rd"));
        assertEquals("****", MaskStrategies.full().mask("abcd"));
        assertEquals("192.168.*.*", MaskStrategies.ipv4().mask("192.168.10.23"));
        assertEquals("******", MaskStrategies.token().mask("short-token"));
        assertEquals("abcd****wxyz", MaskStrategies.token().mask("abcdefghijklmnopqwxyz"));
    }

    @Test
    void keepCountsCodePoints() {
        // Emoji are surrogate pairs; they must not be cut in half.
        assertEquals("😀**😃", MaskStrategies.keep(1, 1).mask("😀ab😃"));
        assertEquals("###", MaskStrategies.keep(2, 2, '#').mask("abc"));
    }

    @Test
    void hashIsStableAndSalted() {
        MaskStrategy h = MaskStrategies.hash("salt");
        assertEquals(h.mask("13812345678"), h.mask("13812345678"));
        assertNotEquals(h.mask("13812345678"), MaskStrategies.hash("other").mask("13812345678"));
        assertTrue(h.mask("x").matches("sha256:[0-9a-f]{16}"));
    }
}
