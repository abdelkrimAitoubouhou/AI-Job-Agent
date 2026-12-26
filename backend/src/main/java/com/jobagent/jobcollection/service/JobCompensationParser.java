package com.jobagent.jobcollection.service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class JobCompensationParser {

    private static final String AMOUNT = "([\\d,]+(?:\\.\\d+)?\\s*[kKmM]?)";
    private static final String CURRENCY = "(?:[A-Z]{3}|DHS?|[$€£])";
    private static final Pattern RANGE = Pattern.compile(
        "(?i)(?:salary|compensation|pay|remuneration)\\s*[:\\-]?\\s*"
            + "(" + CURRENCY + ")?\\s*" + AMOUNT + "\\s*"
            + "(?:-|to)\\s*(" + CURRENCY + ")?\\s*" + AMOUNT
    );
    private static final Pattern SINGLE = Pattern.compile(
        "(?i)(?:salary|compensation|pay|remuneration)\\s*[:\\-]?\\s*"
            + "(" + CURRENCY + ")\\s*" + AMOUNT
    );

    private JobCompensationParser() {}

    public static Compensation parse(String text) {
        if (text == null || text.isBlank()) return null;
        Matcher range = RANGE.matcher(text);
        if (range.find()) {
            String currency = normalizeCurrency(first(range.group(1), range.group(3)));
            if (currency == null) return null;
            BigDecimal min = amount(range.group(2));
            BigDecimal max = amount(range.group(4));
            if (min.compareTo(max) > 0) return null;
            return new Compensation(min, max, currency);
        }

        Matcher single = SINGLE.matcher(text);
        if (single.find()) {
            String currency = normalizeCurrency(single.group(1));
            return new Compensation(amount(single.group(2)), null, currency);
        }
        return null;
    }

    public static String normalizeCurrency(String currency) {
        if (currency == null || currency.isBlank()) return null;
        return switch (currency.trim().toUpperCase(Locale.ROOT)) {
            case "$", "USD" -> "USD";
            case "€", "EUR" -> "EUR";
            case "£", "GBP" -> "GBP";
            case "CAD" -> "CAD";
            case "AUD" -> "AUD";
            case "MAD", "DH", "DHS" -> "MAD";
            default -> currency.trim().matches("(?i)[a-z]{3}")
                ? currency.trim().toUpperCase(Locale.ROOT)
                : null;
        };
    }

    private static BigDecimal amount(String value) {
        String normalized = value.replace(",", "").replaceAll("\\s+", "");
        char suffix = normalized.charAt(normalized.length() - 1);
        if (Character.isLetter(suffix)) {
            BigDecimal amount = new BigDecimal(normalized.substring(0, normalized.length() - 1));
            return amount.multiply(suffix == 'm' || suffix == 'M'
                ? new BigDecimal("1000000")
                : new BigDecimal("1000"));
        }
        return new BigDecimal(normalized);
    }

    private static String first(String first, String second) {
        return first != null ? first : second;
    }

    public record Compensation(BigDecimal min, BigDecimal max, String currency) {}
}
