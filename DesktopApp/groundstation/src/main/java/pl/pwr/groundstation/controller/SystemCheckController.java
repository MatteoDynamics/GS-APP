package pl.pwr.groundstation.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pl.pwr.groundstation.service.TelemetryDataService;
import pl.pwr.groundstation.service.ConnectionService;

import java.net.URL;
import java.util.ResourceBundle;

@Component
public class SystemCheckController implements Initializable {

    @Autowired
    private TelemetryDataService telemetryDataService;

    @Autowired
    private ConnectionService connectionService;

    @FXML private Label camerasLabel;
    @FXML private Label canaryFill1Label;
    @FXML private Label canaryFill2Label;
    @FXML private Label canaryRocket1Label;
    @FXML private Label canaryRocket2Label;
    @FXML private ProgressBar checkProgressBar;
    @FXML private Label compressorLabel;
    @FXML private Label coolingFanLabel;
    @FXML private Label fillSystemLabel;
    @FXML private Label n2FillValve1Label;
    @FXML private Label overallStatusLabel;
    @FXML private Label oxBottle1HeatingLabel;
    @FXML private Label oxBottle2HeatingLabel;
    @FXML private Label oxFillValve1Label;
    @FXML private Label oxFillValve2Label;
    @FXML private Label progressLabel;
    @FXML private Label rfFlightLabel;
    @FXML private Label rfVersionLabel;
    @FXML private Label vvBottomHeatingLabel;
    @FXML private Label vvBottomLabel;
    @FXML private Label vvTopHeatingLabel;
    @FXML private Label vvTopLabel;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupUIBindings();
        updateProgressBar();
    }

    private void setupUIBindings() {
        // Bind system status labels
        camerasLabel.setText("OK");
        fillSystemLabel.setText("OK");
        rfFlightLabel.setText("OK");
        compressorLabel.setText("OK");
        coolingFanLabel.setText("OK");

        // Bind connection status
        connectionService.connectedProperty().addListener((obs, oldVal, newVal) -> {
            rfFlightLabel.setText(newVal ? "CONNECTED" : "DISCONNECTED");
            updateOverallStatus();
        });

        // Set initial values
        overallStatusLabel.setText("CHECKING...");
        checkProgressBar.setProgress(0.8);
        progressLabel.setText("80% (4/5)");
    }

    private void updateProgressBar() {
        // Simulate system check progress
        javafx.application.Platform.runLater(() -> {
            checkProgressBar.setProgress(0.85);
            progressLabel.setText("85% (4/5)");
            overallStatusLabel.setText("SYSTEMS NOMINAL");
        });
    }

    private void updateOverallStatus() {
        boolean allOk = connectionService.isConnected();
        if (allOk) {
            overallStatusLabel.setText("ALL SYSTEMS GO");
            overallStatusLabel.setStyle("-fx-text-fill: green;");
            checkProgressBar.setProgress(1.0);
            progressLabel.setText("100% (5/5)");
        } else {
            overallStatusLabel.setText("SYSTEM ERRORS");
            overallStatusLabel.setStyle("-fx-text-fill: red;");
            checkProgressBar.setProgress(0.6);
            progressLabel.setText("60% (3/5)");
        }
    }
}