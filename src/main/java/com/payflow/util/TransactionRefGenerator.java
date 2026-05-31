package com.payflow.util;

import org.springframework.stereotype.Component;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Utility to generate unique, thread-safe transaction reference IDs.
 * Format: TXN<yyyyMMdd><4-digit sequential count> (e.g. TXN202605310001)
 */
@Component
public class TransactionRefGenerator {

    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd");
    private final AtomicLong counter = new AtomicLong(0);
    private volatile LocalDate lastDate = LocalDate.now();

    /**
     * Generates a unique transaction reference ID.
     * Synchronized reset ensures safety across date boundaries.
     *
     * @return Generated transaction reference string.
     */
    public synchronized String generateReference() {
        LocalDate today = LocalDate.now();
        if (!today.equals(lastDate)) {
            counter.set(0);
            lastDate = today;
        }
        long sequence = counter.incrementAndGet();
        String dateStr = today.format(dateFormatter);
        // Format as TXN + yyyyMMdd + %04d (padded up to 4 digits or more if overflow)
        return String.format("TXN%s%04d", dateStr, sequence);
    }
}
