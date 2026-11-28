package rifad.ui;

import java.sql.SQLException;
import java.util.List;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import rifad.persistence.ResultTable;
import rifad.persistence.SqlResult;
import rifad.persistence.SqlScript;

/**
 * Admin page "Database Console": type SQL commands and run them on the database, as in the lecture
 * (DDL, DML and DCL). SELECT results are shown as a table; other commands show a message.
 */
public class SqlConsolePane extends VBox {
    private static final String[] EXAMPLES = {
        "SELECT * FROM Student",
        "SELECT Name, Age FROM Student WHERE Age > 18 ORDER BY Age DESC",
        "SELECT COUNT(*), AVG(Age) FROM Student",
        "INSERT INTO Student VALUES (11, 'Omar', 25)",
        "UPDATE Student SET Age = 21 WHERE StudentID = 1",
        "DELETE FROM Student WHERE StudentID = 11",
        "ALTER TABLE Student ADD Email VARCHAR(100)",
        "CREATE TABLE Course (CourseID INT PRIMARY KEY, Title VARCHAR(50) NOT NULL)",
        "TRUNCATE TABLE Course",
        "DROP TABLE Course",
        "GRANT SELECT, INSERT ON Student TO user1",
        "REVOKE INSERT ON Student FROM user1",
        "SHOW TABLES",
        "DESCRIBE applications",
        "SELECT * FROM users",
        "SELECT application_id, loan_type, requested_amount, state FROM applications"
    };

    private final AppContext ctx;
    private final ComboBox<String> userBox = new ComboBox<String>();
    private final TextArea input = new TextArea();
    private final VBox results = new VBox(12);

    public SqlConsolePane(AppContext ctx) {
        this.ctx = ctx;
        setSpacing(16);

        if (!ctx.console.isAvailable()) {
            VBox card = UiKit.card(10, UiKit.icon(UiKit.I_INFO, 40, UiKit.BLUE),
                    UiKit.label("The database console is not used with file storage", "section-title"),
                    UiKit.muted("Current storage: " + ctx.console.storageName()
                            + ". Your data is saved in CSV files (rifad_data/files)."));
            card.setAlignment(Pos.CENTER);
            getChildren().add(card);
            return;
        }

        HBox info = new HBox(12, UiKit.icon(UiKit.I_INFO, 22, UiKit.BLUE),
                UiKit.muted("Connected to " + ctx.console.storageName() + " - " + ctx.console.storageDescription()));
        info.getStyleClass().add("hint-box");
        info.setAlignment(Pos.CENTER_LEFT);
        ((Label) info.getChildren().get(1)).setWrapText(true);

        userBox.getItems().addAll("admin", "user1");
        userBox.setEditable(true);
        userBox.setValue("admin");
        userBox.setPrefWidth(130);

        ComboBox<String> examples = new ComboBox<String>(FXCollections.observableArrayList(EXAMPLES));
        examples.setPromptText("Example commands...");
        examples.setPrefWidth(380);
        examples.setOnAction(e -> {
            if (examples.getValue() != null) input.setText(examples.getValue());
        });

        Button run = UiKit.button("Run", UiKit.I_CHECK);
        run.setOnAction(e -> runStatements());
        Button clear = UiKit.button("Clear output", UiKit.I_CANCEL, "secondary");
        clear.setOnAction(e -> results.getChildren().clear());

        HBox bar = new HBox(10, UiKit.label("Run as", "strong"), userBox, examples, UiKit.spacer(), clear, run);
        bar.setAlignment(Pos.CENTER_LEFT);

        input.setPromptText("Type one or more SQL commands, separated by ;");
        input.setPrefRowCount(4);
        input.getStyleClass().add("sql-input");

        Label hint = UiKit.muted("Only admin may run CREATE, ALTER, DROP, TRUNCATE, GRANT and REVOKE. "
                + "user1 has no rights until admin grants them. Tables of RIFAD itself: users, applications, "
                + "state_history, check_results, disbursements, eligibility_rules.");
        hint.setWrapText(true);

        VBox editor = UiKit.card(12, bar, input, hint);

        ScrollPane scroll = new ScrollPane(results);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(360);
        scroll.setMinHeight(200);
        scroll.getStyleClass().add("page-scroll");
        results.setPadding(new Insets(2));

        getChildren().addAll(info, editor, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
    }

    private void runStatements() {
        String dbUser = userBox.getValue() == null ? "admin" : userBox.getValue().trim().toLowerCase();
        for (String sql : SqlScript.split(input.getText())) {
            Label command = UiKit.label(dbUser + "> " + sql, "sql-command");
            command.setWrapText(true);
            VBox block = new VBox(8, command);
            block.getStyleClass().add("sql-block");
            try {
                SqlResult result = ctx.console.run(dbUser, sql);
                if (result.getTable() != null) {
                    block.getChildren().addAll(tableOf(result.getTable()),
                            UiKit.muted(result.getTable().size() + " row(s)"));
                } else {
                    Label ok = UiKit.label(result.toText(), "sql-ok");
                    ok.setWrapText(true);
                    block.getChildren().add(ok);
                }
            } catch (SQLException | RuntimeException ex) {
                Label error = UiKit.label("ERROR: " + ex.getMessage(), "sql-error");
                error.setWrapText(true);
                block.getChildren().add(error);
            }
            results.getChildren().add(0, block);
        }
    }

    private static TableView<List<Object>> tableOf(ResultTable data) {
        TableView<List<Object>> table = new TableView<List<Object>>();
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        for (int i = 0; i < data.getColumns().size(); i++) {
            final int index = i;
            TableColumn<List<Object>, String> col = new TableColumn<List<Object>, String>(data.getColumns().get(i));
            col.setCellValueFactory(cell -> {
                Object v = cell.getValue().get(index);
                return new SimpleStringProperty(v == null ? "NULL" : v.toString());
            });
            col.setPrefWidth(Math.max(90, data.getColumns().get(i).length() * 11 + 40));
            table.getColumns().add(col);
        }
        table.setItems(FXCollections.observableArrayList(data.getRows()));
        table.setPrefHeight(Math.min(300, 56 + 34 * Math.max(1, data.size())));
        table.setPlaceholder(new Label("No rows"));
        return table;
    }
}
