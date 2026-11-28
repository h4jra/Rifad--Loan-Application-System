package rifad.controller;

import java.util.List;

import rifad.model.LoanType;
import rifad.service.EligibilityService;
import rifad.strategy.EligibilityRule;

public class EligibilityRuleController {
    private EligibilityService eligibilityService;

    public EligibilityRuleController(EligibilityService eligibilityService) {
        this.eligibilityService = eligibilityService;
    }

    public List<EligibilityRule> openEligibilityRules() {
        return eligibilityService.getAllRules();
    }

    public void updateRule(String loanType, int minCreditScore, double maxAmountMultiplier) {
        if (!Validator.isValidCreditScore(minCreditScore) || maxAmountMultiplier <= 0
                || Double.isNaN(maxAmountMultiplier) || Double.isInfinite(maxAmountMultiplier)) {
            throw new IllegalArgumentException("Please enter valid rule values");
        }
        eligibilityService.updateRule(new LoanType(loanType), minCreditScore, maxAmountMultiplier);
    }
}
