package com.travel.platform.ai;

/**
 * AI service exception with retryability flag.
 * Allows callers to distinguish retryable errors (5xx, network timeout)
 * from non-retryable errors (4xx client errors like 400, 401).
 */
public class AIException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final boolean retryable;

    public AIException(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    public AIException(String message, boolean retryable, Throwable cause) {
        super(message, cause);
        this.retryable = retryable;
    }

    /**
     * Whether this error is retryable.
     * 5xx server errors and network timeouts are retryable.
     * 4xx client errors (except 429) are not retryable.
     */
    public boolean isRetryable() {
        return retryable;
    }
}
