package lk.ijse.nirman.app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;

public class NirmanApp extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/lk/ijse/nirman/view/intro.fxml"));

        stage.setTitle("Nirman Furniture Management System");
        stage.getIcons().add(new Image(getClass().getResourceAsStream("/lk/ijse/nirman/images/Icon.png")));
        stage.setScene(new Scene(root, 1366, 768));
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setMaximized(true);
        stage.show();
    }
}
