package pl.pwr.groundstation.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import org.springframework.stereotype.Component;

@Component
public class LaunchController {

    @FXML
    private Button abortButton;

    @FXML
    private Button armButton;

    @FXML
    private TextField autoAbortThresholdField;

    @FXML
    private RadioButton automaticModeRadio;

    @FXML
    private ListView<?> checklistView;

    @FXML
    private TextField countdownDurationField;

    @FXML
    private Label countdownLabel;

    @FXML
    private Label flightComputerLabel;

    @FXML
    private Label guidanceLabel;

    @FXML
    private Button launchButton;

    @FXML
    private ToggleGroup launchModeGroup;

    @FXML
    private Label launchStatusLabel;

    @FXML
    private RadioButton manualModeRadio;

    @FXML
    private Label powerLabel;

    @FXML
    private CheckBox rangeSecurityCheck;

    @FXML
    private Label recoveryLabel;

    @FXML
    private CheckBox safetyOfficerCheck;

    @FXML
    private Label telemetryLabel;

    @FXML
    private CheckBox weatherCheck;

    @FXML
    private Label weatherLabel;

}
