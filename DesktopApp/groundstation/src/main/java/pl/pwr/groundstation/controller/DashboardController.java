package pl.pwr.groundstation.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.event.ActionEvent;
import org.springframework.stereotype.Component;

@Component
public class DashboardController {

    // ---- existing telemetry & actuator UI injections ----
    @FXML private Label altitudeLabel;
    @FXML private Label batteryLabel;
    @FXML private ProgressBar batteryProgressBar;
    @FXML private Label camerasLabel;
    @FXML private Label canaryRocketLabel;
    @FXML private Label countdownLabel;
    @FXML private Label fillSystemLabel;
    @FXML private Label missionStatusLabel;
    @FXML private Label n2FillLabel;
    @FXML private ProgressBar n2FillProgressBar;
    @FXML private Label oxFillLabel;
    @FXML private ProgressBar oxFillProgressBar;
    @FXML private Label pressureLabel;
    @FXML private Label rfFlightLabel;
    @FXML private Label temperatureLabel;
    @FXML private Label velocityLabel;
    @FXML private Label vvBottomLabel;
    @FXML private ProgressBar vvBottomProgressBar;
    @FXML private Label vvTopLabel;
    @FXML private ProgressBar vvTopProgressBar;

    // ---- new Settings panel injections ----
    @FXML private TextField countdownTimeField;
    @FXML private TextField fuelValveAngleField;
    @FXML private TextField firstValveFullOpenField;
    @FXML private TextField getSettingsField;
    @FXML private TextField flashEnableField;
    @FXML private TextField abortTimerResetField;
    @FXML private TextField secondValveFullOpenField;
    @FXML private TextField boardResetField;
    @FXML private TextField secondValveOpenField;
    @FXML private TextField loraFreqField;
    @FXML private TextField loraTransmitMsField;
    @FXML private TextField flashFormatField;
    @FXML private TextField errorResetField;
    @FXML private TextField ignitionTimeField;
    @FXML private TextField oxidizerValveAngleField;

    // ---- handler stubs for each “Send” button ----

    @FXML
    private void onSendCountdownTime(ActionEvent evt) {
        String v = countdownTimeField.getText();
        System.out.println("SEND COUNTDOWN TIME → " + v);
        // TODO: wire up your comms logic
    }

    @FXML
    private void onSendFuelValveAngle(ActionEvent evt) {
        String v = fuelValveAngleField.getText();
        System.out.println("SEND FUEL VALVE OPEN ANGLE → " + v);
    }

    @FXML
    private void onSendFirstValveFull(ActionEvent evt) {
        String v = firstValveFullOpenField.getText();
        System.out.println("SEND 1ST VALVE TIME FULL OPEN → " + v);
    }

    @FXML
    private void onSendGetSettings(ActionEvent evt) {
        String v = getSettingsField.getText();
        System.out.println("SEND GET SETTINGS → " + v);
    }

    @FXML
    private void onSendFlashEnable(ActionEvent evt) {
        String v = flashEnableField.getText();
        System.out.println("SEND FLASH ENABLE → " + v);
    }

    @FXML
    private void onSendAbortReset(ActionEvent evt) {
        String v = abortTimerResetField.getText();
        System.out.println("SEND ABORT TIMER RESET → " + v);
    }

    @FXML
    private void onSendSecondValveFull(ActionEvent evt) {
        String v = secondValveFullOpenField.getText();
        System.out.println("SEND 2ND VALVE TIME FULL OPEN → " + v);
    }

    @FXML
    private void onSendBoardReset(ActionEvent evt) {
        String v = boardResetField.getText();
        System.out.println("SEND BOARD RESET → " + v);
    }

    @FXML
    private void onSendSecondValveOpen(ActionEvent evt) {
        String v = secondValveOpenField.getText();
        System.out.println("SEND 2ND VALVE TIME OPEN → " + v);
    }

    @FXML
    private void onSendLoraFreq(ActionEvent evt) {
        String v = loraFreqField.getText();
        System.out.println("SEND LORA FREQ KHZ → " + v);
    }

    @FXML
    private void onSendLoraTransmitMs(ActionEvent evt) {
        String v = loraTransmitMsField.getText();
        System.out.println("SEND LORA TRANSMIT MS → " + v);
    }

    @FXML
    private void onSendFlashFormat(ActionEvent evt) {
        String v = flashFormatField.getText();
        System.out.println("SEND FLASH FORMAT → " + v);
    }

    @FXML
    private void onSendErrorReset(ActionEvent evt) {
        String v = errorResetField.getText();
        System.out.println("SEND ERROR RESET → " + v);
    }

    @FXML
    private void onSendIgnitionTime(ActionEvent evt) {
        String v = ignitionTimeField.getText();
        System.out.println("SEND IGNITION TIME → " + v);
    }

    @FXML
    private void onSendOxidizerAngle(ActionEvent evt) {
        String v = oxidizerValveAngleField.getText();
        System.out.println("SEND OXIDIZER VALVE OPEN ANGLE → " + v);
    }

    // ---- system‐status “Refresh Status” button ----

    @FXML
    private void onRefreshStatus(ActionEvent evt) {
        System.out.println("REFRESH SYSTEM STATUS");
        // TODO: trigger your status‐poll logic
    }
}
