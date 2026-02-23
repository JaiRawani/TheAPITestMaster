package com.apimaster.utils;

import java.util.Random;
import java.util.concurrent.Callable;

public class RetryUtils {
    private static final Random RAND = new Random();

    public static <T> T withRetry(Callable<T> action, int maxAttempts, long initialBackoffMs) throws Exception {
        int attempt = 0;
        long backoff = initialBackoffMs;
        while (true) {
            try {
                return action.call();
            } catch (Exception e) {
                attempt++;
                if (attempt >= maxAttempts) throw e;
                long jitter = (long)(RAND.nextDouble() * (backoff / 2.0));
                long wait = backoff + jitter;
                Thread.sleep(wait);
                backoff = Math.min(backoff * 2, 30_000L);
            }
        }
    }
}
