package use_case.shared;

/** Supplies elapsed-time timestamps independently of wall-clock adjustments. */
@FunctionalInterface
public interface MonotonicTimeSource {
    /**
     * Reads a monotonic nanosecond timestamp with an arbitrary origin.
     * Successive samples must be less than Long.MAX_VALUE nanoseconds apart.
     *
     * @return current timestamp; negative values and signed wrap are valid
     */
    long nanoTime();
}
