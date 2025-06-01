package pl.pwr.groundstation.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.ObservableList;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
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
import org.springframework.stereotype.Component;
import javafx.geometry.Insets;

import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

@Component
public class FillingController implements Initializable {

    // --- Chart injections ---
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

    // --- Labels under each chart to display hovered‐Y value ---
    @FXML private Label pressureChart1_XLabel;
    @FXML private Label pressureChart2_XLabel;
    @FXML private Label pressureChart3_XLabel;
    @FXML private Label pressureChart4_XLabel;
    @FXML private Label pressureChart5_XLabel;
    @FXML private Label pressureChart6_XLabel;

    // --- Labels under each chart to display elapsed time ---
    @FXML private Label pressureChart1_TimeLabel;
    @FXML private Label pressureChart2_TimeLabel;
    @FXML private Label pressureChart3_TimeLabel;
    @FXML private Label pressureChart4_TimeLabel;
    @FXML private Label pressureChart5_TimeLabel;
    @FXML private Label pressureChart6_TimeLabel;

    // --- Command‐list injections (unchanged except popup hook) ---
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

    // --- Series for each chart ---
    private XYChart.Series<Number, Number> series1 = new XYChart.Series<>();
    private XYChart.Series<Number, Number> series2 = new XYChart.Series<>();
    private XYChart.Series<Number, Number> series3 = new XYChart.Series<>();
    private XYChart.Series<Number, Number> series4 = new XYChart.Series<>();
    private XYChart.Series<Number, Number> series5 = new XYChart.Series<>();
    private XYChart.Series<Number, Number> series6 = new XYChart.Series<>();

    // --- A single timeline to drive all six charts ---
    private Timeline updateTimeline;
    private int timeCounter = 0;

    // Formatter for elapsed time in HH:mm:ss
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // 1) Attach each series to its chart
        pressureChart1.getData().add(series1);
        pressureChart2.getData().add(series2);
        pressureChart3.getData().add(series3);
        pressureChart4.getData().add(series4);
        pressureChart5.getData().add(series5);
        pressureChart6.getData().add(series6);

        // 2) Turn OFF autoRanging on all X-axes; Y-axes remain autoRanging
        pressureChart1XAxis.setAutoRanging(false);
        pressureChart2XAxis.setAutoRanging(false);
        pressureChart3XAxis.setAutoRanging(false);
        pressureChart4XAxis.setAutoRanging(false);
        pressureChart5XAxis.setAutoRanging(false);
        pressureChart6XAxis.setAutoRanging(false);

        // 3) Attach tickLabelFormatter to each X-axis so labels display relative seconds
        installRelativeTickFormatter(pressureChart1XAxis);
        installRelativeTickFormatter(pressureChart2XAxis);
        installRelativeTickFormatter(pressureChart3XAxis);
        installRelativeTickFormatter(pressureChart4XAxis);
        installRelativeTickFormatter(pressureChart5XAxis);
        installRelativeTickFormatter(pressureChart6XAxis);

        // 4) Give each X-axis an initial range of [0..60]
        pressureChart1XAxis.setLowerBound(0); pressureChart1XAxis.setUpperBound(60);
        pressureChart2XAxis.setLowerBound(0); pressureChart2XAxis.setUpperBound(60);
        pressureChart3XAxis.setLowerBound(0); pressureChart3XAxis.setUpperBound(60);
        pressureChart4XAxis.setLowerBound(0); pressureChart4XAxis.setUpperBound(60);
        pressureChart5XAxis.setLowerBound(0); pressureChart5XAxis.setUpperBound(60);
        pressureChart6XAxis.setLowerBound(0); pressureChart6XAxis.setUpperBound(60);

        // Y-axes stay autoRanging so they scale automatically
        pressureChart1YAxis.setAutoRanging(true);
        pressureChart2YAxis.setAutoRanging(true);
        pressureChart3YAxis.setAutoRanging(true);
        pressureChart4YAxis.setAutoRanging(true);
        pressureChart5YAxis.setAutoRanging(true);
        pressureChart6YAxis.setAutoRanging(true);

        // 5) Install hover listeners so each chart’s "XLabel" actually shows Y
        installHoverListener(pressureChart1, series1, pressureChart1XAxis, pressureChart1_XLabel);
        installHoverListener(pressureChart2, series2, pressureChart2XAxis, pressureChart2_XLabel);
        installHoverListener(pressureChart3, series3, pressureChart3XAxis, pressureChart3_XLabel);
        installHoverListener(pressureChart4, series4, pressureChart4XAxis, pressureChart4_XLabel);
        installHoverListener(pressureChart5, series5, pressureChart5XAxis, pressureChart5_XLabel);
        installHoverListener(pressureChart6, series6, pressureChart6XAxis, pressureChart6_XLabel);

        // 6) Start timeline to drive data‐injection once per second
        startChartUpdates();
    }

    /**
     * Each second:
     * - increment timeCounter
     * - compute y = 10 * timeCounter
     * - append (timeCounter, y) to all series (trimming to 60 points)
     * - shift each X‐axis range to [timeCounter-60 .. timeCounter]
     * - update elapsed time labels under each chart
     */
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
        double yValue = 10 * timeCounter;

        appendToSeries(series1, timeCounter, yValue);
        appendToSeries(series2, timeCounter, yValue);
        appendToSeries(series3, timeCounter, yValue);
        appendToSeries(series4, timeCounter, yValue);
        appendToSeries(series5, timeCounter, yValue);
        appendToSeries(series6, timeCounter, yValue);

        // Shift X‐axis for each chart to [timeCounter-60 .. timeCounter]
        updateXAxisRange(pressureChart1XAxis);
        updateXAxisRange(pressureChart2XAxis);
        updateXAxisRange(pressureChart3XAxis);
        updateXAxisRange(pressureChart4XAxis);
        updateXAxisRange(pressureChart5XAxis);
        updateXAxisRange(pressureChart6XAxis);

        // Update elapsed time label under each chart
        String elapsed = formatSecondsAsHHMMSS(timeCounter);
        pressureChart1_TimeLabel.setText(elapsed);
        pressureChart2_TimeLabel.setText(elapsed);
        pressureChart3_TimeLabel.setText(elapsed);
        pressureChart4_TimeLabel.setText(elapsed);
        pressureChart5_TimeLabel.setText(elapsed);
        pressureChart6_TimeLabel.setText(elapsed);
    }

    /**
     * Append one (x, y) to the given series; if more than 60 points, drop oldest.
     */
    private void appendToSeries(XYChart.Series<Number, Number> series, int x, double y) {
        ObservableList<XYChart.Data<Number, Number>> data = series.getData();
        data.add(new XYChart.Data<>(x, y));
        if (data.size() > 60) {
            data.remove(0);
        }
    }

    /**
     * If timeCounter <= 60, set [0..60]. Otherwise set [timeCounter-60 .. timeCounter].
     */
    private void updateXAxisRange(NumberAxis xAxis) {
        if (timeCounter <= 60) {
            xAxis.setLowerBound(0);
            xAxis.setUpperBound(60);
        } else {
            xAxis.setLowerBound(timeCounter - 60);
            xAxis.setUpperBound(timeCounter);
        }
    }

    /**
     * Install a StringConverter on the X‐axis so that each tick label "n"
     * is displayed as (n - timeCounter). That forces the leftmost tick to read "-60"
     * and the rightmost tick to read "0" once timeCounter > 60.
     */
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

    /**
     * When mouse moves over the chart’s plot background, find the nearest data point by X
     * in the given series, and display that point’s Y in xLabel (now labeled "Y: ...").
     */
    private void installHoverListener(
            LineChart<Number, Number> chart,
            XYChart.Series<Number, Number> series,
            NumberAxis xAxis,
            Label xLabel)
    {
        chart.lookup(".chart-plot-background").addEventHandler(
                MouseEvent.MOUSE_MOVED,
                new EventHandler<MouseEvent>() {
                    @Override
                    public void handle(MouseEvent event) {
                        double sceneX = event.getSceneX();
                        double localX = xAxis.sceneToLocal(sceneX, 0).getX();
                        Number xValueNum = xAxis.getValueForDisplay(localX);
                        if (xValueNum == null) return;
                        double xValue = xValueNum.doubleValue();

                        // Find nearest data point by X distance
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
                }
        );
    }

    /**
     * Convert an integer number of seconds into "HH:mm:ss" format.
     */
    private String formatSecondsAsHHMMSS(int totalSeconds) {
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    // ------------------------------
    // Command‐list “Send” handlers (unchanged except popup on row 11)
    // ------------------------------

    @FXML
    private void onSendCmdFuelValveClose() {
        String v = cmdFuelValveCloseField.getText();
        System.out.println("SEND CMD FUEL VALVE CLOSE → " + v);
        cmdFuelValveCloseValueLabel.setText(v);
        cmdFuelValveCloseField.clear();
    }

    @FXML
    private void onSendCmdFuelValveOpen() {
        String v = cmdFuelValveOpenField.getText();
        System.out.println("SEND CMD FUEL VALVE OPEN → " + v);
        cmdFuelValveOpenValueLabel.setText(v);
        cmdFuelValveOpenField.clear();
    }

    @FXML
    private void onSendCmdFuelValveAngle() {
        String v = cmdFuelValveAngleField.getText();
        System.out.println("SEND CMD FUEL VALVE OPEN ANGLE → " + v);
        cmdFuelValveAngleValueLabel.setText(v);
        cmdFuelValveAngleField.clear();
    }

    @FXML
    private void onSendCmdOxyValveClose() {
        String v = cmdOxyValveCloseField.getText();
        System.out.println("SEND CMD OXY VALVE CLOSE → " + v);
        cmdOxyValveCloseValueLabel.setText(v);
        cmdOxyValveCloseField.clear();
    }

    @FXML
    private void onSendCmdOxyValveOpen() {
        String v = cmdOxyValveOpenField.getText();
        System.out.println("SEND CMD OXY VALVE OPEN → " + v);
        cmdOxyValveOpenValueLabel.setText(v);
        cmdOxyValveOpenField.clear();
    }

    @FXML
    private void onSendCmdOxyValveAngle() {
        String v = cmdOxyValveAngleField.getText();
        System.out.println("SEND CMD OXY VALVE OPEN ANGLE → " + v);
        cmdOxyValveAngleValueLabel.setText(v);
        cmdOxyValveAngleField.clear();
    }

    @FXML
    private void onSendCmdSoftArm() {
        String v = cmdSoftArmField.getText();
        System.out.println("SEND CMD SOFT ARM → " + v);
        cmdSoftArmValueLabel.setText(v);
        cmdSoftArmField.clear();
    }

    @FXML
    private void onSendCmdSoftDisarm() {
        String v = cmdSoftDisarmField.getText();
        System.out.println("SEND CMD SOFT DISARM → " + v);
        cmdSoftDisarmValueLabel.setText(v);
        cmdSoftDisarmField.clear();
    }

    @FXML
    private void onSendCmdGsNow() {
        String v = cmdGsNowField.getText();
        System.out.println("SEND CMD GS NOW → " + v);
        cmdGsNowValueLabel.setText(v);
        cmdGsNowField.clear();
    }

    @FXML
    private void onSendCmdHoldIn() {
        String v = cmdHoldInField.getText();
        System.out.println("SEND CMD HOLD IN → " + v);
        cmdHoldInValueLabel.setText(v);
        cmdHoldInField.clear();
    }

    @FXML
    private void onSendCmdHoldOut() {
        String v = cmdHoldOutField.getText();
        System.out.println("SEND CMD HOLD OUT → " + v);
        cmdHoldOutValueLabel.setText(v);
        cmdHoldOutField.clear();
    }

    /**
     * Row 11’s “STATE CHANGE → Send” button now opens a popup window that shows
     * the six latest Y-values (one per pressure chart) in a 2×3 grid, refreshing every second.
     * Values between 100 and 200 appear in green; all others in red.
     * A Confirm button at the bottom closes the popup.
     */
    @FXML
    private void onSendCmdStateChange() {
        // 1) Create a new Stage for the popup
        Stage popupStage = new Stage();
        popupStage.initModality(Modality.APPLICATION_MODAL);
        popupStage.setTitle("Pressure Sensor Readings");

        // 2) Build a 2x3 GridPane of Labels
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));

        // Six labels for each sensor’s current reading
        Label p1 = new Label();
        Label p2 = new Label();
        Label p3 = new Label();
        Label p4 = new Label();
        Label p5 = new Label();
        Label p6 = new Label();

        // Place them in a 2 columns × 3 rows arrangement
        grid.add(p1, 0, 0);
        grid.add(p2, 1, 0);
        grid.add(p3, 0, 1);
        grid.add(p4, 1, 1);
        grid.add(p5, 0, 2);
        grid.add(p6, 1, 2);

        // 3) “Confirm” button at bottom to close the popup
        Button confirmBtn = new Button("Confirm");
        confirmBtn.setOnAction(evt -> {
            // Stop the updater Timeline, then close the popup
            popupTimeline.stop();
            popupStage.close();
        });

        // 4) Place grid + confirm button into a BorderPane
        BorderPane root = new BorderPane();
        root.setCenter(grid);
        BorderPane.setMargin(confirmBtn, new Insets(10));
        root.setBottom(confirmBtn);

        // 5) Create and show the Scene
        Scene scene = new Scene(root);
        popupStage.setScene(scene);
        popupStage.setWidth(350);
        popupStage.setHeight(300);
        popupStage.show();

        // 6) Start a Timeline that refreshes these six labels every second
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

    // We store a reference so we can stop it when Confirm is clicked
    private Timeline popupTimeline;

    /**
     * Read the most recent data point’s Y from the given series,
     * format it as “<value>” and set the label’s text. If it is
     * between 100 and 200 (inclusive), text is green; otherwise red.
     */
    private void updatePopupLabel(Label lbl, XYChart.Series<Number, Number> series) {
        ObservableList<XYChart.Data<Number, Number>> data = series.getData();
        if (data.isEmpty()) {
            lbl.setText("N/A");
            lbl.setTextFill(Color.RED);
            return;
        }
        // Get last data point
        XYChart.Data<Number, Number> lastPoint = data.get(data.size() - 1);
        double y = lastPoint.getYValue().doubleValue();
        String text = String.format("%.2f", y);
        lbl.setText(text);

        // Color green if between 100 and 200 (inclusive), else red
        if (y >= 100 && y <= 200) {
            lbl.setTextFill(Color.GREEN);
        } else {
            lbl.setTextFill(Color.RED);
        }
    }
}
