package pl.pwr.groundstation.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MainController {

    @FXML
    private TextArea logArea;

    @FXML
    private Label statusLabel;

    @FXML
    public void initialize() {
        appendLog("Aplikacja uruchomiona");
    }

    @FXML
    public void handleConnectionSettings() {
        appendLog("Otwarcie okna konfiguracji połączenia");
        // Tu implementacja okna konfiguracji
    }

    @FXML
    public void handleExit() {
        Stage stage = (Stage) statusLabel.getScene().getWindow();
        stage.close();
    }

    @FXML
    public void handleAbout() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("O programie");
        alert.setHeaderText("Ground Station");
        alert.setContentText("Aplikacja do komunikacji z rakietą sondującą R7\nPWr in Space");
        alert.showAndWait();
    }


    @FXML
    public void ButtonClickyes() {
        appendLog("Klikcniecie przycisku");

    }


    public void appendLog(String message) {
        logArea.appendText(message + "\n");
    }

    public void handleDisconnect(ActionEvent actionEvent) {

        handleExit();
    }

    public void handleConnect(ActionEvent actionEvent) {

        handleConnectionSettings();

    }


    public void ButtonClick( ActionEvent actionEvent)
    {
        ButtonClickyes();
    }

}