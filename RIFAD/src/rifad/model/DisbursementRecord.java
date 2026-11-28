package rifad.model;

import java.time.LocalDate;

public class DisbursementRecord {
    private String recordId;
    private LoanApplication application;
    private double amount;
    private LocalDate approvalDate;
    private LocalDate scheduledDate;

    public DisbursementRecord(String recordId, LoanApplication application,
                              double amount, LocalDate approvalDate, LocalDate scheduledDate) {
        this.recordId = recordId;
        this.application = application;
        this.amount = amount;
        this.approvalDate = approvalDate;
        this.scheduledDate = scheduledDate;
    }

    // Read-only: getters only, no setters (a record can never be edited or deleted, UC6)
    public String getRecordId()             { return recordId; }
    public LoanApplication getApplication() { return application; }
    public double getAmount()               { return amount; }
    public LocalDate getApprovalDate()      { return approvalDate; }
    public LocalDate getScheduledDate()     { return scheduledDate; }
}
