// DashboardController.java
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

    // ---- new Settings panel TextField injections ----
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

    // ---- new Settings panel value‐display Label injections ----
    @FXML private Label countdownTimeValueLabel;
    @FXML private Label fuelValveAngleValueLabel;
    @FXML private Label firstValveFullOpenValueLabel;
    @FXML private Label getSettingsValueLabel;
    @FXML private Label flashEnableValueLabel;
    @FXML private Label abortTimerResetValueLabel;
    @FXML private Label secondValveFullOpenValueLabel;
    @FXML private Label boardResetValueLabel;
    @FXML private Label secondValveOpenValueLabel;
    @FXML private Label loraFreqValueLabel;
    @FXML private Label loraTransmitMsValueLabel;
    @FXML private Label flashFormatValueLabel;
    @FXML private Label errorResetValueLabel;
    @FXML private Label ignitionTimeValueLabel;
    @FXML private Label oxidizerValveAngleValueLabel;

    // ---- private variables to hold each saved setting ----
    private String countdownTimeValue       = "";
    private String fuelValveAngleValue      = "";
    private String firstValveFullOpenValue  = "";
    private String getSettingsValue         = "";
    private String flashEnableValue         = "";
    private String abortTimerResetValue     = "";
    private String secondValveFullOpenValue = "";
    private String boardResetValue          = "";
    private String secondValveOpenValue     = "";
    private String loraFreqValue            = "";
    private String loraTransmitMsValue      = "";
    private String flashFormatValue         = "";
    private String errorResetValue          = "";
    private String ignitionTimeValue        = "";
    private String oxidizerValveAngleValue  = "";

    // ---- handler for “Send Countdown Time” ----
    @FXML
    private void onSendCountdownTime(ActionEvent evt) {
        String v = countdownTimeField.getText();
        System.out.println("SEND COUNTDOWN TIME → " + v);
        countdownTimeValue = v;                             // store
        countdownTimeValueLabel.setText(v);                 // display
        countdownTimeField.clear();                         // clear input
        // TODO: wire up your comms logic
    }

    // ---- handler for “Send Fuel Valve Angle” ----
    @FXML
    private void onSendFuelValveAngle(ActionEvent evt) {
        String v = fuelValveAngleField.getText();
        System.out.println("SEND FUEL VALVE OPEN ANGLE → " + v);
        fuelValveAngleValue = v;
        fuelValveAngleValueLabel.setText(v);
        fuelValveAngleField.clear();
    }

    // ---- handler for “Send 1st Valve Full Open Time” ----
    @FXML
    private void onSendFirstValveFull(ActionEvent evt) {
        String v = firstValveFullOpenField.getText();
        System.out.println("SEND 1ST VALVE TIME FULL OPEN → " + v);
        firstValveFullOpenValue = v;
        firstValveFullOpenValueLabel.setText(v);
        firstValveFullOpenField.clear();
    }

    // ---- handler for “Send Get Settings” ----
    @FXML
    private void onSendGetSettings(ActionEvent evt) {
        String v = getSettingsField.getText();
        System.out.println("SEND GET SETTINGS → " + v);
        getSettingsValue = v;
        getSettingsValueLabel.setText(v);
        getSettingsField.clear();
    }

    // ---- handler for “Send Flash Enable” ----
    @FXML
    private void onSendFlashEnable(ActionEvent evt) {
        String v = flashEnableField.getText();
        System.out.println("SEND FLASH ENABLE → " + v);
        flashEnableValue = v;
        flashEnableValueLabel.setText(v);
        flashEnableField.clear();
    }

    // ---- handler for “Send Abort Timer Reset” ----
    @FXML
    private void onSendAbortReset(ActionEvent evt) {
        String v = abortTimerResetField.getText();
        System.out.println("SEND ABORT TIMER RESET → " + v);
        abortTimerResetValue = v;
        abortTimerResetValueLabel.setText(v);
        abortTimerResetField.clear();
    }

    // ---- handler for “Send 2nd Valve Full Open Time” ----
    @FXML
    private void onSendSecondValveFull(ActionEvent evt) {
        String v = secondValveFullOpenField.getText();
        System.out.println("SEND 2ND VALVE TIME FULL OPEN → " + v);
        secondValveFullOpenValue = v;
        secondValveFullOpenValueLabel.setText(v);
        secondValveFullOpenField.clear();
    }

    // ---- handler for “Send Board Reset” ----
    @FXML
    private void onSendBoardReset(ActionEvent evt) {
        String v = boardResetField.getText();
        System.out.println("SEND BOARD RESET → " + v);
        boardResetValue = v;
        boardResetValueLabel.setText(v);
        boardResetField.clear();
    }

    // ---- handler for “Send 2nd Valve Open Time” ----
    @FXML
    private void onSendSecondValveOpen(ActionEvent evt) {
        String v = secondValveOpenField.getText();
        System.out.println("SEND 2ND VALVE TIME OPEN → " + v);
        secondValveOpenValue = v;
        secondValveOpenValueLabel.setText(v);
        secondValveOpenField.clear();
    }

    // ---- handler for “Send LoRa Frequency” ----
    @FXML
    private void onSendLoraFreq(ActionEvent evt) {
        String v = loraFreqField.getText();
        System.out.println("SEND LORA FREQ KHZ → " + v);
        loraFreqValue = v;
        loraFreqValueLabel.setText(v);
        loraFreqField.clear();
    }

    // ---- handler for “Send LoRa Transmit (ms)” ----
    @FXML
    private void onSendLoraTransmitMs(ActionEvent evt) {
        String v = loraTransmitMsField.getText();
        System.out.println("SEND LORA TRANSMIT MS → " + v);
        loraTransmitMsValue = v;
        loraTransmitMsValueLabel.setText(v);
        loraTransmitMsField.clear();
    }

    // ---- handler for “Send Flash Format” ----
    @FXML
    private void onSendFlashFormat(ActionEvent evt) {
        String v = flashFormatField.getText();
        System.out.println("SEND FLASH FORMAT → " + v);
        flashFormatValue = v;
        flashFormatValueLabel.setText(v);
        flashFormatField.clear();
    }

    // ---- handler for “Send Error Reset” ----
    @FXML
    private void onSendErrorReset(ActionEvent evt) {
        String v = errorResetField.getText();
        System.out.println("SEND ERROR RESET → " + v);
        errorResetValue = v;
        errorResetValueLabel.setText(v);
        errorResetField.clear();
    }

    // ---- handler for “Send Ignition Time” ----
    @FXML
    private void onSendIgnitionTime(ActionEvent evt) {
        String v = ignitionTimeField.getText();
        System.out.println("SEND IGNITION TIME → " + v);
        ignitionTimeValue = v;
        ignitionTimeValueLabel.setText(v);
        ignitionTimeField.clear();
    }

    // ---- handler for “Send Oxidizer Valve Angle” ----
    @FXML
    private void onSendOxidizerAngle(ActionEvent evt) {
        String v = oxidizerValveAngleField.getText();
        System.out.println("SEND OXIDIZER VALVE OPEN ANGLE → " + v);
        oxidizerValveAngleValue = v;
        oxidizerValveAngleValueLabel.setText(v);
        oxidizerValveAngleField.clear();
    }

    // ---- system-status “Refresh Status” button ----
    @FXML
    private void onRefreshStatus(ActionEvent evt) {
        System.out.println("REFRESH SYSTEM STATUS");
        // TODO: trigger your status-poll logic
    }
}
