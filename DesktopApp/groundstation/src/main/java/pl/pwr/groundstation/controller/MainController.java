package pl.pwr.groundstation.controller;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import org.springframework.stereotype.Component;

@Component
public class MainController {

    @FXML
    private Label connectionStatusLabel;

    @FXML
    private TextArea logTextArea;

    @FXML
    private TabPane mainTabPane;

    @FXML
    private ComboBox<?> portComboBox;

}
