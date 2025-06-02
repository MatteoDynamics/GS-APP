package pl.pwr.groundstation;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.application.Preloader;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.scene.text.Font;
import javafx.util.Duration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class GroundstationApplication extends Application {

    private ConfigurableApplicationContext springContext;
    private Stage primaryStage;

    public static void main(String[] args) {
        System.setProperty("javafx.preloader", SplashScreen.class.getName());
        launch(args);
    }

    @Override
    public void init() {
        springContext = SpringApplication.run(GroundstationApplication.class);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        this.primaryStage = primaryStage;

        // Set application icon
        primaryStage.getIcons().add(new Image(getClass().getResourceAsStream("/images/logo_app.jpg")));

        // Load font
        Font.loadFont(getClass().getResource("/fonts/Nunito-Bold.ttf").toExternalForm(), 12);

        // Load main FXML
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
        fxmlLoader.setControllerFactory(springContext::getBean);
        Parent root = fxmlLoader.load();

        // Setup tab animations (preserved exactly as you want them)
        TabPane tabPane = (TabPane) root.lookup("#mainTabPane");
        if (tabPane != null) {
            setupTabAnimations(tabPane);
            Tab initialTab = tabPane.getSelectionModel().getSelectedItem();
            if (initialTab != null) {
                animateTabSelection(initialTab);
            }
        }

        // Create main scene
        Scene scene = new Scene(root, 1920, 1080);
        scene.getStylesheets().add(getClass().getResource("/css/modern-theme.css").toExternalForm());

        // Configure main window
        primaryStage.setTitle("Ground Station");
        primaryStage.setScene(scene);

        // Fullscreen toggle with ESC
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                primaryStage.setFullScreen(!primaryStage.isFullScreen());
            }
        });

        primaryStage.show();
    }

    // Your tab animation methods (preserved exactly)
    private void setupTabAnimations(TabPane tabPane) {
        tabPane.getSelectionModel().selectedItemProperty().addListener((observable, oldTab, newTab) -> {
            if (newTab != null) {
                tabPane.getTabs().forEach(tab -> {
                    if (tab.getContent() != null) {
                        tab.getContent().setOpacity(1.0);
                        tab.getContent().setTranslateX(0);
                    }
                });
                animateTabSelection(newTab);
            }
        });
    }

    private void animateTabSelection(Tab tab) {
        if (tab.getContent() != null) {
            tab.getContent().setOpacity(0);
            tab.getContent().setTranslateX(20);

            FadeTransition fade = new FadeTransition(Duration.millis(600), tab.getContent());
            fade.setFromValue(0);
            fade.setToValue(1);

            TranslateTransition slide = new TranslateTransition(Duration.millis(600), tab.getContent());
            slide.setFromX(20);
            slide.setToX(0);

            new ParallelTransition(fade, slide).play();
        }
    }

    @Override
    public void stop() {
        springContext.close();
        System.exit(0);
    }

    // Your exact SplashScreen implementation
    public static class SplashScreen extends Preloader {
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
}