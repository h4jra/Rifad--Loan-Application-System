package rifad.ui;

import java.io.File;
import java.net.URL;
import java.util.Optional;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import rifad.persistence.FilePersistenceHandler;
import rifad.persistence.MySQLHandler;
import rifad.persistence.OracleHandler;
import rifad.persistence.PersistenceException;
import rifad.persistence.PersistenceHandler;

/**
 * Shown once at start-up: where should the data be stored (File, MySQL or Oracle)?
 * Returns the matching PersistenceHandler (Lecture 16, Task 02: a menu to choose the storage).
 */
public final class StorageChoiceDialog {
    private static final File DATA_FOLDER = new File("rifad_data");

    /** The answer: the chosen storage and whether sample customers should be added when it is empty. */
    public static final class Choice {
        public final PersistenceHandler handler;
        public final boolean addSampleData;

        Choice(PersistenceHandler handler, boolean addSampleData) {
            this.handler = handler;
            this.addSampleData = addSampleData;
        }
    }

    private StorageChoiceDialog() { }

    /** Returns the choice, or null when the user closes the dialog. */
    public static Choice ask() {
        ToggleGroup group = new ToggleGroup();
        RadioButton file = new RadioButton();
        RadioButton mysql = new RadioButton();
        RadioButton oracle = new RadioButton();
        VBox fileCard = option(group, file, "File (CSV files)",
                "Plain text files in the folder \"" + DATA_FOLDER.getName() + "/files\". Nothing to install.");
        VBox mysqlCard = option(group, mysql, "MySQL database",
                "Built-in MySQL-style server, with the SQL console.");
        VBox oracleCard = option(group, oracle, "Oracle database",
                "Built-in Oracle-style server, with the SQL console.");
        file.setSelected(true);
        restyle(group);
        group.selectedToggleProperty().addListener((o, a, b) -> restyle(group));

        CheckBox sample = new CheckBox("Add sample customers and loans (only when the storage is empty)");
        sample.setSelected(true);

        ImageView logo = new ImageView();
        java.io.InputStream in = StorageChoiceDialog.class.getResourceAsStream("logo.png");
        if (in != null) {
            logo.setImage(new Image(in));
        }
        logo.setPreserveRatio(true);
        logo.setFitWidth(200);

        Label title = new Label("Where should RIFAD keep its data?");
        title.getStyleClass().add("section-title");
        title.setWrapText(true);
        Label sub = new Label("Your data is saved there and loaded again next time.");
        sub.getStyleClass().add("muted");
        sub.setWrapText(true);

        VBox box = new VBox(12, logo, title, sub, fileCard, mysqlCard, oracleCard, sample);
        box.setPadding(new Insets(8, 6, 4, 6));
        box.setPrefWidth(560);
        box.setMinWidth(560);
        box.setAlignment(Pos.TOP_LEFT);

        Dialog<ButtonType> dialog = new Dialog<ButtonType>();
        dialog.setTitle("RIFAD - Data storage");
        dialog.setHeaderText(null);
        dialog.setGraphic(null);
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        URL css = StorageChoiceDialog.class.getResource("rifad.css");
        if (css != null) {
            dialog.getDialogPane().getStylesheets().add(css.toExternalForm());
        }
        ((javafx.scene.control.Button) dialog.getDialogPane().lookupButton(ButtonType.OK)).setText("Continue");
        ((javafx.scene.control.Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Exit");

        while (true) {
            Optional<ButtonType> answer = dialog.showAndWait();
            if (!answer.isPresent() || answer.get() != ButtonType.OK) {
                return null;
            }
            try {
                PersistenceHandler handler;
                if (file.isSelected())       handler = new FilePersistenceHandler(new File(DATA_FOLDER, "files"));
                else if (mysql.isSelected()) handler = new MySQLHandler(DATA_FOLDER);
                else                         handler = new OracleHandler(DATA_FOLDER);
                return new Choice(handler, sample.isSelected());
            } catch (PersistenceException e) {
                Alert a = new Alert(Alert.AlertType.ERROR, e.getMessage());
                a.setHeaderText(null);
                a.showAndWait();
            }
        }
    }

    private static VBox option(ToggleGroup group, RadioButton radio, String title, String text) {
        radio.setToggleGroup(group);
        radio.setText(title);
        radio.getStyleClass().add("storage-radio");
        Label desc = new Label(text);
        desc.getStyleClass().add("muted-small");
        desc.setWrapText(true);
        VBox card = new VBox(4, radio, desc);
        card.getStyleClass().add("type-card");
        card.setPadding(new Insets(12, 16, 12, 16));
        card.setOnMouseClicked(e -> radio.setSelected(true));
        radio.setUserData(card);
        UiKit.hoverLift(card);
        return card;
    }

    private static void restyle(ToggleGroup group) {
        for (javafx.scene.control.Toggle t : group.getToggles()) {
            VBox card = (VBox) ((RadioButton) t).getUserData();
            card.getStyleClass().remove("type-card-selected");
            if (t.isSelected()) {
                card.getStyleClass().add("type-card-selected");
            }
        }
    }

}
