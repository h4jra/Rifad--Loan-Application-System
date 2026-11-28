package rifad.strategy;

import rifad.model.LoanType;

public class AutoLoanRule extends EligibilityRule {

    public AutoLoanRule() {
        super(new LoanType("Auto"), 650, 30);
    }
}
