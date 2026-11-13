package hms;

import hms.ui.LoginFrame;
import hms.ui.Ui;
import hms.model.Appointment;
import hms.model.Doctor;
import hms.model.Patient;
import java.awt.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Drives actual Swing buttons and fields on the event thread; needs a display. */
public final class GuiSmokeTest {
    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) throw new IllegalStateException("GUI test needs a desktop or Xvfb.");
        try (TestData data = new TestData()) {
            edt(() -> { Ui.theme(); new LoginFrame().setVisible(true); return null; });
            screenshot("login");
            input("username", "admin"); input("password", "wrong"); click("Sign in");
            dialog("Incorrect username");
            input("password", "Admin@123"); click("Sign in");
            await(() -> find("patientsTable") != null && !busy(), "login and patients loaded");
            screenshot("patients");

            click("Doctors"); ready("doctorsTable");
            input("doctorName", data.prefix + "Doctor"); input("doctorSpecialization", "General Medicine");
            input("doctorPhone", "9000000301"); input("doctorFee", "450.00");
            click("Add doctor"); dialog("saved"); idle();
            chooseRow("doctorsTable", data.prefix + "Doctor"); input("doctorFee", "475.00");
            click("Update doctor"); dialog("saved"); idle();

            click("Patients"); ready("patientsTable");
            input("patientName", data.prefix + "Patient"); input("patientAge", "25");
            input("patientPhone", "9000000302"); input("patientAddress", "Pune");
            click("Add patient"); dialog("saved"); idle();
            chooseRow("patientsTable", data.prefix + "Patient"); input("patientAge", "26");
            click("Update patient"); dialog("saved"); idle();

            click("Appointments"); ready("appointmentsTable");
            chooseCombo("appointmentPatient", data.prefix + "Patient");
            chooseCombo("appointmentDoctor", data.prefix + "Doctor");
            String date = LocalDate.now().plusDays(14).toString();
            input("appointmentTime", date + " 10:00"); input("appointmentReason", "GUI consultation");
            click("Book appointment"); dialog("saved"); idle();
            chooseCombo("appointmentPatient", data.prefix + "Patient"); chooseCombo("appointmentDoctor", data.prefix + "Doctor");
            input("appointmentTime", date + " 10:00");
            click("Book appointment"); dialog("already has a booking"); idle();
            chooseRow("appointmentsTable", data.prefix + "Patient"); input("appointmentTime", date + " 10:30");
            click("Update appointment"); dialog("saved"); idle();
            chooseRow("appointmentsTable", data.prefix + "Patient");
            click("Cancel appointment"); await(() -> dialogWindow() != null, "cancel confirmation"); click("Yes");
            dialog("cancelled"); idle();
            click("Clear form"); chooseCombo("appointmentPatient", data.prefix + "Patient");
            chooseCombo("appointmentDoctor", data.prefix + "Doctor"); input("appointmentTime", date + " 10:30");
            click("Book appointment"); dialog("saved"); idle();

            click("Billing"); ready("billsTable"); chooseCombo("billAppointment", data.prefix + "Patient");
            click("Generate bill"); dialog("generated and stored"); idle();
            chooseRow("billsTable", data.prefix + "Patient"); click("View bill"); dialog("INR 475.00");
            click("View Records"); ready("patientRecords");
            input("recordsSearch", data.prefix); click("Search / Refresh"); idle();
            edt(() -> {
                if (((JTable)findAny("patientRecords")).getRowCount() != 1
                        || ((JTable)findAny("appointmentRecords")).getRowCount() != 2
                        || ((JTable)findAny("billingRecords")).getRowCount() != 1) {
                    throw new AssertionError("Record counts after GUI workflow");
                }
                return null;
            });
            click("Log out"); await(() -> find("username") != null, "logout");
            input("username", "reception"); input("password", "Reception@123"); click("Sign in"); ready("patientsTable");
            click("Doctors"); ready("doctorsTable");
            edt(() -> {
                if (find("Add doctor").isEnabled() || find("Update doctor").isEnabled()) {
                    throw new AssertionError("Receptionist doctor actions should be disabled");
                }
                return null;
            });
            click("Log out"); await(() -> find("username") != null, "second logout");
            System.out.println("PASS: Swing login, patient add/update, doctor add/update, appointment book/update/cancel/rebook,");
            System.out.println("      duplicate error, billing, receipt, records, role restrictions and logout.");
            System.out.println("Screenshots: build/screenshots/login.png and patients.png");
        } finally {
            edt(() -> { for (Window window : Window.getWindows()) window.dispose(); return null; });
        }
    }

    private static void input(String name, String text) throws Exception {
        edt(() -> { ((JTextField) find(name)).setText(text); return null; });
    }

    private static void click(String name) throws Exception {
        JButton button = edt(() -> {
            Component component = find(name);
            if (!(component instanceof JButton)) throw new AssertionError("Missing button: " + name);
            return (JButton) component;
        });
        // invokeLater permits modal dialogs to open without blocking this test thread.
        SwingUtilities.invokeLater(button::doClick);
        Thread.sleep(150);
    }

    private static void chooseCombo(String name, String text) throws Exception {
        edt(() -> {
            JComboBox<?> combo = (JComboBox<?>) find(name);
            for (int i = 0; i < combo.getItemCount(); i++) {
                Object item = combo.getItemAt(i);
                String label = item instanceof Patient ? ((Patient)item).name
                        : item instanceof Doctor ? ((Doctor)item).name : ((Appointment)item).patientName;
                if (label.equals(text)) { combo.setSelectedIndex(i); return null; }
            }
            throw new AssertionError("Missing combo item: " + text);
        });
    }

    private static void chooseRow(String name, String text) throws Exception {
        edt(() -> {
            JTable table = (JTable) find(name);
            for (int row = 0; row < table.getRowCount(); row++) {
                for (int col = 0; col < table.getColumnCount(); col++) {
                    if (text.equals(String.valueOf(table.getValueAt(row, col)))) {
                        table.setRowSelectionInterval(row, row); return null;
                    }
                }
            }
            throw new AssertionError("Missing table row: " + text);
        });
    }

    private static void dialog(String expected) throws Exception {
        await(() -> dialogWindow() != null, "dialog containing " + expected);
        edt(() -> {
            JDialog dialog = dialogWindow();
            if (!allText(dialog).contains(expected)) throw new AssertionError("Unexpected dialog: " + allText(dialog));
            return null;
        });
        click("OK"); await(() -> dialogWindow() == null, "dialog closed");
    }

    private static String allText(Component component) {
        String text = component instanceof JLabel ? ((JLabel)component).getText() : "";
        if (component instanceof JTextArea) text += ((JTextArea)component).getText();
        if (component instanceof Container) for (Component child : ((Container)component).getComponents()) text += allText(child);
        return text;
    }

    private static JDialog dialogWindow() {
        for (Window window : Window.getWindows()) if (window instanceof JDialog && window.isShowing()) return (JDialog)window;
        return null;
    }

    private static boolean busy() {
        for (Window window : Window.getWindows()) {
            if (window.isShowing() && window instanceof JFrame
                    && Boolean.TRUE.equals(((JFrame)window).getRootPane().getClientProperty("hms.busy"))) return true;
        }
        return false;
    }

    private static void idle() throws Exception { await(() -> !busy(), "database operation finished"); }
    private static void ready(String name) throws Exception { await(() -> find(name) != null && !busy(), name + " loaded"); }

    private static Component find(String name) { return findInWindows(name, true); }
    private static Component findAny(String name) { return findInWindows(name, false); }
    private static Component findInWindows(String name, boolean visibleOnly) {
        for (Window window : Window.getWindows()) {
            if (window.isShowing()) {
                Component found = findChild(window, name, visibleOnly);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static Component findChild(Component component, String name, boolean visibleOnly) {
        if ((!visibleOnly || component.isShowing()) && (name.equals(component.getName())
                || component instanceof JButton && name.equals(((JButton)component).getText()))) return component;
        if (component instanceof Container) {
            for (Component child : ((Container)component).getComponents()) {
                Component found = findChild(child, name, visibleOnly);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static <T> T edt(Callable<T> action) throws Exception {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> { try { result.set(action.call()); } catch (Throwable ex) { failure.set(ex); } });
        if (failure.get() != null) throw new AssertionError("Swing test failed", failure.get());
        return result.get();
    }

    private static void await(Callable<Boolean> condition, String label) throws Exception {
        long end = System.currentTimeMillis() + 20000;
        while (System.currentTimeMillis() < end) {
            if (edt(condition)) return;
            Thread.sleep(100);
        }
        screenshot("failure");
        throw new AssertionError("Timed out waiting for " + label + "; see build/screenshots/failure.png");
    }

    private static void screenshot(String name) throws Exception {
        Thread.sleep(300);
        Rectangle bounds = edt(() -> {
            for (Window window : Window.getWindows()) if (window instanceof JFrame && window.isShowing()) return window.getBounds();
            throw new AssertionError("No frame for screenshot");
        });
        Files.createDirectories(Path.of("build/screenshots"));
        ImageIO.write(new Robot().createScreenCapture(bounds), "png", Path.of("build/screenshots/" + name + ".png").toFile());
    }
}
