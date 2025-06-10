package pl.pwr.groundstation.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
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
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pl.pwr.groundstation.service.CommandService;
import pl.pwr.groundstation.service.TelemetryDataService;
import pl.pwr.groundstation.service.LogService;
import pl.pwr.groundstation.service.ConnectionService;

import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;

@Component
public class LaunchController implements Initializable {

    @Autowired
    private CommandService commandService;

    @Autowired
    private TelemetryDataService telemetryDataService;

    @Autowired
    private LogService logService;

    @Autowired
    private ConnectionService connectionService;

    // Countdown controls
    @FXML private TextField countdownDurationFieldHours;
    @FXML private TextField countdownDurationFieldMinutes;
    @FXML private TextField countdownDurationFieldSeconds;
    @FXML private Label countdownLabel;

    // Launch sequence controls
    @FXML private Button armButton;
    @FXML private Button launchButton;
    @FXML private Button abortButton;
    @FXML private Label launchStatusLabel;

    // Thrust chart
    @FXML private LineChart<Number, Number> thrustChart;
    @FXML private NumberAxis thrustChartXAxis;
    @FXML private NumberAxis thrustChartYAxis;
    @FXML private Label thrustChartYLabel;
    @FXML private Label thrustChartTimeLabel;

    // Internal state
    private XYChart.Series<Number, Number> thrustSeries = new XYChart.Series<>();
    private Timeline thrustTimeline;
    private Timeline countdownTimeline;
    private int thrustTimeCounter = 0;
    private boolean systemArmed = false;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupCharts();
        setupUIBindings();
        setupButtonActions();
        startThrustChartUpdates();
        logService.addInfoLog("Launch Control Panel initialized");
    }

    /**
     * Setup chart configuration
     */
    private void setupCharts() {
        countdownLabel.setText("00:00:00");
        thrustChart.getData().add(thrustSeries);
        thrustChartXAxis.setAutoRanging(false);
        thrustChartYAxis.setAutoRanging(true);
        thrustChartXAxis.setLowerBound(0);
        thrustChartXAxis.setUpperBound(60);

        installRelativeTickFormatter(thrustChartXAxis);
        installHoverListener(thrustChart, thrustSeries, thrustChartXAxis, thrustChartYLabel);

        // Style the thrust series
        Platform.runLater(() -> {
            thrustSeries.getNode().setStyle("-fx-stroke: #ff6600; -fx-stroke-width: 2px;");
        });
    }

    /**
     * Setup UI bindings dla real-time telemetry
     */
    private void setupUIBindings() {
        // Bind mission status z color coding
        telemetryDataService.missionStatusProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                launchStatusLabel.setText(newVal);
                updateMissionStatusColor(newVal);
            });
        });

        // Bind countdown z telemetrii jeśli dostępne
        telemetryDataService.countdownSecondsProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                if (newVal.intValue() > 0) {
                    countdownLabel.setText(formatAsHms(newVal.intValue()));
                }
            });
        });

        // Bind thrust data do wykresu
        telemetryDataService.thrustProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                if (newVal.floatValue() != oldVal.floatValue()) {
                    updateThrustChart(newVal.floatValue());
                }
            });
        });

        // Disable controls when not connected
        connectionService.connectedProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                boolean connected = newVal;
                armButton.setDisable(!connected);
                if (!connected) {
                    abortButton.setDisable(false); // Always allow abort
                    launchButton.setDisable(true);
                    systemArmed = false;
                    updateArmButtonState();
                }
            });
        });

        // Initial states
        launchButton.setDisable(true);
        updateArmButtonState();
    }

    /**
     * Setup button actions z async feedback
     */
    private void setupButtonActions() {
        armButton.setOnAction(e -> {
            if (!systemArmed) {
                armSystem();
            } else {
                disarmSystem();
            }
        });

        launchButton.setOnAction(e -> {
            if (systemArmed) {
                initiateLaunchSequence();
            }
        });

        abortButton.setOnAction(e -> {
            executeAbort();
        });
    }

    /**
     * Uzbrojenie systemu z confirmation
     */
    private void armSystem() {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
        alert.setTitle("System Arm");
        alert.setHeaderText("⚠️ ARM LAUNCH SYSTEM");
        alert.setContentText("This will arm the launch system. Proceed with caution. Continue?");

        alert.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                logService.addWarningLog("⚠️ ARMING LAUNCH SYSTEM");

                executeCommandWithFeedback(
                        commandService.softArm(),
                        "System Arm",
                        armButton,
                        () -> {
                            systemArmed = true;
                            updateArmButtonState();
                            launchButton.setDisable(false);
                            launchButton.setStyle("-fx-background-color: #ff3333; -fx-text-fill: white;");
                            logService.addWarningLog("🚀 SYSTEM ARMED - LAUNCH ENABLED");
                        }
                );
            }
        });
    }

    /**
     * Rozbrojenie systemu
     */
    private void disarmSystem() {
        logService.addInfoLog("✅ DISARMING LAUNCH SYSTEM");

        executeCommandWithFeedback(
                commandService.softDisarm(),
                "System Disarm",
                armButton,
                () -> {
                    systemArmed = false;
                    updateArmButtonState();
                    launchButton.setDisable(true);
                    launchButton.setStyle("");
                    stopCountdown();
                    logService.addInfoLog("✅ SYSTEM DISARMED - LAUNCH DISABLED");
                }
        );
    }

    /**
     * Inicjacja sekwencji startu
     */
    private void initiateLaunchSequence() {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
        alert.setTitle("Launch Sequence");
        alert.setHeaderText("🚀 INITIATE LAUNCH SEQUENCE");
        alert.setContentText("This will start the launch sequence. This action cannot be undone. Continue?");

        alert.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                logService.addWarningLog("🚀 LAUNCH SEQUENCE INITIATED!");

                executeCommandWithFeedback(
                        commandService.stateChange(),
                        "Launch Sequence",
                        launchButton,
                        () -> {
                            launchButton.setText("LAUNCHING...");
                            launchButton.setDisable(true);
                            launchButton.setStyle("-fx-background-color: #ff6600; -fx-text-fill: white;");
                            logService.addWarningLog("🚀 LAUNCH SEQUENCE IN PROGRESS");
                        }
                );
            }
        });
    }

    /**
     * Awaryjne przerwanie
     */
    private void executeAbort() {
        logService.addErrorLog("🛑 ABORT SEQUENCE ACTIVATED", new RuntimeException("Emergency abort triggered"));

        // Emergency commands are synchronous for immediate response
        commandService.emergencyStop();

        // UI feedback
        Platform.runLater(() -> {
            systemArmed = false;
            updateArmButtonState();
            launchButton.setDisable(true);
            launchButton.setText("ABORTED");
            launchButton.setStyle("-fx-background-color: #666666; -fx-text-fill: white;");
            stopCountdown();

            // Reset button after 5 seconds
            Timeline resetTimeline = new Timeline(
                    new KeyFrame(Duration.seconds(5), e -> {
                        launchButton.setText("LAUNCH");
                        launchButton.setStyle("");
                    })
            );
            resetTimeline.play();
        });

        logService.addErrorLog("🛑 ABORT SEQUENCE COMPLETED", new RuntimeException("System aborted"));
    }

    /**
     * Helper method dla wykonywania komend z feedback
     */
    private void executeCommandWithFeedback(CompletableFuture<Boolean> commandFuture,
                                            String commandName,
                                            Button button,
                                            Runnable onSuccess) {
        Platform.runLater(() -> {
            button.setDisable(true);
            button.setStyle("-fx-background-color: #ffaa00;"); // Orange for processing
        });

        commandFuture.whenComplete((success, throwable) -> {
            Platform.runLater(() -> {
                button.setDisable(false);

                if (throwable != null) {
                    button.setStyle("-fx-background-color: #ff0000;"); // Red for error
                    logService.addErrorLog(commandName + " failed", new RuntimeException(throwable));

                    Timeline resetTimeline = new Timeline(
                            new KeyFrame(Duration.seconds(2), e -> button.setStyle(""))
                    );
                    resetTimeline.play();
                } else if (success) {
                    button.setStyle("-fx-background-color: #00ff00;"); // Green for success
                    onSuccess.run();

                    Timeline resetTimeline = new Timeline(
                            new KeyFrame(Duration.seconds(1), e -> {
                                if (!commandName.equals("System Arm")) { // Don't reset armed button color
                                    button.setStyle("");
                                }
                            })
                    );
                    resetTimeline.play();
                } else {
                    button.setStyle("-fx-background-color: #ff6600;"); // Orange for timeout
                    logService.addWarningLog(commandName + " failed or timed out");

                    Timeline resetTimeline = new Timeline(
                            new KeyFrame(Duration.seconds(2), e -> button.setStyle(""))
                    );
                    resetTimeline.play();
                }
            });
        });
    }

    /**
     * Aktualizuje stan przycisku ARM
     */
    private void updateArmButtonState() {
        if (systemArmed) {
            armButton.setText("DISARM");
            armButton.setStyle("-fx-background-color: #ff3333; -fx-text-fill: white; -fx-font-weight: bold;");
        } else {
            armButton.setText("ARM");
            armButton.setStyle("-fx-background-color: #ffaa00; -fx-text-fill: black; -fx-font-weight: bold;");
        }
    }

    /**
     * Aktualizuje kolor mission status
     */
    private void updateMissionStatusColor(String status) {
        switch (status.toUpperCase()) {
            case "STANDBY":
                launchStatusLabel.setStyle("-fx-text-fill: blue; -fx-font-weight: bold;");
                break;
            case "FILLING":
                launchStatusLabel.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
                break;
            case "ARMED":
                launchStatusLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold; -fx-background-color: yellow;");
                break;
            case "LAUNCH":
            case "FLIGHT":
                launchStatusLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-background-color: red;");
                break;
            case "RECOVERY":
                launchStatusLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                break;
            case "ERROR":
            case "ERROR_MISSION":
                launchStatusLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold; -fx-background-color: yellow;");
                break;
            default:
                launchStatusLabel.setStyle("-fx-text-fill: gray; -fx-font-weight: bold;");
        }
    }

    // ================================
    // COUNTDOWN FUNCTIONALITY
    // ================================

    @FXML
    private void onSendCmdSoftDisarm() {
        int hours = parseIntOrZero(countdownDurationFieldHours != null ? countdownDurationFieldHours.getText() : "0");
        int minutes = parseIntOrZero(countdownDurationFieldMinutes != null ? countdownDurationFieldMinutes.getText() : "0");
        int seconds = parseIntOrZero(countdownDurationFieldSeconds != null ? countdownDurationFieldSeconds.getText() : "");

        int totalSeconds = hours * 3600 + minutes * 60 + seconds;
        if (totalSeconds <= 0) {
            countdownLabel.setText("00:00:00");
            stopCountdown();
            return;
        }

        logService.addInfoLog("Setting countdown to " + totalSeconds + " seconds");
        countdownLabel.setText(formatAsHms(totalSeconds));
        stopCountdown();

        // Send countdown time to STM32
        commandService.setCountdownTime(String.valueOf(totalSeconds)).whenComplete((success, throwable) -> {
            Platform.runLater(() -> {
                if (success) {
                    startCountdown(totalSeconds);
                    logService.addInfoLog("Countdown started: " + formatAsHms(totalSeconds));
                } else {
                    logService.addErrorLog("Failed to set countdown time",
                            throwable != null ? new RuntimeException(throwable) : new RuntimeException("Countdown failed"));
                }
            });
        });
    }

    private void startCountdown(int totalSeconds) {
        countdownTimeline = new Timeline(
                new KeyFrame(Duration.seconds(1), e -> {
                    int remaining = parseLabelAsSeconds(countdownLabel.getText());
                    if (remaining <= 1) {
                        countdownLabel.setText("00:00:00");
                        stopCountdown();

                        // Auto-launch if armed
                        if (systemArmed) {
                            logService.addWarningLog("🚀 COUNTDOWN COMPLETE - AUTO LAUNCH");
                            initiateLaunchSequence();
                        }
                    } else {
                        countdownLabel.setText(formatAsHms(remaining - 1));
                    }
                })
        );
        countdownTimeline.setCycleCount(Timeline.INDEFINITE);
        countdownTimeline.play();
    }

    private void stopCountdown() {
        if (countdownTimeline != null) {
            countdownTimeline.stop();
            countdownTimeline = null;
        }
    }

    // ================================
    // THRUST CHART FUNCTIONALITY
    // ================================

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

        // Use real thrust data if available, otherwise simulate
        double thrustValue = telemetryDataService.getThrust();
        if (thrustValue <= 0) {
            // Simulate thrust based on mission status
            String missionStatus = telemetryDataService.getMissionStatus();
            if ("LAUNCH".equals(missionStatus) || "FLIGHT".equals(missionStatus)) {
                thrustValue = 100 + Math.random() * 200; // Simulate engine thrust
            } else {
                thrustValue = Math.random() * 10; // Background noise
            }
        }

        appendToSeries(thrustSeries, thrustTimeCounter, thrustValue);
        updateXAxisRange(thrustChartXAxis);
        thrustChartTimeLabel.setText(formatSecondsAsHHMMSS(thrustTimeCounter));
    }

    private void updateThrustChart(float realThrustValue) {
        appendToSeries(thrustSeries, thrustTimeCounter, realThrustValue);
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

    // ================================
    // UTILITY METHODS
    // ================================

    private int parseIntOrZero(String text) {
        if (text == null || text.trim().isEmpty()) return 0;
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

    private String formatSecondsAsHHMMSS(int totalSeconds) {
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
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

    private void installHoverListener(LineChart<Number, Number> chart, XYChart.Series<Number, Number> series, NumberAxis xAxis, Label yLabel) {
        chart.lookup(".chart-plot-background").addEventHandler(MouseEvent.MOUSE_MOVED, event -> {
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
                yLabel.setText(String.format("Thrust: %.1f N", nearestY));
            }
        });
    }
}