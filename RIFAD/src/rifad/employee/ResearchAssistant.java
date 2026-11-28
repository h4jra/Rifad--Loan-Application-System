package rifad.employee;

/** Research Assistant: research fund and overtime. No tax, medical allowance or pension. */
public class ResearchAssistant extends Employee {

    private double researchFund;
    private double overtime;

    public ResearchAssistant(int empNo, String name, String address, String city,
                             double salary, String jobTitle,
                             double researchFund, double overtime) {
        super(empNo, name, address, city, salary, jobTitle);
        this.researchFund = capAt(researchFund, Double.MAX_VALUE);
        this.overtime = capAt(overtime, Double.MAX_VALUE);
    }

    @Override
    public String getCategory() { return "Research Assistant"; }

    @Override
    public double calculateGrossSalary() {
        return getSalary() + researchFund + overtime;
    }

    // calculateNetSalary(), getMedicalAllowance() and getPension() are NOT overridden:
    // the defaults inherited from Employee are correct for this category.

    @Override
    protected void displayAllowances() {
        System.out.println("Research Fund: " + money(researchFund));
        System.out.println("Overtime: " + money(overtime));
    }

    public double getResearchFund() { return researchFund; }
    public double getOvertime() { return overtime; }
}
