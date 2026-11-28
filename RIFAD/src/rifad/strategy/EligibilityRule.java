package rifad.strategy;

import rifad.model.Decision;
import rifad.model.EligibilityCheckResult;
import rifad.model.LoanApplication;
import rifad.model.LoanType;

public abstract class EligibilityRule implements EligibilityStrategy {
    private LoanType loanType;
    private int minCreditScore;
    private double maxAmountMultiplier;     // max loan = monthly income x multiplier

    public EligibilityRule(LoanType loanType, int minCreditScore, double maxAmountMultiplier) {
        this.loanType = loanType;
        this.minCreditScore = minCreditScore;
        this.maxAmountMultiplier = maxAmountMultiplier;
    }

    @Override
    public Decision evaluate(LoanApplication app) {
        int score = app.getCreditScoreAtSubmission();
        double income = app.getIncomeAtSubmission();
        double amount = app.getRequestedAmount();
        double maxAmount = getMaxAmountFor(income);

        String typeName = loanType.getName();
        String article = "AEIOU".indexOf(Character.toUpperCase(typeName.charAt(0))) >= 0 ? "an" : "a";

        // Check 1: credit score (UC5 step 2)
        boolean scoreOk = meetsCreditScore(score);
        EligibilityCheckResult scoreCheck = new EligibilityCheckResult(
                "Credit score", minCreditScore, score, scoreOk,
                scoreOk ? "Your credit score meets the minimum"
                        : "Your credit score of " + score + " is below the minimum of "
                          + minCreditScore + " for " + article + " " + typeName.toLowerCase() + " loan");

        // Check 2: requested amount against income (UC5 step 3)
        boolean amountOk = amount <= maxAmount;
        EligibilityCheckResult amountCheck = new EligibilityCheckResult(
                "Loan amount", maxAmount, amount, amountOk,
                amountOk ? "The requested amount is within the allowed maximum"
                         : "Requested amount exceeds the maximum of PKR "
                           + String.format("%,.0f", maxAmount));

        boolean approved = scoreOk && amountOk;

        String reason;
        if (approved) {
            reason = "All eligibility criteria met";
        } else {
            reason = "";
            if (!scoreOk)  reason = reason + scoreCheck.getMessage() + ". ";
            if (!amountOk) reason = reason + amountCheck.getMessage() + ".";
        }

        // Creator: the rule creates the Decision and its check results.
        // The rule values are copied in as a snapshot, so later rule edits never change this decision.
        Decision decision = new Decision(approved, approved ? amount : 0,
                                         minCreditScore, maxAmountMultiplier, reason.trim());
        decision.addCheckResult(scoreCheck);
        decision.addCheckResult(amountCheck);
        return decision;
    }

    @Override
    public void updateParameters(int minCreditScore, double maxAmountMultiplier) {
        this.minCreditScore = minCreditScore;
        this.maxAmountMultiplier = maxAmountMultiplier;
    }

    // Information Expert: the rule knows its own limits
    public double getMaxAmountFor(double monthlyIncome) {
        return monthlyIncome * maxAmountMultiplier;
    }

    public boolean meetsCreditScore(int creditScore) {
        return creditScore >= minCreditScore;
    }

    public LoanType getLoanType()           { return loanType; }
    public int getMinCreditScore()          { return minCreditScore; }
    public double getMaxAmountMultiplier()  { return maxAmountMultiplier; }
}
