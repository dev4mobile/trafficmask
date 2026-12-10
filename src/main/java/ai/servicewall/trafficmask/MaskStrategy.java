package ai.servicewall.trafficmask;

/**
 * Turns one sensitive value into its masked form.
 *
 * <p>The value given to {@link #mask(String)} is never {@code null}. An implementation must be
 * thread-safe and must not throw. Built-in strategies are in {@link MaskStrategies}.
 */
@FunctionalInterface
public interface MaskStrategy {

    String mask(String value);
}
