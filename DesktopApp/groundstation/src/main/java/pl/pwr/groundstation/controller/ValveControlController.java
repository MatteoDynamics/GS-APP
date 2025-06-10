package pl.pwr.groundstation.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pl.pwr.groundstation.service.CommandService;
import pl.pwr.groundstation.service.TelemetryDataService;
import pl.pwr.groundstation.service.LogService;
import pl.pwr.groundstation.service.ConnectionService;

import java.net.URL;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;

@Component
public class ValveControlController implements Initializable {

    @Autowired
    private CommandService commandService;

    @Autowired
    private TelemetryDataService telemetryDataService;

    @Autowired
    private LogService logService;

    @Autowired
    private ConnectionService connectionService;

    // Status and signal strength bars
    @FXML private Rectangle bar1, bar2, bar3, bar4, bar5, bar6, bar7, bar8, bar9, bar10;

    // State labels
    @FXML private Label currentStateLabel;

    // VV Top controls
    @FXML private Button vvTopOpenButton;
    @FXML private Button vvTopCloseButton;
    @FXML private Label vvTopStatusLabel;
    @FXML private Button vvTopHeatingOnButton;
    @FXML private Button vvTopHeatingOffButton;
    @FXML private Label vvTopHeatingStatusLabel;
    @FXML private Label vvTopTempLabel;

    // VV Bottom controls
    @FXML private Button vvBottomOpenButton;
    @FXML private Button vvBottomCloseButton;
    @FXML private Label vvBottomStatusLabel;
    @FXML private Button vvBottomHeatingOnButton;
    @FXML private Button vvBottomHeatingOffButton;
    @FXML private Label vvBottomHeatingStatusLabel;
    @FXML private Label vvBottomTempLabel;

    // N2O Fill Valve controls
    @FXML private Button n2oFillValveOpenButton;
    @FXML private Button n2oFillValveCloseButton;
    @FXML private Label n2oFillValveStatusLabel;
    @FXML private Label n2oTempLabel;
    @FXML private Label n2oPressureLabel;

    // N2 Fill Valve controls
    @FXML private Button n2FillValveOpenButton;
    @FXML private Button n2FillValveCloseButton;
    @FXML private Label n2FillValveStatusLabel;
    @FXML private Label n2TempLabel;
    @FXML private Label n2PressureLabel;

    // Parameter fields
    @FXML private TextField targetN2OPressureField;
    @FXML private TextField targetN2PressureField;
    @FXML private TextField valveOpenTimeField;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupUIBindings();
        setupButtonActions();
        setupSignalBars();
        logService.addInfoLog("Valve Control Panel initialized");
    }

    /**
     * Binduje UI do telemetrii z real-time updates
     */
    private void setupUIBindings() {
        // Bind mission status
        currentStateLabel.textProperty().bind(telemetryDataService.missionStatusProperty());

        // Bind valve statuses z real-time updates
        telemetryDataService.vvTopStatusProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                vvTopStatusLabel.setText(newVal);
                updateStatusColor(vvTopStatusLabel, newVal);
            });
        });

        telemetryDataService.vvBottomStatusProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                vvBottomStatusLabel.setText(newVal);
                updateStatusColor(vvBottomStatusLabel, newVal);
            });
        });

        telemetryDataService.n2oFillValveStatusProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                n2oFillValveStatusLabel.setText(newVal);
                updateStatusColor(n2oFillValveStatusLabel, newVal);
            });
        });

        telemetryDataService.n2FillValveStatusProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                n2FillValveStatusLabel.setText(newVal);
                updateStatusColor(n2FillValveStatusLabel, newVal);
            });
        });

        // Bind heating statuses
        telemetryDataService.vvTopHeatingStatusProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                vvTopHeatingStatusLabel.setText(newVal);
                updateHeatingColor(vvTopHeatingStatusLabel, newVal);
            });
        });

        telemetryDataService.vvBottomHeatingStatusProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                vvBottomHeatingStatusLabel.setText(newVal);
                updateHeatingColor(vvBottomHeatingStatusLabel, newVal);
            });
        });

        // Bind temperature labels
        telemetryDataService.temperature1Property().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> vvTopTempLabel.setText(String.format("%.1f °C", newVal.floatValue())));
        });

        telemetryDataService.temperature2Property().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> vvBottomTempLabel.setText(String.format("%.1f °C", newVal.floatValue())));
        });

        telemetryDataService.temperature3Property().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                n2oTempLabel.setText(String.format("%.1f °C", newVal.floatValue()));
                n2TempLabel.setText(String.format("%.1f °C", newVal.floatValue()));
            });
        });

        // Bind pressure labels
        telemetryDataService.pressure1Property().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> n2oPressureLabel.setText(String.format("%.1f bar", newVal.floatValue())));
        });

        telemetryDataService.pressure2Property().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> n2PressureLabel.setText(String.format("%.1f bar", newVal.floatValue())));
        });

        // Bind connection status to button states
        connectionService.connectedProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                boolean connected = newVal;
                // Disable all control buttons if not connected
                vvTopOpenButton.setDisable(!connected);
                vvTopCloseButton.setDisable(!connected);
                vvTopHeatingOnButton.setDisable(!connected);
                vvTopHeatingOffButton.setDisable(!connected);
                vvBottomOpenButton.setDisable(!connected);
                vvBottomCloseButton.setDisable(!connected);
                vvBottomHeatingOnButton.setDisable(!connected);
                vvBottomHeatingOffButton.setDisable(!connected);
                n2oFillValveOpenButton.setDisable(!connected);
                n2oFillValveCloseButton.setDisable(!connected);
                n2FillValveOpenButton.setDisable(!connected);
                n2FillValveCloseButton.setDisable(!connected);
            });
        });

        // Set default values
        targetN2OPressureField.setText("30.0");
        targetN2PressureField.setText("150.0");
        valveOpenTimeField.setText("5.0");
    }

    /**
     * Setupuje async actions dla przycisków z feedback
     */
    private void setupButtonActions() {
        // VV Top controls z async feedback
        vvTopOpenButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.openVvTop(),
                    "VV Top Open",
                    vvTopOpenButton,
                    () -> vvTopStatusLabel.setText("OPENING...")
            );
        });

        vvTopCloseButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.closeVvTop(),
                    "VV Top Close",
                    vvTopCloseButton,
                    () -> vvTopStatusLabel.setText("CLOSING...")
            );
        });

        vvTopHeatingOnButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.turnOnVvTopHeating(),
                    "VV Top Heating ON",
                    vvTopHeatingOnButton,
                    () -> vvTopHeatingStatusLabel.setText("STARTING...")
            );
        });

        vvTopHeatingOffButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.turnOffVvTopHeating(),
                    "VV Top Heating OFF",
                    vvTopHeatingOffButton,
                    () -> vvTopHeatingStatusLabel.setText("STOPPING...")
            );
        });

        // VV Bottom controls
        vvBottomOpenButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.openVvBottom(),
                    "VV Bottom Open",
                    vvBottomOpenButton,
                    () -> vvBottomStatusLabel.setText("OPENING...")
            );
        });

        vvBottomCloseButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.closeVvBottom(),
                    "VV Bottom Close",
                    vvBottomCloseButton,
                    () -> vvBottomStatusLabel.setText("CLOSING...")
            );
        });

        vvBottomHeatingOnButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.turnOnVvBottomHeating(),
                    "VV Bottom Heating ON",
                    vvBottomHeatingOnButton,
                    () -> vvBottomHeatingStatusLabel.setText("STARTING...")
            );
        });

        vvBottomHeatingOffButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.turnOffVvBottomHeating(),
                    "VV Bottom Heating OFF",
                    vvBottomHeatingOffButton,
                    () -> vvBottomHeatingStatusLabel.setText("STOPPING...")
            );
        });

        // N2O Fill Valve controls
        n2oFillValveOpenButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.openN2oFillValve(),
                    "N2O Fill Valve Open",
                    n2oFillValveOpenButton,
                    () -> n2oFillValveStatusLabel.setText("OPENING...")
            );
        });

        n2oFillValveCloseButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.closeN2oFillValve(),
                    "N2O Fill Valve Close",
                    n2oFillValveCloseButton,
                    () -> n2oFillValveStatusLabel.setText("CLOSING...")
            );
        });

        // N2 Fill Valve controls
        n2FillValveOpenButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.openN2FillValve(),
                    "N2 Fill Valve Open",
                    n2FillValveOpenButton,
                    () -> n2FillValveStatusLabel.setText("OPENING...")
            );
        });

        n2FillValveCloseButton.setOnAction(e -> {
            executeCommandWithFeedback(
                    commandService.closeN2FillValve(),
                    "N2 Fill Valve Close",
                    n2FillValveCloseButton,
                    () -> n2FillValveStatusLabel.setText("CLOSING...")
            );
        });
    }

    /**
     * Wykonuje komendę z visual feedback i async handling
     */
    private void executeCommandWithFeedback(CompletableFuture<Boolean> commandFuture,
                                            String commandName,
                                            Button button,
                                            Runnable immediateAction) {
        // Immediate UI feedback
        Platform.runLater(() -> {
            button.setDisable(true);
            button.setStyle("-fx-background-color: #ffaa00;"); // Orange for "sending"
            immediateAction.run();
        });

        // Async command execution
        commandFuture.whenComplete((success, throwable) -> {
            Platform.runLater(() -> {
                button.setDisable(false);

                if (throwable != null) {
                    // Error occurred
                    button.setStyle("-fx-background-color: #ff0000;"); // Red for error
                    logService.addErrorLog(commandName + " failed", new RuntimeException(throwable));

                    // Reset button color after 2 seconds
                    javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(2),
                                    e -> button.setStyle(""))
                    );
                    timeline.play();
                } else if (success) {
                    // Success
                    button.setStyle("-fx-background-color: #00ff00;"); // Green for success
                    logService.addInfoLog(commandName + " executed successfully");

                    // Reset button color after 1 second
                    javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1),
                                    e -> button.setStyle(""))
                    );
                    timeline.play();
                } else {
                    // Command failed (timeout or ACK failure)
                    button.setStyle("-fx-background-color: #ff6600;"); // Orange for failure
                    logService.addWarningLog(commandName + " failed or timed out");

                    // Reset button color after 2 seconds
                    javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(2),
                                    e -> button.setStyle(""))
                    );
                    timeline.play();
                }
            });
        });
    }

    /**
     * Aktualizuje kolor statusu zaworu
     */
    private void updateStatusColor(Label statusLabel, String status) {
        switch (status.toUpperCase()) {
            case "OPEN":
                statusLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                break;
            case "CLOSED":
                statusLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                break;
            case "OPENING":
            case "CLOSING":
                statusLabel.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
                break;
            case "ERROR":
                statusLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold; -fx-background-color: yellow;");
                break;
            default:
                statusLabel.setStyle("-fx-text-fill: gray; -fx-font-weight: bold;");
        }
    }

    /**
     * Aktualizuje kolor statusu ogrzewania
     */
    private void updateHeatingColor(Label heatingLabel, String status) {
        switch (status.toUpperCase()) {
            case "ON":
            case "HEATING":
                heatingLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                break;
            case "OFF":
                heatingLabel.setStyle("-fx-text-fill: blue; -fx-font-weight: bold;");
                break;
            case "ERROR":
            case "ERROR_HEATING":
                heatingLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold; -fx-background-color: yellow;");
                break;
            default:
                heatingLabel.setStyle("-fx-text-fill: gray; -fx-font-weight: bold;");
        }
    }

    /**
     * Setupuje signal strength bars
     */
    private void setupSignalBars() {
        Rectangle[] bars = {bar1, bar2, bar3, bar4, bar5, bar6, bar7, bar8, bar9, bar10};

        telemetryDataService.rssiProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                int rssi = newVal.intValue();
                int strength = calculateSignalStrength(rssi);

                for (int i = 0; i < bars.length; i++) {
                    if (bars[i] != null) {
                        if (i < strength) {
                            bars[i].setFill(getSignalColor(strength));
                        } else {
                            bars[i].setFill(Color.LIGHTGRAY);
                        }
                    }
                }
            });
        });
    }

    /**
     * Kalkuluje siłę sygnału (0-10) na podstawie RSSI
     */
    private int calculateSignalStrength(int rssi) {
        // RSSI typically ranges from -100 (weak) to -30 (strong)
        if (rssi >= -30) return 10;
        if (rssi >= -40) return 9;
        if (rssi >= -50) return 8;
        if (rssi >= -60) return 7;
        if (rssi >= -70) return 6;
        if (rssi >= -80) return 5;
        if (rssi >= -85) return 4;
        if (rssi >= -90) return 3;
        if (rssi >= -95) return 2;
        if (rssi >= -100) return 1;
        return 0;
    }

    /**
     * Zwraca kolor dla signal strength
     */
    private Color getSignalColor(int strength) {
        if (strength >= 8) return Color.GREEN;
        if (strength >= 5) return Color.YELLOW;
        return Color.RED;
    }

    // ================================
    // QUICK ACTIONS z async support
    // ================================

    @FXML
    private void onN2oVentSequence() {
        logService.addInfoLog("Starting N2O vent sequence...");
        commandService.n2oVentSequence().whenComplete((success, throwable) -> {
            Platform.runLater(() -> {
                if (success) {
                    logService.addInfoLog("N2O vent sequence completed successfully");
                } else {
                    logService.addErrorLog("N2O vent sequence failed",
                            throwable != null ? new RuntimeException(throwable) : new RuntimeException("Sequence failed"));
                }
            });
        });
    }

    @FXML
    private void onN2VentSequence() {
        logService.addInfoLog("Starting N2 vent sequence...");
        // Implementuj N2 vent sequence
        commandService.openN2FillValve().thenCompose(result -> {
            try {
                Thread.sleep(3000); // Wait 3 seconds
                return commandService.closeN2FillValve();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return CompletableFuture.completedFuture(false);
            }
        }).whenComplete((success, throwable) -> {
            Platform.runLater(() -> {
                if (success) {
                    logService.addInfoLog("N2 vent sequence completed successfully");
                } else {
                    logService.addErrorLog("N2 vent sequence failed",
                            throwable != null ? new RuntimeException(throwable) : new RuntimeException("Sequence failed"));
                }
            });
        });
    }

    @FXML
    private void onActivateHeating() {
        logService.addInfoLog("Activating all heating systems...");
        commandService.activateAllHeating().whenComplete((success, throwable) -> {
            Platform.runLater(() -> {
                if (success) {
                    logService.addInfoLog("All heating systems activated successfully");
                } else {
                    logService.addErrorLog("Failed to activate heating systems",
                            throwable != null ? new RuntimeException(throwable) : new RuntimeException("Activation failed"));
                }
            });
        });
    }

    @FXML
    private void onDeactivateHeating() {
        logService.addInfoLog("Deactivating all heating systems...");
        commandService.deactivateAllHeating().whenComplete((success, throwable) -> {
            Platform.runLater(() -> {
                if (success) {
                    logService.addInfoLog("All heating systems deactivated successfully");
                } else {
                    logService.addErrorLog("Failed to deactivate heating systems",
                            throwable != null ? new RuntimeException(throwable) : new RuntimeException("Deactivation failed"));
                }
            });
        });
    }

    @FXML
    private void onEmergencyVentAll() {
        logService.addWarningLog("🚨 EMERGENCY VENT ALL ACTIVATED!");

        // Pokaż confirmation dialog
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
        alert.setTitle("Emergency Vent");
        alert.setHeaderText("EMERGENCY VENT ALL");
        alert.setContentText("This will immediately open all vent valves. Continue?");

        alert.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                commandService.emergencyVentAll(); // Synchronous for emergency
                logService.addWarningLog("Emergency vent executed");
            }
        });
    }

    @FXML
    private void onResetAllValves() {
        logService.addInfoLog("Resetting all valves to closed position...");

        // Sequential close all valves
        commandService.closeVvTop()
                .thenCompose(result -> commandService.closeVvBottom())
                .thenCompose(result -> commandService.closeN2oFillValve())
                .thenCompose(result -> commandService.closeN2FillValve())
                .thenCompose(result -> commandService.turnOffVvTopHeating())
                .thenCompose(result -> commandService.turnOffVvBottomHeating())
                .whenComplete((success, throwable) -> {
                    Platform.runLater(() -> {
                        if (success) {
                            logService.addInfoLog("All valves reset to safe position");
                        } else {
                            logService.addErrorLog("Failed to reset some valves",
                                    throwable != null ? new RuntimeException(throwable) : new RuntimeException("Reset failed"));
                        }
                    });
                });
    }

    // ================================
    // PARAMETER SETTINGS
    // ================================

    @FXML
    private void onSetTargetN2OPressure() {
        try {
            float pressure = Float.parseFloat(targetN2OPressureField.getText());
            logService.addInfoLog("Target N2O pressure set to: " + pressure + " bar");
            // Store locally or send as parameter to STM32
        } catch (NumberFormatException e) {
            logService.addErrorLog("Invalid N2O pressure value", e);
        }
    }

    @FXML
    private void onSetTargetN2Pressure() {
        try {
            float pressure = Float.parseFloat(targetN2PressureField.getText());
            logService.addInfoLog("Target N2 pressure set to: " + pressure + " bar");
            // Store locally or send as parameter to STM32
        } catch (NumberFormatException e) {
            logService.addErrorLog("Invalid N2 pressure value", e);
        }
    }

    @FXML
    private void onApplyValveOpenTime() {
        try {
            float time = Float.parseFloat(valveOpenTimeField.getText());
            logService.addInfoLog("Valve open time set to: " + time + " seconds");
            // Store locally or send as parameter to STM32
        } catch (NumberFormatException e) {
            logService.addErrorLog("Invalid valve open time value", e);
        }
    }
}