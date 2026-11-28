package rifad.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Decision {
    private boolean approved;
    private LocalDate decisionDate;
    private double approvedAmount;
    private int minCreditScoreUsed;      // snapshot, so later rule edits never change this
    private double multiplierUsed;       // snapshot
    private String reasonSummary;
    private List<EligibilityCheckResult> checkResults = new ArrayList<EligibilityCheckResult>();

    public Decision(boolean approved, double approvedAmount, int minCreditScoreUsed,
                    double multiplierUsed, String reasonSummary) {
        this.approved = approved;
        this.decisionDate = LocalDate.now();
        this.approvedAmount = approvedAmount;
        this.minCreditScoreUsed = minCreditScoreUsed;
        this.multiplierUsed = multiplierUsed;
        this.reasonSummary = reasonSummary;
    }

    /** Re-creates a stored decision with its original date. */
    public Decision(boolean approved, double approvedAmount, int minCreditScoreUsed,
                    double multiplierUsed, String reasonSummary, LocalDate decisionDate) {
        this(approved, approvedAmount, minCreditScoreUsed, multiplierUsed, reasonSummary);
        this.decisionDate = decisionDate;
    }

    public void addCheckResult(EligibilityCheckResult r) { checkResults.add(r); }

    public boolean isApproved()                    { return approved; }
    public LocalDate getDecisionDate()             { return decisionDate; }
    public double getApprovedAmount()              { return approvedAmount; }
    public int getMinCreditScoreUsed()             { return minCreditScoreUsed; }
    public double getMultiplierUsed()              { return multiplierUsed; }
    public String getReasonSummary()               { return reasonSummary; }
    public List<EligibilityCheckResult> getCheckResults() { return checkResults; }
}
