package rifad;

import javafx.application.Application;
import java.io.File;

import javafx.stage.Stage;
import rifad.persistence.FilePersistenceHandler;
import rifad.ui.AppContext;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        // Data is always kept in plain CSV files (rifad_data/files); nothing is asked at start-up.
        AppContext ctx = new AppContext(stage, new FilePersistenceHandler(new File("rifad_data/files")));
        // sample customers and loans, only the very first time (while the storage is still empty)
        if (ctx.profile.openAllCustomers().isEmpty()) {
            DemoData.load(ctx);
        }
        ctx.showLogin();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
