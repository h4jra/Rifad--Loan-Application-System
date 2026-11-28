package rifad.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DisbursementLog {
    // Newest record is kept first, so every list shown on screen is newest first (UC12)
    private List<DisbursementRecord> records = new ArrayList<DisbursementRecord>();
    private int nextNumber = 1;

    // Returns null when the application is not Approved or already has a record (UC6)
    public DisbursementRecord schedule(LoanApplication application) {
        if (!application.getCurrentState().equals("Approved")) {
            System.out.println("[LOG] Disbursement refused: " + application.getApplicationId()
                    + " is " + application.getCurrentState());
            return null;
        }
        if (application.getDisbursementRecord() != null) {
            System.out.println("[LOG] Warning: " + application.getApplicationId()
                    + " already has a disbursement record");
            return null;
        }
        Decision decision = application.getDecision();
        LocalDate approvalDate = decision.getDecisionDate();
        String id = String.format("DSB-%04d", nextNumber);
        nextNumber++;

        DisbursementRecord record = new DisbursementRecord(id, application,
                decision.getApprovedAmount(), approvalDate, calculateScheduledDate(approvalDate));
        records.add(0, record);
        return record;
    }

    /** Puts records loaded from storage into memory (newest first) and continues the numbering. */
    public void restore(List<DisbursementRecord> stored) {
        List<DisbursementRecord> sorted = new ArrayList<DisbursementRecord>(stored);
        // insertion sort by record id (oldest first)
        for (int i = 1; i < sorted.size(); i++) {
            DisbursementRecord key = sorted.get(i);
            int j = i - 1;
            while (j >= 0 && sorted.get(j).getRecordId().compareTo(key.getRecordId()) > 0) {
                sorted.set(j + 1, sorted.get(j));
                j--;
            }
            sorted.set(j + 1, key);
        }
        for (DisbursementRecord r : sorted) {
            records.add(0, r);
            nextNumber = Math.max(nextNumber, Integer.parseInt(r.getRecordId().substring(4)) + 1);
        }
    }

    // 3 working days after the approval date; Saturday and Sunday are skipped (UC6)
    public LocalDate calculateScheduledDate(LocalDate approvalDate) {
        LocalDate date = approvalDate;
        int workingDaysAdded = 0;
        while (workingDaysAdded < 3) {
            date = date.plusDays(1);
            DayOfWeek day = date.getDayOfWeek();
            if (day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY) {
                workingDaysAdded++;
            }
        }
        return date;
    }

    public List<DisbursementRecord> findByCustomer(String customerId) {
        List<DisbursementRecord> result = new ArrayList<DisbursementRecord>();
        for (DisbursementRecord r : records) {
            if (r.getApplication().getCustomer().getUserId().equals(customerId)) {
                result.add(r);
            }
        }
        return result;
    }

    public DisbursementRecord findById(String recordId) {
        for (DisbursementRecord r : records) {
            if (r.getRecordId().equals(recordId)) {
                return r;
            }
        }
        return null;
    }

    public List<DisbursementRecord> findAll() {
        return new ArrayList<DisbursementRecord>(records);
    }

    public List<DisbursementRecord> findByDateRange(LocalDate startDate, LocalDate endDate) {
        List<DisbursementRecord> result = new ArrayList<DisbursementRecord>();
        for (DisbursementRecord r : records) {
            LocalDate d = r.getScheduledDate();
            if (!d.isBefore(startDate) && !d.isAfter(endDate)) {   // both ends included
                result.add(r);
            }
        }
        return result;
    }

    public double calculateTotal(List<DisbursementRecord> list) {
        double total = 0;
        for (DisbursementRecord r : list) {
            total = total + r.getAmount();
        }
        return total;
    }
}
