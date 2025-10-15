package org.boda.server;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ServerApplication extends Application {

    private static Scene scene;

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader fxmlLoader = new FXMLLoader(ServerAppInterface.class.getResource("/serverAppInterface.fxml"));
        fxmlLoader.setControllerFactory(ServerAppInterface::getController); // Custom factory
        scene = new Scene(fxmlLoader.load());
        stage.setTitle("Server Manager");
        stage.setWidth(800);
        stage.setHeight(600);
        stage.centerOnScreen();
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
