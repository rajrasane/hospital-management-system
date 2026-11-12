package hms.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class Bill {
    public final int id, appointmentId;
    public final String patientName, doctorName;
    public final BigDecimal amount;
    public final LocalDateTime createdAt;

    public Bill(int id, int appointmentId, String patientName, String doctorName,
                BigDecimal amount, LocalDateTime createdAt) {
        this.id = id;
        this.appointmentId = appointmentId;
        this.patientName = patientName;
        this.doctorName = doctorName;
        this.amount = amount;
        this.createdAt = createdAt;
    }

    public String receipt() {
        return "HOSPITAL MANAGEMENT SYSTEM\nConsultation Bill\n\nBill No: " + id
                + "\nAppointment No: " + appointmentId + "\nPatient: " + patientName
                + "\nDoctor: " + doctorName + "\nIssued: " + hms.util.Validation.DATE_TIME.format(createdAt)
                + "\n\nConsultation fee: INR " + amount.toPlainString()
                + "\nTotal: INR " + amount.toPlainString();
    }
}
