package rifad.ui;

import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import rifad.model.User;

/**
 * Start screen. The left side shows the RIFAD logo; the right side has two tabs:
 * Login (UC2) and Register (UC1).
 */
public class LoginScreen extends HBox {
    private final AppContext ctx;
    private final StackPane formHolder = new StackPane();
    private ScrollPane right;
    private final Button loginTab = new Button("Login");
    private final Button registerTab = new Button("Register");
    private final VBox loginForm;
    private final VBox registerForm;

    public LoginScreen(AppContext ctx, String prefillEmail, boolean startOnRegister) {
        this.ctx = ctx;

        // ----- right side -----
        loginTab.getStyleClass().add("auth-tab");
        registerTab.getStyleClass().add("auth-tab");
        loginTab.setOnAction(e -> select(false));
        registerTab.setOnAction(e -> select(true));
        HBox tabs = new HBox(loginTab, registerTab);
        tabs.getStyleClass().add("auth-tabs");
        tabs.setAlignment(Pos.CENTER);

        loginForm = buildLoginForm(prefillEmail);
        registerForm = new RegisterScreen(ctx, () -> select(false));
        formHolder.setAlignment(Pos.TOP_LEFT);

        VBox column = new VBox(14,
                UiKit.label("Welcome to RIFAD", "auth-title"),
                UiKit.label("Automated Loan Approval & Disbursement System", "auth-sub"),
                tabs, formHolder);
        VBox.setMargin(tabs, new Insets(22, 0, 10, 0));
        column.setMaxWidth(520);
        column.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);

        // the form keeps its full height; when the window is too short the right side scrolls
        StackPane rightInner = new StackPane(column);
        rightInner.setAlignment(Pos.TOP_CENTER);
        rightInner.setPadding(new Insets(40, 48, 40, 48));
        rightInner.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        right = new ScrollPane(rightInner);
        right.setFitToWidth(true);
        right.setFitToHeight(false);
        right.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        right.getStyleClass().add("form-scroll");
        HBox.setHgrow(right, Priority.ALWAYS);
        right.setPrefWidth(620);

        getChildren().addAll(artPanel(), right);
        select(startOnRegister);
    }

    /** Left half: the RIFAD logo on soft circles. Everything on it is scaled together to fit any window size. */
    private VBox artPanel() {
        Circle outer = new Circle(250, Color.web("#E2EDFD"));
        Circle inner = new Circle(185, Color.web("#F4F8FF"));
        StackPane art = new StackPane(outer, inner, ctx.logo(400));

        VBox features = new VBox(12,
                feature("Instant eligibility decision"),
                feature("A clear reason for every decision"),
                feature("Disbursement within 3 working days"));
        features.setMaxWidth(javafx.scene.layout.Region.USE_PREF_SIZE);

        VBox content = new VBox(24, art, UiKit.label("Smart loans, decided in seconds.", "art-title"), features);
        content.setAlignment(Pos.CENTER);
        javafx.scene.Group group = new javafx.scene.Group(content);

        VBox panel = new VBox(group);
        panel.setAlignment(Pos.CENTER);
        panel.getStyleClass().add("auth-art");
        panel.setPrefWidth(600);
        panel.setMinSize(0, 0);
        // one scale for the whole group: it always fits the width and the height of the window
        javafx.beans.binding.DoubleBinding scale = javafx.beans.binding.Bindings.createDoubleBinding(
                () -> {
                    double w = content.getLayoutBounds().getWidth();
                    double h = content.getLayoutBounds().getHeight();
                    if (w <= 0 || h <= 0 || panel.getHeight() <= 0) return 1.0;
                    double fit = Math.min((panel.getWidth() - 40) / w, (panel.getHeight() - 40) / h);
                    return Math.max(0.2, Math.min(1.0, fit));
                },
                panel.heightProperty(), panel.widthProperty(), content.layoutBoundsProperty());
        content.scaleXProperty().bind(scale);
        content.scaleYProperty().bind(scale);
        HBox.setHgrow(panel, Priority.ALWAYS);
        return panel;
    }

    private static HBox feature(String text) {
        HBox row = new HBox(10, UiKit.icon(UiKit.I_CHECK, 20, UiKit.BLUE), UiKit.label(text, "art-feature"));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** Switches between the Login and Register tabs. */
    private void select(boolean register) {
        loginTab.getStyleClass().remove("auth-tab-selected");
        registerTab.getStyleClass().remove("auth-tab-selected");
        (register ? registerTab : loginTab).getStyleClass().add("auth-tab-selected");
        Node form = register ? registerForm : loginForm;
        formHolder.getChildren().setAll(form);
        if (right != null) right.setVvalue(0);          // always start at the top of the form
        FadeTransition fade = new FadeTransition(Duration.millis(220), form);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
    }

    // ---------- UC2: Login ----------
    private VBox buildLoginForm(String prefillEmail) {
        TextField email = new TextField(prefillEmail);
        email.setPromptText("you@example.com");
        UiKit.PasswordBox password = new UiKit.PasswordBox("Your password");

        Button signIn = UiKit.button("Sign in", null, "big-button");
        signIn.setMaxWidth(Double.MAX_VALUE);
        signIn.setDefaultButton(true);
        signIn.setOnAction(e -> {
            try {
                User user = ctx.auth.verifyUser(email.getText(), password.getText());
                if (user.getRole().equals("Admin")) ctx.showAdminDashboard();
                else ctx.showCustomerDashboard();
                ctx.toast("Welcome, " + UiKit.firstName(user.getFullName()));
            } catch (IllegalArgumentException | IllegalStateException ex) {
                ctx.showError(ex.getMessage());
            }
        });
        email.setOnAction(e -> password.field().requestFocus());

        Hyperlink toRegister = new Hyperlink("Register");
        toRegister.setOnAction(e -> select(true));
        HBox registerRow = new HBox(4, UiKit.label("First time here?", "muted"), toRegister,
                UiKit.label("instead.", "muted"));
        registerRow.setAlignment(Pos.CENTER_LEFT);

        // quick demo logins for the presentation
        Button demoCustomer = UiKit.button("Customer demo", UiKit.I_PERSON, "chip");
        Button demoAdmin = UiKit.button("Admin demo", UiKit.I_BANK, "chip");
        demoCustomer.setOnAction(e -> { email.setText("ali@mail.com"); password.textProperty().set("Pass1234"); });
        demoAdmin.setOnAction(e -> { email.setText("admin@rifad.com"); password.textProperty().set("Admin@123"); });
        HBox demoRow = new HBox(8, UiKit.label("Demo:", "muted-small"), demoCustomer, demoAdmin);
        demoRow.setAlignment(Pos.CENTER_LEFT);

        VBox form = new VBox(18,
                UiKit.field("Email address", email, null),
                UiKit.field("Password", password, null),
                registerRow, signIn, demoRow);
        VBox.setMargin(signIn, new Insets(6, 0, 0, 0));
        return form;
    }
}
