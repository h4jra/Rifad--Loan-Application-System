package rifad.ui;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import rifad.controller.AuthController;
import rifad.controller.DatabaseConsoleController;
import rifad.controller.DisbursementController;
import rifad.controller.EligibilityRuleController;
import rifad.controller.LoanApplicationController;
import rifad.controller.ProfileController;
import rifad.model.Admin;
import rifad.model.Customer;
import rifad.model.DisbursementRecord;
import rifad.model.LoanApplication;
import rifad.persistence.PersistenceHandler;
import rifad.model.DisbursementLog;
import rifad.repository.ApplicationRepository;
import rifad.repository.UserRepository;
import rifad.service.EligibilityService;

/** Creates and connects every object once; the screens only talk to the controllers held here. */
public class AppContext {
    public final PersistenceHandler persistence;          // where the data is stored: File, MySQL or Oracle
    public final UserRepository userRepository;
    public final ApplicationRepository applicationRepository;
    public final EligibilityService eligibilityService;
    public final DisbursementLog disbursementLog = new DisbursementLog();

    public final AuthController auth;
    public final ProfileController profile;
    public final LoanApplicationController loans;
    public final DisbursementController disbursements;
    public final EligibilityRuleController rules;
    public final DatabaseConsoleController console;

    private final Stage stage;
    private final StackPane pageHolder = new StackPane();
    private final Label toast = new Label();
    private final String css;
    private SequentialTransition toastAnimation;

    public AppContext(Stage stage, PersistenceHandler persistence) {
        this.stage = stage;
        this.persistence = persistence;
        this.console = new DatabaseConsoleController(persistence);
        this.eligibilityService = new EligibilityService(persistence);
        this.rules = new EligibilityRuleController(eligibilityService);
        this.userRepository = new UserRepository(persistence);
        this.applicationRepository = new ApplicationRepository(persistence);
        this.auth = new AuthController(userRepository);
        this.profile = new ProfileController(userRepository);
        this.loans = new LoanApplicationController(
                applicationRepository, userRepository, eligibilityService, disbursementLog);
        this.disbursements = new DisbursementController(disbursementLog, applicationRepository);

        // load what was saved the last time the program ran
        userRepository.restore(persistence.loadUsers());
        applicationRepository.restore(persistence.loadApplications(
                id -> (Customer) userRepository.findById(id)));
        List<DisbursementRecord> stored = new ArrayList<DisbursementRecord>();
        for (LoanApplication a : applicationRepository.findAll()) {
            if (a.getDisbursementRecord() != null) {
                stored.add(a.getDisbursementRecord());
            }
        }
        disbursementLog.restore(stored);

        // seeded admin account (there is no admin registration screen); only created the first time
        if (userRepository.findById("ADM-001") == null) {
            userRepository.addUser(new Admin("ADM-001", "System Admin", "admin@rifad.com", "Admin@123"));
        }

        URL cssUrl = getClass().getResource("rifad.css");
        css = (cssUrl == null) ? null : cssUrl.toExternalForm();
        if (css == null) {
            System.out.println("[LOG] rifad.css not found in rifad/ui - running without the theme");
        }

        toast.getStyleClass().add("toast");
        toast.setVisible(false);
        toast.setMouseTransparent(true);
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 30, 0));

        StackPane root = new StackPane(pageHolder, toast);
        // size the window to the screen it opens on, so nothing starts outside the display
        javafx.geometry.Rectangle2D screen = javafx.stage.Screen.getPrimary().getVisualBounds();
        double width = Math.min(1240, screen.getWidth());
        double height = Math.min(800, screen.getHeight());
        Scene scene = new Scene(root, width, height);
        if (css != null) {
            scene.getStylesheets().add(css);
        }
        stage.setTitle("RIFAD - Automated Loan Approval System");
        stage.setMinWidth(Math.min(900, screen.getWidth()));
        stage.setMinHeight(Math.min(560, screen.getHeight()));
        stage.setScene(scene);
    }

    /** Switches the whole window to another screen with a short fade. */
    public void show(Parent page) {
        pageHolder.getChildren().setAll(page);
        FadeTransition fade = new FadeTransition(Duration.millis(260), page);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
    }

    public void showLogin()               { show(new LoginScreen(this, "", false)); }
    public void showLogin(String email)   { show(new LoginScreen(this, email, false)); }
    public void showRegister()            { show(new LoginScreen(this, "", true)); }
    public void showCustomerDashboard()   { show(new CustomerDashboard(this)); }
    public void showAdminDashboard()      { show(new AdminDashboard(this)); }

    /** Small message at the bottom of the window that disappears by itself. */
    public void toast(String message) {
        if (toastAnimation != null) {
            toastAnimation.stop();
        }
        toast.setText(message);
        toast.setOpacity(0);
        toast.setVisible(true);
        FadeTransition in = new FadeTransition(Duration.millis(200), toast);
        in.setFromValue(0);
        in.setToValue(1);
        PauseTransition wait = new PauseTransition(Duration.seconds(2.4));
        FadeTransition out = new FadeTransition(Duration.millis(300), toast);
        out.setToValue(0);
        toastAnimation = new SequentialTransition(in, wait, out);
        toastAnimation.setOnFinished(e -> toast.setVisible(false));
        toastAnimation.play();
    }

    /** Gives a dialog the app's colours and keeps it in front of the main window. */
    public void styleDialog(Dialog<?> dialog) {
        dialog.initOwner(stage);
        if (css != null) {
            dialog.getDialogPane().getStylesheets().add(css);
        }
    }

    public void showError(String message) {
        Alert a = new Alert(Alert.AlertType.ERROR, message);
        a.setTitle("RIFAD");
        a.setHeaderText("Please check your input");
        styleDialog(a);
        a.showAndWait();
    }

    public void showInfo(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message);
        a.setTitle("RIFAD");
        a.setHeaderText(null);
        styleDialog(a);
        a.showAndWait();
    }

    public boolean confirm(String header, String text) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.OK, ButtonType.CANCEL);
        a.setTitle("Please confirm");
        a.setHeaderText(header);
        styleDialog(a);
        Optional<ButtonType> result = a.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    public void showText(String header, String text) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(header);
        a.setHeaderText(header);
        TextArea area = new TextArea(text);
        area.setEditable(false);
        area.setPrefSize(520, 320);
        a.getDialogPane().setContent(area);
        styleDialog(a);
        a.showAndWait();
    }

    /** The RIFAD logo scaled to the given width (empty picture if the file is missing). */
    public ImageView logo(double width) {
        ImageView view = new ImageView();
        java.io.InputStream in = getClass().getResourceAsStream("logo.png");
        if (in != null) {
            view.setImage(new Image(in));
        }
        view.setPreserveRatio(true);
        view.setSmooth(true);
        view.setFitWidth(width);
        return view;
    }

    public Stage getStage() { return stage; }
}
