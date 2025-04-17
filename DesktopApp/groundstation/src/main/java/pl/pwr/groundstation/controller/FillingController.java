package pl.pwr.groundstation.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import org.springframework.stereotype.Component;

@Component
public class FillingController {

    @FXML
    private Label currentPressureLabel;

    @FXML
    private Label fillRateLabel;

    @FXML
    private Slider fillRateSlider;

    @FXML
    private Label fillingStatusLabel;

    @FXML
    private TextField hysteresisField;

    @FXML
    private TextField maxFillTimeField;

    @FXML
    private ProgressBar n2TankFillBar;

    @FXML
    private Label n2TankFillLabel;

    @FXML
    private Label n2TankTempLabel;

    @FXML
    private Button oxTank1HeatingButton;

    @FXML
    private Label oxTank1TempLabel;

    @FXML
    private Button oxTank2HeatingButton;

    @FXML
    private Label oxTank2TempLabel;

    @FXML
    private TextField oxTargetField;

    @FXML
    private ProgressBar tank1FillBar;

    @FXML
    private Label tank1FillLabel;

    @FXML
    private ProgressBar tank2FillBar;

    @FXML
    private Label tank2FillLabel;

    @FXML
    private TextField targetPressureField;

}
