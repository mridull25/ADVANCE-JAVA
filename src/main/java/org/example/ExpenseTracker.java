package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Scanner;

public class ExpenseTracker {

    private final ArrayList<Expense> expenses;

    public ExpenseTracker() {
        expenses = new ArrayList<>();
    }

    // -----------------------------
    // Add locally
    // -----------------------------
    public void addExpense(String description, double amount, String category) {
        Expense expense = new Expense(description, amount, category);
        expenses.add(expense);
        System.out.println("✔ Expense added locally.");
    }

    // -----------------------------
    // Add to SQL database
    // -----------------------------
    public void addExpenseToDatabase(String description, double amount, String category) {
        String query = "INSERT INTO expenses (description, amount, category) VALUES (?, ?, ?)";

        try (Connection conn = DBconnection.getConnection()) {

            if (conn == null) {
                System.err.println("❌ Failed to save to database: Connection is null.");
                return;
            }

            try (PreparedStatement stmt = conn.prepareStatement(query)) {
                stmt.setString(1, description);
                stmt.setDouble(2, amount);
                stmt.setString(3, category);

                int rows = stmt.executeUpdate();

                if (rows > 0) {
                    System.out.println("✔ Expense saved to database.");
                } else {
                    System.out.println("❗ Failed to save expense.");
                }
            }

        } catch (Exception e) {
            System.err.println("INSERT ERROR: " + e.getMessage());
        }
    }

    // -----------------------------
    // Reset IDs (after deletion)
    // -----------------------------
    public void resetExpenseIDs() {
        try (Connection conn = DBconnection.getConnection()) {

            if (conn == null) {
                System.err.println("❌ Cannot reset IDs. Connection failed.");
                return;
            }

            String resetCounter = "SET @count = 0";
            String updateIDs = "UPDATE expenses SET id = @count:=@count+1 ORDER BY id";
            String resetAutoIncrement = "ALTER TABLE expenses AUTO_INCREMENT = 1";

            try (PreparedStatement stmt1 = conn.prepareStatement(resetCounter);
                 PreparedStatement stmt2 = conn.prepareStatement(updateIDs);
                 PreparedStatement stmt3 = conn.prepareStatement(resetAutoIncrement)) {

                stmt1.executeUpdate();
                stmt2.executeUpdate();
                stmt3.executeUpdate();

                System.out.println("🔄 IDs reset successfully.");
            }

        } catch (Exception e) {
            System.err.println("RESET ERROR: " + e.getMessage());
        }
    }

    // -----------------------------
    // Delete expense
    // -----------------------------
    public void deleteExpenseFromDatabase(int id) {
        String query = "DELETE FROM expenses WHERE id = ?";

        try (Connection conn = DBconnection.getConnection()) {

            if (conn == null) {
                System.err.println("❌ DB connection failed.");
                return;
            }

            try (PreparedStatement stmt = conn.prepareStatement(query)) {
                stmt.setInt(1, id);

                int rows = stmt.executeUpdate();

                if (rows > 0) {
                    System.out.println("✔ Expense deleted.");
                    resetExpenseIDs(); // Reset IDs after deletion
                } else {
                    System.out.println("❗ Expense not found.");
                }
            }

        } catch (Exception e) {
            System.err.println("DELETE ERROR: " + e.getMessage());
        }
    }

    // -----------------------------
    // List SQL expenses
    // -----------------------------
    public void listExpensesFromDatabase() {
        String query = "SELECT id, description, amount, category FROM expenses ORDER BY id";

        try (Connection conn = DBconnection.getConnection()) {

            if (conn == null) {
                System.err.println("❌ DB connection failed.");
                return;
            }

            try (PreparedStatement stmt = conn.prepareStatement(query);
                 ResultSet rs = stmt.executeQuery()) {

                System.out.println("\n--- Expense List ---");
                System.out.println(" ID | Category     | Description         | Amount");
                System.out.println("----|--------------|---------------------|---------");

                boolean found = false;

                while (rs.next()) {
                    found = true;

                    System.out.printf("%3d | %12s | %19s | %.2f%n",
                            rs.getInt("id"),
                            rs.getString("category"),
                            rs.getString("description"),
                            rs.getDouble("amount"));
                }

                if (!found) {
                    System.out.println("No records found.");
                }
            }

        } catch (Exception e) {
            System.err.println("SELECT ERROR: " + e.getMessage());
        }
    }

    // -----------------------------
    // Local total
    // -----------------------------
    public double getTotalExpenses() {
        double total = 0;
        for (Expense expense : expenses) {
            total += expense.getAmount();
        }
        return total;
    }

    // -----------------------------
    // Console UI
    // -----------------------------
    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);
        ExpenseTracker tracker = new ExpenseTracker();
        int choice=0;

        do {
            System.out.println("\n=== Expense Tracker ===");
            System.out.println("1. Add Expense");
            System.out.println("2. View Local Total");
            System.out.println("3. View SQL Expenses");
            System.out.println("4. Delete Expense");
            System.out.println("5. Exit");
            System.out.print("Choose: ");

            if (!scanner.hasNextInt()) {
                System.out.println("Invalid input.");
                scanner.nextLine();
                continue;
            }

            choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1:
                    System.out.print("Description: ");
                    String desc = scanner.nextLine();

                    System.out.print("Category: ");
                    String category = scanner.nextLine();

                    System.out.print("Amount: ");
                    if (scanner.hasNextDouble()) {
                        double amt = scanner.nextDouble();
                        scanner.nextLine();

                        tracker.addExpense(desc, amt, category);
                        tracker.addExpenseToDatabase(desc, amt, category);
                    } else {
                        System.out.println("Invalid amount.");
                        scanner.nextLine();
                    }
                    break;

                case 2:
                    System.out.printf("Local Total = %.2f%n", tracker.getTotalExpenses());
                    break;

                case 3:
                    tracker.listExpensesFromDatabase();
                    break;

                case 4:
                    System.out.print("Enter ID to delete: ");
                    if (scanner.hasNextInt()) {
                        int id = scanner.nextInt();
                        scanner.nextLine();
                        tracker.deleteExpenseFromDatabase(id);
                    } else {
                        System.out.println("Invalid ID.");
                        scanner.nextLine();
                    }
                    break;

                case 5:
                    System.out.println("Exiting...");
                    break;

                default:
                    System.out.println("Invalid option.");
            }

        } while (choice != 5);

        scanner.close();
    }
}
