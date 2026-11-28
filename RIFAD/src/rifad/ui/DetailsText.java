package rifad.ui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import rifad.model.Decision;
import rifad.model.DisbursementRecord;
import rifad.model.EligibilityCheckResult;
import rifad.model.LoanApplication;
import rifad.model.StateHistoryEntry;

/** Builds the text shown in the detail pop-ups (UC7, UC8, UC9, UC11, UC12). */
public class DetailsText {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    public static String date(LocalDate d) { return d == null ? "-" : d.format(DATE); }

    public static String money(double v) { return String.format("PKR %,.0f", v); }

    public static String application(LoanApplication a) {
        StringBuilder sb = new StringBuilder();
        sb.append("Application: ").append(a.getApplicationId()).append("\n");
        sb.append("Customer: ").append(a.getCustomer().getFullName()).append("\n");
        sb.append("Loan type: ").append(a.getLoanType().getName()).append("\n");
        sb.append("Requested amount: ").append(money(a.getRequestedAmount())).append("\n");
        sb.append("Submitted: ").append(date(a.getSubmissionDate())).append("\n");
        sb.append("Income at submission: ").append(money(a.getIncomeAtSubmission())).append("\n");
        sb.append("Credit score at submission: ").append(a.getCreditScoreAtSubmission()).append("\n");
        sb.append("Current state: ").append(a.getCurrentState()).append("\n");
        if (a.getNote() != null && !a.getNote().isEmpty()) {
            sb.append("Note: ").append(a.getNote()).append("\n");
        }
        sb.append("\nState history:\n");
        for (StateHistoryEntry h : a.getHistory()) {
            sb.append("  ").append(h.getChangedAt().format(DATE_TIME)).append("  ")
              .append(h.getState()).append("\n");
        }
        return sb.toString();
    }

    public static String decision(Decision d) {
        StringBuilder sb = new StringBuilder();
        sb.append("Decision: ").append(d.isApproved() ? "Approved" : "Rejected").append("\n");
        sb.append("Date: ").append(date(d.getDecisionDate())).append("\n");
        if (d.isApproved()) {
            sb.append("Approved amount: ").append(money(d.getApprovedAmount())).append("\n");
        }
        sb.append("Rule used: minimum credit score ").append(d.getMinCreditScoreUsed())
          .append(", maximum ").append(d.getMultiplierUsed()).append(" x monthly income\n");
        sb.append("Reason: ").append(d.getReasonSummary()).append("\n\nChecks:\n");
        for (EligibilityCheckResult r : d.getCheckResults()) {
            sb.append("  [").append(r.isPassed() ? "PASS" : "FAIL").append("] ")
              .append(r.getCheckName()).append(" - ").append(r.getMessage()).append("\n");
        }
        return sb.toString();
    }

    public static String record(DisbursementRecord r) {
        StringBuilder sb = new StringBuilder();
        sb.append("Disbursement: ").append(r.getRecordId()).append("\n");
        sb.append("Application: ").append(r.getApplication().getApplicationId()).append("\n");
        sb.append("Customer: ").append(r.getApplication().getCustomer().getFullName()).append("\n");
        sb.append("Loan type: ").append(r.getApplication().getLoanType().getName()).append("\n");
        sb.append("Amount: ").append(money(r.getAmount())).append("\n");
        sb.append("Approval date: ").append(date(r.getApprovalDate())).append("\n");
        sb.append("Scheduled disbursement date: ").append(date(r.getScheduledDate())).append("\n");
        return sb.toString();
    }
}
