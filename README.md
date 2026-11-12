# Hospital Management System

An MCA Semester 1 mini project using **Core Java, Java Swing, JDBC and MySQL**.
The implementation follows the five modules in the supplied synopsis. It uses
simple classes and packages, with no application framework or build system.

![Patient management screen](docs/screenshots/patients.png)

## Modules

| Module | Included operations |
| --- | --- |
| Authentication and user management | Admin/receptionist login, active account check, role-based access, logout |
| Patient management | Add, update, search by ID/name/phone, view details |
| Doctor management | Add/update by admin, specialization, daily availability, consultation fee, search/view by both roles |
| Appointment management | Book, update, cancel, search/view, prevent duplicate doctor/patient slots |
| Billing and reports | Generate and store consultation bills, view receipts and patient/appointment/billing records |

Both roles can manage patients, appointments and bills. Only an admin can change
doctors. The account module is limited to the approved login/access scope; the
two demonstration accounts are initialized by SQL. There is no account-registration
screen, password reset, pharmacy, ward, insurance, payment gateway or web server.

## Requirements

- JDK **17 or later** (a JDK includes `javac`; a JRE alone is insufficient).
- MySQL **8.0.16 or later**, preferably 8.4. Use MySQL Community Server rather
  than substituting another database for the assessed project.
- MySQL Connector/J, tested with **9.2.0**.
- A graphical desktop for Swing. Eclipse or IntelliJ IDEA is optional.

## Project structure

```text
hospital-management-system/
├── src/hms/
│   ├── Main.java                 # Application entry point
│   ├── model/                    # User, Patient, Doctor, Appointment, Bill
│   ├── db/Database.java          # Reads configuration; opens JDBC connections
│   ├── dao/                      # PreparedStatement database operations
│   ├── ui/                       # Login, main window and module panels
│   └── util/                     # Input validation and password verification
├── database/
│   ├── schema.sql                # Exactly five main tables and constraints
│   └── sample-data.sql           # Fictional demo data and two login accounts
├── config/database.properties.example
├── lib/                          # Put the MySQL JDBC JAR here
├── scripts/                      # Linux and Windows build/run/test scripts
├── tests/hms/                    # Plain Java database and Swing tests
├── docs/                         # Test report, viva notes and screenshots
└── build/                        # Generated classes; not committed
```

## Setup on Linux Mint

1. Install a JDK and MySQL Community Server. On Mint versions providing these
   packages, run:

   ```bash
   sudo apt update
   sudo apt install openjdk-17-jdk mysql-server
   sudo systemctl start mysql
   java -version
   javac -version
   mysql --version
   ```

   If `mysql-server` is not available in your Mint version's repositories, use
   the official [MySQL APT instructions](https://dev.mysql.com/doc/mysql-apt-repo-quick-guide/en/)
   and install MySQL Community Server 8.4.

2. Open a terminal in this project's root folder. Import the scripts:

   ```bash
   sudo mysql < database/schema.sql
   sudo mysql < database/sample-data.sql
   ```

   For a password-authenticated MySQL root account, use `mysql -u root -p`
   instead of `sudo mysql`.

3. In the MySQL client (`sudo mysql` or `mysql -u root -p`), create the local
   application account. Replace the example password with your own:

   ```sql
   CREATE USER 'hms_app'@'localhost' IDENTIFIED BY 'ChooseYourLocalPassword';
   GRANT SELECT, INSERT, UPDATE ON hospital_management.* TO 'hms_app'@'localhost';
   ```

   These privileges are sufficient for the application. It does not delete
   patient, doctor, appointment or billing records.

4. Download [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/).
   Select **Platform Independent**, extract the download and copy the JAR
   (for example `mysql-connector-j-9.2.0.jar`) to `lib/`. Keep one driver version.

5. Create the configuration:

   ```bash
   cp config/database.properties.example config/database.properties
   ```

   Edit `db.user` and `db.password` to match step 3. The default URL uses
   `localhost:3306/hospital_management`. Change the port if your MySQL uses a
   different one. Run from the project root so the relative configuration path works.

6. Build and launch:

   ```bash
   bash scripts/run.sh
   ```

   To compile without opening the GUI: `bash scripts/build.sh`.

## Setup on Windows

1. Install a JDK 17 or later, such as [Eclipse Temurin](https://adoptium.net/),
   and [MySQL Community Server](https://dev.mysql.com/downloads/mysql/) 8.4.
   Start the MySQL service using **Services**. Add the JDK `bin` folder and
   MySQL `bin` folder to `PATH`; reopen Command Prompt.
2. Verify `java -version`, `javac -version` and `mysql --version`.
3. In **Command Prompt**, change to the project root and import:

   ```bat
   mysql -u root -p < database\schema.sql
   mysql -u root -p < database\sample-data.sql
   ```

   Input redirection above is for Command Prompt, not PowerShell. Alternatively,
   run the scripts in MySQL Workbench. Create the `hms_app` account using the
   SQL from Linux step 3.
4. Put the Connector/J JAR in `lib`, as described in Linux step 4.
5. Copy and edit the configuration:

   ```bat
   copy config\database.properties.example config\database.properties
   notepad config\database.properties
   ```

6. Run:

   ```bat
   scripts\run.bat
   ```

   Set `JAVA_HOME` to the JDK installation folder if your PATH points to an
   older Java. The scripts support paths containing spaces.

## Run in Eclipse or IntelliJ IDEA

Complete database, driver and configuration setup above first.

**Eclipse:** File → New → Java Project; select this folder as the existing
location, use JDK 17+, and do not create `module-info.java`. Set `src` as a source
folder. Under Project Properties → Java Build Path → Libraries, add the JAR in
`lib` to the **Classpath**. Run `hms.Main` as a Java application. In Run
Configurations → Arguments, set the working directory to the project root.

**IntelliJ IDEA:** Open the project folder, choose JDK 17+ as Project SDK, mark
`src` as Sources Root, then add the JAR from `lib` under Project Structure →
Modules → Dependencies. Create an Application run configuration for `hms.Main`
with the project root as its working directory. No Maven/Gradle import is needed.

The `tests` folder is separate from application sources. Mark it as Test Sources
only if you intend to run the test programs from your IDE.

## Demonstration workflow

The sample records are fictional. The supplied accounts are for classroom use:

| Username | Password | Role |
| --- | --- | --- |
| `admin` | `Admin@123` | Admin |
| `reception` | `Reception@123` | Receptionist |

1. Sign in as `admin`.
2. Open **Patients**. Enter a name, age, gender, phone and optional address,
   then click **Add patient**. Select a table row to view or update its details.
3. Open **Doctors**. Review the sample doctors, or add a doctor with
   specialization, daily hours (for example `09:00` to `17:00`) and fee.
4. Open **Appointments**. Select the registered patient and doctor. Enter a
   future date/time such as tomorrow at `10:30`, then **Book appointment**.
   Dates use `yyyy-MM-dd HH:mm`. Search/Refresh reloads the lists.
5. Open **Billing**, select that unbilled appointment and click **Generate bill**.
   Select its row and click **View bill** to see the stored consultation receipt.
6. Open **View Records**. Review the Patients, Appointments and Bills tabs.
   Search by patient name to filter records; clear the search to show all.
7. Log out and sign in as `reception`. Doctor information is viewable, while
   doctor add/update actions are disabled and also rejected in the DAO.

Use **Clear form** to start a new entry after selecting an existing row.

## Simple project rules

- Each appointment lasts 30 minutes and starts at `:00` or `:30`. A doctor and
  patient may each have only one active booking in a slot. Unique database
  indexes enforce this even if two windows book simultaneously.
- Availability is the same daily time range, plus an available/unavailable
  flag. Overnight schedules and weekly calendars are outside this synopsis.
  Availability edits govern future booking actions; existing bookings stay
  recorded and can be reviewed or rescheduled by staff.
- Cancellation preserves the row and releases its slot. A cancelled appointment
  is not reopened; create a new booking instead.
- Billing can happen at booking or after consultation. Each booked appointment
  gets at most one bill. Generating a bill stores the current consultation fee
  and names. An issued bill is retained unchanged, and its appointment cannot
  then be edited or cancelled. There is no payment-status or refund module.
- All money is INR and uses `BigDecimal`/MySQL `DECIMAL`, avoiding floating-point
  rounding. There are no taxes, discounts or additional charges.
- Reports are basic searchable tables and a billed total, not export/analytics.
- Dates use the local computer/database time. Configure both to the same time
  zone. The supplied JDBC URL is intended for a local classroom database.
- Passwords use salted PBKDF2 hashes through the JDK. Local configuration and
  the downloaded JDBC JAR are ignored by Git. Demo passwords are documented;
  use fictional data for this academic project.

## Tests

See [the test report](docs/TESTING.md) for results and the manual checklist.
Tests use actual MySQL and require a **separate** `hospital_management_test`
database. They refuse to run against the demonstration database and remove only
the records created by that test run.

1. Generate copies of both SQL scripts with the test database name.

   Linux Mint:

   ```bash
   mkdir -p build
   sed 's/hospital_management/hospital_management_test/g' database/schema.sql > build/schema-test.sql
   sed 's/hospital_management/hospital_management_test/g' database/sample-data.sql > build/sample-data-test.sql
   ```

   Windows PowerShell (then return to Command Prompt for the import commands):

   ```powershell
   New-Item -ItemType Directory -Force build
   (Get-Content database/schema.sql -Raw).Replace('hospital_management','hospital_management_test') | Set-Content -Encoding ascii build/schema-test.sql
   (Get-Content database/sample-data.sql -Raw).Replace('hospital_management','hospital_management_test') | Set-Content -Encoding ascii build/sample-data-test.sql
   ```

2. Import the two generated files using the MySQL administrator account:

   ```text
   mysql -u root -p < build/schema-test.sql
   mysql -u root -p < build/sample-data-test.sql
   ```

   Linux socket authentication can use `sudo mysql` instead.
   Then grant the test account cleanup permission **only on the test database**:

   ```sql
   GRANT SELECT, INSERT, UPDATE, DELETE ON hospital_management_test.* TO 'hms_app'@'localhost';
   ```

3. Copy `config/database.properties` to `config/test-database.properties` and
   change the URL's database name to `hospital_management_test`.
4. Run `bash scripts/test.sh` (Linux) or `scripts\test.bat` (Windows).
   Add `--gui` to include the Swing workflow test on your desktop. It opens and
   controls its own windows; let it finish without interacting with them.

The tests use only the JDK and Connector/J. They cover all five modules, invalid
input, role checks, duplicate/concurrent bookings, cancellation, billing and
record preservation. GUI screenshots are written to `build/screenshots/`.

## Troubleshooting

| Symptom | Check |
| --- | --- |
| `javac` not found / release 17 unsupported | Install/select a JDK 17+, check `JAVA_HOME` and PATH |
| No suitable driver | Copy the Connector/J JAR to `lib`; add it to the IDE classpath |
| Communications link failure | Start MySQL; check host and port in the properties file |
| Access denied | Check database username/password and MySQL grants; these differ from the app login |
| Unknown database/table | Import `schema.sql` before `sample-data.sql` |
| Cannot read configuration | Copy the example file and use the project root as working directory |
| App login fails | Import sample data; enter the case-sensitive demo password exactly |
| Booking rejected | Use a future half-hour slot, an available doctor and a free patient/doctor slot |
| No display / headless exception | Run from a graphical desktop; cloud GUI tests need a virtual display |

For the practical examination, read [VIVA.md](docs/VIVA.md) and demonstrate the
workflow above. Start with `Main`, then explain one panel and its corresponding
DAO, followed by the primary/foreign keys in `schema.sql`.
