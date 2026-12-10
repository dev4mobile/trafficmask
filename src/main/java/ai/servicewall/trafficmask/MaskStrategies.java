package ai.servicewall.trafficmask;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Built-in {@link MaskStrategy} implementations. Lengths are counted in Unicode code points, so
 * Chinese text and emoji are handled correctly.
 */
public final class MaskStrategies {

    /** The text that {@link #fixed()} writes. It does not show the length of the original value. */
    public static final String FIXED_MASK = "******";

    private static final char MASK_CHAR = '*';
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private MaskStrategies() {
    }

    /** Replaces every character with {@code *}. The length stays the same. */
    public static MaskStrategy full() {
        return value -> repeat(MASK_CHAR, value.codePointCount(0, value.length()));
    }

    /** Replaces the value with {@code ******}. Use it for passwords: it hides the length too. */
    public static MaskStrategy fixed() {
        return fixed(FIXED_MASK);
    }

    /** Replaces the value with the given text. */
    public static MaskStrategy fixed(String replacement) {
        if (replacement == null) {
            throw new IllegalArgumentException("replacement must not be null");
        }
        return value -> replacement;
    }

    /**
     * Keeps the first {@code prefix} and the last {@code suffix} characters and masks the rest.
     * If the value is not longer than {@code prefix + suffix}, all of it is masked.
     */
    public static MaskStrategy keep(int prefix, int suffix) {
        return keep(prefix, suffix, MASK_CHAR);
    }

    /** Same as {@link #keep(int, int)} with a different mask character. */
    public static MaskStrategy keep(int prefix, int suffix, char maskChar) {
        if (prefix < 0 || suffix < 0) {
            throw new IllegalArgumentException("prefix and suffix must be >= 0");
        }
        return value -> keepEnds(value, prefix, suffix, maskChar);
    }

    /** Mobile or fixed-line phone number: {@code 13812345678 -> 138****5678}. */
    public static MaskStrategy phone() {
        return value -> {
            int len = value.codePointCount(0, value.length());
            if (len < 8) {
                return repeat(MASK_CHAR, len);
            }
            // Mask the 4 characters that come before the last 4.
            return keepEnds(value, len - 8, 4, MASK_CHAR);
        };
    }

    /** Resident identity card number: {@code 110101199003071234 -> 110***********1234}. */
    public static MaskStrategy idCard() {
        return keep(3, 4);
    }

    /** Bank card number, first 6 and last 4 digits stay (PCI DSS): {@code 6222021234567890123 -> 622202*********0123}. */
    public static MaskStrategy bankCard() {
        return keep(6, 4);
    }

    /** E-mail address: {@code zhangsan@example.com -> z***@example.com}. */
    public static MaskStrategy email() {
        return value -> {
            int at = value.lastIndexOf('@');
            if (at <= 0) {
                return keepEnds(value, 1, 0, MASK_CHAR);
            }
            int first = Character.charCount(value.codePointAt(0));
            if (at <= first) {
                return "***" + value.substring(at);
            }
            return value.substring(0, first) + "***" + value.substring(at);
        };
    }

    /** Person name, the family name stays: {@code 张三丰 -> 张**}. */
    public static MaskStrategy name() {
        return keep(1, 0);
    }

    /** Postal address, the first 6 characters stay: {@code 北京市朝阳区建国路88号 -> 北京市朝阳区******}. */
    public static MaskStrategy address() {
        return keep(6, 0);
    }

    /**
     * Token, API key or session ID: {@code eyJhbGciOi...sR8U -> eyJh****sR8U}. The first 4 and last 4
     * characters stay only when the value has 20 or more characters, else the result is {@code ******}.
     * The length is not shown.
     */
    public static MaskStrategy token() {
        return value -> {
            if (value.codePointCount(0, value.length()) < 20) {
                return FIXED_MASK;
            }
            int head = value.offsetByCodePoints(0, 4);
            int tail = value.offsetByCodePoints(value.length(), -4);
            return value.substring(0, head) + "****" + value.substring(tail);
        };
    }

    /** IPv4 address, the first two parts stay: {@code 192.168.10.23 -> 192.168.*.*}. Other values are fully masked. */
    public static MaskStrategy ipv4() {
        return value -> {
            String[] parts = value.split("\\.", -1);
            if (parts.length != 4) {
                return repeat(MASK_CHAR, value.codePointCount(0, value.length()));
            }
            return parts[0] + '.' + parts[1] + ".*.*";
        };
    }

    /**
     * Replaces the value with {@code sha256:<16 hex chars>} of salt + value. The same value always gives
     * the same result, so masked records can still be joined. Use a secret salt.
     */
    public static MaskStrategy hash(String salt) {
        return hash(salt, 16);
    }

    /** Same as {@link #hash(String)} with a given number of hex characters (1 to 64). */
    public static MaskStrategy hash(String salt, int hexLength) {
        if (hexLength < 1 || hexLength > 64) {
            throw new IllegalArgumentException("hexLength must be 1..64");
        }
        final String s = salt == null ? "" : salt;
        return value -> {
            byte[] digest = sha256().digest((s + value).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(7 + hexLength).append("sha256:");
            for (int i = 0; i < hexLength; i++) {
                int b = digest[i / 2] & 0xff;
                sb.append(HEX[(i % 2 == 0) ? (b >>> 4) : (b & 0x0f)]);
            }
            return sb.toString();
        };
    }

    static String keepEnds(String value, int prefix, int suffix, char maskChar) {
        int len = value.codePointCount(0, value.length());
        if (len <= prefix + suffix) {
            return repeat(maskChar, len);
        }
        int headEnd = value.offsetByCodePoints(0, prefix);
        int tailStart = value.offsetByCodePoints(value.length(), -suffix);
        StringBuilder sb = new StringBuilder(value.length());
        sb.append(value, 0, headEnd);
        for (int i = 0, n = len - prefix - suffix; i < n; i++) {
            sb.append(maskChar);
        }
        sb.append(value, tailStart, value.length());
        return sb.toString();
    }

    static String repeat(char c, int count) {
        char[] chars = new char[count];
        java.util.Arrays.fill(chars, c);
        return new String(chars);
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
