package rifad.ui;

import java.util.function.Consumer;
import java.util.function.Function;

import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import rifad.model.LoanApplication;

public class TableHelper {

    public static <S> TableColumn<S, String> addColumn(TableView<S> table, String title, double width,
                                                       Function<S, String> getter) {
        TableColumn<S, String> col = new TableColumn<S, String>(title);
        col.setCellValueFactory(cd -> new SimpleStringProperty(getter.apply(cd.getValue())));
        col.setPrefWidth(width);
        table.getColumns().add(col);
        return col;
    }

    /** A column that shows its value as a coloured pill. */
    public static <S> void addBadgeColumn(TableView<S> table, String title, double width,
                                          Function<S, String> getter) {
        TableColumn<S, String> col = new TableColumn<S, String>(title);
        col.setCellValueFactory(cd -> new SimpleStringProperty(getter.apply(cd.getValue())));
        col.setPrefWidth(width);
        col.setCellFactory(c -> new TableCell<S, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : UiKit.badge(item));
            }
        });
        table.getColumns().add(col);
    }

    /** State column: green for Approved/Disbursed, red for Rejected (UC7). */
    public static void addStateColumn(TableView<LoanApplication> table) {
        addBadgeColumn(table, "Status", 130, a -> a.getCurrentState());
    }

    /** Fills the width, shows a message when empty, and opens a row on double-click. */
    public static <S> void setup(TableView<S> table, String emptyText, Consumer<S> onOpen) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        Label placeholder = new Label(emptyText);
        placeholder.getStyleClass().add("muted");
        table.setPlaceholder(placeholder);
        table.setPrefHeight(430);
        table.setRowFactory(tv -> {
            TableRow<S> row = new TableRow<S>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    onOpen.accept(row.getItem());
                }
            });
            return row;
        });
    }
}
