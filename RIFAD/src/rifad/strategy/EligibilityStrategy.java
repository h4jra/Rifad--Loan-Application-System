package rifad.strategy;

import rifad.model.Decision;
import rifad.model.LoanApplication;

public interface EligibilityStrategy {

    Decision evaluate(LoanApplication application);

    void updateParameters(int minCreditScore, double maxAmountMultiplier);
}
