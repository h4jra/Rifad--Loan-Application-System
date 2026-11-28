package rifad.persistence;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import rifad.model.Admin;
import rifad.model.Customer;
import rifad.model.Decision;
import rifad.model.DisbursementRecord;
import rifad.model.EligibilityCheckResult;
import rifad.model.LoanApplication;
import rifad.model.LoanType;
import rifad.model.StateHistoryEntry;
import rifad.model.User;
import rifad.state.ApplicationStates;

/** Converts model objects to rows (column-name -> value) and back. Shared by every handler. */
final class RecordMapper {
    private RecordMapper() { }

    // ---------- value helpers (a stored value may be a String, Long, Double or BigDecimal)

    static String str(Object o)               { return o == null ? null : o.toString(); }

    static double dbl(Object o) {
        if (o == null) return 0;
        if (o instanceof Number) return ((Number) o).doubleValue();
        return Double.parseDouble(o.toString().trim());
    }

    static int integer(Object o) { return (int) Math.round(dbl(o)); }

    // ---------- users

    static Map<String, Object> userRow(User user) { return user.toRecord(); }

    static User userFromRow(Map<String, Object> r) {
        String role = str(r.get("role"));
        if ("Admin".equals(role)) {
            return new Admin(str(r.get("user_id")), str(r.get("full_name")), str(r.get("email")),
                    str(r.get("password_hash")), true);
        }
        return new Customer(str(r.get("user_id")), str(r.get("full_name")), str(r.get("email")),
                str(r.get("password_hash")), str(r.get("cnic")), str(r.get("phone")),
                dbl(r.get("monthly_income")), integer(r.get("credit_score")), true);
    }

    // ---------- applications

    static Map<String, Object> applicationRow(LoanApplication a) {
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        r.put("application_id", a.getApplicationId());
        r.put("customer_id", a.getCustomer().getUserId());
        r.put("loan_type", a.getLoanType().getName());
        r.put("requested_amount", a.getRequestedAmount());
        r.put("submission_date", a.getSubmissionDate().toString());
        r.put("income_snapshot", a.getIncomeAtSubmission());
        r.put("score_snapshot", a.getCreditScoreAtSubmission());
        r.put("state", a.getCurrentState());
        r.put("note", a.getNote());
        Decision d = a.getDecision();
        if (d != null) {
            r.put("approved", d.isApproved() ? 1 : 0);
            r.put("decision_date", d.getDecisionDate().toString());
            r.put("approved_amount", d.getApprovedAmount());
            r.put("min_score_used", d.getMinCreditScoreUsed());
            r.put("multiplier_used", d.getMultiplierUsed());
            r.put("reason", d.getReasonSummary());
        }
        return r;
    }

    static List<Map<String, Object>> historyRows(LoanApplication a) {
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        int seq = 1;
        for (StateHistoryEntry e : a.getHistory()) {
            Map<String, Object> r = new LinkedHashMap<String, Object>();
            r.put("entry_id", a.getApplicationId() + "-" + seq);
            r.put("application_id", a.getApplicationId());
            r.put("seq", seq);
            r.put("state", e.getState());
            r.put("changed_at", e.getChangedAt().toString());
            rows.add(r);
            seq++;
        }
        return rows;
    }

    static List<Map<String, Object>> checkRows(LoanApplication a) {
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        if (a.getDecision() == null) return rows;
        int seq = 1;
        for (EligibilityCheckResult c : a.getDecision().getCheckResults()) {
            Map<String, Object> r = new LinkedHashMap<String, Object>();
            r.put("check_id", a.getApplicationId() + "-" + seq);
            r.put("application_id", a.getApplicationId());
            r.put("seq", seq);
            r.put("check_name", c.getCheckName());
            r.put("required_value", c.getRequiredValue());
            r.put("customer_value", c.getCustomerValue());
            r.put("passed", c.isPassed() ? 1 : 0);
            r.put("message", c.getMessage());
            rows.add(r);
            seq++;
        }
        return rows;
    }

    /** null when the application has no disbursement record. */
    static Map<String, Object> disbursementRow(LoanApplication a) {
        DisbursementRecord d = a.getDisbursementRecord();
        if (d == null) return null;
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        r.put("record_id", d.getRecordId());
        r.put("application_id", a.getApplicationId());
        r.put("amount", d.getAmount());
        r.put("approval_date", d.getApprovalDate().toString());
        r.put("scheduled_date", d.getScheduledDate().toString());
        return r;
    }

    static LoanApplication applicationFromRows(Map<String, Object> r, Customer customer,
            List<Map<String, Object>> historyRows, List<Map<String, Object>> checkRows, Map<String, Object> disb) {
        List<Map<String, Object>> hist = new ArrayList<Map<String, Object>>(historyRows);
        hist.sort((x, y) -> Integer.compare(integer(x.get("seq")), integer(y.get("seq"))));
        List<StateHistoryEntry> history = new ArrayList<StateHistoryEntry>();
        for (Map<String, Object> h : hist) {
            history.add(new StateHistoryEntry(str(h.get("state")), LocalDateTime.parse(str(h.get("changed_at")))));
        }

        Decision decision = null;
        if (r.get("approved") != null) {
            decision = new Decision(integer(r.get("approved")) == 1, dbl(r.get("approved_amount")),
                    integer(r.get("min_score_used")), dbl(r.get("multiplier_used")), str(r.get("reason")),
                    LocalDate.parse(str(r.get("decision_date"))));
            List<Map<String, Object>> checks = new ArrayList<Map<String, Object>>(checkRows);
            checks.sort((x, y) -> Integer.compare(integer(x.get("seq")), integer(y.get("seq"))));
            for (Map<String, Object> c : checks) {
                decision.addCheckResult(new EligibilityCheckResult(str(c.get("check_name")),
                        dbl(c.get("required_value")), dbl(c.get("customer_value")),
                        integer(c.get("passed")) == 1, str(c.get("message"))));
            }
        }

        LoanApplication app = LoanApplication.restore(str(r.get("application_id")), customer,
                new LoanType(str(r.get("loan_type"))), dbl(r.get("requested_amount")),
                LocalDate.parse(str(r.get("submission_date"))), dbl(r.get("income_snapshot")),
                integer(r.get("score_snapshot")), ApplicationStates.fromName(str(r.get("state"))),
                history, decision, str(r.get("note")));
        if (disb != null) {
            app.setDisbursementRecord(new DisbursementRecord(str(disb.get("record_id")), app,
                    dbl(disb.get("amount")), LocalDate.parse(str(disb.get("approval_date"))),
                    LocalDate.parse(str(disb.get("scheduled_date")))));
        }
        return app;
    }

    // ---------- grouping child rows by application_id

    static Map<String, List<Map<String, Object>>> groupByApplication(List<Map<String, Object>> rows) {
        Map<String, List<Map<String, Object>>> map = new LinkedHashMap<String, List<Map<String, Object>>>();
        for (Map<String, Object> r : rows) {
            String id = str(r.get("application_id"));
            List<Map<String, Object>> list = map.get(id);
            if (list == null) { list = new ArrayList<Map<String, Object>>(); map.put(id, list); }
            list.add(r);
        }
        return map;
    }
}
