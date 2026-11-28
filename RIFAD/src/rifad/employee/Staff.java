package rifad.employee;

/** Staff member: tax, medical allowance (max 115,000/yr), pension, bonus (max 40,000/yr). */
public class Staff extends Employee {

    /** Maximum bonus per year. */
    public static final double MAX_BONUS = 40_000;

    private double tax;
    private double medicalAllowance;
    private double pension;
    private double bonus;

    public Staff(int empNo, String name, String address, String city,
                 double salary, String jobTitle,
                 double tax, double medicalAllowance, double pension, double bonus) {
        super(empNo, name, address, city, salary, jobTitle);
        this.tax = capAt(tax, Double.MAX_VALUE);
        this.medicalAllowance = capAt(medicalAllowance, MAX_MEDICAL_ALLOWANCE);
        this.pension = capAt(pension, Double.MAX_VALUE);
        this.bonus = capAt(bonus, MAX_BONUS);
    }

    @Override
    public String getCategory() { return "Staff"; }

    @Override
    public double calculateGrossSalary() {
        return getSalary() + medicalAllowance + bonus;
    }

    @Override
    public double calculateNetSalary() {
        return calculateGrossSalary() - tax - pension;
    }

    @Override
    public double getMedicalAllowance() { return medicalAllowance; }

    @Override
    public double getPension() { return pension; }

    @Override
    protected void displayAllowances() {
        System.out.println("Medical Allowance: " + money(medicalAllowance));
        System.out.println("Bonus: " + money(bonus));
    }

    @Override
    protected void displayDeductions() {
        System.out.println("Pension: " + money(pension));
        System.out.println("Tax: " + money(tax));
    }

    public double getTax() { return tax; }
    public double getBonus() { return bonus; }
}
