package pl.pwr.groundstation.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import org.springframework.stereotype.Component;


@Component
public class SystemCheckController {

    @FXML
    private Label camerasLabel;

    @FXML
    private Label canaryFill1Label;

    @FXML
    private Label canaryFill2Label;

    @FXML
    private Label canaryRocket1Label;

    @FXML
    private Label canaryRocket2Label;

    @FXML
    private ProgressBar checkProgressBar;

    @FXML
    private Label compressorLabel;

    @FXML
    private Label coolingFanLabel;

    @FXML
    private Label fillSystemLabel;

    @FXML
    private Label n2FillValve1Label;

    @FXML
    private Label overallStatusLabel;

    @FXML
    private Label oxBottle1HeatingLabel;

    @FXML
    private Label oxBottle2HeatingLabel;

    @FXML
    private Label oxFillValve1Label;

    @FXML
    private Label oxFillValve2Label;

    @FXML
    private Label progressLabel;

    @FXML
    private Label rfFlightLabel;

    @FXML
    private Label rfVersionLabel;

    @FXML
    private Label vvBottomHeatingLabel;

    @FXML
    private Label vvBottomLabel;

    @FXML
    private Label vvTopHeatingLabel;

    @FXML
    private Label vvTopLabel;

}
