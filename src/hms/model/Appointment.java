package hms.model;

import java.time.LocalDateTime;

public final class Appointment {
    public final int id, patientId, doctorId;
    public final String patientName, doctorName, status, reason;
    public final LocalDateTime time;
    public final boolean billed;

    public Appointment(int id, int patientId, int doctorId, String patientName, String doctorName,
                       LocalDateTime time, String status, String reason, boolean billed) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.patientName = patientName;
        this.doctorName = doctorName;
        this.time = time;
        this.status = status;
        this.reason = reason;
        this.billed = billed;
    }

    @Override public String toString() {
        return id + " - " + patientName + " / " + doctorName + " / " + hms.util.Validation.DATE_TIME.format(time);
    }
}
