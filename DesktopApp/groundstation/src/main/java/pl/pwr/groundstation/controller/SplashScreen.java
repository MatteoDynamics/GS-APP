package pl.pwr.groundstation.controller;


import javafx.animation.FadeTransition;
import javafx.application.Preloader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

public class SplashScreen extends Preloader {
    private Stage splashStage;

    @Override
    public void start(Stage primaryStage) throws Exception {
        splashStage = primaryStage;

        // Load your logo
        ImageView splashImage = new ImageView(new Image(
                getClass().getResourceAsStream("/images/logo_app.jpg")
        ));
        splashImage.setPreserveRatio(true);
        splashImage.setFitWidth(500); // Adjust size as needed

        StackPane root = new StackPane(splashImage);
        root.setStyle("-fx-background-color: transparent;");

        Scene scene = new Scene(root);
        scene.setFill(null);

        // Make stage transparent and undecorated
        splashStage.initStyle(StageStyle.TRANSPARENT);
        splashStage.setScene(scene);
        splashStage.centerOnScreen();

        // Fade in animation (2 seconds)
        FadeTransition fadeIn = new FadeTransition(Duration.seconds(2), root);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);

        // Fade out animation (2 seconds) after fade in completes
        FadeTransition fadeOut = new FadeTransition(Duration.seconds(2), root);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);

        fadeIn.setOnFinished(e -> fadeOut.play());
        fadeOut.setOnFinished(e -> splashStage.hide());

        fadeIn.play();
        splashStage.show();
    }
}