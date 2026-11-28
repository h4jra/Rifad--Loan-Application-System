package rifad.employee;

/** Faculty member: tax, medical allowance (max 115,000/yr), pension, research allowance. */
public class Faculty extends Employee {

    private double tax;
    private double medicalAllowance;
    private double pension;
    private double researchAllowance;

    public Faculty(int empNo, String name, String address, String city,
                   double salary, String jobTitle,
                   double tax, double medicalAllowance, double pension,
                   double researchAllowance) {
        super(empNo, name, address, city, salary, jobTitle);
        this.tax = capAt(tax, Double.MAX_VALUE);
        this.medicalAllowance = capAt(medicalAllowance, MAX_MEDICAL_ALLOWANCE);
        this.pension = capAt(pension, Double.MAX_VALUE);
        this.researchAllowance = capAt(researchAllowance, Double.MAX_VALUE);
    }

    @Override
    public String getCategory() { return "Faculty"; }

    @Override
    public double calculateGrossSalary() {
        return getSalary() + medicalAllowance + researchAllowance;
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
        System.out.println("Research Allowance: " + money(researchAllowance));
    }

    @Override
    protected void displayDeductions() {
        System.out.println("Pension: " + money(pension));
        System.out.println("Tax: " + money(tax));
    }

    public double getTax() { return tax; }
    public double getResearchAllowance() { return researchAllowance; }
}
