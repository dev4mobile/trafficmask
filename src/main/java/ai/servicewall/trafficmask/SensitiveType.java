package ai.servicewall.trafficmask;

/**
 * Kinds of sensitive values that the SDK finds by their content, also when the key does not tell
 * what the value is (free text, URL paths, unknown fields).
 */
public enum SensitiveType {

    /** Chinese 18-digit resident identity card number. The check digit must be correct. */
    ID_CARD(true),
    /** Bank card number, 15 to 19 digits that start with 2-6. The Luhn check must be correct. */
    BANK_CARD(true),
    /** Chinese mobile phone number, optional +86 / 0086 / 86 prefix. */
    PHONE(true),
    /** E-mail address. */
    EMAIL(true),
    /** JSON Web Token ({@code eyJ...}). */
    JWT(true),
    /** IPv4 address. Off by default, because traffic analysis often needs IP addresses. */
    IPV4(false);

    private final boolean enabledByDefault;

    SensitiveType(boolean enabledByDefault) {
        this.enabledByDefault = enabledByDefault;
    }

    public boolean isEnabledByDefault() {
        return enabledByDefault;
    }

    /** The strategy used for this type unless the builder sets another one. */
    public MaskStrategy defaultStrategy() {
        switch (this) {
            case ID_CARD:
                return MaskStrategies.idCard();
            case BANK_CARD:
                return MaskStrategies.bankCard();
            case PHONE:
                return MaskStrategies.phone();
            case EMAIL:
                return MaskStrategies.email();
            case JWT:
                return MaskStrategies.token();
            case IPV4:
                return MaskStrategies.ipv4();
            default:
                throw new AssertionError(this);
        }
    }
}
