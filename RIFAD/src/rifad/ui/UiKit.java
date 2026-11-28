package rifad.ui;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import javafx.animation.ScaleTransition;
import javafx.beans.property.StringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

/** Small building blocks shared by all screens (icons, cards, badges, fields, animations). */
public class UiKit {
    public static final String NAVY = "#0B2557";
    public static final String BLUE = "#1565D8";
    public static final String LIGHT = "#EAF3FF";
    public static final String MUTED = "#5B7194";
    public static final String GREEN = "#1B8A4A";
    public static final String GREEN_BG = "#E3F6EA";
    public static final String RED = "#C62828";
    public static final String RED_BG = "#FDE7E7";
    public static final String AMBER = "#B26A00";
    public static final String AMBER_BG = "#FFF3DC";
    public static final String TEAL = "#0E7C66";
    public static final String TEAL_BG = "#DDF5EF";

    // Icon shapes: Material Design Icons (Apache License 2.0), drawn on a 24 x 24 grid
    public static final String I_DASHBOARD = "M3 13h8V3H3v10zm0 8h8v-6H3v6zm10 0h8V11h-8v10zm0-18v6h8V3h-8z";
    public static final String I_ADD = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm5 11h-4v4h-2v-4H7v-2h4V7h2v4h4v2z";
    public static final String I_LIST = "M3 13h2v-2H3v2zm0 4h2v-2H3v2zm0-8h2V7H3v2zm4 4h14v-2H7v2zm0 4h14v-2H7v2zM7 7v2h14V7H7z";
    public static final String I_WALLET = "M21 18v1c0 1.1-.9 2-2 2H5c-1.11 0-2-.9-2-2V5c0-1.1.89-2 2-2h14c1.1 0 2 .9 2 2v1h-9c-1.11 0-2 .9-2 2v8c0 1.1.89 2 2 2h9zm-9-2h10V8H12v8zm4-2.5c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5z";
    public static final String I_ACCOUNT = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 3c1.66 0 3 1.34 3 3s-1.34 3-3 3-3-1.34-3-3 1.34-3 3-3zm0 14.2c-2.5 0-4.71-1.28-6-3.22.03-1.99 4-3.08 6-3.08 1.99 0 5.97 1.09 6 3.08-1.29 1.94-3.5 3.22-6 3.22z";
    public static final String I_PERSON = "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z";
    public static final String I_LOGOUT = "M10.09 15.59L11.5 17l5-5-5-5-1.41 1.41L12.67 11H3v2h9.67l-2.58 2.59zM19 3H5a2 2 0 0 0-2 2v4h2V5h14v14H5v-4H3v4a2 2 0 0 0 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2z";
    public static final String I_TUNE = "M3 17v2h6v-2H3zM3 5v2h10V5H3zm10 16v-2h8v-2h-8v-2h-2v6h2zM7 9v2H3v2h4v2h2V9H7zm14 4v-2H11v2h10zm-6-4h2V7h4V5h-4V3h-2v6z";
    public static final String I_GROUP = "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z";
    public static final String I_CAR = "M18.92 6.01C18.72 5.42 18.16 5 17.5 5h-11c-.66 0-1.21.42-1.42 1.01L3 12v8c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-1h12v1c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-8l-2.08-5.99zM6.5 16c-.83 0-1.5-.67-1.5-1.5S5.67 13 6.5 13s1.5.67 1.5 1.5S7.33 16 6.5 16zm11 0c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5zM5 11l1.5-4.5h11L19 11H5z";
    public static final String I_HOME = "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z";
    public static final String I_PRINT = "M19 8H5c-1.66 0-3 1.34-3 3v6h4v4h12v-4h4v-6c0-1.66-1.34-3-3-3zm-3 11H8v-5h8v5zm3-7c-.55 0-1-.45-1-1s.45-1 1-1 1 .45 1 1-.45 1-1 1zm-1-9H6v4h12V3z";
    public static final String I_DATABASE = "M12 3C7.58 3 4 4.79 4 7v10c0 2.21 3.59 4 8 4s8-1.79 8-4V7c0-2.21-3.58-4-8-4zm6 14c0 .5-2.13 2-6 2s-6-1.5-6-2v-2.23c1.61.78 3.72 1.23 6 1.23s4.39-.45 6-1.23V17zm0-4.55c-1.3.95-3.58 1.55-6 1.55s-4.7-.6-6-1.55V9.64c1.47.83 3.61 1.36 6 1.36s4.53-.53 6-1.36v2.81zM12 9C8.13 9 6 7.5 6 7s2.13-2 6-2 6 1.5 6 2-2.13 2-6 2z";
    public static final String I_BANK = "M4 10v7h3v-7H4zm6 0v7h3v-7h-3zM2 22h19v-3H2v3zm14-12v7h3v-7h-3zm-4.5-9L2 6v2h19V6l-9.5-5z";
    public static final String I_CHECK = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z";
    public static final String I_CANCEL = "M12 2C6.47 2 2 6.47 2 12s4.47 10 10 10 10-4.47 10-10S17.53 2 12 2zm5 13.59L15.59 17 12 13.41 8.41 17 7 15.59 10.59 12 7 8.41 8.41 7 12 10.59 15.59 7 17 8.41 13.41 12 17 15.59z";
    public static final String I_INFO = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z";
    public static final String I_CALENDAR = "M19 4h-1V2h-2v2H8V2H6v2H5c-1.11 0-1.99.9-1.99 2L3 20a2 2 0 0 0 2 2h14c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 16H5V9h14v11z";
    public static final String I_EYE = "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z";
    public static final String I_SEARCH = "M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z";
    public static final String I_TREND = "M16 6l2.29 2.29-4.88 4.88-4-4L2 16.59 3.41 18l6-6 4 4 6.3-6.29L22 12V6z";

    // ---------- icons ----------

    /** An icon of the given size; color null means the stylesheet decides the colour. */
    public static StackPane icon(String path, double size, String color) {
        SVGPath shape = new SVGPath();
        shape.setContent(path);
        shape.getStyleClass().add("svg-icon");
        if (color != null) {
            shape.setStyle("-fx-fill: " + color + ";");
        }
        shape.setScaleX(size / 24.0);
        shape.setScaleY(size / 24.0);
        StackPane box = new StackPane(new Group(shape));
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        return box;
    }

    /** Icon inside a soft rounded square. */
    public static StackPane iconBadge(String path, double iconSize, String color, String background) {
        StackPane box = new StackPane(icon(path, iconSize, color));
        double side = iconSize * 2;
        box.setMinSize(side, side);
        box.setPrefSize(side, side);
        box.setMaxSize(side, side);
        box.setStyle("-fx-background-color: " + background + "; -fx-background-radius: 12;");
        return box;
    }

    public static String loanIcon(String loanType) {
        if (loanType.equals("Auto")) return I_CAR;
        if (loanType.equals("Home")) return I_HOME;
        return I_PERSON;
    }

    // ---------- text ----------

    public static Label label(String text, String styleClass) {
        Label l = new Label(text);
        l.getStyleClass().add(styleClass);
        return l;
    }

    public static Label muted(String text) {
        Label l = label(text, "muted");
        l.setWrapText(true);
        return l;
    }

    /** Coloured pill: Submitted, Under Review, Approved, Rejected, Disbursed. */
    public static Label badge(String state) {
        String kind = state.toLowerCase().replace(' ', '-');
        if (!kind.matches("submitted|under-review|approved|rejected|disbursed|completed")) {
            kind = "info";
        }
        return badge(state, kind);
    }

    public static Label badge(String text, String kind) {
        Label l = new Label(text);
        l.getStyleClass().addAll("badge", "badge-" + kind);
        l.setMinWidth(Region.USE_PREF_SIZE);
        return l;
    }

    public static Label avatar(String fullName, double size) {
        Label a = new Label(initials(fullName));
        a.getStyleClass().add("avatar");
        a.setMinSize(size, size);
        a.setPrefSize(size, size);
        a.setMaxSize(size, size);
        a.setStyle("-fx-font-size: " + (size * 0.38) + "px;");
        return a;
    }

    public static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        String result = parts[0].substring(0, 1);
        if (parts.length > 1) {
            result += parts[parts.length - 1].substring(0, 1);
        }
        return result.toUpperCase();
    }

    public static String firstName(String name) {
        return name.trim().split("\\s+")[0];
    }

    // ---------- containers ----------

    public static VBox card(double spacing, Node... children) {
        VBox box = new VBox(spacing, children);
        box.getStyleClass().add("card");
        return box;
    }

    public static VBox statCard(String title, String value, String sub, String iconPath, String color, String background) {
        HBox top = new HBox(label(title, "stat-title"), spacer(), iconBadge(iconPath, 18, color, background));
        top.setAlignment(Pos.CENTER_LEFT);
        Label v = label(value, "stat-value");
        Label s = label(sub, "muted-small");
        // on a narrow window the text wraps onto a second line instead of being cut with "..."
        v.setWrapText(true);
        s.setWrapText(true);
        top.getChildren().get(0).setManaged(true);
        ((Label) top.getChildren().get(0)).setWrapText(true);
        VBox card = new VBox(8, top, v, s);
        card.getStyleClass().add("stat-card");
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        hoverLift(card);
        return card;
    }

    /** Keeps these labels at full width (they are never cut with "..."). */
    public static void keep(Region... regions) {
        for (Region r : regions) r.setMinWidth(Region.USE_PREF_SIZE);
    }

    public static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    public static void grow(Region... regions) {
        for (Region r : regions) {
            r.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(r, Priority.ALWAYS);
        }
    }

    /** Label above an input, with an optional hint underneath. */
    public static VBox field(String labelText, Node input, Label hint) {
        VBox box = new VBox(6, label(labelText, "form-label"), input);
        if (hint != null) {
            hint.getStyleClass().add("muted-small");
            box.getChildren().add(hint);
        }
        return box;
    }

    /** Amount box with a "PKR" prefix, like banking apps. */
    public static HBox moneyField(TextField input, boolean big) {
        Label prefix = label("PKR", "money-prefix");
        input.getStyleClass().add("money-input");
        HBox box = new HBox(8, prefix, input);
        box.getStyleClass().add("money-field");
        if (big) {
            box.getStyleClass().add("money-big");
        }
        box.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(input, Priority.ALWAYS);
        input.focusedProperty().addListener((o, was, now) -> {
            if (now) box.getStyleClass().add("money-focused");
            else box.getStyleClass().remove("money-focused");
        });
        return box;
    }

    // ---------- buttons and animation ----------

    public static Button button(String text, String iconPath, String... styleClasses) {
        Button b = new Button(text);
        if (iconPath != null) {
            b.setGraphic(icon(iconPath, 16, null));
            b.setGraphicTextGap(8);
        }
        b.getStyleClass().addAll(styleClasses);
        b.setMinWidth(Region.USE_PREF_SIZE);
        hoverLift(b);
        return b;
    }

    /** Grows the node slightly while the mouse is over it. */
    public static void hoverLift(Node node) {
        ScaleTransition up = new ScaleTransition(Duration.millis(130), node);
        up.setToX(1.025);
        up.setToY(1.025);
        ScaleTransition down = new ScaleTransition(Duration.millis(130), node);
        down.setToX(1);
        down.setToY(1);
        node.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> { down.stop(); up.playFromStart(); });
        node.addEventHandler(MouseEvent.MOUSE_EXITED, e -> { up.stop(); down.playFromStart(); });
    }

    // ---------- formatting ----------

    public static String money(double v) { return String.format("PKR %,.0f", v); }

    public static String plain(double v) { return String.format("%,.0f", v); }

    /** Reads "1,500,000" or "1500000"; throws NumberFormatException when it is not a number. */
    public static double parseMoney(String text) {
        return Double.parseDouble(text.trim().replace(",", ""));
    }

    public static Double tryParseMoney(String text) {
        try {
            return parseMoney(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String scoreBand(int score) {
        if (score < 580) return "Poor";
        if (score < 670) return "Fair";
        if (score < 740) return "Good";
        if (score < 800) return "Very good";
        return "Excellent";
    }

    public static String daysUntil(LocalDate date) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), date);
        if (days < 0) return "Completed";
        if (days == 0) return "Today";
        if (days == 1) return "Tomorrow";
        return "In " + days + " days";
    }

    public static String greeting() {
        int hour = java.time.LocalTime.now().getHour();
        if (hour < 12) return "Good morning";
        if (hour < 17) return "Good afternoon";
        return "Good evening";
    }

    // ---------- password box with show / hide ----------

    public static class PasswordBox extends StackPane {
        private final PasswordField hidden = new PasswordField();
        private final TextField shown = new TextField();

        public PasswordBox(String prompt) {
            hidden.setPromptText(prompt);
            shown.setPromptText(prompt);
            hidden.getStyleClass().add("with-eye");
            shown.getStyleClass().add("with-eye");
            shown.textProperty().bindBidirectional(hidden.textProperty());
            shown.setVisible(false);
            shown.setManaged(false);

            Button eye = new Button();
            eye.setGraphic(icon(I_EYE, 18, null));
            eye.getStyleClass().add("eye-button");
            eye.setFocusTraversable(false);
            eye.setOnAction(e -> {
                boolean show = !shown.isVisible();
                shown.setVisible(show);
                shown.setManaged(show);
                hidden.setVisible(!show);
                hidden.setManaged(!show);
            });
            StackPane.setAlignment(eye, Pos.CENTER_RIGHT);
            StackPane.setMargin(eye, new Insets(0, 6, 0, 0));
            getChildren().addAll(hidden, shown, eye);
        }

        public String getText() { return hidden.getText(); }
        public StringProperty textProperty() { return hidden.textProperty(); }
        public PasswordField field() { return hidden; }
        public TextField visibleField() { return shown; }
    }
}
