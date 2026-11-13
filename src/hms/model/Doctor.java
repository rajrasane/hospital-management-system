package hms.model;

import java.math.BigDecimal;
import java.time.LocalTime;

public final class Doctor {
    public final int id;
    public final String name, specialization, phone;
    public final LocalTime availableFrom, availableUntil;
    public final boolean available;
    public final BigDecimal fee;

    public Doctor(int id, String name, String specialization, String phone, LocalTime availableFrom,
                  LocalTime availableUntil, boolean available, BigDecimal fee) {
        this.id = id;
        this.name = name;
        this.specialization = specialization;
        this.phone = phone;
        this.availableFrom = availableFrom;
        this.availableUntil = availableUntil;
        this.available = available;
        this.fee = fee;
    }

    @Override public String toString() {
        return id + " - " + name + " (" + specialization + ", " + availableFrom + "-" + availableUntil
                + (available ? ")" : ", unavailable)");
    }
}
