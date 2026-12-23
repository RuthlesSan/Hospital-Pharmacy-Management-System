package com.hospital;
import javax.swing.*;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.CardLayout;
import java.awt.Insets;
import java.awt.event.*;
import java.sql.*;
import java.util.*;
import java.io.*;
import java.security.GeneralSecurityException;

// Google Calendar imports
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.google.api.services.calendar.model.EventReminder;
import com.google.api.services.calendar.model.EventAttendee;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.jackson2.JacksonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.services.calendar.CalendarScopes;
import com.google.api.services.calendar.Calendar;

/**
 * Hospital Pharmacy System with MySQL + Google Calendar integration
 * Now includes input validation:
 *  - Patient name → only alphabets and spaces
 *  - Medicine name → alphabets + numbers
 *  - Quantities → only numbers
 */
public class HospitalPharmacyApp {

    // ------------ CONFIG -------------
    private static final String MYSQL_URL = "jdbc:mysql://localhost:3306/hospital_pharmacy";
    private static final String MYSQL_USER = System.getenv().getOrDefault("DB_USER", "root");
    private static final String MYSQL_PASS = System.getenv().getOrDefault("DB_PASSWORD", "");
    private static Connection conn;

    private static JFrame frame;
    private static CardLayout cardLayout;
    private static JPanel mainPanel;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                connectToMySQL();
                createTablesIfNotExist();
                createAndShowGUI();
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Fatal error: " + e.getMessage());
            }
        });
    }

    // ----------------- DB -----------------
    private static void connectToMySQL() throws SQLException, ClassNotFoundException {
        Class.forName("com.mysql.cj.jdbc.Driver");
        conn = DriverManager.getConnection(MYSQL_URL, MYSQL_USER, MYSQL_PASS);
        System.out.println("Connected to MySQL");
    }

    private static void createTablesIfNotExist() throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS admins (username VARCHAR(50) PRIMARY KEY, password VARCHAR(255))");
            stmt.execute("CREATE TABLE IF NOT EXISTS patients (patientID VARCHAR(20) PRIMARY KEY, name VARCHAR(100), password VARCHAR(255), email VARCHAR(150))");
            stmt.execute("CREATE TABLE IF NOT EXISTS medicines (medicineName VARCHAR(100) PRIMARY KEY, quantity INT)");
            stmt.execute("CREATE TABLE IF NOT EXISTS allotments (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "patientID VARCHAR(20), " +
                    "medicineName VARCHAR(100), " +
                    "quantity INT, " +
                    "startDate DATE, " +
                    "pillsPerDay INT, " +
                    "totalPills INT, " +
                    "reminderCreated TINYINT(1) DEFAULT 0, " +
                    "reminderDate DATE, " +
                    "FOREIGN KEY (patientID) REFERENCES patients(patientID) ON DELETE CASCADE)"
            );
            try (PreparedStatement ps = conn.prepareStatement("INSERT IGNORE INTO admins (username,password) VALUES (?, ?)")) {
                ps.setString(1, "admin");
                ps.setString(2, "123");
                ps.executeUpdate();
            }
            System.out.println("Tables ready");
        }
    }

    // ----------------- GUI -----------------
    private static void createAndShowGUI() {
        frame = new JFrame("Hospital Pharmacy System");
        frame.setSize(700, 520);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        mainPanel.add(loginPanel(), "login");
        mainPanel.add(adminPanel(), "admin");
        mainPanel.add(patientPanel(), "patient");

        frame.add(mainPanel);
        frame.setVisible(true);
    }

    private static JPanel loginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(240, 248, 255));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Hospital Pharmacy Login", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);
        gbc.gridwidth = 1;

        JLabel userLabel = new JLabel("Username:");
        JTextField userField = new JTextField(18);
        JLabel passLabel = new JLabel("Password:");
        JPasswordField passField = new JPasswordField(18);
        JButton adminLogin = new JButton("Admin Login");
        JButton patientLogin = new JButton("Patient Login");

        gbc.gridx = 0; gbc.gridy = 1; panel.add(userLabel, gbc);
        gbc.gridx = 1; panel.add(userField, gbc);
        gbc.gridx = 0; gbc.gridy = 2; panel.add(passLabel, gbc);
        gbc.gridx = 1; panel.add(passField, gbc);
        gbc.gridx = 0; gbc.gridy = 3; panel.add(adminLogin, gbc);
        gbc.gridx = 1; panel.add(patientLogin, gbc);

        adminLogin.setBackground(new Color(0,123,255)); adminLogin.setForeground(Color.WHITE);
        patientLogin.setBackground(new Color(0,180,100)); patientLogin.setForeground(Color.WHITE);

        adminLogin.addActionListener(e -> {
            String user = userField.getText();
            String pass = new String(passField.getPassword());
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM admins WHERE username=? AND password=?")) {
                ps.setString(1, user); ps.setString(2, pass);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    cardLayout.show(mainPanel, "admin");
                } else {
                    JOptionPane.showMessageDialog(frame, "Invalid admin credentials");
                }
            } catch (SQLException ex) { ex.printStackTrace(); }
        });

        patientLogin.addActionListener(e -> {
            String user = userField.getText();
            String pass = new String(passField.getPassword());
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM patients WHERE name=? AND password=?")) {
                ps.setString(1, user); ps.setString(2, pass);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    JOptionPane.showMessageDialog(frame, "Welcome, " + user);
                    cardLayout.show(mainPanel, "patient");
                } else {
                    JOptionPane.showMessageDialog(frame, "Invalid patient credentials");
                }
            } catch (SQLException ex) { ex.printStackTrace(); }
        });

        return panel;
    }

    private static JPanel adminPanel() {
        JPanel panel = new JPanel(new GridLayout(7, 1, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(30, 60, 30, 60));
        panel.setBackground(new Color(250,250,250));

        JButton addMedicine = new JButton("Add Medicine");
        JButton viewInventory = new JButton("View Inventory");
        JButton addPatient = new JButton("Add Patient");
        JButton allotMedicine = new JButton("Allot Medicine");
        JButton viewAllotments = new JButton("View Allotments");
        JButton logout = new JButton("Logout");
        JButton bulkReminders = new JButton("Process Pending Reminders");

        JButton[] buttons = {addMedicine, viewInventory, addPatient, allotMedicine, viewAllotments, bulkReminders, logout};
        for (JButton btn : buttons) {
            btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
            btn.setBackground(new Color(0,123,255));
            btn.setForeground(Color.WHITE);
        }

        addMedicine.addActionListener(e -> {
            String med = JOptionPane.showInputDialog("Enter medicine name:");
            if (!med.matches("[a-zA-Z0-9 ]+")) {
                JOptionPane.showMessageDialog(frame, "Invalid medicine name! Only letters and numbers allowed.");
                return;
            }

            String qtyStr = JOptionPane.showInputDialog("Enter quantity:");
            if (!qtyStr.matches("[0-9]+")) {
                JOptionPane.showMessageDialog(frame, "Invalid quantity! Only numbers allowed.");
                return;
            }

            try {
                int qty = Integer.parseInt(qtyStr);
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO medicines (medicineName, quantity) VALUES (?, ?) ON DUPLICATE KEY UPDATE quantity = quantity + ?")) {
                    ps.setString(1, med); ps.setInt(2, qty); ps.setInt(3, qty);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(frame, "Medicine added");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, "Invalid input");
            }
        });

        viewInventory.addActionListener(e -> {
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM medicines")) {
                StringBuilder sb = new StringBuilder("Inventory:\n");
                while (rs.next())
                    sb.append(rs.getString("medicineName"))
                      .append(" - ")
                      .append(rs.getInt("quantity"))
                      .append("\n");
                JOptionPane.showMessageDialog(frame, sb.toString());
            } catch (SQLException ex) { ex.printStackTrace(); }
        });

        addPatient.addActionListener(e -> {
            String id = JOptionPane.showInputDialog("Enter Patient ID:");
            String name = JOptionPane.showInputDialog("Enter Patient Name:");
            if (!name.matches("[a-zA-Z ]+")) {
                JOptionPane.showMessageDialog(frame, "Invalid name! Only alphabets and spaces allowed.");
                return;
            }

            String email = JOptionPane.showInputDialog("Enter Patient Email:");
            String pass = JOptionPane.showInputDialog("Enter Password:");
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO patients (patientID, name, password, email) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, id);
                ps.setString(2, name);
                ps.setString(3, pass);
                ps.setString(4, email);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(frame, "Patient added successfully");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(frame, "Error: " + ex.getMessage());
            }
        });

        allotMedicine.addActionListener(e -> {
            try {
                String pid = JOptionPane.showInputDialog("Enter Patient ID:");
                String med = JOptionPane.showInputDialog("Enter Medicine Name:");
                if (!med.matches("[a-zA-Z0-9 ]+")) {
                    JOptionPane.showMessageDialog(frame, "Invalid medicine name! Only letters and numbers allowed.");
                    return;
                }

                String totalStr = JOptionPane.showInputDialog("Enter total number of pills allocated:");
                if (!totalStr.matches("[0-9]+")) {
                    JOptionPane.showMessageDialog(frame, "Invalid total quantity! Only numbers allowed.");
                    return;
                }

                String perDayStr = JOptionPane.showInputDialog("Enter number of pills per day:");
                if (!perDayStr.matches("[0-9]+")) {
                    JOptionPane.showMessageDialog(frame, "Invalid per-day quantity! Only numbers allowed.");
                    return;
                }

                String startStr = JOptionPane.showInputDialog("Enter start date (yyyy-MM-dd) or leave blank for today:");

                int total = Integer.parseInt(totalStr);
                int perDay = Integer.parseInt(perDayStr);
                java.sql.Date startDate = (startStr == null || startStr.trim().isEmpty()) ?
                        new java.sql.Date(System.currentTimeMillis()) : java.sql.Date.valueOf(startStr);

                // check stock and allot
                try (PreparedStatement check = conn.prepareStatement("SELECT quantity FROM medicines WHERE medicineName=?")) {
                    check.setString(1, med);
                    ResultSet rs = check.executeQuery();
                    if (rs.next() && rs.getInt("quantity") >= total) {
                        int days = (int) Math.ceil((double) total / perDay);
                        java.util.Calendar cal = java.util.Calendar.getInstance();
                        cal.setTime(startDate);
                        cal.add(java.util.Calendar.DATE, days);
                        java.sql.Date reminderDate = new java.sql.Date(cal.getTimeInMillis());

                        try (PreparedStatement allot = conn.prepareStatement(
                                "INSERT INTO allotments (patientID, medicineName, quantity, startDate, pillsPerDay, totalPills, reminderCreated, reminderDate) VALUES (?, ?, ?, ?, ?, ?, 0, ?)")) {
                            allot.setString(1, pid);
                            allot.setString(2, med);
                            allot.setInt(3, total);
                            allot.setDate(4, startDate);
                            allot.setInt(5, perDay);
                            allot.setInt(6, total);
                            allot.setDate(7, reminderDate);
                            allot.executeUpdate();
                        }

                        try (PreparedStatement upd = conn.prepareStatement(
                                "UPDATE medicines SET quantity = quantity - ? WHERE medicineName=?")) {
                            upd.setInt(1, total);
                            upd.setString(2, med);
                            upd.executeUpdate();
                        }

                        JOptionPane.showMessageDialog(frame, "Allotted and inventory updated. Scheduling calendar reminder...");
                        new Thread(() -> createCalendarForAllotment(pid, med, reminderDate)).start();

                    } else {
                        JOptionPane.showMessageDialog(frame, "Not enough stock");
                    }
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(frame, "Error: " + ex.getMessage());
            }
        });

        viewAllotments.addActionListener(e -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT a.id, a.patientID, p.name, a.medicineName, a.totalPills, a.pillsPerDay, a.startDate, a.reminderDate, a.reminderCreated " +
                            "FROM allotments a LEFT JOIN patients p ON a.patientID=p.patientID")) {
                ResultSet rs = ps.executeQuery();
                StringBuilder sb = new StringBuilder("Allotments:\n");
                while (rs.next()) {
                    sb.append("ID:").append(rs.getInt("id"))
                      .append(" | PID:").append(rs.getString("patientID"))
                      .append(" ( ").append(rs.getString("name")).append(" ) ")
                      .append(rs.getString("medicineName"))
                      .append(" - total:").append(rs.getInt("totalPills"))
                      .append(" perDay:").append(rs.getInt("pillsPerDay"))
                      .append(" start:").append(rs.getDate("startDate"))
                      .append(" reminder:").append(rs.getDate("reminderDate"))
                      .append(" created:").append(rs.getInt("reminderCreated")).append("\n");
                }
                JOptionPane.showMessageDialog(frame, sb.toString());
            } catch (SQLException ex) { ex.printStackTrace(); }
        });

        bulkReminders.addActionListener(e -> {
            new Thread(() -> processPendingReminders()).start();
            JOptionPane.showMessageDialog(frame, "Processing pending reminders in background...");
        });

        logout.addActionListener(e -> cardLayout.show(mainPanel, "login"));

        panel.add(addMedicine);
        panel.add(viewInventory);
        panel.add(addPatient);
        panel.add(allotMedicine);
        panel.add(viewAllotments);
        panel.add(bulkReminders);
        panel.add(logout);
        return panel;
    }

    private static JPanel patientPanel() {
        JPanel panel = new JPanel(new GridLayout(3,1,10,10));
        panel.setBorder(BorderFactory.createEmptyBorder(50,80,50,80));
        panel.setBackground(new Color(245,250,255));

        JButton viewMy = new JButton("View My Medicines");
        JButton logout = new JButton("Logout");
        viewMy.setFont(new Font("Segoe UI", Font.BOLD, 14));
        viewMy.setBackground(new Color(0,123,255));
        viewMy.setForeground(Color.WHITE);
        logout.setFont(new Font("Segoe UI", Font.BOLD, 14));
        logout.setBackground(new Color(0,123,255));
        logout.setForeground(Color.WHITE);

        viewMy.addActionListener(e -> {
            String name = JOptionPane.showInputDialog("Enter your name again:");
            try (PreparedStatement ps = conn.prepareStatement("SELECT patientID FROM patients WHERE name=?")) {
                ps.setString(1, name);
                ResultSet rs1 = ps.executeQuery();
                if (rs1.next()) {
                    String pid = rs1.getString("patientID");
                    try (PreparedStatement ps2 = conn.prepareStatement("SELECT medicineName, quantity FROM allotments WHERE patientID=?")) {
                        ps2.setString(1, pid);
                        ResultSet rs2 = ps2.executeQuery();
                        StringBuilder sb = new StringBuilder("Your Allotted Medicines:\n");
                        while (rs2.next())
                            sb.append(rs2.getString("medicineName"))
                              .append(" - ").append(rs2.getInt("quantity"))
                              .append("\n");
                        JOptionPane.showMessageDialog(frame, sb.toString());
                    }
                } else JOptionPane.showMessageDialog(frame, "No patient found");
            } catch (SQLException ex) { ex.printStackTrace(); }
        });

        logout.addActionListener(e -> cardLayout.show(mainPanel, "login"));
        panel.add(viewMy);
        panel.add(logout);
        return panel;
    }

    // ---------------- Calendar integration helpers ----------------
    private static void createCalendarForAllotment(String pid, String med, java.sql.Date reminderDate) {
        try {
            String email = null;
            try (PreparedStatement ps = conn.prepareStatement("SELECT email FROM patients WHERE patientID=?")) {
                ps.setString(1, pid);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) email = rs.getString("email");
            }

            java.util.Calendar s = java.util.Calendar.getInstance();
            s.setTime(reminderDate);
            s.set(java.util.Calendar.HOUR_OF_DAY, 9);
            s.set(java.util.Calendar.MINUTE, 0);
            s.set(java.util.Calendar.SECOND, 0);
            java.util.Calendar e = (java.util.Calendar) s.clone();
            e.add(java.util.Calendar.MINUTE, 15);

            Event created = GoogleCalendarHelper.createReminderEvent(
                    "Refill reminder - " + med,
                    "Your allocated pills for " + med + " will finish today. Please refill.",
                    "Your Pharmacy",
                    s.getTime(), e.getTime(), email, 60*24);

            if (created != null) {
                try (PreparedStatement upd = conn.prepareStatement(
                        "UPDATE allotments SET reminderCreated=1 WHERE patientID=? AND medicineName=? AND reminderDate=?")) {
                    upd.setString(1, pid);
                    upd.setString(2, med);
                    upd.setDate(3, reminderDate);
                    upd.executeUpdate();
                }
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    private static void processPendingReminders() {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT patientID, medicineName, reminderDate FROM allotments WHERE reminderCreated=0")) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String pid = rs.getString("patientID");
                String med = rs.getString("medicineName");
                java.sql.Date rd = rs.getDate("reminderDate");
                createCalendarForAllotment(pid, med, rd);
            }
        } catch (SQLException ex) { ex.printStackTrace(); }
    }

    // ---------------- GoogleCalendarHelper ----------------
    public static class GoogleCalendarHelper {
        private static final String APPLICATION_NAME = "HospitalPharmacyApp";
        private static final JsonFactory JSON_FACTORY = JacksonFactory.getDefaultInstance();
        private static final String CREDENTIALS_FILE_PATH = "/credentials.json";
        private static final java.util.List<String> SCOPES = Collections.singletonList(CalendarScopes.CALENDAR_EVENTS);

        private static Credential getCredentials(final NetHttpTransport HTTP_TRANSPORT) throws IOException {
            InputStream in = HospitalPharmacyApp.class.getResourceAsStream(CREDENTIALS_FILE_PATH);
            if (in == null) throw new FileNotFoundException("Resource not found: " + CREDENTIALS_FILE_PATH);
            GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));
            GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                    HTTP_TRANSPORT, JSON_FACTORY, clientSecrets, SCOPES)
                    .setAccessType("offline")
                    .build();
            LocalServerReceiver receiver = new LocalServerReceiver.Builder().setPort(8888).build();
            return new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");
        }

        public static Calendar getCalendarService() throws IOException, GeneralSecurityException {
            final NetHttpTransport HTTP_TRANSPORT = GoogleNetHttpTransport.newTrustedTransport();
            Credential credential = getCredentials(HTTP_TRANSPORT);
            return new Calendar.Builder(HTTP_TRANSPORT, JSON_FACTORY, credential)
                    .setApplicationName(APPLICATION_NAME)
                    .build();
        }

        public static Event createReminderEvent(String summary, String description, String location,
                                                java.util.Date startDate, java.util.Date endDate,
                                                String patientEmail, int minutesBeforeReminder) throws Exception {
            Calendar service = getCalendarService();

            Event event = new Event().setSummary(summary).setDescription(description).setLocation(location);
            DateTime startDateTime = new DateTime(startDate);
            EventDateTime start = new EventDateTime().setDateTime(startDateTime).setTimeZone("Asia/Kolkata");
            DateTime endDateTime = new DateTime(endDate);
            EventDateTime end = new EventDateTime().setDateTime(endDateTime).setTimeZone("Asia/Kolkata");
            event.setStart(start); event.setEnd(end);

            Event.Reminders reminders = new Event.Reminders();
            List<EventReminder> overrides = new ArrayList<>();
            overrides.add(new EventReminder().setMethod("popup").setMinutes(minutesBeforeReminder));
            overrides.add(new EventReminder().setMethod("email").setMinutes(minutesBeforeReminder));
            reminders.setUseDefault(false).setOverrides(overrides);
            event.setReminders(reminders);

            if (patientEmail != null && !patientEmail.trim().isEmpty()) {
                EventAttendee attendee = new EventAttendee().setEmail(patientEmail);
                event.setAttendees(Collections.singletonList(attendee));
            }

            Event createdEvent = service.events().insert("primary", event).execute();
            System.out.println("Event created: " + createdEvent.getHtmlLink());
            return createdEvent;
        }
    }
}
