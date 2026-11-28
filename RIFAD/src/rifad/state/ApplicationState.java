package rifad.state;

import rifad.model.Decision;
import rifad.model.DisbursementRecord;
import rifad.model.LoanApplication;

/** State pattern: the interface every state of a loan application implements (all operations abstract). */
public interface ApplicationState {

    String getName();

    void startReview(LoanApplication app);

    void approve(LoanApplication app, Decision decision);

    void reject(LoanApplication app, Decision decision);

    void disburse(LoanApplication app, DisbursementRecord record);
}
