# Testing report

Verified on **12 November 2026** in the cloud workspace using Debian Linux,
Temurin JDK **21.0.13** with `javac --release 17`, MySQL **8.4.13** and MySQL
Connector/J **9.2.0**. Swing ran on an Xvfb virtual display at 1440 × 1000.

## Results

| Check | Result |
| --- | --- |
| Compile all application and test Java sources with lint checks | PASS; no compiler warnings |
| MySQL schema and fictional sample-data import | PASS |
| Exactly Users, Patients, Doctors, Appointments and Bills tables | PASS |
| Plain Java/JDBC integration suite | PASS; 46 checks |
| Swing workflow test using actual forms, buttons, tables and dialogs | PASS |
| Visual inspection of captured login and patient screens | PASS; fields, navigation and table visible |
| Test records cleaned up from isolated test database | PASS |
| Shell script syntax and Git whitespace checks | PASS |

The final test run completed without the table-sorter warning found during
development. Refresh now resets the keyboard selection anchor before replacing
rows. The main window also marks its initial data load as busy, so actions wait
until patient records are ready.

## Integration coverage (46 checks)

- **Authentication:** both roles, incorrect password, blank login, SQL-like input,
  inactive account and unauthenticated DAO access.
- **Patients:** add two patients, search, update and view, phone search,
  invalid required fields and out-of-range age.
- **Doctors:** admin add/update/search/view, specialization search,
  receptionist add/update rejection and invalid fee.
- **Appointments:** booking and records, exact duplicate, doctor conflict,
  patient conflict, unavailable doctor, outside hours, closing time, invalid
  slot, past date, missing patient foreign key, conflicting update and rollback,
  valid update, cancellation retained, cancelled edit rejected, slot reuse.
- **Billing and reports:** cancelled bill rejected, correct consultation amount,
  duplicate bill rejected, billed edit/cancellation rejected, historical names
  and fee preserved, receipt text and all three record lists.
- **Other validation:** invalid calendar date, invalid clock time, excessive
  decimal places, phone without digits, concurrent booking of one doctor slot.

## Swing coverage

The GUI test enters fields and invokes standard Swing button actions on the
event dispatch thread. It verifies dialog contents and table results, including:

1. Incorrect login followed by successful admin login.
2. Doctor registration and fee update.
3. Patient registration and age update.
4. Doctor/patient selection and appointment booking.
5. Duplicate-booking error dialog.
6. Appointment update, cancellation confirmation and rebooking the freed slot.
7. Consultation bill generation and receipt amount.
8. Patient, appointment and bill record counts after searching.
9. Logout, receptionist login and disabled doctor editing, then logout again.

This is Swing component automation, not a test of physical keyboard/mouse input.
Java Robot captures the rendered windows for inspection. Example screenshots:
[login](screenshots/login.png) and [patients](screenshots/patients.png).

## Manual practical checklist

| Action | Expected result |
| --- | --- |
| Sign in using each supplied account | Correct role appears in the header |
| Enter a blank name, age 121 or phone `abc` | Clear validation message; no patient saved |
| Add a patient; select the row; edit address | Updated details appear after refresh/restart |
| Search doctor specialization | Matching doctors and availability appear |
| Attempt the same appointment slot twice | Second booking is rejected |
| Book at or after the doctor's closing time | Booking rejected |
| Cancel an unbilled appointment | Status is CANCELLED and the row remains |
| Book its released slot again | New appointment is accepted |
| Generate and view a consultation bill | Saved amount matches the current doctor fee |
| Try to change or cancel that billed appointment | Change rejected; receipt remains intact |
| Change the doctor's fee after billing | Existing bill retains its original amount |
| View Records; search by patient name | Related patient, appointment and billing records visible |
| Log out and log in as receptionist | Doctor add/update disabled; other workflow available |
| Stop MySQL before an operation | Database error dialog, without creating partial records |

## What could not be verified here

- Native **Windows** execution and `.bat` scripts: this cloud host is Linux.
  Windows setup is documented and scripts were reviewed, but must be run on Windows.
- Native **Linux Mint** installation/service commands: the host is Debian.
  Compilation, JDBC and the Swing workflow were exercised on Linux, while Mint's
  package/service setup remains a local-machine check.
- Interactive **Eclipse/IntelliJ** import and launch were not run. The project
  compiles directly with the JDK; IDE classpath/working-directory steps are documented.
- Runtime execution on **JDK 17** itself was not run; bytecode/API compatibility
  was checked with `--release 17`, and execution used JDK 21.

The cloud sandbox initially denied local database/display sockets. Tests were
then run with access to the temporary local MySQL and Xvfb processes. Docker and
Xvfb were testing tools only; neither is part of the application or required on
the student's computer.

## Reproduce

Follow the isolated test database setup in [README.md](../README.md), then run:

```bash
bash scripts/test.sh          # Database integration checks
bash scripts/test.sh --gui    # Database checks plus visible Swing workflow
```

On Windows use `scripts\test.bat` or `scripts\test.bat --gui` from Command Prompt.
Do not use the GUI test while entering your own data into its windows.
