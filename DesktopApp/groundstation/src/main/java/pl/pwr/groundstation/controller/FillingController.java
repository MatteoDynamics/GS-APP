package pl.pwr.groundstation.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pl.pwr.groundstation.service.CommandService;
import pl.pwr.groundstation.service.TelemetryDataService;
import javafx.geometry.Insets;

import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

@Component
public class FillingController implements Initializable {

    // NOWE: Autowired serwisy
    @Autowired
    private CommandService commandService;

    @Autowired
    private TelemetryDataService telemetryDataService;

    // Wszystkie Twoje istniejące pola - NIEZMIENIONE
    @FXML private LineChart<Number, Number> pressureChart1;
    @FXML private NumberAxis pressureChart1XAxis;
    @FXML private NumberAxis pressureChart1YAxis;
    @FXML private LineChart<Number, Number> pressureChart2;
    @FXML private NumberAxis pressureChart2XAxis;
    @FXML private NumberAxis pressureChart2YAxis;
    @FXML private LineChart<Number, Number> pressureChart3;
    @FXML private NumberAxis pressureChart3XAxis;
    @FXML private NumberAxis pressureChart3YAxis;
    @FXML private LineChart<Number, Number> pressureChart4;
    @FXML private NumberAxis pressureChart4XAxis;
    @FXML private NumberAxis pressureChart4YAxis;
    @FXML private LineChart<Number, Number> pressureChart5;
    @FXML private NumberAxis pressureChart5XAxis;
    @FXML private NumberAxis pressureChart5YAxis;
    @FXML private LineChart<Number, Number> pressureChart6;
    @FXML private NumberAxis pressureChart6XAxis;
    @FXML private NumberAxis pressureChart6YAxis;

    @FXML private Label pressureChart1_XLabel;
    @FXML private Label pressureChart2_XLabel;
    @FXML private Label pressureChart3_XLabel;
    @FXML private Label pressureChart4_XLabel;
    @FXML private Label pressureChart5_XLabel;
    @FXML private Label pressureChart6_XLabel;
    @FXML private Label pressureChart1_TimeLabel;
    @FXML private Label pressureChart2_TimeLabel;
    @FXML private Label pressureChart3_TimeLabel;
    @FXML private Label pressureChart4_TimeLabel;
    @FXML private Label pressureChart5_TimeLabel;
    @FXML private Label pressureChart6_TimeLabel;

    @FXML private Label cmdFuelValveCloseValueLabel;
    @FXML private Label cmdFuelValveOpenValueLabel;
    @FXML private Label cmdFuelValveAngleValueLabel;
    @FXML private Label cmdOxyValveCloseValueLabel;
    @FXML private Label cmdOxyValveOpenValueLabel;
    @FXML private Label cmdOxyValveAngleValueLabel;
    @FXML private Label cmdSoftArmValueLabel;
    @FXML private Label cmdSoftDisarmValueLabel;
    @FXML private Label cmdGsNowValueLabel;
    @FXML private Label cmdHoldInValueLabel;
    @FXML private Label cmdHoldOutValueLabel;
    @FXML private Label cmdStateChangeValueLabel;

    @FXML private TextField cmdFuelValveCloseField;
    @FXML private TextField cmdFuelValveOpenField;
    @FXML private TextField cmdFuelValveAngleField;
    @FXML private TextField cmdOxyValveCloseField;
    @FXML private TextField cmdOxyValveOpenField;
    @FXML private TextField cmdOxyValveAngleField;
    @FXML private TextField cmdSoftArmField;
    @FXML private TextField cmdSoftDisarmField;
    @FXML private TextField cmdGsNowField;
    @FXML private TextField cmdHoldInField;
    @FXML private TextField cmdHoldOutField;
    @FXML private TextField cmdStateChangeField;

    // Twoje istniejące zmienne - NIEZMIENIONE
    private XYChart.Series<Number, Number> series1 = new XYChart.Series<>();
    private XYChart.Series<Number, Number> series2 = new XYChart.Series<>();
    private XYChart.Series<Number, Number> series3 = new XYChart.Series<>();
    private XYChart.Series<Number, Number> series4 = new XYChart.Series<>();
    private XYChart.Series<Number, Number> series5 = new XYChart.Series<>();
    private XYChart.Series<Number, Number> series6 = new XYChart.Series<>();
    private Timeline updateTimeline;
    private int timeCounter = 0;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Twoja cała istniejąca inicjalizacja - NIEZMIENIONA
        pressureChart1.getData().add(series1);
        pressureChart2.getData().add(series2);
        pressureChart3.getData().add(series3);
        pressureChart4.getData().add(series4);
        pressureChart5.getData().add(series5);
        pressureChart6.getData().add(series6);

        pressureChart1.getStyleClass().add("modern-chart");
        pressureChart2.getStyleClass().add("modern-chart");
        pressureChart3.getStyleClass().add("modern-chart");
        pressureChart4.getStyleClass().add("modern-chart");
        pressureChart5.getStyleClass().add("modern-chart");
        pressureChart6.getStyleClass().add("modern-chart");

        pressureChart1XAxis.setAutoRanging(false);
        pressureChart2XAxis.setAutoRanging(false);
        pressureChart3XAxis.setAutoRanging(false);
        pressureChart4XAxis.setAutoRanging(false);
        pressureChart5XAxis.setAutoRanging(false);
        pressureChart6XAxis.setAutoRanging(false);

        installRelativeTickFormatter(pressureChart1XAxis);
        installRelativeTickFormatter(pressureChart2XAxis);
        installRelativeTickFormatter(pressureChart3XAxis);
        installRelativeTickFormatter(pressureChart4XAxis);
        installRelativeTickFormatter(pressureChart5XAxis);
        installRelativeTickFormatter(pressureChart6XAxis);

        pressureChart1XAxis.setLowerBound(0); pressureChart1XAxis.setUpperBound(60);
        pressureChart2XAxis.setLowerBound(0); pressureChart2XAxis.setUpperBound(60);
        pressureChart3XAxis.setLowerBound(0); pressureChart3XAxis.setUpperBound(60);
        pressureChart4XAxis.setLowerBound(0); pressureChart4XAxis.setUpperBound(60);
        pressureChart5XAxis.setLowerBound(0); pressureChart5XAxis.setUpperBound(60);
        pressureChart6XAxis.setLowerBound(0); pressureChart6XAxis.setUpperBound(60);

        pressureChart1YAxis.setAutoRanging(true);
        pressureChart2YAxis.setAutoRanging(true);
        pressureChart3YAxis.setAutoRanging(true);
        pressureChart4YAxis.setAutoRanging(true);
        pressureChart5YAxis.setAutoRanging(true);
        pressureChart6YAxis.setAutoRanging(true);

        installHoverListener(pressureChart1, series1, pressureChart1XAxis, pressureChart1_XLabel);
        installHoverListener(pressureChart2, series2, pressureChart2XAxis, pressureChart2_XLabel);
        installHoverListener(pressureChart3, series3, pressureChart3XAxis, pressureChart3_XLabel);
        installHoverListener(pressureChart4, series4, pressureChart4XAxis, pressureChart4_XLabel);
        installHoverListener(pressureChart5, series5, pressureChart5XAxis, pressureChart5_XLabel);
        installHoverListener(pressureChart6, series6, pressureChart6XAxis, pressureChart6_XLabel);

        Platform.runLater(() -> {
            applySeriesStyle(series1, "#00e0ff");
            applySeriesStyle(series2, "#ffea00");
            applySeriesStyle(series3, "#ff0077");
            applySeriesStyle(series4, "#00ff00");
            applySeriesStyle(series5, "#ff6600");
            applySeriesStyle(series6, "#9900ff");
        });

        startChartUpdates();

        // NOWE: Dodane bindowanie wykresów do telemetrii
        bindChartsToTelemetry();
    }

    // NOWE: Metoda bindowania wykresów do rzeczywistych danych
    private void bindChartsToTelemetry() {
        // Nasłuchuj zmian w telemetrii i aktualizuj wykresy
        telemetryDataService.pressure1Property().addListener((obs, oldVal, newVal) -> {
            // Zastąp symulowane dane rzeczywistymi
            if (newVal.floatValue() != oldVal.floatValue()) {
                Platform.runLater(() -> {
                    // Aktualizuj series1 z rzeczywistymi danymi ciśnienia
                    updateSeriesWithRealData(series1, newVal.floatValue());
                });
            }
        });

        telemetryDataService.pressure2Property().addListener((obs, oldVal, newVal) -> {
            if (newVal.floatValue() != oldVal.floatValue()) {
                Platform.runLater(() -> {
                    updateSeriesWithRealData(series2, newVal.floatValue());
                });
            }
        });
    }

    // NOWE: Metoda aktualizacji wykresu z rzeczywistymi danymi
    private void updateSeriesWithRealData(XYChart.Series<Number, Number> series, float realValue) {
        ObservableList<XYChart.Data<Number, Number>> data = series.getData();
        data.add(new XYChart.Data<>(timeCounter, realValue));
        if (data.size() > 60) {
            data.remove(0);
        }
    }

    // Wszystkie Twoje istniejące metody - NIEZMIENIONE
    private void applySeriesStyle(XYChart.Series<Number, Number> series, String color) {
        if (series.getNode() != null) {
            Node line = series.getNode().lookup(".chart-series-line");
            if (line != null) {
                line.setStyle("-fx-stroke: " + color + ";");
            }
        }
    }

    private void startChartUpdates() {
        updateTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, e -> addDataPoint()),
                new KeyFrame(Duration.seconds(1))
        );
        updateTimeline.setCycleCount(Timeline.INDEFINITE);
        updateTimeline.play();
    }

    private void addDataPoint() {
        timeCounter++;

        // ZMIENIONE: Używaj rzeczywistych danych jeśli dostępne, inaczej symulowanych
        double pressure1Value = telemetryDataService.getPressure1() > 0 ?
                telemetryDataService.getPressure1() : 10 * timeCounter;
        double pressure2Value = telemetryDataService.getPressure2() > 0 ?
                telemetryDataService.getPressure2() : 15 * timeCounter;

        appendToSeries(series1, timeCounter, pressure1Value);
        appendToSeries(series2, timeCounter, pressure2Value);
        appendToSeries(series3, timeCounter, 10 * timeCounter); // Symulowane
        appendToSeries(series4, timeCounter, 10 * timeCounter); // Symulowane
        appendToSeries(series5, timeCounter, 10 * timeCounter); // Symulowane
        appendToSeries(series6, timeCounter, 10 * timeCounter); // Symulowane

        updateXAxisRange(pressureChart1XAxis);
        updateXAxisRange(pressureChart2XAxis);
        updateXAxisRange(pressureChart3XAxis);
        updateXAxisRange(pressureChart4XAxis);
        updateXAxisRange(pressureChart5XAxis);
        updateXAxisRange(pressureChart6XAxis);

        String elapsed = formatSecondsAsHHMMSS(timeCounter);
        pressureChart1_TimeLabel.setText(elapsed);
        pressureChart2_TimeLabel.setText(elapsed);
        pressureChart3_TimeLabel.setText(elapsed);
        pressureChart4_TimeLabel.setText(elapsed);
        pressureChart5_TimeLabel.setText(elapsed);
        pressureChart6_TimeLabel.setText(elapsed);
    }

    // Reszta Twoich metod pozostaje NIEZMIENIONA
    private void appendToSeries(XYChart.Series<Number, Number> series, int x, double y) {
        ObservableList<XYChart.Data<Number, Number>> data = series.getData();
        data.add(new XYChart.Data<>(x, y));
        if (data.size() > 60) {
            data.remove(0);
        }
    }

    private void updateXAxisRange(NumberAxis xAxis) {
        if (timeCounter <= 60) {
            xAxis.setLowerBound(0);
            xAxis.setUpperBound(60);
        } else {
            xAxis.setLowerBound(timeCounter - 60);
            xAxis.setUpperBound(timeCounter);
        }
    }

    private void installRelativeTickFormatter(NumberAxis xAxis) {
        xAxis.setTickLabelFormatter(new javafx.util.StringConverter<Number>() {
            @Override
            public String toString(Number object) {
                int relative = object.intValue() - timeCounter;
                return Integer.toString(relative);
            }
            @Override
            public Number fromString(String string) {
                return null;
            }
        });
    }

    private void installHoverListener(LineChart<Number, Number> chart, XYChart.Series<Number, Number> series, NumberAxis xAxis, Label xLabel) {
        chart.lookup(".chart-plot-background").addEventHandler(MouseEvent.MOUSE_MOVED, new EventHandler<MouseEvent>() {
            @Override
            public void handle(MouseEvent event) {
                double sceneX = event.getSceneX();
                double localX = xAxis.sceneToLocal(sceneX, 0).getX();
                Number xValueNum = xAxis.getValueForDisplay(localX);
                if (xValueNum == null) return;
                double xValue = xValueNum.doubleValue();

                double minDiff = Double.MAX_VALUE;
                double nearestY = Double.NaN;
                for (XYChart.Data<Number, Number> data : series.getData()) {
                    double dx = Math.abs(data.getXValue().doubleValue() - xValue);
                    if (dx < minDiff) {
                        minDiff = dx;
                        nearestY = data.getYValue().doubleValue();
                    }
                }
                if (!Double.isNaN(nearestY)) {
                    xLabel.setText(String.format("Y: %.2f", nearestY));
                }
            }
        });
    }

    private String formatSecondsAsHHMMSS(int totalSeconds) {
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    // Twoje istniejące handlery komend - ZAKTUALIZOWANE z UART
    @FXML
    private void onSendCmdFuelValveClose() {
        String v = cmdFuelValveCloseField.getText();
        System.out.println("SEND CMD FUEL VALVE CLOSE → " + v);
        commandService.closeFuelValve(); // NOWE: Rzeczywiste wysłanie przez UART
        cmdFuelValveCloseValueLabel.setText(v.isEmpty() ? "SENT" : v);
        cmdFuelValveCloseField.clear();
    }

    @FXML
    private void onSendCmdFuelValveOpen() {
        String v = cmdFuelValveOpenField.getText();
        System.out.println("SEND CMD FUEL VALVE OPEN → " + v);
        commandService.openFuelValve(); // NOWE: Rzeczywiste wysłanie przez UART
        cmdFuelValveOpenValueLabel.setText(v.isEmpty() ? "SENT" : v);
        cmdFuelValveOpenField.clear();
    }

    @FXML
    private void onSendCmdFuelValveAngle() {
        String v = cmdFuelValveAngleField.getText();
        System.out.println("SEND CMD FUEL VALVE OPEN ANGLE → " + v);
        commandService.setFuelValveAngle(v); // NOWE: Rzeczywiste wysłanie przez UART
        cmdFuelValveAngleValueLabel.setText(v);
        cmdFuelValveAngleField.clear();
    }

    @FXML
    private void onSendCmdOxyValveClose() {
        String v = cmdOxyValveCloseField.getText();
        System.out.println("SEND CMD OXY VALVE CLOSE → " + v);
        commandService.closeOxyValve(); // NOWE: Rzeczywiste wysłanie przez UART
        cmdOxyValveCloseValueLabel.setText(v.isEmpty() ? "SENT" : v);
        cmdOxyValveCloseField.clear();
    }

    @FXML
    private void onSendCmdOxyValveOpen() {
        String v = cmdOxyValveOpenField.getText();
        System.out.println("SEND CMD OXY VALVE OPEN → " + v);
        commandService.openOxyValve(); // NOWE: Rzeczywiste wysłanie przez UART
        cmdOxyValveOpenValueLabel.setText(v.isEmpty() ? "SENT" : v);
        cmdOxyValveOpenField.clear();
    }

    @FXML
    private void onSendCmdOxyValveAngle() {
        String v = cmdOxyValveAngleField.getText();
        System.out.println("SEND CMD OXY VALVE OPEN ANGLE → " + v);
        commandService.setOxyValveAngle(v); // NOWE: Rzeczywiste wysłanie przez UART
        cmdOxyValveAngleValueLabel.setText(v);
        cmdOxyValveAngleField.clear();
    }

    @FXML
    private void onSendCmdSoftArm() {
        String v = cmdSoftArmField.getText();
        System.out.println("SEND CMD SOFT ARM → " + v);
        commandService.softArm(); // NOWE: Rzeczywiste wysłanie przez UART
        cmdSoftArmValueLabel.setText(v.isEmpty() ? "SENT" : v);
        cmdSoftArmField.clear();
    }

    @FXML
    private void onSendCmdSoftDisarm() {
        String v = cmdSoftDisarmField.getText();
        System.out.println("SEND CMD SOFT DISARM → " + v);
        commandService.softDisarm(); // NOWE: Rzeczywiste wysłanie przez UART
        cmdSoftDisarmValueLabel.setText(v.isEmpty() ? "SENT" : v);
        cmdSoftDisarmField.clear();
    }

    @FXML
    private void onSendCmdGsNow() {
        String v = cmdGsNowField.getText();
        System.out.println("SEND CMD GS NOW → " + v);
        commandService.gsNow(); // NOWE: Rzeczywiste wysłanie przez UART
        cmdGsNowValueLabel.setText(v.isEmpty() ? "SENT" : v);
        cmdGsNowField.clear();
    }

    @FXML
    private void onSendCmdHoldIn() {
        String v = cmdHoldInField.getText();
        System.out.println("SEND CMD HOLD IN → " + v);
        commandService.holdIn(); // NOWE: Rzeczywiste wysłanie przez UART
        cmdHoldInValueLabel.setText(v.isEmpty() ? "SENT" : v);
        cmdHoldInField.clear();
    }

    @FXML
    private void onSendCmdHoldOut() {
        String v = cmdHoldOutField.getText();
        System.out.println("SEND CMD HOLD OUT → " + v);
        commandService.holdOut(); // NOWE: Rzeczywiste wysłanie przez UART
        cmdHoldOutValueLabel.setText(v.isEmpty() ? "SENT" : v);
        cmdHoldOutField.clear();
    }

    @FXML
    private void onSendCmdStateChange() {
        // Twoja istniejąca logika popup - NIEZMIENIONA
        Stage popupStage = new Stage();
        popupStage.initModality(Modality.APPLICATION_MODAL);
        popupStage.setTitle("Pressure Sensor Readings");

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));

        Label p1 = new Label();
        Label p2 = new Label();
        Label p3 = new Label();
        Label p4 = new Label();
        Label p5 = new Label();
        Label p6 = new Label();

        grid.add(p1, 0, 0);
        grid.add(p2, 1, 0);
        grid.add(p3, 0, 1);
        grid.add(p4, 1, 1);
        grid.add(p5, 0, 2);
        grid.add(p6, 1, 2);

        Button confirmBtn = new Button("Confirm");
        confirmBtn.setOnAction(evt -> {
            popupTimeline.stop();
            popupStage.close();
            // NOWE: Wyślij komendę po potwierdzeniu
            commandService.stateChange();
        });

        BorderPane root = new BorderPane();
        root.setCenter(grid);
        BorderPane.setMargin(confirmBtn, new Insets(10));
        root.setBottom(confirmBtn);

        Scene scene = new Scene(root);
        popupStage.setScene(scene);
        popupStage.setWidth(350);
        popupStage.setHeight(300);
        popupStage.show();

        popupTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, e -> {
                    updatePopupLabel(p1, series1);
                    updatePopupLabel(p2, series2);
                    updatePopupLabel(p3, series3);
                    updatePopupLabel(p4, series4);
                    updatePopupLabel(p5, series5);
                    updatePopupLabel(p6, series6);
                }),
                new KeyFrame(Duration.seconds(1))
        );
        popupTimeline.setCycleCount(Timeline.INDEFINITE);
        popupTimeline.play();
    }

    private Timeline popupTimeline;

    private void updatePopupLabel(Label lbl, XYChart.Series<Number, Number> series) {
        ObservableList<XYChart.Data<Number, Number>> data = series.getData();
        if (data.isEmpty()) {
            lbl.setText("N/A");
            lbl.setTextFill(Color.RED);
            return;
        }
        XYChart.Data<Number, Number> lastPoint = data.get(data.size() - 1);
        double y = lastPoint.getYValue().doubleValue();
        String text = String.format("%.2f", y);
        lbl.setText(text);

        if (y >= 100 && y <= 200) {
            lbl.setTextFill(Color.GREEN);
        } else {
            lbl.setTextFill(Color.RED);
        }
    }
}