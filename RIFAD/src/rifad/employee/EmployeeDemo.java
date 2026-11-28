package rifad.employee;

import java.util.Scanner;

/** Console entry point: enter employees by hand or load the sample data. */
public class EmployeeDemo {

    private static final Scanner in = new Scanner(System.in);

    public static void main(String[] args) {
        EmployeeService service = new EmployeeService();
        int choice;
        do {
            System.out.println("\n=== RIFAD Employee Payroll ===");
            System.out.println("1. Add Faculty");
            System.out.println("2. Add Staff");
            System.out.println("3. Add Research Assistant");
            System.out.println("4. Load sample data (2 Faculty, 2 Staff, 3 Research Assistants)");
            System.out.println("5. Display all employees");
            System.out.println("0. Exit");
            choice = readInt("Choice: ");
            try {
                switch (choice) {
                    case 1: service.addEmployee(readFaculty()); break;
                    case 2: service.addEmployee(readStaff()); break;
                    case 3: service.addEmployee(readResearchAssistant()); break;
                    case 4: loadSample(service); System.out.println("Sample data loaded."); break;
                    case 5:
                        if (service.isEmpty()) System.out.println("No employees yet.");
                        else {
                            service.displayAll();
                            System.out.printf("Total net payroll: %,.0f%n", service.totalNetPayroll());
                        }
                        break;
                    case 0: break;
                    default: System.out.println("Invalid choice.");
                }
            } catch (IllegalArgumentException ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        } while (choice != 0);
    }

    // ---------- input ----------

    private static Faculty readFaculty() {
        int no = readInt("Employee no: ");
        String name = readLine("Name: ");
        String address = readLine("Address: ");
        String city = readLine("City: ");
        String title = readLine("Job title: ");
        double salary = readDouble("Salary: ");
        double tax = readDouble("Tax: ");
        double med = readDouble("Medical allowance (max 115,000): ");
        double pension = readDouble("Pension: ");
        double research = readDouble("Research allowance: ");
        return new Faculty(no, name, address, city, salary, title, tax, med, pension, research);
    }

    private static Staff readStaff() {
        int no = readInt("Employee no: ");
        String name = readLine("Name: ");
        String address = readLine("Address: ");
        String city = readLine("City: ");
        String title = readLine("Job title: ");
        double salary = readDouble("Salary: ");
        double tax = readDouble("Tax: ");
        double med = readDouble("Medical allowance (max 115,000): ");
        double pension = readDouble("Pension: ");
        double bonus = readDouble("Bonus (max 40,000): ");
        return new Staff(no, name, address, city, salary, title, tax, med, pension, bonus);
    }

    private static ResearchAssistant readResearchAssistant() {
        int no = readInt("Employee no: ");
        String name = readLine("Name: ");
        String address = readLine("Address: ");
        String city = readLine("City: ");
        String title = readLine("Job title: ");
        double salary = readDouble("Salary: ");
        double fund = readDouble("Research fund: ");
        double overtime = readDouble("Overtime: ");
        return new ResearchAssistant(no, name, address, city, salary, title, fund, overtime);
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return in.nextLine().trim();
    }

    private static int readInt(String prompt) {
        while (true) {
            try { return Integer.parseInt(readLine(prompt)); }
            catch (NumberFormatException e) { System.out.println("Enter a whole number."); }
        }
    }

    private static double readDouble(String prompt) {
        while (true) {
            try { return Double.parseDouble(readLine(prompt).replace(",", "")); }
            catch (NumberFormatException e) { System.out.println("Enter a number."); }
        }
    }

    // ---------- sample data ----------

    private static void loadSample(EmployeeService s) {
        s.addEmployee(new Faculty(1, "Umar Ali", "House 12, Street 4", "Rawalpindi", 450_000,
                "Professor", 40_000, 95_000, 10_000, 30_000));
        s.addEmployee(new Faculty(2, "Muhammad Ahmad", "Flat 5, Block C", "Islamabad", 380_000,
                "Associate Professor", 30_000, 130_000, 8_000, 25_000)); // 130,000 is capped to 115,000
        s.addEmployee(new Staff(3, "Sara Khan", "House 8, Street 9", "Lahore", 120_000,
                "Accountant", 8_000, 60_000, 5_000, 50_000));            // 50,000 bonus is capped to 40,000
        s.addEmployee(new Staff(4, "Bilal Hussain", "House 3, Sector F", "Islamabad", 95_000,
                "Office Manager", 5_000, 40_000, 4_000, 20_000));
        s.addEmployee(new ResearchAssistant(5, "Ayesha Noor", "Hostel 2", "Rawalpindi", 70_000,
                "Junior RA", 25_000, 10_000));
        s.addEmployee(new ResearchAssistant(6, "Hamza Tariq", "House 21, Street 2", "Islamabad",
                75_000, "Senior RA", 30_000, 15_000));
        s.addEmployee(new ResearchAssistant(7, "Zainab Fatima", "Flat 9, Block A", "Lahore",
                65_000, "Lab RA", 20_000, 5_000));
    }
}
