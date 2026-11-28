package rifad.model;

public class EligibilityCheckResult {
    private String checkName;
    private double requiredValue;
    private double customerValue;
    private boolean passed;
    private String message;

    public EligibilityCheckResult(String checkName, double requiredValue,
                                  double customerValue, boolean passed, String message) {
        this.checkName = checkName;
        this.requiredValue = requiredValue;
        this.customerValue = customerValue;
        this.passed = passed;
        this.message = message;
    }

    public String getCheckName()     { return checkName; }
    public double getRequiredValue() { return requiredValue; }
    public double getCustomerValue() { return customerValue; }
    public boolean isPassed()        { return passed; }
    public String getMessage()       { return message; }
}
