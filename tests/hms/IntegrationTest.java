package hms;

import hms.dao.*;
import hms.db.Database;
import hms.model.*;
import hms.util.Validation;
import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.concurrent.*;

/** Plain Java integration checks; no testing framework is required. */
public final class IntegrationTest {
    private static int passed;

    public static void main(String[] args) throws Exception {
        try (TestData data = new TestData()) {
            UserDAO users = new UserDAO();
            User admin = users.login("admin", "Admin@123".toCharArray());
            User reception = users.login("reception", "Reception@123".toCharArray());
            check(admin != null && admin.isAdmin(), "Admin login");
            check(reception != null && !reception.isAdmin(), "Receptionist login");
            check(users.login("admin", "incorrect".toCharArray()) == null, "Wrong password rejected");
            check(users.login("' OR 1=1 --", "wrong".toCharArray()) == null, "SQL text cannot bypass login");
            reject(() -> users.login("", new char[0]), "Blank login rejected");
            reject(() -> new PatientDAO(null), "Unauthenticated access rejected");
            try (Connection c = Database.connect(); PreparedStatement s = c.prepareStatement(
                    "INSERT INTO Users (username,password_salt,password_hash,role,active) "
                    + "SELECT ?,password_salt,password_hash,role,FALSE FROM Users WHERE username='admin'")) {
                s.setString(1, data.prefix); s.executeUpdate();
            }
            check(users.login(data.prefix, "Admin@123".toCharArray()) == null, "Inactive account rejected");

            PatientDAO patients = new PatientDAO(reception);
            int p1 = patients.save(new Patient(0, data.prefix + "Anaya", 22, "Female", "9000000101", "Pune"));
            int p2 = patients.save(new Patient(0, data.prefix + "Rohan", 31, "Male", "9000000102", "Nashik"));
            check(patients.search(data.prefix).size() == 2, "Add and search patients");
            patients.save(new Patient(p1, data.prefix + "Anaya", 23, "Female", "9000000103", "Updated address"));
            check(patients.search(data.prefix + "Anaya").get(0).age == 23, "Update and view patient");
            check(patients.search("9000000103").stream().anyMatch(p -> p.id == p1), "Search patient phone");
            reject(() -> patients.save(new Patient(0, "", 22, "Female", "123", "")), "Invalid patient rejected");
            reject(() -> patients.save(new Patient(0, "Invalid", 121, "Female", "9000000101", "")), "Invalid age rejected");

            DoctorDAO doctors = new DoctorDAO(admin);
            Doctor example = doctor(0, data.prefix + "Doctor A", true, "500.00");
            reject(() -> new DoctorDAO(reception).save(example), "Receptionist cannot add doctor");
            int d1 = doctors.save(example);
            int d2 = doctors.save(doctor(0, data.prefix + "Doctor B", true, "700.00"));
            int d3 = doctors.save(doctor(0, data.prefix + "Doctor C", false, "600.00"));
            doctors.save(doctor(d1, data.prefix + "Doctor A", true, "550.00"));
            check(doctors.search(data.prefix + "Doctor A").get(0).fee.compareTo(new BigDecimal("550.00")) == 0,
                    "Add, update, search and view doctor");
            check(doctors.search("General Medicine").stream().anyMatch(d -> d.id == d1), "Search specialization");
            reject(() -> new DoctorDAO(reception).save(doctor(d1, "No access", true, "1.00")), "Receptionist cannot update doctor");
            reject(() -> doctors.save(doctor(0, "Invalid", true, "-1.00")), "Negative fee rejected");

            AppointmentDAO appointments = new AppointmentDAO(reception);
            LocalDateTime start = LocalDate.now().plusDays(10).atTime(10, 0);
            int a1 = appointments.save(0, p1, d1, start, "Initial consultation");
            check(appointments.search(data.prefix).size() == 1, "Book and view appointment");
            reject(() -> appointments.save(0, p1, d1, start, "Duplicate"), "Exact duplicate rejected");
            reject(() -> appointments.save(0, p2, d1, start, "Doctor clash"), "Doctor double booking rejected");
            reject(() -> appointments.save(0, p1, d2, start, "Patient clash"), "Patient double booking rejected");
            reject(() -> appointments.save(0, p2, d3, start, "Unavailable"), "Unavailable doctor rejected");
            reject(() -> appointments.save(0, p2, d1, start.withHour(8), "Too early"), "Outside availability rejected");
            reject(() -> appointments.save(0, p2, d1, start.withHour(17), "At closing"), "Slot at closing rejected");
            reject(() -> appointments.save(0, p2, d1, start.plusMinutes(15), "Bad slot"), "Off-slot time rejected");
            reject(() -> appointments.save(0, p2, d1, start.minusDays(20), "Past"), "Past booking rejected");
            rejectSql(() -> appointments.save(0, Integer.MAX_VALUE, d1, start.plusHours(1), "Missing patient"), "Patient foreign key enforced");
            int a2 = appointments.save(0, p2, d1, start.plusMinutes(30), "Second consultation");
            reject(() -> appointments.save(a2, p2, d1, start, "Update conflict"), "Conflicting update rejected");
            check(find(appointments, a2).time.equals(start.plusMinutes(30)), "Failed update rolls back");
            appointments.save(a2, p2, d2, start.plusHours(1), "Updated consultation");
            check(find(appointments, a2).doctorId == d2, "Appointment update saved");
            appointments.cancel(a2);
            check("CANCELLED".equals(find(appointments, a2).status), "Cancellation preserves record");
            reject(() -> appointments.save(a2, p2, d2, start.plusHours(2), "Reopen"), "Cancelled appointment cannot be edited");
            int replacement = appointments.save(0, p2, d2, start.plusHours(1), "Replacement");
            check(replacement > a2, "Cancelled slot can be booked again");

            BillDAO bills = new BillDAO(reception);
            reject(() -> bills.generate(a2), "Cancelled appointment cannot be billed");
            int b1 = bills.generate(a1);
            Bill bill = bills.search(data.prefix).stream().filter(b -> b.id == b1).findFirst().orElseThrow();
            check(bill.amount.compareTo(new BigDecimal("550.00")) == 0 && bill.appointmentId == a1,
                    "Bill uses current consultation fee and appointment");
            reject(() -> bills.generate(a1), "Duplicate bill rejected");
            reject(() -> appointments.cancel(a1), "Billed appointment cannot be cancelled");
            reject(() -> appointments.save(a1, p1, d1, start.plusHours(3), "Change"), "Billed appointment cannot be edited");
            doctors.save(doctor(d1, data.prefix + "Doctor A renamed", true, "900.00"));
            patients.save(new Patient(p1, data.prefix + "Anaya renamed", 23, "Female", "9000000103", "Pune"));
            bill = bills.search(data.prefix).get(0);
            check(bill.amount.compareTo(new BigDecimal("550.00")) == 0 && !bill.patientName.endsWith("renamed")
                    && !bill.doctorName.endsWith("renamed"), "Issued bill keeps original names and amount");
            check(bill.receipt().contains("INR 550.00"), "Consultation bill details");
            check(patients.search(data.prefix).size() == 2 && appointments.search(data.prefix).size() == 3
                    && bills.search(data.prefix).size() == 1, "Patient, appointment and billing records");

            reject(() -> Validation.appointmentTime("2027-02-30 10:00"), "Invalid calendar date rejected");
            reject(() -> Validation.time("24:00"), "Invalid clock time rejected");
            reject(() -> Validation.money("10.001"), "Excess fee decimals rejected");
            reject(() -> Validation.phone("+++++++"), "Phone must contain digits");

            ExecutorService workers = Executors.newFixedThreadPool(2);
            CountDownLatch gate = new CountDownLatch(1);
            try {
                Callable<Boolean> first = () -> attemptBooking(appointments, gate, p1, d1, start.plusDays(1));
                Callable<Boolean> second = () -> attemptBooking(appointments, gate, p2, d1, start.plusDays(1));
                Future<Boolean> one = workers.submit(first), two = workers.submit(second);
                gate.countDown();
                check(one.get(20, TimeUnit.SECONDS) ^ two.get(20, TimeUnit.SECONDS), "Concurrent booking permits only one doctor slot");
            } finally { workers.shutdownNow(); }
        }
        System.out.println("PASS: " + passed + " integration checks; test records cleaned up.");
    }

    private static Doctor doctor(int id, String name, boolean available, String fee) {
        return new Doctor(id, name, "General Medicine", "9000000201", LocalTime.of(9, 0),
                LocalTime.of(17, 0), available, new BigDecimal(fee));
    }

    private static Appointment find(AppointmentDAO dao, int id) throws SQLException {
        return dao.search("").stream().filter(a -> a.id == id).findFirst().orElseThrow();
    }

    private static boolean attemptBooking(AppointmentDAO dao, CountDownLatch gate, int patient, int doctor,
                                          LocalDateTime time) throws Exception {
        gate.await();
        try { dao.save(0, patient, doctor, time, "Concurrent test"); return true; }
        catch (IllegalArgumentException ex) { return false; }
    }

    private static void check(boolean result, String label) {
        if (!result) throw new AssertionError(label);
        passed++; System.out.println("PASS: " + label);
    }

    @FunctionalInterface private interface Action { void run() throws Exception; }

    private static void reject(Action action, String label) throws Exception {
        try { action.run(); } catch (IllegalArgumentException ex) { check(true, label); return; }
        throw new AssertionError(label);
    }

    private static void rejectSql(Action action, String label) throws Exception {
        try { action.run(); } catch (SQLException ex) {
            if (ex.getErrorCode() != 1452) throw ex;
            check(true, label); return;
        }
        throw new AssertionError(label);
    }
}
