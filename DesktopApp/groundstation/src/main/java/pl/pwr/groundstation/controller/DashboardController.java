package pl.pwr.groundstation.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import org.springframework.stereotype.Component;

@Component
public class DashboardController {

    @FXML
    private Label altitudeLabel;

    @FXML
    private Label batteryLabel;

    @FXML
    private ProgressBar batteryProgressBar;

    @FXML
    private Label camerasLabel;

    @FXML
    private Label canaryRocketLabel;

    @FXML
    private Label countdownLabel;

    @FXML
    private Label fillSystemLabel;

    @FXML
    private Label missionStatusLabel;

    @FXML
    private Label n2FillLabel;

    @FXML
    private ProgressBar n2FillProgressBar;

    @FXML
    private Label oxFillLabel;

    @FXML
    private ProgressBar oxFillProgressBar;

    @FXML
    private Label pressureLabel;

    @FXML
    private Label rfFlightLabel;

    @FXML
    private Label temperatureLabel;

    @FXML
    private Label velocityLabel;

    @FXML
    private Label vvBottomLabel;

    @FXML
    private ProgressBar vvBottomProgressBar;

    @FXML
    private Label vvTopLabel;

    @FXML
    private ProgressBar vvTopProgressBar;

}
