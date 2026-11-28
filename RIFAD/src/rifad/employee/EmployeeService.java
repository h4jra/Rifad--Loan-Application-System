package rifad.employee;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps all employees in one in-memory list (same approach as the rest of RIFAD).
 * The list is typed as Employee, so every method here works on all categories
 * through polymorphism, with no instanceof checks.
 */
public class EmployeeService {

    private final List<Employee> employees = new ArrayList<Employee>();

    public void addEmployee(Employee e) {
        for (Employee existing : employees) {
            if (existing.getEmpNo() == e.getEmpNo()) {
                throw new IllegalArgumentException("Employee number " + e.getEmpNo()
                        + " already exists");
            }
        }
        employees.add(e);
    }

    public List<Employee> getAll() {
        return Collections.unmodifiableList(employees);
    }

    public boolean isEmpty() { return employees.isEmpty(); }

    /** Prints every employee, grouped by category. */
    public void displayAll() {
        Map<String, List<Employee>> byCategory = new LinkedHashMap<String, List<Employee>>();
        for (Employee e : employees) {
            List<Employee> group = byCategory.get(e.getCategory());
            if (group == null) {
                group = new ArrayList<Employee>();
                byCategory.put(e.getCategory(), group);
            }
            group.add(e);
        }
        for (Map.Entry<String, List<Employee>> group : byCategory.entrySet()) {
            System.out.println("Category: " + group.getKey());
            for (Employee e : group.getValue()) {
                e.display();            // dynamic dispatch: runs the subclass version
            }
            System.out.println();
        }
    }

    /** Total net pay of all employees; each call is resolved at run time. */
    public double totalNetPayroll() {
        double total = 0;
        for (Employee e : employees) {
            total += e.calculateNetSalary();
        }
        return total;
    }
}
