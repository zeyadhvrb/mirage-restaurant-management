package com.restaurant;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;

public final class RestaurantApp {
    private final RestaurantRepository repository = new RestaurantRepository();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RestaurantApp().start());
    }

    private void start() {
        try {
            try (var ignored = Database.open()) {
                // Confirm the configured database is reachable before opening the UI.
            }
            // A brand-new database starts with the starter menu; an existing menu is left untouched.
            RestaurantRepository.seedStarterMenuIfEmpty();

            if (!repository.hasEmployees() && !createFirstAdministrator()) {
                return;
            }

            Optional<RestaurantRepository.Employee> employee = login();
            if (employee.isEmpty()) {
                return;
            }

            BigDecimal taxRate = readTaxRate();
            new RestaurantFrame(repository, employee.get(), taxRate).setVisible(true);
        } catch (SQLException | IllegalArgumentException | SecurityException ex) {
            JOptionPane.showMessageDialog(
                    null,
                    ex.getMessage(),
                    "Restaurant Management System",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean createFirstAdministrator() throws SQLException {
        while (true) {
            String name = JOptionPane.showInputDialog(
                    null, "No employees exist. Enter the first administrator's full name:",
                    "Initial Administrator Setup", JOptionPane.QUESTION_MESSAGE);
            if (name == null) {
                return false;
            }
            String username = JOptionPane.showInputDialog(
                    null, "Choose an administrator username:",
                    "Initial Administrator Setup", JOptionPane.QUESTION_MESSAGE);
            if (username == null) {
                return false;
            }
            char[] password = LoginDialog.requestNewPassword();
            if (password == null) {
                return false;
            }
            if (name.isBlank() || username.isBlank() || password.length < 10) {
                java.util.Arrays.fill(password, '\0');
                JOptionPane.showMessageDialog(
                        null, "Name and username are required; password must be at least 10 characters.",
                        "Invalid administrator details", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            try {
                repository.createInitialAdministrator(name.trim(), username.trim(), password);
                return true;
            } catch (SQLException ex) {
                if (ex.getSQLState() != null && ex.getSQLState().startsWith("23")) {
                    JOptionPane.showMessageDialog(
                            null, "That username already exists. Choose another username.",
                            "Username unavailable", JOptionPane.WARNING_MESSAGE);
                    continue;
                }
                throw ex;
            } finally {
                java.util.Arrays.fill(password, '\0');
            }
        }
    }

    private Optional<RestaurantRepository.Employee> login() throws SQLException {
        while (true) {
            LoginDialog.Credentials credentials = LoginDialog.requestCredentials();
            if (credentials == null) {
                return Optional.empty();
            }
            try {
                Optional<RestaurantRepository.Employee> employee =
                        repository.authenticate(credentials.username(), credentials.password());
                if (employee.isPresent()) {
                    return employee;
                }
                JOptionPane.showMessageDialog(
                        null, "Invalid username or password.", "Sign-in failed",
                        JOptionPane.WARNING_MESSAGE);
            } finally {
                java.util.Arrays.fill(credentials.password(), '\0');
            }
        }
    }

    private static BigDecimal readTaxRate() {
        String configured = System.getenv().getOrDefault("RMS_TAX_RATE", "0");
        BigDecimal rate;
        try {
            rate = new BigDecimal(configured);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("RMS_TAX_RATE must be a decimal fraction from 0 to 1.");
        }
        if (rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("RMS_TAX_RATE must be a decimal fraction from 0 to 1.");
        }
        return rate;
    }
}
