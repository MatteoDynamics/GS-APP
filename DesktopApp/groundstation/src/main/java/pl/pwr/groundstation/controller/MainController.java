package pl.pwr.groundstation.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

@Component
public class MainController implements Initializable {

    // --- Top bar ---
    @FXML private Label clockLabel;
    @FXML private Label connectionStatusLabel;
    @FXML private Button ConnectBurron;
    @FXML private Button DisconnectButton;
    @FXML private Button HoldButton;
    @FXML private Label FreqLabelText;
    @FXML private Label FreqLabelValue;
    @FXML private Label FreqLabelUntis;
    @FXML private Label secondTimerLabel;

    @FXML private Label missionStatusLabel;

    // --- Center tabs ---
    @FXML private TabPane mainTabPane;

    // --- Bottom logs ---
    @FXML private TextArea logTextArea;
    @FXML private Button ClearLogsButton;
    @FXML private Button ExportLogsButton;

    // --- Right‐hand indicators ---
    @FXML private javafx.scene.shape.Circle PCB1;
    @FXML private javafx.scene.shape.Circle PCB2;
    @FXML private javafx.scene.shape.Circle PCB3;
    @FXML private javafx.scene.shape.Circle PCB4;
    @FXML private javafx.scene.shape.Circle PCB5;
    @FXML private javafx.scene.shape.Circle PCB6;
    @FXML private javafx.scene.shape.Circle PCB7;

    // --- Temporary variables ---
    private int connectionState = 0;          // 0 = disconnected, 1 = connected
    private String missionValue = "testing";  // will be shown in missionStatusLabel
    private int secondsRemaining = 60;
    private Timeline countdownTimeline;

    // Formatter for HH:mm:ss
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // 1) Start clock update
        startClock();

        // 2) Initialize connectionStatusLabel
        updateConnectionStatus();

        // 3) Initialize missionStatusLabel
        missionStatusLabel.setText(missionValue);
        // (The yellow background + red text is already set in FXML via style.)

        // If you want to test toggling connectionState after a delay, you could do so here.
        // For now, it remains 0 = "disconnected".
    }

    // -- Clock logic: updates every second --
    private void startClock() {
        Timeline clockTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, e -> updateClockLabel()),
                new KeyFrame(Duration.seconds(1))
        );
        clockTimeline.setCycleCount(Timeline.INDEFINITE);
        clockTimeline.play();
    }

    private void updateClockLabel() {
        String now = LocalTime.now().format(TIME_FORMATTER);
        clockLabel.setText(now);
    }

    // -- Connection status logic (based on connectionState) --
    private void updateConnectionStatus() {
        if (connectionState == 1) {
            connectionStatusLabel.setText("connected");
            connectionStatusLabel.setTextFill(Color.GREEN);
        } else {
            connectionStatusLabel.setText("disconnected");
            connectionStatusLabel.setTextFill(Color.RED);
        }
    }

    // (Optional) Call to toggle connection for testing:
    @FXML
    private void onToggleConnection(ActionEvent event) {
        connectionState = 1 - connectionState;  // flip between 0 and 1
        updateConnectionStatus();
    }

    // -- Clear Logs button handler --
    @FXML
    private void onClearLogs(ActionEvent event) {
        logTextArea.clear();
    }

    // -- Export Logs button handler (stub) --
    @FXML
    private void onExportLogs(ActionEvent event) {
        // TODO: implement export logic
    }
}
