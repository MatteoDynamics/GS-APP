package pl.pwr.groundstation.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import org.springframework.stereotype.Component;

@Component
public class MainController {

    // Top bar
    @FXML private Label clockLabel;
    @FXML private Label connectionStatusLabel;
    @FXML private Button ConnectButton;
    @FXML private Button DisconnectButton;
    @FXML private Button HoldButton;
    @FXML private Label FreqLabelText;
    @FXML private Label FreqLabelValue;
    @FXML private Label FreqLabelUnits;
    @FXML private Rectangle bar1;
    @FXML private Rectangle bar2;
    @FXML private Rectangle bar3;
    @FXML private Rectangle bar4;
    @FXML private Rectangle bar5;
    @FXML private Rectangle bar6;
    @FXML private Rectangle bar7;
    @FXML private Rectangle bar8;
    @FXML private Rectangle bar9;
    @FXML private Rectangle bar10;

    // Center tabs
    @FXML private TabPane mainTabPane;

    // Bottom logs
    @FXML private TextArea logTextArea;
    @FXML private Button ClearLogsButton;
    @FXML private Button ExportLogsButton;

    // Right‐hand indicators
    @FXML private Circle PCB1;
    @FXML private Circle PCB2;
    @FXML private Circle PCB3;
    @FXML private Circle PCB4;
    @FXML private Circle PCB5;
    @FXML private Circle PCB6;
    @FXML private Circle PCB7;

    // Called when “Clear Logs” is clicked
    @FXML
    private void onClearLogs(ActionEvent event) {
        logTextArea.clear();
    }

    // Called when “Export Logs” is clicked
    @FXML
    private void onExportLogs(ActionEvent event) {
        // TODO: implement your export logic here
    }
}
