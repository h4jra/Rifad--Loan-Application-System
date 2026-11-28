package rifad.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import rifad.state.ApplicationState;
import rifad.state.SubmittedState;

public class LoanApplication {
    private String applicationId;
    private double requestedAmount;
    private LocalDate submissionDate;
    private double incomeAtSubmission;        // snapshot of the customer's income
    private int creditScoreAtSubmission;      // snapshot of the customer's score

    private Customer customer;
    private LoanType loanType;
    private ApplicationState currentState;
    private List<StateHistoryEntry> history = new ArrayList<StateHistoryEntry>();
    private Decision decision;                     // 0..1
    private DisbursementRecord disbursementRecord; // 0..1
    private String note;                           // e.g. "No rule configured" (UC5 1a)

    public LoanApplication(String applicationId, Customer customer,
                           LoanType loanType, double requestedAmount) {
        this.applicationId = applicationId;
        this.customer = customer;
        this.loanType = loanType;
        this.requestedAmount = requestedAmount;
        this.submissionDate = LocalDate.now();
        this.incomeAtSubmission = customer.getMonthlyIncome();
        this.creditScoreAtSubmission = customer.getCreditScore();
        this.currentState = new SubmittedState();
        history.add(new StateHistoryEntry(currentState.getName()));   // Creator: StateHistoryEntry
    }

    /** Re-creates a stored application exactly as it was saved (state, history and decision included). */
    public static LoanApplication restore(String applicationId, Customer customer, LoanType loanType,
            double requestedAmount, LocalDate submissionDate, double income, int creditScore,
            ApplicationState state, List<StateHistoryEntry> history, Decision decision, String note) {
        LoanApplication a = new LoanApplication(applicationId, customer, loanType, requestedAmount);
        a.submissionDate = submissionDate;
        a.incomeAtSubmission = income;
        a.creditScoreAtSubmission = creditScore;
        a.currentState = state;
        a.history = history;
        a.decision = decision;
        a.note = note;
        return a;
    }

    // These four just pass the call to the current state object
    public void startReview()                       { currentState.startReview(this); }
    public void approve(Decision decision)          { currentState.approve(this, decision); }
    public void reject(Decision decision)           { currentState.reject(this, decision); }
    public void disburse(DisbursementRecord record) { currentState.disburse(this, record); }

    public void changeState(ApplicationState newState) {
        this.currentState = newState;
        history.add(new StateHistoryEntry(newState.getName()));
    }

    public String getCurrentState() { return currentState.getName(); }

    // Called by the state classes, so they must be public
    public void setDecision(Decision decision)                   { this.decision = decision; }
    public void setDisbursementRecord(DisbursementRecord record) { this.disbursementRecord = record; }
    public void setNote(String note)                             { this.note = note; }

    public String getApplicationId()        { return applicationId; }
    public double getRequestedAmount()      { return requestedAmount; }
    public LocalDate getSubmissionDate()    { return submissionDate; }
    public double getIncomeAtSubmission()   { return incomeAtSubmission; }
    public int getCreditScoreAtSubmission() { return creditScoreAtSubmission; }
    public Customer getCustomer()           { return customer; }
    public LoanType getLoanType()           { return loanType; }
    public List<StateHistoryEntry> getHistory() { return history; }
    public Decision getDecision()           { return decision; }
    public DisbursementRecord getDisbursementRecord() { return disbursementRecord; }
    public String getNote()                 { return note; }
}
