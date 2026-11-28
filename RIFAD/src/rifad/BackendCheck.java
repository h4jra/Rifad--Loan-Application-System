package rifad;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import rifad.controller.*;
import rifad.model.*;
import rifad.persistence.*;
import rifad.repository.*;
import rifad.service.EligibilityService;

/** Console test: runs the main use-case scenarios without the GUI and prints PASS/FAIL. */
public class BackendCheck {
    static int passed = 0, failed = 0;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (ok) passed++; else failed++;
    }

    static String errorOf(Runnable r) {
        try { r.run(); return null; }
        catch (RuntimeException e) { return e.getMessage(); }
    }

    public static void main(String[] args) {
        UserRepository users = new UserRepository();
        ApplicationRepository apps = new ApplicationRepository();
        EligibilityService service = new EligibilityService();
        DisbursementLog log = new DisbursementLog();
        AuthController auth = new AuthController(users);
        ProfileController profile = new ProfileController(users);
        LoanApplicationController loans = new LoanApplicationController(apps, users, service, log);
        DisbursementController disb = new DisbursementController(log, apps);
        EligibilityRuleController rules = new EligibilityRuleController(service);

        // UC1
        final Customer c = auth.submitRegistration("Ali Raza", "35202-1234567-1", "ali@mail.com",
                "03001234567", "Pass1234", 100000, 720);
        check("UC1 register gives CUS-0001", c.getUserId().equals("CUS-0001"));
        check("UC1 duplicate email refused", "An account with these details already exists"
                .equals(errorOf(() -> auth.submitRegistration("X Y", "35202-7654321-1", "ali@mail.com",
                        "03001234568", "Pass1234", 5000, 700))));
        check("UC1 weak password refused", errorOf(() -> auth.submitRegistration("X Y",
                "35202-7654321-1", "x@mail.com", "03001234568", "abc", 5000, 700)) != null);

        // UC2
        check("UC2 login ok", auth.verifyUser("ali@mail.com", "Pass1234") == c);
        errorOf(() -> auth.verifyUser("ali@mail.com", "bad"));
        errorOf(() -> auth.verifyUser("ali@mail.com", "bad"));
        String lockMsg = errorOf(() -> auth.verifyUser("ali@mail.com", "bad"));
        check("UC2 locked after 3 wrong attempts", lockMsg != null && lockMsg.contains("5 minutes"));
        check("UC2 correct password still refused while locked",
                errorOf(() -> auth.verifyUser("ali@mail.com", "Pass1234")) != null);

        // UC3
        profile.updateProfile(c.getUserId(), "ali@mail.com", "03001234567", 100000, 720);

        // UC4 + UC5 + UC6 : approved auto loan (limit 30 x 100000 = 3,000,000)
        loans.startApplication(c.getUserId());
        loans.submitApplication(new LoanType("Auto"), 1_000_000);
        LoanApplication a1 = loans.confirmApplication();
        check("UC4 id APP-0001", a1.getApplicationId().equals("APP-0001"));
        check("UC5/6 approved auto ends Disbursed", a1.getCurrentState().equals("Disbursed"));
        check("UC5 reason", a1.getDecision().getReasonSummary().equals("All eligibility criteria met"));
        check("UC6 record id DSB-0001", a1.getDisbursementRecord().getRecordId().equals("DSB-0001"));
        LocalDate sched = a1.getDisbursementRecord().getScheduledDate();
        check("UC6 date is a weekday", sched.getDayOfWeek() != DayOfWeek.SATURDAY
                && sched.getDayOfWeek() != DayOfWeek.SUNDAY);
        check("UC6 Friday + 3 working days = Wednesday",
                log.calculateScheduledDate(LocalDate.of(2026, 11, 20)).equals(LocalDate.of(2026, 11, 25)));
        check("State history has 4 entries (Submitted..Disbursed)", a1.getHistory().size() == 4);

        // rejected: personal loan limit 10 x 100000 = 1,000,000, score min 700
        loans.startApplication(c.getUserId());
        loans.submitApplication(new LoanType("Personal"), 2_000_000);
        LoanApplication a2 = loans.confirmApplication();
        check("UC5 too-large personal loan Rejected", a2.getCurrentState().equals("Rejected"));
        check("UC5 amount message", a2.getDecision().getReasonSummary()
                .contains("Requested amount exceeds the maximum of PKR 1,000,000"));
        check("UC7 newest first", loans.openMyApplications(c.getUserId()).get(0) == a2);

        // home loan score failure: min 720 -> raise min to 800 via admin rule update
        rules.updateRule("Home", 800, 60);
        loans.startApplication(c.getUserId());
        loans.submitApplication(new LoanType("Home"), 100_000);
        LoanApplication a3 = loans.confirmApplication();
        check("UC10 changed rule applies", a3.getCurrentState().equals("Rejected")
                && a3.getDecision().getReasonSummary().contains("below the minimum of 800 for a home loan"));
        check("Old decision keeps its snapshot", a1.getDecision().getMinCreditScoreUsed() == 650);

        // State pattern refuses illegal moves
        check("Disbursed -> approve refused", errorOf(() -> a1.approve(a1.getDecision())) != null);
        check("Rejected -> disburse refused", errorOf(() -> a2.disburse(a1.getDisbursementRecord())) != null);

        // UC11 / UC12
        List<LoanApplication> rej = loans.filterApplications("Rejected", "All");
        check("UC11 filter by state", rej.size() == 2);
        check("UC12 log has 1 record", disb.openDisbursementLog().size() == 1);
        check("UC12 total", disb.calculateTotal(disb.openDisbursementLog()) == 1_000_000);
        check("UC12 bad range refused", errorOf(() -> disb.filterLog(LocalDate.of(2026, 5, 2),
                LocalDate.of(2026, 5, 1))) != null);

        persistenceChecks();

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    // ---------------------------------------------------------------- persistence (File, MySQL, Oracle)

    /** The same wiring and loading as AppContext, without the GUI. */
    static class World {
        UserRepository users;
        ApplicationRepository apps;
        DisbursementLog log = new DisbursementLog();
        AuthController auth;
        LoanApplicationController loans;

        World(PersistenceHandler h) {
            users = new UserRepository(h);
            apps = new ApplicationRepository(h);
            auth = new AuthController(users);
            loans = new LoanApplicationController(apps, users, new EligibilityService(), log);
            users.restore(h.loadUsers());
            apps.restore(h.loadApplications(id -> (Customer) users.findById(id)));
            List<DisbursementRecord> stored = new ArrayList<DisbursementRecord>();
            for (LoanApplication a : apps.findAll()) {
                if (a.getDisbursementRecord() != null) stored.add(a.getDisbursementRecord());
            }
            log.restore(stored);
        }
    }

    static void deleteFolder(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteFolder(k);
        f.delete();
    }

    static void persistenceChecks() {
        String[] names = {"File", "MySQL", "Oracle"};
        for (String name : names) {
            File dir = new File(System.getProperty("java.io.tmpdir"), "rifad_check_" + name);
            deleteFolder(dir);
            // first run: save data
            World w1 = new World(handler(name, dir));
            Customer c = w1.auth.submitRegistration("Sara, \"Ali\" Khan", "35202-1111111-1", "sara@mail.com",
                    "03001112222", "Pass1234", 100000, 720);
            w1.loans.startApplication(c.getUserId());
            w1.loans.submitApplication(new LoanType("Auto"), 1_000_000);
            LoanApplication a1 = w1.loans.confirmApplication();
            w1.loans.startApplication(c.getUserId());
            w1.loans.submitApplication(new LoanType("Auto"), 90_000_000);
            LoanApplication a2 = w1.loans.confirmApplication();

            // second run: a new handler on the same storage = the program was restarted
            World w2 = new World(handler(name, dir));
            Customer c2 = (Customer) w2.users.findById(c.getUserId());
            check(name + ": customer reloaded", c2 != null && c2.getFullName().equals("Sara, \"Ali\" Khan")
                    && c2.getMonthlyIncome() == 100000 && c2.getCreditScore() == 720);
            check(name + ": password hash reloaded, login works",
                    w2.auth.verifyUser("sara@mail.com", "Pass1234") == c2);
            LoanApplication r1 = w2.apps.findById(a1.getApplicationId());
            LoanApplication r2 = w2.apps.findById(a2.getApplicationId());
            check(name + ": approved loan is Disbursed with its record", r1 != null
                    && r1.getCurrentState().equals("Disbursed") && r1.getDisbursementRecord() != null
                    && r1.getDisbursementRecord().getAmount() == 1_000_000);
            check(name + ": history and checks reloaded", r1.getHistory().size() == a1.getHistory().size()
                    && r1.getDecision().getCheckResults().size() == a1.getDecision().getCheckResults().size());
            check(name + ": rejected loan keeps its reason", r2 != null && r2.getCurrentState().equals("Rejected")
                    && r2.getDecision().getReasonSummary().equals(a2.getDecision().getReasonSummary()));
            check(name + ": newest first", w2.apps.findAll().get(0).getApplicationId().equals(a2.getApplicationId()));
            check(name + ": ids continue (CUS-0002, APP-0003, DSB-0002)",
                    w2.users.generateCustomerId().equals("CUS-0002")
                    && w2.apps.generateId().equals("APP-0003")
                    && w2.log.findAll().size() == 1);
            // UC10: a rule changed by the admin is still there after a restart
            EligibilityService s1 = new EligibilityService(handler(name, dir));
            s1.updateRule(new LoanType("Auto"), 700, 20);
            EligibilityService s2 = new EligibilityService(handler(name, dir));
            check(name + ": changed eligibility rule reloaded", s2.getAllRules().get(0).getMinCreditScore() == 700
                    && s2.getAllRules().get(0).getMaxAmountMultiplier() == 20);
            deleteFolder(dir);
        }
    }

    static PersistenceHandler handler(String name, File dir) {
        if (name.equals("File")) return new FilePersistenceHandler(dir);
        if (name.equals("MySQL")) return new MySQLHandler(dir);
        return new OracleHandler(dir);
    }
}
