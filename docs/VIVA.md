# Viva notes

## Aim and scope

The project stores patient, doctor, appointment and consultation billing records
in one MySQL database. Authorized hospital staff use a Java Swing desktop GUI.
It implements the five modules in the supplied MCA Semester 1 synopsis.

## Explain the flow

1. `Main.main()` starts Swing on its event dispatch thread.
2. `LoginFrame` collects credentials. `UserDAO` finds the active user with a
   `PreparedStatement`; `Passwords` checks the stored salted password hash.
3. `MainFrame` passes the logged-in `User` to each panel and DAO. Role checks
   restrict doctor changes to admins; both roles can use the other modules.
4. A panel collects form values, validates them and calls its DAO.
5. `Database.connect()` reads local configuration and returns a JDBC connection.
6. The DAO executes SQL, maps rows to small model objects and closes resources.
7. The panel updates its `JTable` and shows a success or error message.

The five model classes are simple immutable data holders: their fields are
`public final`, assigned by their constructors. The GUI does not contain SQL.
The DAO classes do not know about Swing widgets.

## Database relationships

```mermaid
erDiagram
    Patients ||--o{ Appointments : books
    Doctors ||--o{ Appointments : attends
    Users ||--o{ Appointments : creates
    Appointments ||--o| Bills : has
    Users ||--o{ Bills : issues
```

- A **primary key** identifies each row: for example `Patients.patient_id`.
- A **foreign key** connects tables: `Appointments.patient_id` must refer to
  an existing patient. MySQL rejects a nonexistent patient ID.
- An appointment has one patient and one doctor. A patient/doctor can appear
  in many appointments. A unique `Bills.appointment_id` permits at most one bill.
- Bills intentionally store the issued names and fee so later master-record
  changes do not rewrite a historical receipt.

## Questions to prepare

**Why Java Swing?** It is part of Java and provides standard desktop components
such as JFrame, JPanel, JTable, JLabel, JTextField and JButton. Nimbus is a
look and feel included in Java, not a separate UI framework.

**What is JDBC?** Java Database Connectivity is the Java API used to communicate
with a database. MySQL Connector/J implements the JDBC driver for MySQL.

**Why PreparedStatement?** User values are bound to placeholders rather than
concatenated into SQL. This handles quotes correctly and prevents input from
changing the SQL structure.

**How are duplicate bookings prevented?** Times use 30-minute slots. Two unique
indexes cover doctor/time and patient/time. `active_slot` is 1 for a booked
appointment and NULL for a cancelled one. MySQL permits multiple NULL values
in a unique index, so cancellation frees the slot without deleting history.

**Why use a transaction?** Checking an appointment and changing/billing it must
finish as one operation. `setAutoCommit(false)`, `commit()` and `rollback()` keep
partial operations from being saved. `SELECT ... FOR UPDATE` locks the relevant
appointment while it is checked, preventing an edit and a bill from racing.

**Why BigDecimal?** It represents decimal money exactly. For example, the bill's
stored amount `550.00` is not a binary floating-point approximation.

**Why try-with-resources?** Connections, statements and result sets are closed
even when an exception occurs. This avoids leaking database resources.

**What is SwingWorker?** It runs the database operation in a background thread,
then updates the GUI on the Swing event thread. The small `Ui.work` helper keeps
the same code from being repeated in every panel and keeps the window responsive.

**How are errors handled?** Basic validation rejects blank/invalid fields. DAOs
also validate data and business rules. SQL failures become readable dialogs.
Failed multi-step database operations are rolled back.

**What is user management here?** The SQL seed provides active admin and
receptionist accounts. Login verifies the account, role controls authorized
actions, and logout removes the current window/session. A separate account
administration UI was not part of the requested scope.

**What are the limitations?** One daily availability range per doctor, fixed
30-minute appointments, local time, consultation-only billing and basic table
reports. It does not model wards, pharmacy, payments, refunds or medical records.

## Suggested practical demonstration

Sign in → add patient → show doctor specialization/availability → book appointment
→ attempt the same slot to show duplicate protection → generate and view the bill
→ find the patient in all three report tabs → log in as receptionist and show
that doctor editing is disabled. Demonstrate cancellation with a separate
unbilled appointment, since billed appointments are preserved unchanged.
