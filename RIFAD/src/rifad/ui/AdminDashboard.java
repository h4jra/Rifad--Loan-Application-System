package rifad.ui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import rifad.model.Customer;
import rifad.model.DisbursementRecord;
import rifad.model.LoanApplication;
import rifad.strategy.EligibilityRule;

/** Admin screens: UC10, UC11, UC12, plus an overview and the customer list. */
public class AdminDashboard extends DashboardShell {
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    public AdminDashboard(AppContext ctx) {
        super(ctx, "Administrator");
        addPage("Overview", UiKit.I_DASHBOARD, this::overviewPage);
        addPage("Customers", UiKit.I_GROUP, this::customersPage);
        addPage("Eligibility Rules", UiKit.I_TUNE, this::rulesPage);
        addPage("All Applications", UiKit.I_LIST, this::applicationsPage);
        addPage("Disbursement Log", UiKit.I_BANK, this::logPage);
        open("Overview");
    }

    // =====================================================================
    // Overview
    // =====================================================================
    private Node overviewPage() {
        List<LoanApplication> apps = ctx.loans.openAllApplications();
        List<DisbursementRecord> recs = ctx.disbursements.openDisbursementLog();
        int customers = ctx.profile.openAllCustomers().size();

        Map<String, Integer> byState = new LinkedHashMap<String, Integer>();
        for (String s : new String[] { "Submitted", "Under Review", "Approved", "Rejected", "Disbursed" }) byState.put(s, 0);
        Map<String, Integer> byType = new LinkedHashMap<String, Integer>();
        for (EligibilityRule r : ctx.rules.openEligibilityRules()) byType.put(r.getLoanType().getName(), 0);
        for (LoanApplication a : apps) {
            byState.put(a.getCurrentState(), byState.get(a.getCurrentState()) + 1);
            String t = a.getLoanType().getName();
            byType.put(t, byType.containsKey(t) ? byType.get(t) + 1 : 1);
        }
        int approved = byState.get("Approved") + byState.get("Disbursed");
        int decided = approved + byState.get("Rejected");
        String rate = decided == 0 ? "-" : Math.round(approved * 100.0 / decided) + "%";

        HBox stats = new HBox(16,
                UiKit.statCard("CUSTOMERS", String.valueOf(customers), "Registered accounts", UiKit.I_GROUP, UiKit.BLUE, UiKit.LIGHT),
                UiKit.statCard("APPLICATIONS", String.valueOf(apps.size()), byState.get("Under Review") + " under review",
                        UiKit.I_LIST, UiKit.AMBER, UiKit.AMBER_BG),
                UiKit.statCard("APPROVAL RATE", rate, approved + " of " + decided + " decided", UiKit.I_TREND, UiKit.GREEN, UiKit.GREEN_BG),
                UiKit.statCard("TOTAL DISBURSED", UiKit.money(ctx.disbursements.calculateTotal(recs)),
                        recs.size() + " record(s)", UiKit.I_WALLET, UiKit.TEAL, UiKit.TEAL_BG));

        // pie chart: applications by status
        PieChart pie = new PieChart();
        for (Map.Entry<String, Integer> e : byState.entrySet()) {
            if (e.getValue() > 0) {
                PieChart.Data d = new PieChart.Data(e.getKey() + " (" + e.getValue() + ")", e.getValue());
                String color = DetailsDialog.stateColor(e.getKey());
                d.nodeProperty().addListener((o, a, n) -> { if (n != null) n.setStyle("-fx-pie-color: " + color + ";"); });
                pie.getData().add(d);
                if (d.getNode() != null) d.getNode().setStyle("-fx-pie-color: " + color + ";");
            }
        }
        pie.setLegendVisible(false);
        pie.setLabelsVisible(true);
        pie.setPrefHeight(300);
        VBox pieCard = UiKit.card(8, UiKit.label("Applications by status", "section-title"), pie);
        if (apps.isEmpty()) pieCard.getChildren().set(1, UiKit.muted("No applications yet."));

        // bar chart: applications by loan type
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        int highest = 1;
        for (int v : byType.values()) highest = Math.max(highest, v);
        y.setAutoRanging(false);
        y.setLowerBound(0);
        y.setUpperBound(highest + 1);
        y.setTickUnit(1);
        y.setMinorTickVisible(false);
        BarChart<String, Number> bars = new BarChart<String, Number>(x, y);
        XYChart.Series<String, Number> series = new XYChart.Series<String, Number>();
        for (Map.Entry<String, Integer> e : byType.entrySet()) series.getData().add(new XYChart.Data<String, Number>(e.getKey(), e.getValue()));
        bars.getData().add(series);
        bars.setLegendVisible(false);
        bars.setPrefHeight(300);
        bars.setCategoryGap(40);
        VBox barCard = UiKit.card(8, UiKit.label("Applications by loan type", "section-title"), bars);

        UiKit.grow(pieCard, barCard);
        HBox charts = new HBox(16, pieCard, barCard);

        // latest applications
        VBox recent = UiKit.card(10, UiKit.label("Latest applications", "section-title"));
        for (int i = 0; i < apps.size() && i < 5; i++) {
            LoanApplication a = apps.get(i);
            HBox row = new HBox(12, UiKit.avatar(a.getCustomer().getFullName(), 34),
                    new VBox(2, UiKit.label(a.getCustomer().getFullName(), "strong"),
                            UiKit.label(a.getApplicationId() + "  |  " + a.getLoanType().getName() + " loan  |  "
                                    + DetailsText.date(a.getSubmissionDate()), "muted-small")),
                    UiKit.spacer(), keepLabel(UiKit.money(a.getRequestedAmount())), UiKit.badge(a.getCurrentState()));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("list-row");
            row.setOnMouseClicked(e -> DetailsDialog.showApplication(ctx, a));
            recent.getChildren().add(row);
        }
        if (apps.isEmpty()) recent.getChildren().add(UiKit.muted("No applications yet."));
        return new VBox(20, stats, charts, recent);
    }

    private static Label keepLabel(String text) {
        Label l = UiKit.label(text, "strong");
        UiKit.keep(l);
        return l;
    }

    // =====================================================================
    // Customers
    // =====================================================================
    private Node customersPage() {
        ObservableList<Customer> data = FXCollections.observableArrayList(ctx.profile.openAllCustomers());
        FilteredList<Customer> filtered = new FilteredList<Customer>(data, c -> true);
        TableView<Customer> table = new TableView<Customer>(filtered);
        TableHelper.addColumn(table, "ID", 90, c -> c.getUserId());
        TableHelper.addColumn(table, "Name", 150, c -> c.getFullName());
        TableHelper.addColumn(table, "Email", 170, c -> c.getEmail());
        TableHelper.addColumn(table, "Phone", 110, c -> c.getPhone());
        TableHelper.addColumn(table, "Monthly income", 130, c -> UiKit.money(c.getMonthlyIncome()));
        TableHelper.addColumn(table, "Credit score", 110, c -> c.getCreditScore() + " (" + UiKit.scoreBand(c.getCreditScore()) + ")");
        TableHelper.addColumn(table, "Applications", 100, c -> String.valueOf(ctx.loans.openMyApplications(c.getUserId()).size()));
        TableHelper.setup(table, "No customers have registered yet", this::showCustomer);

        TextField search = new TextField();
        search.setPromptText("Search by name, email or ID");
        HBox searchBox = new HBox(8, UiKit.icon(UiKit.I_SEARCH, 18, UiKit.MUTED), search);
        searchBox.getStyleClass().add("search-box");
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPrefWidth(320);
        HBox.setHgrow(search, Priority.ALWAYS);
        Label count = UiKit.label(data.size() + " customer(s)", "muted");
        search.textProperty().addListener((o, a, text) -> {
            String t = text.trim().toLowerCase();
            filtered.setPredicate(c -> t.isEmpty() || c.getFullName().toLowerCase().contains(t)
                    || c.getEmail().toLowerCase().contains(t) || c.getUserId().toLowerCase().contains(t));
            count.setText(filtered.size() + " of " + data.size() + " customer(s)");
        });

        HBox toolbar = new HBox(12, searchBox, UiKit.spacer(), count);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        return UiKit.card(14, toolbar, table, UiKit.label("Double-click a customer to see their applications.", "muted-small"));
    }

    private void showCustomer(Customer c) {
        List<LoanApplication> apps = ctx.loans.openMyApplications(c.getUserId());
        StringBuilder sb = new StringBuilder();
        sb.append(c.getFullName()).append("  (").append(c.getUserId()).append(")\n");
        sb.append("CNIC: ").append(c.getCnic()).append("\nEmail: ").append(c.getEmail())
          .append("\nPhone: ").append(c.getPhone())
          .append("\nMonthly income: ").append(UiKit.money(c.getMonthlyIncome()))
          .append("\nCredit score: ").append(c.getCreditScore()).append("\n\nApplications:\n");
        if (apps.isEmpty()) sb.append("  none\n");
        for (LoanApplication a : apps) {
            sb.append("  ").append(a.getApplicationId()).append("  ").append(a.getLoanType().getName())
              .append("  ").append(UiKit.money(a.getRequestedAmount())).append("  ").append(a.getCurrentState()).append("\n");
        }
        ctx.showText("Customer " + c.getFullName(), sb.toString());
    }

    // =====================================================================
    // Eligibility Rules (UC10)
    // =====================================================================
    private Node rulesPage() {
        HBox cards = new HBox(16);
        for (EligibilityRule rule : ctx.rules.openEligibilityRules()) {
            String type = rule.getLoanType().getName();
            Spinner<Integer> score = new Spinner<Integer>(300, 850, rule.getMinCreditScore(), 10);
            Spinner<Double> mult = new Spinner<Double>(new SpinnerValueFactory.DoubleSpinnerValueFactory(
                    1, 200, rule.getMaxAmountMultiplier(), 1));
            score.setEditable(true);
            mult.setEditable(true);
            score.setMaxWidth(Double.MAX_VALUE);
            mult.setMaxWidth(Double.MAX_VALUE);
            commitOnFocusLost(score);
            commitOnFocusLost(mult);

            Label example = UiKit.muted("");
            Runnable refreshExample = () -> example.setText("Example: income PKR 100,000 can borrow up to "
                    + UiKit.money(100000 * mult.getValue()));
            mult.valueProperty().addListener((o, a, b) -> refreshExample.run());
            refreshExample.run();

            Button save = UiKit.button("Save rule", UiKit.I_CHECK);
            // UC10 extension *a: Cancel puts the saved values back
            Button cancel = UiKit.button("Cancel", UiKit.I_CANCEL, "secondary");
            cancel.setOnAction(e -> {
                score.getValueFactory().setValue(rule.getMinCreditScore());
                mult.getValueFactory().setValue(rule.getMaxAmountMultiplier());
            });
            HBox buttons = new HBox(8, save, cancel);
            HBox.setHgrow(save, Priority.ALWAYS);
            save.setMaxWidth(Double.MAX_VALUE);
            save.setOnAction(e -> {
                try {
                    score.increment(0);
                    mult.increment(0);
                    ctx.rules.updateRule(type, score.getValue(), mult.getValue());
                    ctx.toast(type + " loan rule saved");
                } catch (IllegalArgumentException ex) {
                    ctx.showError(ex.getMessage());
                }
            });

            HBox head = new HBox(12, UiKit.iconBadge(UiKit.loanIcon(type), 22, UiKit.BLUE, UiKit.LIGHT),
                    new VBox(2, UiKit.label(type + " loan", "section-title"), UiKit.label("Strategy: " + rule.getClass().getSimpleName(), "muted-small")));
            head.setAlignment(Pos.CENTER_LEFT);
            VBox card = UiKit.card(14, head,
                    UiKit.field("Minimum credit score", score, new Label("300 - 850")),
                    UiKit.field("Maximum amount (x monthly income)", mult, null),
                    example, buttons);
            UiKit.grow(card);
            UiKit.hoverLift(card);
            cards.getChildren().add(card);
        }
        HBox note = new HBox(12, UiKit.icon(UiKit.I_INFO, 22, UiKit.BLUE),
                UiKit.muted("Changes apply to new applications only. Decisions already made keep the rule values that were used at the time."));
        note.getStyleClass().add("hint-box");
        note.setAlignment(Pos.CENTER_LEFT);
        return new VBox(20, note, cards);
    }

    private static <T> void commitOnFocusLost(Spinner<T> spinner) {
        spinner.focusedProperty().addListener((o, was, now) -> {
            if (!now) {
                try {
                    spinner.increment(0);
                } catch (RuntimeException e) {
                    spinner.getEditor().setText(String.valueOf(spinner.getValue()));
                }
            }
        });
    }

    // =====================================================================
    // All Applications (UC11)
    // =====================================================================
    private Node applicationsPage() {
        ObservableList<LoanApplication> data = FXCollections.observableArrayList(ctx.loans.openAllApplications());
        FilteredList<LoanApplication> filtered = new FilteredList<LoanApplication>(data, a -> true);
        TableView<LoanApplication> table = new TableView<LoanApplication>(filtered);
        TableHelper.addColumn(table, "Application", 100, a -> a.getApplicationId());
        TableHelper.addColumn(table, "Customer", 150, a -> a.getCustomer().getFullName());
        TableHelper.addColumn(table, "Loan type", 90, a -> a.getLoanType().getName());
        TableHelper.addColumn(table, "Amount", 140, a -> UiKit.money(a.getRequestedAmount()));
        TableHelper.addColumn(table, "Score", 70, a -> String.valueOf(a.getCreditScoreAtSubmission()));
        TableHelper.addColumn(table, "Submitted", 100, a -> DetailsText.date(a.getSubmissionDate()));
        TableHelper.addStateColumn(table);
        TableHelper.setup(table, "No applications match", a -> DetailsDialog.showApplication(ctx, a));

        ComboBox<String> state = new ComboBox<String>(FXCollections.observableArrayList(
                "All", "Submitted", "Under Review", "Approved", "Rejected", "Disbursed"));
        state.getSelectionModel().selectFirst();
        ComboBox<String> type = new ComboBox<String>(FXCollections.observableArrayList("All"));
        for (EligibilityRule r : ctx.rules.openEligibilityRules()) type.getItems().add(r.getLoanType().getName());
        type.getSelectionModel().selectFirst();
        TextField search = new TextField();
        search.setPromptText("Search ID or customer");
        HBox searchBox = new HBox(8, UiKit.icon(UiKit.I_SEARCH, 18, UiKit.MUTED), search);
        searchBox.getStyleClass().add("search-box");
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPrefWidth(260);
        HBox.setHgrow(search, Priority.ALWAYS);
        Label count = UiKit.label("", "muted");

        Runnable apply = () -> {
            // UC11: the controller does the state / type filtering
            List<LoanApplication> result = ctx.loans.filterApplications(state.getValue(), type.getValue());
            String t = search.getText().trim().toLowerCase();
            filtered.setPredicate(a -> result.contains(a) && (t.isEmpty()
                    || a.getApplicationId().toLowerCase().contains(t)
                    || a.getCustomer().getFullName().toLowerCase().contains(t)));
            count.setText(filtered.size() + " of " + data.size() + " application(s)");
        };
        state.setOnAction(e -> apply.run());
        type.setOnAction(e -> apply.run());
        search.textProperty().addListener((o, a, b) -> apply.run());
        apply.run();

        Button details = UiKit.button("View details", UiKit.I_INFO, "secondary");
        details.setOnAction(e -> {
            LoanApplication a = table.getSelectionModel().getSelectedItem();
            if (a == null) { ctx.showError("Select an application first"); return; }
            DetailsDialog.showApplication(ctx, a);
        });
        Button print = UiKit.button("Print / Download PDF", UiKit.I_PRINT, "secondary");
        print.setOnAction(e -> {
            LoanApplication a = table.getSelectionModel().getSelectedItem();
            if (a == null) { ctx.showError("Select an application first"); return; }
            ApplicationPdf.save(ctx, a);
        });

        Label stateLabel = UiKit.label("Status", "form-label");
        Label typeLabel = UiKit.label("Loan type", "form-label");
        UiKit.keep(stateLabel, typeLabel, count);
        state.setPrefWidth(160);
        type.setPrefWidth(140);
        HBox toolbar = new HBox(12, searchBox, UiKit.spacer(), details, print);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        HBox filters = new HBox(12, stateLabel, state, typeLabel, type, UiKit.spacer(), count);
        filters.setAlignment(Pos.CENTER_LEFT);
        return UiKit.card(14, toolbar, filters, table, UiKit.label("Double-click a row to see its full details.", "muted-small"));
    }

    // =====================================================================
    // Disbursement Log (UC12)
    // =====================================================================
    private Node logPage() {
        TableView<DisbursementRecord> table = new TableView<DisbursementRecord>();
        TableHelper.addColumn(table, "Record", 90, r -> r.getRecordId());
        TableHelper.addColumn(table, "Application", 100, r -> r.getApplication().getApplicationId());
        TableHelper.addColumn(table, "Customer", 150, r -> r.getApplication().getCustomer().getFullName());
        TableHelper.addColumn(table, "Loan type", 90, r -> r.getApplication().getLoanType().getName());
        TableHelper.addColumn(table, "Amount", 175, r -> UiKit.money(r.getAmount()));
        TableHelper.addColumn(table, "Approved", 100, r -> DetailsText.date(r.getApprovalDate()));
        TableHelper.addColumn(table, "Scheduled", 100, r -> DetailsText.date(r.getScheduledDate()));
        TableHelper.addBadgeColumn(table, "When", 110, r -> UiKit.daysUntil(r.getScheduledDate()));
        TableHelper.setup(table, "No disbursements in this range", r -> DetailsDialog.showRecord(ctx, r));

        DatePicker from = datePicker("From");
        DatePicker to = datePicker("To");
        Label total = UiKit.label("", "stat-value");
        Label count = UiKit.label("", "muted");
        VBox totalCard = new VBox(4, UiKit.label("TOTAL IN VIEW", "stat-title"), total, count);
        totalCard.getStyleClass().add("stat-card");

        Runnable showAll = () -> show(table, total, count, ctx.disbursements.openDisbursementLog());
        Button filter = UiKit.button("Filter", UiKit.I_SEARCH);
        Button clear = UiKit.button("Show all", null, "secondary");
        Button details = UiKit.button("View details", UiKit.I_INFO, "secondary");
        filter.setOnAction(e -> {
            try {
                from.setValue(from.getConverter().fromString(from.getEditor().getText()));
                to.setValue(to.getConverter().fromString(to.getEditor().getText()));
                if (from.getValue() == null || to.getValue() == null) {
                    ctx.showError("Choose both dates (DD-MM-YYYY)");
                    return;
                }
                show(table, total, count, ctx.disbursements.filterLog(from.getValue(), to.getValue()));
            } catch (DateTimeParseException ex) {
                ctx.showError("Enter dates as DD-MM-YYYY");
            } catch (IllegalArgumentException ex) {
                ctx.showError(ex.getMessage());
            }
        });
        clear.setOnAction(e -> { from.setValue(null); to.setValue(null); showAll.run(); });
        details.setOnAction(e -> {
            DisbursementRecord r = table.getSelectionModel().getSelectedItem();
            if (r == null) { ctx.showError("Select a record first"); return; }
            DetailsDialog.showRecord(ctx, r);
        });
        showAll.run();

        HBox toolbar = new HBox(12, UiKit.field("From", from, null), UiKit.field("To", to, null), filter, clear,
                UiKit.spacer(), details);
        toolbar.setAlignment(Pos.BOTTOM_LEFT);
        VBox tableCard = UiKit.card(14, toolbar, table, UiKit.label("Double-click a row to see its details.", "muted-small"));
        totalCard.setPrefWidth(300);
        totalCard.setMinWidth(260);
        HBox top = new HBox(16, totalCard, quickRanges(from, to, filter));
        return new VBox(20, top, tableCard);
    }

    private VBox quickRanges(DatePicker from, DatePicker to, Button filter) {
        HBox chips = new HBox(10);
        VBox box = UiKit.card(12, UiKit.label("Quick ranges", "section-title"), chips);
        UiKit.grow(box);
        String[] names = { "This week", "This month", "Next 30 days" };
        for (String n : names) {
            Button b = UiKit.button(n, UiKit.I_CALENDAR, "chip");
            b.setOnAction(e -> {
                LocalDate today = LocalDate.now();
                if (n.equals("This week")) {
                    from.setValue(today.minusDays(today.getDayOfWeek().getValue() - 1));
                    to.setValue(from.getValue().plusDays(6));
                } else if (n.equals("This month")) {
                    from.setValue(today.withDayOfMonth(1));
                    to.setValue(today.withDayOfMonth(today.lengthOfMonth()));
                } else {
                    from.setValue(today);
                    to.setValue(today.plusDays(30));
                }
                filter.fire();
            });
            chips.getChildren().add(b);
        }
        return box;
    }

    private void show(TableView<DisbursementRecord> table, Label total, Label count, List<DisbursementRecord> records) {
        table.setItems(FXCollections.observableArrayList(records));
        total.setText(UiKit.money(ctx.disbursements.calculateTotal(records)));
        count.setText(records.size() + " record(s)");
    }

    private static DatePicker datePicker(String prompt) {
        DatePicker p = new DatePicker();
        p.setPromptText("DD-MM-YYYY");
        p.setPrefWidth(160);
        p.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate d) { return d == null ? "" : d.format(DMY); }

            @Override
            public LocalDate fromString(String s) {
                return (s == null || s.trim().isEmpty()) ? null : LocalDate.parse(s.trim(), DMY);
            }
        });
        return p;
    }
}
