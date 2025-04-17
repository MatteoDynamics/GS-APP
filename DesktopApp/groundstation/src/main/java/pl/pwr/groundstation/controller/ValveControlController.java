package pl.pwr.groundstation.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.springframework.stereotype.Component;

@Component
public class ValveControlController {

    @FXML
    private Label currentStateLabel;

    @FXML
    private Button n2FillValveCloseButton;

    @FXML
    private Button n2FillValveOpenButton;

    @FXML
    private Label n2FillValveStatusLabel;

    @FXML
    private Label n2PressureLabel;

    @FXML
    private Label n2TempLabel;

    @FXML
    private Button n2oFillValveCloseButton;

    @FXML
    private Button n2oFillValveOpenButton;

    @FXML
    private Label n2oFillValveStatusLabel;

    @FXML
    private Label n2oPressureLabel;

    @FXML
    private Label n2oTempLabel;

    @FXML
    private TextField targetN2OPressureField;

    @FXML
    private TextField targetN2PressureField;

    @FXML
    private TextField valveOpenTimeField;

    @FXML
    private Button vvBottomCloseButton;

    @FXML
    private Button vvBottomHeatingOffButton;

    @FXML
    private Button vvBottomHeatingOnButton;

    @FXML
    private Label vvBottomHeatingStatusLabel;

    @FXML
    private Button vvBottomOpenButton;

    @FXML
    private Label vvBottomStatusLabel;

    @FXML
    private Label vvBottomTempLabel;

    @FXML
    private Button vvTopCloseButton;

    @FXML
    private Button vvTopHeatingOffButton;

    @FXML
    private Button vvTopHeatingOnButton;

    @FXML
    private Label vvTopHeatingStatusLabel;

    @FXML
    private Button vvTopOpenButton;

    @FXML
    private Label vvTopStatusLabel;

    @FXML
    private Label vvTopTempLabel;

}
