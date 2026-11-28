package rifad.ui;

import java.util.function.Predicate;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import rifad.controller.Validator;

/** UC1: a new customer creates an account (shown in the Register tab of the start screen). */
public class RegisterScreen extends VBox {

    public RegisterScreen(AppContext ctx, Runnable showLoginTab) {

        TextField name = new TextField();
        name.setPromptText("Ali Raza");
        TextField cnic = new TextField();
        cnic.setPromptText("35202-1234567-1");
        TextField email = new TextField();
        email.setPromptText("you@example.com");
        TextField phone = new TextField();
        phone.setPromptText("03001234567");
        UiKit.PasswordBox password = new UiKit.PasswordBox("At least 8 characters");
        UiKit.PasswordBox confirm = new UiKit.PasswordBox("Type it again");
        TextField income = new TextField();
        income.setPromptText("100,000");
        TextField score = new TextField();
        score.setPromptText("300 - 850");

        // live checks: green border when valid, red when not
        watch(name, s -> !Validator.isBlank(s));
        watch(cnic, Validator::isValidCnic);
        watch(email, Validator::isValidEmail);
        watch(phone, Validator::isValidPhone);
        watch(income, s -> { Double v = UiKit.tryParseMoney(s); return v != null && v > 0; });
        watch(score, s -> { try { return Validator.isValidCreditScore(Integer.parseInt(s.trim())); }
                            catch (NumberFormatException e) { return false; } });
        watch(confirm.field(), s -> s.equals(password.getText()));
        watch(confirm.visibleField(), s -> s.equals(password.getText()));

        // password strength meter
        ProgressBar strength = new ProgressBar(0);
        strength.getStyleClass().add("strength-bar");
        strength.setMaxWidth(Double.MAX_VALUE);
        Label strengthText = UiKit.label("Use letters and numbers", "muted-small");
        password.textProperty().addListener((o, a, s) -> {
            int points = 0;
            if (s.length() >= 8) points++;
            if (s.matches(".*[A-Za-z].*") && s.matches(".*\\d.*")) points++;
            if (s.matches(".*[A-Z].*") && s.matches(".*[a-z].*")) points++;
            if (s.matches(".*[^A-Za-z0-9].*") || s.length() >= 12) points++;
            strength.setProgress(points / 4.0);
            strength.getStyleClass().removeAll("weak", "fair", "strong");
            if (s.isEmpty()) {
                strengthText.setText("Use letters and numbers");
            } else if (!Validator.isValidPassword(s)) {
                strength.getStyleClass().add("weak");
                strengthText.setText("Too weak: 8+ characters with a letter and a digit");
            } else if (points < 4) {
                strength.getStyleClass().add("fair");
                strengthText.setText("Good password");
            } else {
                strength.getStyleClass().add("strong");
                strengthText.setText("Strong password");
            }
        });
        VBox passwordBox = new VBox(6, UiKit.label("Password", "form-label"), password, strength, strengthText);

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(14);
        grid.add(UiKit.field("Full name", name, null), 0, 0);
        grid.add(UiKit.field("CNIC", cnic, new Label("13 digits, dashes allowed")), 1, 0);
        grid.add(UiKit.field("Email", email, null), 0, 1);
        grid.add(UiKit.field("Phone", phone, new Label("11 digits")), 1, 1);
        grid.add(passwordBox, 0, 2);
        grid.add(UiKit.field("Confirm password", confirm, null), 1, 2);
        grid.add(UiKit.field("Monthly income", UiKit.moneyField(income, false), null), 0, 3);
        grid.add(UiKit.field("Credit score", score, new Label("Between 300 and 850")), 1, 3);
        javafx.scene.layout.ColumnConstraints col = new javafx.scene.layout.ColumnConstraints();
        col.setPercentWidth(50);
        grid.getColumnConstraints().addAll(col, col);

        Button create = UiKit.button("Create account", null, "big-button");
        create.setMaxWidth(Double.MAX_VALUE);
        create.setDefaultButton(true);
        create.setOnAction(e -> {
            if (!password.getText().equals(confirm.getText())) {
                ctx.showError("The two passwords do not match");
                return;
            }
            try {
                double inc = UiKit.parseMoney(income.getText());
                int sc = Integer.parseInt(score.getText().trim());
                ctx.auth.submitRegistration(name.getText(), cnic.getText(), email.getText(),
                        phone.getText(), password.getText(), inc, sc);
                ctx.showLogin(email.getText().trim());
                ctx.toast("Account created. Please sign in.");
            } catch (NumberFormatException ex) {
                ctx.showError("Please fill all fields correctly");
            } catch (IllegalArgumentException ex) {
                ctx.showError(ex.getMessage());
            }
        });

        Hyperlink back = new Hyperlink("Login");
        back.setOnAction(e -> showLoginTab.run());
        HBox backRow = new HBox(4, UiKit.label("Already have an account?", "muted"), back);
        backRow.setAlignment(Pos.CENTER_LEFT);

        setSpacing(18);
        getChildren().addAll(UiKit.muted("All fields are required. Your income and credit score are used to check every loan you apply for."),
                grid, backRow, create);
    }

    private static void watch(TextInputControl field, Predicate<String> ok) {
        field.textProperty().addListener((o, a, text) -> {
            field.getStyleClass().removeAll("valid", "invalid");
            if (!text.isEmpty()) {
                field.getStyleClass().add(ok.test(text) ? "valid" : "invalid");
            }
        });
    }
}
