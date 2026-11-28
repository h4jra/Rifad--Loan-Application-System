package rifad.ui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import rifad.model.User;

/** Sidebar + top bar layout shared by the customer and admin dashboards. */
public class DashboardShell extends BorderPane {
    protected final AppContext ctx;
    private final VBox navBox = new VBox(4);
    private final StackPane content = new StackPane();
    private final Label title = new Label();
    private final Map<String, Supplier<Node>> pages = new LinkedHashMap<String, Supplier<Node>>();
    private final Map<String, Button> navButtons = new LinkedHashMap<String, Button>();

    public DashboardShell(AppContext ctx, String roleText) {
        this.ctx = ctx;
        User user = ctx.auth.getCurrentUser();

        // ----- sidebar -----
        Button logout = navButton("Logout", UiKit.I_LOGOUT);
        logout.getStyleClass().add("nav-logout");
        logout.setOnAction(e -> {
            if (ctx.confirm("Log out?", "You will return to the login screen.")) {
                ctx.auth.logout();
                ctx.showLogin();
            }
        });
        VBox side = new VBox(16, ctx.logo(170), UiKit.label("MENU", "sidebar-caption"), navBox,
                UiKit.spacer(), logout);
        side.getStyleClass().add("sidebar");
        side.setPrefWidth(236);
        side.setMinWidth(236);
        setLeft(side);

        // ----- top bar -----
        title.getStyleClass().add("page-title");
        Label date = UiKit.label(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")),
                "muted-small");
        VBox titleBox = new VBox(2, title, date);
        VBox who = new VBox(1, UiKit.label(user.getFullName(), "strong"), UiKit.label(roleText, "muted-small"));
        Label storage = UiKit.badge("Storage: " + ctx.console.storageName(), "info");
        HBox top = new HBox(12, titleBox, UiKit.spacer(), storage, UiKit.avatar(user.getFullName(), 40), who);
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("topbar");

        // ----- page area -----
        content.setPadding(new Insets(24));
        content.setAlignment(Pos.TOP_LEFT);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        VBox center = new VBox(top, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        setCenter(center);
    }

    private Button navButton(String text, String iconPath) {
        Button b = new Button(text);
        b.setGraphic(UiKit.icon(iconPath, 20, null));
        b.getStyleClass().add("nav-button");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setAlignment(Pos.CENTER_LEFT);
        return b;
    }

    /** Adds a menu entry. The page is rebuilt every time it is opened, so it always shows fresh data. */
    protected void addPage(String name, String iconPath, Supplier<Node> builder) {
        Button b = navButton(name, iconPath);
        b.setOnAction(e -> open(name));
        pages.put(name, builder);
        navButtons.put(name, b);
        navBox.getChildren().add(b);
    }

    public void open(String name) {
        for (Map.Entry<String, Button> entry : navButtons.entrySet()) {
            entry.getValue().getStyleClass().remove("nav-selected");
        }
        navButtons.get(name).getStyleClass().add("nav-selected");
        title.setText(name);

        Node page = pages.get(name).get();
        content.getChildren().setAll(page);
        FadeTransition fade = new FadeTransition(Duration.millis(220), page);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(220), page);
        slide.setFromY(12);
        slide.setToY(0);
        new ParallelTransition(fade, slide).play();
    }
}
