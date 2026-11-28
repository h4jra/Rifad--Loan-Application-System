package rifad.state;

import rifad.model.DisbursementRecord;
import rifad.model.LoanApplication;

public class ApprovedState extends AbstractApplicationState {

    @Override
    public String getName() { return "Approved"; }

    @Override
    public void disburse(LoanApplication app, DisbursementRecord record) {
        app.setDisbursementRecord(record);
        app.changeState(new DisbursedState());
    }
}
