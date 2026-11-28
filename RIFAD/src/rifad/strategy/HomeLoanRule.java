package rifad.strategy;

import rifad.model.LoanType;

public class HomeLoanRule extends EligibilityRule {

    public HomeLoanRule() {
        super(new LoanType("Home"), 720, 60);
    }
}
