package rifad.ui;

import java.time.format.DateTimeFormatter;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Screen;
import javafx.stage.Window;
import javafx.geometry.Rectangle2D;
import javafx.scene.paint.Color;
import rifad.model.Decision;
import rifad.model.DisbursementRecord;
import rifad.model.EligibilityCheckResult;
import rifad.model.LoanApplication;
import rifad.model.StateHistoryEntry;

/** Pop-up windows for UC7 (application details), UC8 (decision), UC9 / UC12 (disbursement). */
public class DetailsDialog {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd-MM-yyyy  HH:mm");

    private static void open(AppContext ctx, String title, Node body) {
        Dialog<Void> d = new Dialog<Void>();
        d.setTitle(title);
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportWidth(540);
        // small pop-up: at most half of the usable screen height (the content scrolls inside)
        double usable = Screen.getPrimary().getVisualBounds().getHeight();
        scroll.setPrefViewportHeight(Math.max(220, Math.min(440, usable * 0.5)));
        scroll.setMaxHeight(Math.max(220, Math.min(440, usable * 0.5)));
        scroll.getStyleClass().add("dialog-scroll");
        d.getDialogPane().setContent(scroll);
        ctx.styleDialog(d);
        // keep the whole pop-up inside the visible screen area (above the taskbar)
        d.setOnShown(e -> {
            Window w = d.getDialogPane().getScene().getWindow();
            Rectangle2D vb = Screen.getPrimary().getVisualBounds();
            double maxH = vb.getHeight() - 40;
            if (w.getHeight() > maxH) w.setHeight(maxH);
            double y = Math.min(w.getY(), vb.getMaxY() - w.getHeight() - 10);
            w.setY(Math.max(vb.getMinY() + 10, y));
        });
        d.showAndWait();
    }

    private static HBox header(String iconPath, String title, String sub, Node right) {
        VBox text = new VBox(2, UiKit.label(title, "section-title"), UiKit.label(sub, "muted"));
        HBox h = new HBox(14, UiKit.iconBadge(iconPath, 22, UiKit.BLUE, UiKit.LIGHT), text, UiKit.spacer());
        if (right != null) h.getChildren().add(right);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private static GridPane info(String... pairs) {
        GridPane g = new GridPane();
        g.setHgap(24);
        g.setVgap(10);
        for (int i = 0; i < pairs.length; i += 2) {
            g.add(UiKit.label(pairs[i], "muted"), 0, i / 2);
            g.add(UiKit.label(pairs[i + 1], "strong"), 1, i / 2);
        }
        return g;
    }

    private static VBox timeline(LoanApplication a) {
        VBox box = new VBox(0);
        int n = a.getHistory().size();
        for (int i = 0; i < n; i++) {
            StateHistoryEntry h = a.getHistory().get(i);
            Circle dot = new Circle(7, Color.web(stateColor(h.getState())));
            HBox row = new HBox(14, dot, new VBox(1, UiKit.label(h.getState(), "strong"),
                    UiKit.label(h.getChangedAt().format(DATE_TIME), "muted-small")));
            row.setAlignment(Pos.CENTER_LEFT);
            box.getChildren().add(row);
            if (i < n - 1) {
                Region line = new Region();
                line.getStyleClass().add("timeline-line");
                line.setPrefSize(2, 16);
                line.setMaxWidth(2);
                VBox.setMargin(line, new Insets(0, 0, 0, 6));
                box.getChildren().add(line);
            }
        }
        return box;
    }

    static String stateColor(String state) {
        switch (state) {
            case "Approved": return UiKit.GREEN;
            case "Disbursed": return UiKit.TEAL;
            case "Rejected": return UiKit.RED;
            case "Under Review": return UiKit.AMBER;
            default: return UiKit.MUTED;
        }
    }

    private static VBox checks(Decision d) {
        VBox box = new VBox(10);
        for (EligibilityCheckResult r : d.getCheckResults()) {
            Node icon = r.isPassed() ? UiKit.icon(UiKit.I_CHECK, 22, UiKit.GREEN) : UiKit.icon(UiKit.I_CANCEL, 22, UiKit.RED);
            Label msg = UiKit.muted(r.getMessage());
            HBox row = new HBox(12, icon, new VBox(2, UiKit.label(r.getCheckName(), "strong"), msg));
            row.setAlignment(Pos.TOP_LEFT);
            box.getChildren().add(row);
        }
        return box;
    }

    private static VBox decisionSection(Decision d) {
        String amount = d.isApproved() ? UiKit.money(d.getApprovedAmount()) : "-";
        return new VBox(12,
                UiKit.label("Decision", "section-title"),
                info("Result", d.isApproved() ? "Approved" : "Rejected",
                        "Decision date", DetailsText.date(d.getDecisionDate()),
                        "Approved amount", amount,
                        "Rule used", "Min score " + d.getMinCreditScoreUsed() + ", up to "
                                + UiKit.plain(d.getMultiplierUsed()) + " x monthly income"),
                UiKit.muted(d.getReasonSummary()),
                checks(d));
    }

    private static VBox recordSection(DisbursementRecord r) {
        return new VBox(12,
                UiKit.label("Disbursement", "section-title"),
                info("Record", r.getRecordId(),
                        "Amount", UiKit.money(r.getAmount()),
                        "Approval date", DetailsText.date(r.getApprovalDate()),
                        "Scheduled date", DetailsText.date(r.getScheduledDate()) + "  (" + UiKit.daysUntil(r.getScheduledDate()) + ")"));
    }

    // ---------- public dialogs ----------

    /** UC7 / UC11: everything about one application. */
    public static void showApplication(AppContext ctx, LoanApplication a) {
        VBox body = new VBox(18);
        body.setPadding(new Insets(6));
        body.getChildren().add(header(UiKit.loanIcon(a.getLoanType().getName()), a.getApplicationId(),
                a.getLoanType().getName() + " loan  |  " + a.getCustomer().getFullName(), UiKit.badge(a.getCurrentState())));
        body.getChildren().add(info(
                "Requested amount", UiKit.money(a.getRequestedAmount()),
                "Submitted on", DetailsText.date(a.getSubmissionDate()),
                "Income at submission", UiKit.money(a.getIncomeAtSubmission()),
                "Credit score at submission", String.valueOf(a.getCreditScoreAtSubmission())));
        if (a.getNote() != null && !a.getNote().isEmpty()) {
            body.getChildren().add(UiKit.badge("Note: " + a.getNote(), "under-review"));
        }
        body.getChildren().addAll(new Separator(), UiKit.label("Status history", "section-title"), timeline(a));
        if (a.getDecision() != null) {
            body.getChildren().addAll(new Separator(), decisionSection(a.getDecision()));
        }
        if (a.getDisbursementRecord() != null) {
            body.getChildren().addAll(new Separator(), recordSection(a.getDisbursementRecord()));
        }
        open(ctx, "Application " + a.getApplicationId(), body);
    }

    /** UC8: why the application was approved or rejected. */
    public static void showDecision(AppContext ctx, LoanApplication a, Decision d) {
        VBox body = new VBox(18);
        body.setPadding(new Insets(6));
        body.getChildren().addAll(
                header(d.isApproved() ? UiKit.I_CHECK : UiKit.I_CANCEL, "Decision for " + a.getApplicationId(),
                        a.getLoanType().getName() + " loan of " + UiKit.money(a.getRequestedAmount()),
                        UiKit.badge(d.isApproved() ? "Approved" : "Rejected")),
                decisionSection(d));
        open(ctx, "Decision " + a.getApplicationId(), body);
    }

    /** UC9 / UC12: one disbursement record. */
    public static void showRecord(AppContext ctx, DisbursementRecord r) {
        LoanApplication a = r.getApplication();
        VBox body = new VBox(18);
        body.setPadding(new Insets(6));
        body.getChildren().addAll(
                header(UiKit.I_WALLET, r.getRecordId(), a.getApplicationId() + "  |  " + a.getLoanType().getName()
                        + " loan  |  " + a.getCustomer().getFullName(), UiKit.badge(UiKit.daysUntil(r.getScheduledDate()), "info")),
                recordSection(r));
        open(ctx, "Disbursement " + r.getRecordId(), body);
    }

    /** Shown right after the customer submits (UC4 -> UC5 -> UC6). */
    public static void showResult(AppContext ctx, LoanApplication a) {
        String state = a.getCurrentState();
        String iconPath;
        String color;
        String title;
        String sub;
        if (state.equals("Approved") || state.equals("Disbursed")) {
            iconPath = UiKit.I_CHECK;
            color = UiKit.GREEN;
            title = "Congratulations, your loan is approved!";
            sub = a.getDisbursementRecord() == null ? "Your loan has been approved."
                    : UiKit.money(a.getDisbursementRecord().getAmount()) + " will be disbursed on "
                      + DetailsText.date(a.getDisbursementRecord().getScheduledDate()) + ".";
        } else if (state.equals("Rejected")) {
            iconPath = UiKit.I_CANCEL;
            color = UiKit.RED;
            title = "Your application was not approved";
            sub = "See the reasons below. You can apply again with a different amount.";
        } else {
            iconPath = UiKit.I_INFO;
            color = UiKit.AMBER;
            title = "Your application is under review";
            sub = a.getNote() == null ? "A decision will be made soon." : a.getNote();
        }
        Label t = UiKit.label(title, "h1");
        t.setWrapText(true);
        Label s = UiKit.muted(sub);
        VBox top = new VBox(10, UiKit.icon(iconPath, 64, color), t, s,
                UiKit.label(a.getApplicationId() + "  |  " + a.getLoanType().getName() + " loan  |  "
                        + UiKit.money(a.getRequestedAmount()), "muted-small"));
        top.setAlignment(Pos.CENTER);
        s.setAlignment(Pos.CENTER);
        VBox body = new VBox(18, top);
        body.setPadding(new Insets(10));
        if (a.getDecision() != null) {
            body.getChildren().addAll(new Separator(), UiKit.label("Eligibility checks", "section-title"), checks(a.getDecision()));
        }
        open(ctx, "Application result", body);
    }
}
