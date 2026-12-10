package ai.servicewall.trafficmask;

/** What to do with the value of a field. Immutable. */
final class FieldAction {

    /** No rule: look for sensitive content in the value. */
    static final FieldAction DETECT = new FieldAction(null, false);
    /** Excluded: keep the value as it is, also its children. */
    static final FieldAction KEEP = new FieldAction(null, true);

    final MaskStrategy strategy;
    final boolean keep;

    private FieldAction(MaskStrategy strategy, boolean keep) {
        this.strategy = strategy;
        this.keep = keep;
    }

    static FieldAction mask(MaskStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("strategy must not be null");
        }
        return new FieldAction(strategy, false);
    }

    boolean isDetect() {
        return this == DETECT;
    }

    /** Applies the rule strategy. A strategy that throws gives {@link MaskStrategies#FIXED_MASK}. */
    String applyStrategy(String value) {
        try {
            String masked = strategy.mask(value);
            return masked == null ? "" : masked;
        } catch (RuntimeException e) {
            return MaskStrategies.FIXED_MASK;
        }
    }
}
