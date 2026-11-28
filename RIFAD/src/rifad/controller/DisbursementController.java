package rifad.controller;

import java.time.LocalDate;
import java.util.List;

import rifad.model.DisbursementLog;
import rifad.model.DisbursementRecord;
import rifad.model.LoanApplication;
import rifad.repository.ApplicationRepository;

public class DisbursementController {
    private DisbursementLog disbursementLog;
    private ApplicationRepository applicationRepository;

    public DisbursementController(DisbursementLog disbursementLog,
                                  ApplicationRepository applicationRepository) {
        this.disbursementLog = disbursementLog;
        this.applicationRepository = applicationRepository;
    }

    // UC6: returns null when the application is not Approved or already disbursed
    public DisbursementRecord scheduleDisbursement(String applicationId) {
        LoanApplication app = applicationRepository.findById(applicationId);
        DisbursementRecord record = disbursementLog.schedule(app);
        if (record != null) {
            app.disburse(record);
            applicationRepository.update(app);
        }
        return record;
    }

    public List<DisbursementRecord> openMyDisbursements(String customerId) {
        return disbursementLog.findByCustomer(customerId);
    }

    public DisbursementRecord selectDisbursement(String recordId) {
        return disbursementLog.findById(recordId);
    }

    public List<DisbursementRecord> openDisbursementLog() {
        return disbursementLog.findAll();
    }

    public List<DisbursementRecord> filterLog(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date cannot be before start date");
        }
        return disbursementLog.findByDateRange(startDate, endDate);
    }

    public double calculateTotal(List<DisbursementRecord> records) {
        return disbursementLog.calculateTotal(records);
    }

    // Shown before applying: 3 working days after an approval made today
    public LocalDate estimateDisbursementDate() {
        return disbursementLog.calculateScheduledDate(LocalDate.now());
    }
}
