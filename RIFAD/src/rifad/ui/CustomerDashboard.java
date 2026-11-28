package rifad.ui;

import java.time.LocalDate;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.control.Slider;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import rifad.model.Customer;
import rifad.model.Decision;
import rifad.model.DisbursementRecord;
import rifad.model.LoanApplication;
import rifad.model.LoanType;
import rifad.strategy.EligibilityRule;

/** Customer screens: UC3, UC4 (+ UC5, UC6), UC7, UC8, UC9. */
public class CustomerDashboard extends DashboardShell {
    private final String customerId;
    private String preselectedType = null;

    public CustomerDashboard(AppContext ctx) {
        super(ctx, "Customer");
        this.customerId = ctx.auth.getCurrentUser().getUserId();
        addPage("Overview", UiKit.I_DASHBOARD, this::overviewPage);
        addPage("Apply for Loan", UiKit.I_ADD, this::applyPage);
        addPage("My Applications", UiKit.I_LIST, this::applicationsPage);
        addPage("My Disbursements", UiKit.I_WALLET, this::disbursementsPage);
        addPage("My Profile", UiKit.I_ACCOUNT, this::profilePage);
        open("Overview");
    }

    // =====================================================================
    // Overview
    // =====================================================================
    private Node overviewPage() {
        Customer c = ctx.profile.openProfile(customerId);
        List<LoanApplication> apps = ctx.loans.openMyApplications(customerId);
        List<DisbursementRecord> recs = ctx.disbursements.openMyDisbursements(customerId);

        int approved = 0, rejected = 0;
        double approvedAmount = 0;
        for (LoanApplication a : apps) {
            String s = a.getCurrentState();
            if (s.equals("Approved") || s.equals("Disbursed")) {
                approved++;
                approvedAmount += a.getDecision().getApprovedAmount();
            } else if (s.equals("Rejected")) {
                rejected++;
            }
        }
        double disbursed = 0;
        LocalDate next = null;
        for (DisbursementRecord r : recs) {
            disbursed += r.getAmount();
            LocalDate d = r.getScheduledDate();
            if (!d.isBefore(LocalDate.now()) && (next == null || d.isBefore(next))) next = d;
        }

        // ----- blue welcome banner with credit score -----
        Button apply = UiKit.button("Apply for a loan", UiKit.I_ADD, "hero-button");
        apply.setOnAction(e -> open("Apply for Loan"));
        VBox left = new VBox(8,
                UiKit.label(UiKit.greeting() + ", " + UiKit.firstName(c.getFullName()), "hero-title"),
                UiKit.label("Here is a summary of your loans with RIFAD.", "hero-sub"),
                apply);
        VBox.setMargin(apply, new javafx.geometry.Insets(10, 0, 0, 0));

        ProgressBar scoreBar = new ProgressBar((c.getCreditScore() - 300) / 550.0);
        scoreBar.getStyleClass().add("score-bar");
        scoreBar.setPrefWidth(240);
        HBox scoreLine = new HBox(10, UiKit.label(String.valueOf(c.getCreditScore()), "hero-score"),
                UiKit.badge(UiKit.scoreBand(c.getCreditScore()), "hero"));
        scoreLine.setAlignment(Pos.CENTER_LEFT);
        VBox right = new VBox(6, UiKit.label("CREDIT SCORE", "hero-caption"), scoreLine, scoreBar,
                UiKit.label("Range 300 - 850", "hero-caption"));

        HBox hero = new HBox(24, left, UiKit.spacer(), right);
        hero.getStyleClass().add("hero");
        hero.setAlignment(Pos.CENTER_LEFT);

        // ----- four summary cards -----
        HBox stats = new HBox(16,
                UiKit.statCard("APPLICATIONS", String.valueOf(apps.size()),
                        approved + " approved  |  " + rejected + " rejected", UiKit.I_LIST, UiKit.BLUE, UiKit.LIGHT),
                UiKit.statCard("APPROVED AMOUNT", UiKit.money(approvedAmount),
                        approved + " loan(s) approved", UiKit.I_CHECK, UiKit.GREEN, UiKit.GREEN_BG),
                UiKit.statCard("TOTAL DISBURSED", UiKit.money(disbursed),
                        recs.size() + " disbursement(s)", UiKit.I_WALLET, UiKit.TEAL, UiKit.TEAL_BG),
                UiKit.statCard("NEXT DISBURSEMENT", next == null ? "-" : DetailsText.date(next),
                        next == null ? "Nothing scheduled" : UiKit.daysUntil(next), UiKit.I_CALENDAR, UiKit.AMBER, UiKit.AMBER_BG));

        // ----- what you can borrow (uses the live eligibility rules) -----
        VBox borrow = UiKit.card(12, UiKit.label("What you can borrow", "section-title"),
                UiKit.muted("Based on your monthly income of " + UiKit.money(c.getMonthlyIncome())
                        + " and credit score of " + c.getCreditScore() + "."));
        for (EligibilityRule rule : ctx.rules.openEligibilityRules()) {
            String type = rule.getLoanType().getName();
            boolean scoreOk = rule.meetsCreditScore(c.getCreditScore());
            Button go = UiKit.button("Apply", null, "small");
            go.setOnAction(e -> { preselectedType = type; open("Apply for Loan"); });
            Label upTo = UiKit.label(UiKit.money(rule.getMaxAmountFor(c.getMonthlyIncome())), "strong");
            UiKit.keep(upTo);
            VBox amountBox = new VBox(3, upTo,
                    scoreOk ? UiKit.badge("Eligible", "approved")
                            : UiKit.badge("Needs score " + rule.getMinCreditScore(), "rejected"));
            amountBox.setAlignment(Pos.CENTER_RIGHT);
            HBox row = new HBox(14, UiKit.iconBadge(UiKit.loanIcon(type), 20, UiKit.BLUE, UiKit.LIGHT),
                    new VBox(2, UiKit.label(type + " loan", "strong"),
                            UiKit.label("Min score " + rule.getMinCreditScore() + "  |  "
                                    + UiKit.plain(rule.getMaxAmountMultiplier()) + "x income", "muted-small")),
                    UiKit.spacer(), amountBox, go);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("list-row");
            borrow.getChildren().add(row);
        }

        // ----- recent activity -----
        VBox recent = UiKit.card(10, UiKit.label("Recent applications", "section-title"));
        if (apps.isEmpty()) {
            recent.getChildren().add(UiKit.muted("No applications yet. Use \"Apply for a loan\" to start."));
        }
        for (int i = 0; i < apps.size() && i < 5; i++) {
            LoanApplication a = apps.get(i);
            Label id = UiKit.label(a.getApplicationId() + "  |  " + a.getLoanType().getName(), "strong");
            Label amt = UiKit.label(UiKit.money(a.getRequestedAmount()), "strong");
            UiKit.keep(id, amt);
            HBox row = new HBox(12, UiKit.iconBadge(UiKit.loanIcon(a.getLoanType().getName()), 18, UiKit.BLUE, UiKit.LIGHT),
                    new VBox(2, id, UiKit.label(DetailsText.date(a.getSubmissionDate()), "muted-small")),
                    UiKit.spacer(), new VBox(4, amt, UiKit.badge(a.getCurrentState())));
            ((VBox) row.getChildren().get(3)).setAlignment(Pos.CENTER_RIGHT);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("list-row");
            row.setOnMouseClicked(e -> DetailsDialog.showApplication(ctx, a));
            recent.getChildren().add(row);
        }

        UiKit.grow(borrow, recent);
        HBox.setHgrow(borrow, Priority.ALWAYS);
        borrow.setPrefWidth(540);
        recent.setPrefWidth(420);
        HBox bottom = new HBox(16, borrow, recent);
        return new VBox(20, hero, stats, bottom);
    }

    // =====================================================================
    // Apply for Loan (UC4, then UC5 + UC6 run automatically)
    // =====================================================================
    private Node applyPage() {
        Customer c = ctx.profile.openProfile(customerId);
        List<EligibilityRule> rules = ctx.rules.openEligibilityRules();
        final EligibilityRule[] selected = { rules.get(0) };
        for (EligibilityRule r : rules) {
            if (r.getLoanType().getName().equals(preselectedType)) selected[0] = r;
        }
        preselectedType = null;
        final boolean[] syncing = { false };

        TextField amount = new TextField();
        amount.setPromptText("0");
        Slider slider = new Slider(0, 1, 0);
        slider.getStyleClass().add("amount-slider");

        // ----- right side: live pre-check -----
        StackPane scoreIcon = new StackPane();
        Label scoreText = UiKit.muted("");
        StackPane amountIcon = new StackPane();
        Label amountText = UiKit.muted("");
        ProgressBar usage = new ProgressBar(0);
        usage.getStyleClass().add("usage-bar");
        usage.setMaxWidth(Double.MAX_VALUE);
        Label usageText = UiKit.label("", "muted-small");
        Label verdict = new Label();
        verdict.setMaxWidth(Double.MAX_VALUE);

        HBox scoreRow = new HBox(10, scoreIcon, scoreText);
        scoreRow.setAlignment(Pos.CENTER_LEFT);
        HBox amountRow = new HBox(10, amountIcon, amountText);
        amountRow.setAlignment(Pos.CENTER_LEFT);

        // ----- loan type cards -----
        HBox typeCards = new HBox(14);
        Runnable[] update = new Runnable[1];
        for (EligibilityRule rule : rules) {
            String type = rule.getLoanType().getName();
            VBox card = new VBox(8,
                    UiKit.iconBadge(UiKit.loanIcon(type), 22, UiKit.BLUE, UiKit.LIGHT),
                    UiKit.label(type + " Loan", "section-title"),
                    UiKit.label("Borrow up to", "muted-small"),
                    UiKit.label(UiKit.money(rule.getMaxAmountFor(c.getMonthlyIncome())), "strong"),
                    UiKit.label("Min credit score " + rule.getMinCreditScore(), "muted-small"));
            for (Node n : card.getChildren()) {
                if (n instanceof Label) ((Label) n).setWrapText(true);
            }
            card.getStyleClass().add("type-card");
            if (rule == selected[0]) card.getStyleClass().add("type-card-selected");
            card.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(card, Priority.ALWAYS);
            UiKit.hoverLift(card);
            card.setOnMouseClicked(e -> {
                selected[0] = rule;
                for (Node n : typeCards.getChildren()) n.getStyleClass().remove("type-card-selected");
                card.getStyleClass().add("type-card-selected");
                update[0].run();
            });
            typeCards.getChildren().add(card);
        }

        update[0] = () -> {
            EligibilityRule rule = selected[0];
            double max = rule.getMaxAmountFor(c.getMonthlyIncome());
            syncing[0] = true;
            slider.setMax(max > 0 ? max : 1);
            Double a = UiKit.tryParseMoney(amount.getText());
            if (a != null) slider.setValue(Math.min(a, slider.getMax()));
            syncing[0] = false;

            boolean scoreOk = rule.meetsCreditScore(c.getCreditScore());
            setCheck(scoreIcon, scoreOk);
            scoreText.setText("Credit score " + c.getCreditScore() + " (minimum " + rule.getMinCreditScore() + ")");

            usage.getStyleClass().remove("over");
            verdict.getStyleClass().removeAll("verdict-good", "verdict-bad", "verdict-none");
            if (a == null || a <= 0) {
                setCheck(amountIcon, null);
                amountText.setText("Enter an amount up to " + UiKit.money(max));
                usage.setProgress(0);
                usageText.setText("Your limit for this loan: " + UiKit.money(max));
                verdict.setText("Enter an amount to see your result");
                verdict.getStyleClass().add("verdict-none");
            } else {
                boolean amountOk = a <= max;
                setCheck(amountIcon, amountOk);
                amountText.setText(UiKit.money(a) + (amountOk ? " is within " : " is above ") + "your limit of " + UiKit.money(max));
                usage.setProgress(max > 0 ? Math.min(1, a / max) : 1);
                if (!amountOk) usage.getStyleClass().add("over");
                usageText.setText(max > 0 ? Math.round(a * 100 / max) + "% of your limit used" : "No limit available");
                boolean ok = scoreOk && amountOk;
                verdict.setText(ok ? "Likely to be approved" : "Likely to be rejected");
                verdict.getStyleClass().add(ok ? "verdict-good" : "verdict-bad");
            }
        };

        // slider <-> text box stay in step
        slider.valueProperty().addListener((o, old, v) -> {
            if (syncing[0]) return;
            syncing[0] = true;
            amount.setText(UiKit.plain(Math.round(v.doubleValue() / 1000) * 1000));
            syncing[0] = false;
            update[0].run();
        });
        amount.textProperty().addListener((o, old, text) -> {
            if (syncing[0]) return;
            update[0].run();
        });

        HBox chips = new HBox(8);
        int[] percents = { 25, 50, 75, 100 };
        for (int p : percents) {
            Button chip = UiKit.button(p == 100 ? "Max" : p + "%", null, "chip");
            chip.setOnAction(e -> {
                double max = selected[0].getMaxAmountFor(c.getMonthlyIncome());
                amount.setText(UiKit.plain(Math.round(max * p / 100 / 1000) * 1000));
            });
            chips.getChildren().add(chip);
        }

        VBox leftCard = UiKit.card(16,
                UiKit.label("1   Choose a loan type", "step-title"), typeCards,
                new Separator(),
                UiKit.label("2   How much do you need?", "step-title"),
                UiKit.moneyField(amount, true), slider, chips,
                UiKit.muted("Drag the slider, type an amount, or pick a quick amount."));
        HBox.setHgrow(leftCard, Priority.ALWAYS);
        leftCard.setMaxWidth(Double.MAX_VALUE);

        Button submit = UiKit.button("Submit application", UiKit.I_CHECK);
        submit.setMaxWidth(Double.MAX_VALUE);
        submit.setOnAction(e -> submit(amount.getText(), selected[0]));

        GridPane facts = new GridPane();
        facts.setHgap(12);
        facts.setVgap(8);
        facts.add(UiKit.label("Monthly income", "muted"), 0, 0);
        facts.add(UiKit.label(UiKit.money(c.getMonthlyIncome()), "strong"), 1, 0);
        facts.add(UiKit.label("If approved today", "muted"), 0, 1);
        facts.add(UiKit.label("Paid on " + DetailsText.date(ctx.disbursements.estimateDisbursementDate()), "strong"), 1, 1);

        VBox rightCard = UiKit.card(14,
                UiKit.label("3   Eligibility pre-check", "step-title"),
                scoreRow, amountRow, usage, usageText, verdict,
                new Separator(), facts, submit,
                UiKit.muted("This is a preview. The final decision is made when you submit."));
        rightCard.setPrefWidth(360);
        rightCard.setMinWidth(330);

        update[0].run();
        return new HBox(20, leftCard, rightCard);
    }

    private static void setCheck(StackPane holder, Boolean ok) {
        if (ok == null) holder.getChildren().setAll(UiKit.icon(UiKit.I_INFO, 22, "#9AAACA"));
        else if (ok) holder.getChildren().setAll(UiKit.icon(UiKit.I_CHECK, 22, UiKit.GREEN));
        else holder.getChildren().setAll(UiKit.icon(UiKit.I_CANCEL, 22, UiKit.RED));
    }

    private void submit(String amountText, EligibilityRule rule) {
        try {
            Customer c = ctx.loans.startApplication(customerId);
            double amt = UiKit.parseMoney(amountText);
            String type = rule.getLoanType().getName();
            ctx.loans.submitApplication(new LoanType(type), amt);
            String summary = type + " loan of " + UiKit.money(amt)
                    + "\nMonthly income: " + UiKit.money(c.getMonthlyIncome())
                    + "\nCredit score: " + c.getCreditScore()
                    + "\n\nSubmit this application now?";
            if (!ctx.confirm("Confirm your application", summary)) return;
            LoanApplication app = ctx.loans.confirmApplication();
            DetailsDialog.showResult(ctx, app);
            ctx.toast("Application " + app.getApplicationId() + " submitted");
            open("My Applications");
        } catch (NumberFormatException ex) {
            ctx.showError("Please enter a valid loan amount");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            ctx.showError(ex.getMessage());
        }
    }

    // =====================================================================
    // My Applications (UC7, UC8)
    // =====================================================================
    private Node applicationsPage() {
        ObservableList<LoanApplication> data = FXCollections.observableArrayList(ctx.loans.openMyApplications(customerId));
        FilteredList<LoanApplication> filtered = new FilteredList<LoanApplication>(data, a -> true);
        TableView<LoanApplication> table = new TableView<LoanApplication>(filtered);
        TableHelper.addColumn(table, "Application", 110, a -> a.getApplicationId());
        TableHelper.addColumn(table, "Loan type", 110, a -> a.getLoanType().getName());
        TableHelper.addColumn(table, "Amount", 150, a -> UiKit.money(a.getRequestedAmount()));
        TableHelper.addColumn(table, "Submitted", 110, a -> DetailsText.date(a.getSubmissionDate()));
        TableHelper.addStateColumn(table);
        TableHelper.setup(table, "No applications yet", a -> DetailsDialog.showApplication(ctx, a));

        TextField search = new TextField();
        search.setPromptText("Search by ID or loan type");
        HBox searchBox = new HBox(8, UiKit.icon(UiKit.I_SEARCH, 18, UiKit.MUTED), search);
        searchBox.getStyleClass().add("search-box");
        searchBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(search, Priority.ALWAYS);
        searchBox.setPrefWidth(300);

        ToggleGroup group = new ToggleGroup();
        HBox chips = new HBox(8);
        String[] states = { "All", "Under Review", "Approved", "Rejected", "Disbursed" };
        for (String s : states) {
            int count = 0;
            for (LoanApplication a : data) if (s.equals("All") || a.getCurrentState().equals(s)) count++;
            ToggleButton t = new ToggleButton(s + "  " + count);
            t.setUserData(s);
            t.getStyleClass().add("chip");
            t.setToggleGroup(group);
            if (s.equals("All")) t.setSelected(true);
            chips.getChildren().add(t);
        }

        Runnable apply = () -> {
            String text = search.getText().trim().toLowerCase();
            String state = group.getSelectedToggle() == null ? "All" : (String) group.getSelectedToggle().getUserData();
            filtered.setPredicate(a ->
                    (state.equals("All") || a.getCurrentState().equals(state))
                    && (text.isEmpty() || a.getApplicationId().toLowerCase().contains(text)
                        || a.getLoanType().getName().toLowerCase().contains(text)));
        };
        search.textProperty().addListener((o, a, b) -> apply.run());
        group.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) a.setSelected(true);   // always keep one chip selected
            apply.run();
        });

        Button details = UiKit.button("View details", UiKit.I_INFO, "secondary");
        Button decision = UiKit.button("View decision", UiKit.I_CHECK);
        Button print = UiKit.button("Print / Download PDF", UiKit.I_PRINT, "secondary");
        print.setOnAction(e -> {
            LoanApplication a = table.getSelectionModel().getSelectedItem();
            if (a == null) { ctx.showError("Select an application first"); return; }
            ApplicationPdf.save(ctx, a);
        });
        details.setOnAction(e -> {
            LoanApplication a = table.getSelectionModel().getSelectedItem();
            if (a == null) { ctx.showError("Select an application first"); return; }
            DetailsDialog.showApplication(ctx, a);
        });
        decision.setOnAction(e -> {
            LoanApplication a = table.getSelectionModel().getSelectedItem();
            if (a == null) { ctx.showError("Select an application first"); return; }
            try {
                Decision d = ctx.loans.viewDecision(a.getApplicationId());
                DetailsDialog.showDecision(ctx, a, d);
            } catch (IllegalStateException ex) {
                ctx.showError(ex.getMessage());
            }
        });

        HBox toolbar = new HBox(12, searchBox, UiKit.spacer(), details, decision, print);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        return UiKit.card(14, toolbar, chips, table,
                UiKit.label("Tip: double-click a row to see its full details.", "muted-small"));
    }

    // =====================================================================
    // My Disbursements (UC9)
    // =====================================================================
    private Node disbursementsPage() {
        List<DisbursementRecord> recs = ctx.disbursements.openMyDisbursements(customerId);
        double total = ctx.disbursements.calculateTotal(recs);
        int upcoming = 0;
        for (DisbursementRecord r : recs) if (!r.getScheduledDate().isBefore(LocalDate.now())) upcoming++;

        HBox stats = new HBox(16,
                UiKit.statCard("TOTAL DISBURSED", UiKit.money(total), "Across all your loans", UiKit.I_WALLET, UiKit.TEAL, UiKit.TEAL_BG),
                UiKit.statCard("RECORDS", String.valueOf(recs.size()), "Approved loans paid out", UiKit.I_LIST, UiKit.BLUE, UiKit.LIGHT),
                UiKit.statCard("UPCOMING", String.valueOf(upcoming), "Payments not yet made", UiKit.I_CALENDAR, UiKit.AMBER, UiKit.AMBER_BG));

        FlowPane cards = new FlowPane(16, 16);
        for (DisbursementRecord r : recs) {
            LoanApplication a = r.getApplication();
            HBox top = new HBox(12, UiKit.iconBadge(UiKit.loanIcon(a.getLoanType().getName()), 20, UiKit.TEAL, UiKit.TEAL_BG),
                    new VBox(2, UiKit.label(r.getRecordId(), "strong"),
                            UiKit.label(a.getApplicationId() + "  |  " + a.getLoanType().getName() + " loan", "muted-small")),
                    UiKit.spacer(), UiKit.badge(UiKit.daysUntil(r.getScheduledDate()), "info"));
            top.setAlignment(Pos.CENTER_LEFT);
            HBox date = new HBox(8, UiKit.icon(UiKit.I_CALENDAR, 16, UiKit.MUTED),
                    UiKit.label("Scheduled for " + DetailsText.date(r.getScheduledDate()), "muted"));
            date.setAlignment(Pos.CENTER_LEFT);
            VBox card = UiKit.card(12, top, UiKit.label(UiKit.money(r.getAmount()), "stat-value"), date,
                    UiKit.label("Approved on " + DetailsText.date(r.getApprovalDate()), "muted-small"));
            card.setPrefWidth(360);
            card.getStyleClass().add("clickable");
            UiKit.hoverLift(card);
            card.setOnMouseClicked(e -> DetailsDialog.showRecord(ctx, r));
            cards.getChildren().add(card);
        }
        if (recs.isEmpty()) {
            VBox empty = UiKit.card(10, UiKit.icon(UiKit.I_WALLET, 48, "#9AAACA"),
                    UiKit.label("No disbursements yet", "section-title"),
                    UiKit.muted("When a loan is approved, its payment is scheduled automatically and shows here."));
            empty.setAlignment(Pos.CENTER);
            empty.setPrefWidth(420);
            cards.getChildren().add(empty);
        }
        return new VBox(20, stats, UiKit.label("Your disbursements", "section-title"), cards,
                UiKit.label("Click a card to see its details.", "muted-small"));
    }

    // =====================================================================
    // My Profile (UC3)
    // =====================================================================
    private Node profilePage() {
        Customer c = ctx.profile.openProfile(customerId);

        ProgressBar scoreBar = new ProgressBar((c.getCreditScore() - 300) / 550.0);
        scoreBar.getStyleClass().add("score-bar-light");
        scoreBar.setMaxWidth(Double.MAX_VALUE);
        VBox identity = UiKit.card(12, UiKit.avatar(c.getFullName(), 84),
                UiKit.label(c.getFullName(), "h1"),
                UiKit.badge("Customer  |  " + c.getUserId(), "info"),
                new Separator(),
                row("CNIC", c.getCnic()),
                row("Email", c.getEmail()),
                row("Phone", c.getPhone()),
                new Separator(),
                UiKit.label("Credit score: " + c.getCreditScore() + "  (" + UiKit.scoreBand(c.getCreditScore()) + ")", "strong"),
                scoreBar);
        identity.setAlignment(Pos.TOP_CENTER);
        identity.setPrefWidth(330);
        identity.setMinWidth(300);

        TextField email = new TextField(c.getEmail());
        TextField phone = new TextField(c.getPhone());
        TextField income = new TextField(UiKit.plain(c.getMonthlyIncome()));
        TextField score = new TextField(String.valueOf(c.getCreditScore()));
        Button save = UiKit.button("Save changes", UiKit.I_CHECK);
        save.setOnAction(e -> {
            try {
                ctx.profile.updateProfile(customerId, email.getText(), phone.getText(),
                        UiKit.parseMoney(income.getText()), Integer.parseInt(score.getText().trim()));
                ctx.toast("Profile updated");
                open("My Profile");
            } catch (NumberFormatException ex) {
                ctx.showError("Please enter valid values in all fields");
            } catch (IllegalArgumentException ex) {
                ctx.showError(ex.getMessage());
            }
        });
        // UC3 extension *a: Cancel discards the changes and shows the unchanged profile
        Button cancel = UiKit.button("Cancel", UiKit.I_CANCEL, "secondary");
        cancel.setOnAction(e -> open("My Profile"));
        HBox buttons = new HBox(10, save, cancel);
        GridPane form = new GridPane();
        form.setHgap(18);
        form.setVgap(14);
        form.add(UiKit.field("Email", email, null), 0, 0);
        form.add(UiKit.field("Phone", phone, new Label("11 digits")), 1, 0);
        form.add(UiKit.field("Monthly income", UiKit.moneyField(income, false), null), 0, 1);
        form.add(UiKit.field("Credit score", score, new Label("Between 300 and 850")), 1, 1);
        javafx.scene.layout.ColumnConstraints col = new javafx.scene.layout.ColumnConstraints();
        col.setPercentWidth(50);
        form.getColumnConstraints().addAll(col, col);

        VBox edit = UiKit.card(16, UiKit.label("Edit your details", "section-title"),
                UiKit.muted("Name and CNIC cannot be changed. New income and credit score values are used for your next applications."),
                form, buttons);
        HBox.setHgrow(edit, Priority.ALWAYS);
        edit.setMaxWidth(Double.MAX_VALUE);
        return new HBox(20, identity, edit);
    }

    private static HBox row(String key, String value) {
        HBox r = new HBox(UiKit.label(key, "muted"), UiKit.spacer(), UiKit.label(value, "strong"));
        r.setMaxWidth(Double.MAX_VALUE);
        return r;
    }
}
