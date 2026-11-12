package hms.util;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public final class Validation {
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter
            .ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter TIME = DateTimeFormatter
            .ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private Validation() { }

    public static String required(String value, String label, int max) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty() || text.length() > max) {
            throw new IllegalArgumentException(label + " is required (maximum " + max + " characters).");
        }
        return text;
    }

    public static String optional(String value, String label, int max) {
        String text = value == null ? "" : value.trim();
        if (text.length() > max) throw new IllegalArgumentException(label + " is too long (maximum " + max + ").");
        return text;
    }

    public static String phone(String value) {
        String text = required(value, "Phone", 20);
        if (!text.matches("[0-9+() -]{7,20}") || text.replaceAll("[^0-9]", "").length() < 7) {
            throw new IllegalArgumentException("Enter a phone number with 7 to 20 characters and at least 7 digits.");
        }
        return text;
    }

    public static int age(String value) {
        try {
            int age = Integer.parseInt(value.trim());
            if (age >= 0 && age <= 120) return age;
        } catch (NumberFormatException ignored) { }
        throw new IllegalArgumentException("Age must be a whole number from 0 to 120.");
    }

    public static BigDecimal money(String value) {
        try {
            BigDecimal amount = new BigDecimal(value.trim());
            if (amount.scale() <= 2 && amount.signum() > 0 && amount.compareTo(new BigDecimal("999999.99")) <= 0) {
                return amount.setScale(2);
            }
        } catch (NumberFormatException ignored) { }
        throw new IllegalArgumentException("Fee must be between 0.01 and 999999.99 with at most two decimal places.");
    }

    public static LocalTime time(String value) {
        try {
            return LocalTime.parse(value.trim(), TIME);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Use 24-hour time HH:mm, for example 09:00.");
        }
    }

    public static LocalDateTime appointmentTime(String value) {
        try {
            LocalDateTime time = LocalDateTime.parse(value.trim(), DATE_TIME);
            slot(time);
            return time;
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Use a valid date and time: yyyy-MM-dd HH:mm.");
        }
    }

    public static void slot(LocalDateTime time) {
        if (time == null || !time.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Choose a future appointment date and time.");
        }
        if (time.getMinute() % 30 != 0 || time.getSecond() != 0 || time.getNano() != 0) {
            throw new IllegalArgumentException("Appointments start on the hour or half-hour (30-minute slots).");
        }
    }
}
