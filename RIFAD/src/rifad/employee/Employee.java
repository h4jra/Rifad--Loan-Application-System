package rifad.employee;

/**
 * Abstract base class for every employee category.
 * Holds the attributes common to all employees and defines the
 * operations that each category must implement (override) itself.
 */
public abstract class Employee {

    /** Maximum medical allowance per year (applies to Faculty and Staff). */
    public static final double MAX_MEDICAL_ALLOWANCE = 115_000;

    private final int empNo;
    private String name;
    private String address;
    private String city;
    private double salary;
    private String jobTitle;

    protected Employee(int empNo, String name, String address, String city,
                       double salary, String jobTitle) {
        if (salary < 0) {
            throw new IllegalArgumentException("Salary cannot be negative");
        }
        this.empNo = empNo;
        this.name = name;
        this.address = address;
        this.city = city;
        this.salary = salary;
        this.jobTitle = jobTitle;
    }

    // ---------- operations every subclass MUST override ----------

    /** Category label, e.g. "Faculty". */
    public abstract String getCategory();

    /** Gross salary = salary + the allowances/benefits of the category. */
    public abstract double calculateGrossSalary();

    // ---------- operations subclasses MAY override (default behaviour here) ----------

    /** Default: no deductions, so net equals gross. Faculty and Staff override this. */
    public double calculateNetSalary() {
        return calculateGrossSalary();
    }

    /** Default: no medical allowance. Faculty and Staff override this. */
    public double getMedicalAllowance() {
        return 0;
    }

    /** Default: no pension. Faculty and Staff override this. */
    public double getPension() {
        return 0;
    }

    // ---------- template method: fixed layout, variable parts overridden ----------

    /**
     * Prints the employee report. The layout is fixed here (final), while the
     * category-specific lines come from the overridden hook methods below.
     */
    public final void display() {
        System.out.println("Employee name: " + name);
        System.out.println("Job Title: " + jobTitle);
        System.out.println("Salary: " + money(salary));
        displayAllowances();                 // overridden by each category
        System.out.println("Gross Salary: " + money(calculateGrossSalary()));
        System.out.println("Net Salary: " + money(calculateNetSalary()));
        displayDeductions();                 // overridden by Faculty and Staff
        System.out.println("------------------------------------");
    }

    protected void displayAllowances() { }

    protected void displayDeductions() { }

    // ---------- helpers ----------

    protected static String money(double value) {
        return String.format("%,.0f", value);
    }

    /** Rejects negative values and limits the value to the given maximum. */
    protected static double capAt(double value, double max) {
        if (value < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        return Math.min(value, max);
    }

    // ---------- getters / setters ----------

    public int getEmpNo() { return empNo; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public double getSalary() { return salary; }
    public void setSalary(double salary) {
        if (salary < 0) throw new IllegalArgumentException("Salary cannot be negative");
        this.salary = salary;
    }

    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }

    @Override
    public String toString() {
        return getCategory() + " #" + empNo + " " + name;
    }
}
