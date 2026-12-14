package com.bankcore.util;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class ReferenceGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE;

    private ReferenceGenerator() {}

    public static String generateAccountNumber() {
        long num = 1_000_000_000L + (Math.abs(RANDOM.nextLong()) % 9_000_000_000L);
        return "BC" + num;
    }

    public static String generateTransactionRef() {
        String datePart = LocalDate.now().format(DATE_FMT);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "TXN-" + datePart + "-" + suffix;
    }
}
