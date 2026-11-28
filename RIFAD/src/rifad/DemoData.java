package rifad;

import rifad.model.Customer;
import rifad.model.LoanType;
import rifad.ui.AppContext;

/**
 * Sample customers and applications so the screens are not empty in the demo.
 * Everything goes through the normal controllers, so the same rules and states apply.
 * To start with an empty system, remove the DemoData.load(ctx) line in Main.
 */
public class DemoData {

    public static void load(AppContext ctx) {
        try {
            Customer ali = ctx.auth.submitRegistration("Ali Raza", "35202-1234567-1", "ali@mail.com",
                    "03001234567", "Pass1234", 150000, 735);
            apply(ctx, ali, "Auto", 2_500_000);      // approved, then disbursed
            apply(ctx, ali, "Personal", 2_000_000);  // rejected: above 10 x income
            apply(ctx, ali, "Home", 6_000_000);      // approved, then disbursed

            Customer sara = ctx.auth.submitRegistration("Sara Khan", "61101-7654321-2", "sara@mail.com",
                    "03111234567", "Sara1234", 90000, 680);
            apply(ctx, sara, "Personal", 500_000);   // rejected: score below 700
            apply(ctx, sara, "Auto", 1_200_000);     // approved, then disbursed

            Customer bilal = ctx.auth.submitRegistration("Bilal Hussain", "37405-1112223-3", "bilal@mail.com",
                    "03211234567", "Bilal1234", 60000, 610);
            apply(ctx, bilal, "Auto", 800_000);      // rejected: score below 650
        } catch (RuntimeException e) {
            System.out.println("[LOG] Demo data not loaded: " + e.getMessage());
        }
    }

    private static void apply(AppContext ctx, Customer c, String type, double amount) {
        ctx.loans.startApplication(c.getUserId());
        ctx.loans.submitApplication(new LoanType(type), amount);
        ctx.loans.confirmApplication();
    }
}
