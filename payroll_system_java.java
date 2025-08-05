// =============================
// Main.java
// =============================
package src;

import src.screens.LoginScreen;

public class Main {
    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(LoginScreen::new);
    }
}

// =============================
// Database.java
// =============================
package src;

import java.sql.*;

public class Database {
    private static Connection conn;

    public static Connection getConnection() {
        if (conn == null) {
            try {
                Class.forName("org.sqlite.JDBC");
                conn = DriverManager.getConnection("jdbc:sqlite:payroll.db");
                initializeDatabase(conn);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return conn;
    }

    private static void initializeDatabase(Connection conn) throws SQLException {
        Statement stmt = conn.createStatement();

        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS employees (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                firstName TEXT, lastName TEXT, email TEXT UNIQUE, password TEXT,
                dob TEXT, gender TEXT, department TEXT, jobTitle TEXT,
                isActive INTEGER, isSalaried INTEGER,
                address TEXT, city TEXT, state TEXT, zip TEXT,
                payType TEXT, baseSalary REAL,
                medicalCoverage TEXT, dependents INTEGER
            )
        """);

        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS admins (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                email TEXT UNIQUE, password TEXT
            )
        """);

        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS payroll_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                employeeId INTEGER,
                weekStart TEXT, hoursWorked REAL, pto REAL,
                grossPay REAL, netPay REAL,
                stateTax REAL, federalTax REAL,
                socialSecurity REAL, medicare REAL,
                medical REAL, stipend REAL
            )
        """);

        String hashed = src.utils.PasswordUtils.hash("admin123");
        stmt.executeUpdate("INSERT OR IGNORE INTO admins (email, password) VALUES ('admin@abc.com', '" + hashed + "')");
    }
}

// =============================
// models/Employee.java
// =============================
package src.models;

public class Employee {
    public int id;
    public String firstName;
    public String lastName;
    public String email;
    public String dob;
    public String gender;
    public String department;
    public String jobTitle;
    public boolean isActive;
    public boolean isSalaried;
    public String address;
    public String city;
    public String state;
    public String zip;
    public String payType;
    public double baseSalary;
    public String medicalCoverage; // Single or Family
    public int dependents;
    public String passwordHash;

    public String fullName() {
        return firstName + " " + lastName;
    }
}

// =============================
// models/PayrollEntry.java
// =============================
package src.models;

public class PayrollEntry {
    public int employeeId;
    public String weekStart;
    public double hoursWorked;
    public double pto;
    public double grossPay;
    public double netPay;
    public double stateTax;
    public double federalTax;
    public double socialSecurity;
    public double medicare;
    public double medical;
    public double stipend;
}

// =============================
// utils/Validator.java
// =============================
package src.utils;

import java.time.LocalDate;
import java.time.Period;

public class Validator {
    public static boolean isAdult(String dob) {
        LocalDate birth = LocalDate.parse(dob);
        return Period.between(birth, LocalDate.now()).getYears() >= 18;
    }

    public static boolean isValidEmail(String email) {
        return email.contains("@");
    }
}

// =============================
// utils/PasswordUtils.java
// =============================
package src.utils;

import java.security.MessageDigest;

public class PasswordUtils {
    public static String hash(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes("UTF-8"));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}

// =============================
// utils/PayrollCalculator.java
// =============================
package src.utils;

import src.models.PayrollEntry;

public class PayrollCalculator {
    public static void calculate(PayrollEntry entry, boolean isSalaried, String medical, int dependents) {
        double gross;
        if (isSalaried) {
            gross = 8 * 5 * (entry.hoursWorked / 40); // Weekly salary
        } else {
            double overtime = Math.max(0, entry.hoursWorked - 40);
            double regular = entry.hoursWorked - overtime;
            gross = (regular * 20) + (overtime * 30); // Example hourly rate: 20
        }
        entry.grossPay = gross;

        entry.medical = medical.equals("Family") ? 100 : 50;
        entry.stipend = dependents * 45;

        double preTax = gross - entry.medical - entry.stipend;

        entry.stateTax = preTax * 0.0315;
        entry.federalTax = preTax * 0.0765;
        entry.socialSecurity = preTax * 0.062;
        entry.medicare = preTax * 0.0145;

        double totalTax = entry.stateTax + entry.federalTax + entry.socialSecurity + entry.medicare;

        entry.netPay = preTax - totalTax;
    }
}

// =============================
// screens/LoginScreen.java
// =============================
package src.screens;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import src.Database;
import src.utils.PasswordUtils;

public class LoginScreen extends JFrame {
    private JTextField emailField;
    private JPasswordField passwordField;
    private JComboBox<String> roleBox;

    public LoginScreen() {
        setTitle("ABC Payroll Login");
        setSize(400, 250);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new GridLayout(5, 2));

        add(new JLabel("Email:"));
        emailField = new JTextField();
        add(emailField);

        add(new JLabel("Password:"));
        passwordField = new JPasswordField();
        add(passwordField);

        add(new JLabel("Role:"));
        roleBox = new JComboBox<>(new String[]{"Admin", "Employee"});
        add(roleBox);

        JButton loginButton = new JButton("Login");
        loginButton.addActionListener(this::handleLogin);
        add(loginButton);

        setVisible(true);
    }

    private void handleLogin(ActionEvent e) {
        String email = emailField.getText();
        String password = new String(passwordField.getPassword());
        String role = (String) roleBox.getSelectedItem();

        try {
            Connection conn = Database.getConnection();
            String query = role.equals("Admin") ?
                "SELECT * FROM admins WHERE email = ? AND password = ?" :
                "SELECT * FROM employees WHERE email = ? AND password = ?";

            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, email);
            stmt.setString(2, PasswordUtils.hash(password));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                JOptionPane.showMessageDialog(this, "Login successful!");
                dispose();
                if (role.equals("Admin")) new AdminDashboard();
                else new EmployeeDashboard(email);
            } else {
                JOptionPane.showMessageDialog(this, "Invalid credentials");
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }
}

// =============================
// screens/AdminDashboard.java
// =============================
package src.screens;

import javax.swing.*;
import java.awt.*;

public class AdminDashboard extends JFrame {
    public AdminDashboard() {
        setTitle("Admin Dashboard");
        setSize(500, 400);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new GridLayout(5, 1));

        add(new JButton("Manage Employees"));
        add(new JButton("Manage Salaries"));
        add(new JButton("Run Payroll"));
        add(new JButton("Generate Reports"));
        add(new JButton("Logout"));

        setVisible(true);
    }
}

// =============================
// screens/EmployeeDashboard.java
// =============================
package src.screens;

import javax.swing.*;
import java.awt.*;

public class EmployeeDashboard extends JFrame {
    private String email;

    public EmployeeDashboard(String email) {
        this.email = email;
        setTitle("Employee Dashboard");
        setSize(400, 300);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new GridLayout(4, 1));

        add(new JButton("Enter Time"));
        add(new JButton("Add PTO"));
        add(new JButton("View Paycheck"));
        add(new JButton("Logout"));

        setVisible(true);
    }
}
