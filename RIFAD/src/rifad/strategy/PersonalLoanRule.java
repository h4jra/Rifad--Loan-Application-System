package rifad.strategy;

import rifad.model.LoanType;

public class PersonalLoanRule extends EligibilityRule {

    public PersonalLoanRule() {
        super(new LoanType("Personal"), 700, 10);
    }
}
