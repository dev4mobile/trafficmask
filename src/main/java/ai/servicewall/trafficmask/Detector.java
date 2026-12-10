package ai.servicewall.trafficmask;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds one kind of sensitive value in text and masks each match. Immutable. */
final class Detector {

    /** Cheap facts about a text, used to skip detectors that cannot match. */
    static final class Hints {
        final int digits;
        final boolean hasAt;
        final boolean hasDot;
        final boolean hasJwtStart;

        Hints(String s) {
            int d = 0;
            boolean at = false;
            boolean dot = false;
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c >= '0' && c <= '9') {
                    d++;
                } else if (c == '@') {
                    at = true;
                } else if (c == '.') {
                    dot = true;
                }
            }
            this.digits = d;
            this.hasAt = at;
            this.hasDot = dot;
            this.hasJwtStart = dot && s.contains("eyJ");
        }
    }

    interface Validator {
        boolean isValid(String match);
    }

    interface Precheck {
        boolean mayMatch(Hints hints);
    }

    final String name;
    private final Pattern pattern;
    private final Validator validator;
    private final Precheck precheck;
    private final MaskStrategy strategy;

    Detector(String name, Pattern pattern, Validator validator, Precheck precheck, MaskStrategy strategy) {
        this.name = name;
        this.pattern = pattern;
        this.validator = validator;
        this.precheck = precheck;
        this.strategy = strategy;
    }

    Detector withStrategy(MaskStrategy newStrategy) {
        return new Detector(name, pattern, validator, precheck, newStrategy);
    }

    boolean mayMatch(Hints hints) {
        return precheck == null || precheck.mayMatch(hints);
    }

    /** Returns the same instance if nothing was masked. */
    String apply(String text) {
        Matcher m = pattern.matcher(text);
        StringBuilder sb = null;
        int last = 0;
        while (m.find()) {
            String match = m.group();
            if (match.isEmpty() || (validator != null && !validator.isValid(match))) {
                continue;
            }
            String masked;
            try {
                masked = strategy.mask(match);
                if (masked == null) {
                    masked = "";
                }
            } catch (RuntimeException e) {
                masked = MaskStrategies.FIXED_MASK;
            }
            if (masked.equals(match)) {
                continue;
            }
            if (sb == null) {
                sb = new StringBuilder(text.length() + 16);
            }
            sb.append(text, last, m.start()).append(masked);
            last = m.end();
        }
        if (sb == null) {
            return text;
        }
        return sb.append(text, last, text.length()).toString();
    }

    // ---- built-in detectors -------------------------------------------------------------------

    private static final Pattern ID_CARD = Pattern.compile(
            "(?<!\\d)[1-9]\\d{5}(?:18|19|20)\\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01])\\d{3}[0-9Xx](?![0-9Xx])");
    private static final Pattern BANK_CARD = Pattern.compile("(?<!\\d)[2-6]\\d{14,18}(?!\\d)");
    private static final Pattern PHONE = Pattern.compile("(?<!\\d)(?:(?:\\+|00)?86[- ]?)?1[3-9]\\d{9}(?!\\d)");
    private static final Pattern EMAIL = Pattern.compile(
            "(?<![A-Za-z0-9._%+-])[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9-]{1,63}(?:\\.[A-Za-z0-9-]{1,63}){0,8}"
                    + "\\.[A-Za-z]{2,24}(?![A-Za-z0-9-])");
    private static final Pattern JWT = Pattern.compile(
            "(?<![A-Za-z0-9_-])eyJ[A-Za-z0-9_-]{4,}+\\.[A-Za-z0-9_-]{4,}+\\.[A-Za-z0-9_-]*+");
    private static final Pattern IPV4 = Pattern.compile(
            "(?<![\\d.])(?:(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(?!\\d|\\.\\d)");

    static Detector builtIn(SensitiveType type, MaskStrategy strategy) {
        switch (type) {
            case ID_CARD:
                return new Detector(type.name(), ID_CARD, Validators::isIdCard, h -> h.digits >= 17, strategy);
            case BANK_CARD:
                return new Detector(type.name(), BANK_CARD, Validators::luhn, h -> h.digits >= 15, strategy);
            case PHONE:
                return new Detector(type.name(), PHONE, null, h -> h.digits >= 11, strategy);
            case EMAIL:
                return new Detector(type.name(), EMAIL, null, h -> h.hasAt, strategy);
            case JWT:
                return new Detector(type.name(), JWT, null, h -> h.hasJwtStart, strategy);
            case IPV4:
                return new Detector(type.name(), IPV4, null, h -> h.hasDot && h.digits >= 4, strategy);
            default:
                throw new AssertionError(type);
        }
    }
}
