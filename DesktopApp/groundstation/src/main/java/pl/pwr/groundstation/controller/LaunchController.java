package pl.pwr.groundstation.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.util.Duration;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

@Component
public class LaunchController implements Initializable {

    // -------------- Countdown UI injections --------------
    @FXML private TextField countdownDurationFieldHours;
    @FXML private TextField countdownDurationFieldMinutes;
    @FXML private TextField countdownDurationFieldSeconds;
    @FXML private Label countdownLabel;
    @FXML private Button armButton;
    @FXML private Button launchButton;
    @FXML private Button abortButton;
    @FXML private Label launchStatusLabel;

    // ... (other @FXML fields you already had, e.g. autoAbortThresholdField, etc.)

    // -------------- “Engine Thrust” chart injections --------------
    @FXML private LineChart<Number, Number> thrustChart;
    @FXML private NumberAxis thrustChartXAxis;
    @FXML private NumberAxis thrustChartYAxis;
    @FXML private Label thrustChartYLabel;
    @FXML private Label thrustChartTimeLabel;

    // Series that will hold (time, thrust) data
    private XYChart.Series<Number, Number> thrustSeries = new XYChart.Series<>();

    // Timeline that drives the thrust‐chart updates
    private Timeline thrustTimeline;
    private int thrustTimeCounter = 0; // counts elapsed seconds for the thrust chart

    // Existing countdown Timeline
    private Timeline countdownTimeline;

    // Formatter for elapsed time on the thrust chart
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // ----- Set up countdownLabel (if needed) -----
        countdownLabel.setText("00:00:00");
        // (Other initialization related to your countdown or buttons)

        // ----- Set up “Engine Thrust” chart exactly like FillingController does for pressure charts -----
        // 1) Attach the single series to the chart
        thrustChart.getData().add(thrustSeries);

        // 2) Turn OFF autoRanging on X-axis. Y-axis stays auto-ranging.
        thrustChartXAxis.setAutoRanging(false);
        thrustChartYAxis.setAutoRanging(true);

        // 3) Install the relative tick formatter so X-axis shows “timeCounter–n” style
        installRelativeTickFormatter(thrustChartXAxis);

        // 4) Give X-axis an initial [0..60] range
        thrustChartXAxis.setLowerBound(0);
        thrustChartXAxis.setUpperBound(60);

        // 5) Install hover listener on the plot background so Y‐value appears in thrustChartYLabel
        installHoverListener(
                thrustChart,
                thrustSeries,
                thrustChartXAxis,
                thrustChartYLabel
        );

        // 6) Start the timeline to drive data‐points once per second
        startThrustChartUpdates();
    }

    // --------------------------------------------
    // COUNTDOWN “Send” logic (unchanged from before)
    // --------------------------------------------
    @FXML
    private void onSendCmdSoftDisarm() {
        int hours = parseIntOrZero(countdownDurationFieldHours.getText());
        int minutes = parseIntOrZero(countdownDurationFieldMinutes.getText());
        int seconds = parseIntOrZero(countdownDurationFieldSeconds.getText());

        int totalSeconds = hours * 3600 + minutes * 60 + seconds;
        if (totalSeconds <= 0) {
            countdownLabel.setText("00:00:00");
            stopExistingCountdown();
            return;
        }

        countdownLabel.setText(formatAsHms(totalSeconds));
        stopExistingCountdown();

        countdownTimeline = new Timeline(
                new KeyFrame(Duration.seconds(1), e -> {
                    int remaining = parseLabelAsSeconds(countdownLabel.getText());
                    if (remaining <= 1) {
                        countdownLabel.setText("00:00:00");
                        stopExistingCountdown();
                    } else {
                        countdownLabel.setText(formatAsHms(remaining - 1));
                    }
                })
        );
        countdownTimeline.setCycleCount(Timeline.INDEFINITE);
        countdownTimeline.play();
    }

    private void stopExistingCountdown() {
        if (countdownTimeline != null) {
            countdownTimeline.stop();
            countdownTimeline = null;
        }
    }

    private int parseIntOrZero(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String formatAsHms(int totalSeconds) {
        int h = totalSeconds / 3600;
        int m = (totalSeconds % 3600) / 60;
        int s = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", h, m, s);
    }

    private int parseLabelAsSeconds(String labelText) {
        try {
            String[] parts = labelText.split(":");
            if (parts.length != 3) return 0;
            int h = Integer.parseInt(parts[0]);
            int m = Integer.parseInt(parts[1]);
            int s = Integer.parseInt(parts[2]);
            return h * 3600 + m * 60 + s;
        } catch (Exception e) {
            return 0;
        }
    }

    // --------------------------------------------
    // “Engine Thrust” chart methods
    // --------------------------------------------
    private void startThrustChartUpdates() {
        thrustTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, e -> addThrustDataPoint()),
                new KeyFrame(Duration.seconds(1))
        );
        thrustTimeline.setCycleCount(Timeline.INDEFINITE);
        thrustTimeline.play();
    }

    private void addThrustDataPoint() {
        thrustTimeCounter++;
        // Example thrust formula: thrust = 5 * timeCounter. You can replace with real data source.
        double thrustValue = 5.0 * thrustTimeCounter;

        appendToSeries(thrustSeries, thrustTimeCounter, thrustValue);
        updateXAxisRange(thrustChartXAxis);
        thrustChartTimeLabel.setText(formatSecondsAsHHMMSS(thrustTimeCounter));
    }

    private void appendToSeries(XYChart.Series<Number, Number> series, int x, double y) {
        ObservableList<XYChart.Data<Number, Number>> data = series.getData();
        data.add(new XYChart.Data<>(x, y));
        if (data.size() > 60) {
            data.remove(0);
        }
    }

    private void updateXAxisRange(NumberAxis xAxis) {
        if (thrustTimeCounter <= 60) {
            xAxis.setLowerBound(0);
            xAxis.setUpperBound(60);
        } else {
            xAxis.setLowerBound(thrustTimeCounter - 60);
            xAxis.setUpperBound(thrustTimeCounter);
        }
    }

    private void installRelativeTickFormatter(NumberAxis xAxis) {
        xAxis.setTickLabelFormatter(new javafx.util.StringConverter<Number>() {
            @Override
            public String toString(Number object) {
                int relative = object.intValue() - thrustTimeCounter;
                return Integer.toString(relative);
            }
            @Override
            public Number fromString(String string) {
                return null;
            }
        });
    }

    private void installHoverListener(
            LineChart<Number, Number> chart,
            XYChart.Series<Number, Number> series,
            NumberAxis xAxis,
            Label yLabel)
    {
        chart.lookup(".chart-plot-background").addEventHandler(
                MouseEvent.MOUSE_MOVED,
                event -> {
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
                        yLabel.setText(String.format("Y: %.2f", nearestY));
                    }
                }
        );
    }

    private String formatSecondsAsHHMMSS(int totalSeconds) {
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }
}
