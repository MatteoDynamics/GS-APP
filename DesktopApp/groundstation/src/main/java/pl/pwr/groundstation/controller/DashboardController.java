package pl.pwr.groundstation.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.event.ActionEvent;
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
public class DashboardController implements Initializable {

    @Autowired
    private CommandService commandService;

    @Autowired
    private TelemetryDataService telemetryDataService;

    @Autowired
    private LogService logService;

    @Autowired
    private ConnectionService connectionService;

    // Settings panel TextField injections
    @FXML private TextField countdownTimeField;
    @FXML private TextField fuelValveAngleField;
    @FXML private TextField firstValveFullOpenField;
    @FXML private TextField getSettingsField;
    @FXML private TextField flashEnableField;
    @FXML private TextField abortTimerResetField;
    @FXML private TextField secondValveFullOpenField;
    @FXML private TextField boardResetField;
    @FXML private TextField secondValveOpenField;
    @FXML private TextField loraFreqField;
    @FXML private TextField loraTransmitMsField;
    @FXML private TextField flashFormatField;
    @FXML private TextField errorResetField;
    @FXML private TextField ignitionTimeField;
    @FXML private TextField oxidizerValveAngleField;

    // Settings panel value-display Label injections
    @FXML private Label countdownTimeValueLabel;
    @FXML private Label fuelValveAngleValueLabel;
    @FXML private Label firstValveFullOpenValueLabel;
    @FXML private Label getSettingsValueLabel;
    @FXML private Label flashEnableValueLabel;
    @FXML private Label abortTimerResetValueLabel;
    @FXML private Label secondValveFullOpenValueLabel;
    @FXML private Label boardResetValueLabel;
    @FXML private Label secondValveOpenValueLabel;
    @FXML private Label loraFreqValueLabel;
    @FXML private Label loraTransmitMsValueLabel;
    @FXML private Label flashFormatValueLabel;
    @FXML private Label errorResetValueLabel;
    @FXML private Label ignitionTimeValueLabel;
    @FXML private Label oxidizerValveAngleValueLabel;

    // System status labels
    @FXML private Label rfFlightLabel;
    @FXML private Label canaryRocketLabel;
    @FXML private Label fillSystemLabel;
    @FXML private Label camerasLabel;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupUIBindings();
        setupDefaultValues();
        logService.addInfoLog("Dashboard Controller initialized");
    }

    /**
     * Setup UI bindings dla telemetrii i connection status
     */
    private void setupUIBindings() {
        // Bind system status to connection
        connectionService.connectedProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                String status = newVal ? "CONNECTED" : "DISCONNECTED";
                String color = newVal ? "green" : "red";

                rfFlightLabel.setText(status);
                rfFlightLabel.setStyle("-fx-text-fill: " + color + ";");

                // Update other system statuses based on connection
                if (newVal) {
                    canaryRocketLabel.setText("OK");
                    canaryRocketLabel.setStyle("-fx-text-fill: green;");
                    fillSystemLabel.setText("OK");
                    fillSystemLabel.setStyle("-fx-text-fill: green;");
                    camerasLabel.setText("OK");
                    camerasLabel.setStyle("-fx-text-fill: green;");
                } else {
                    canaryRocketLabel.setText("OFFLINE");
                    canaryRocketLabel.setStyle("-fx-text-fill: red;");
                    fillSystemLabel.setText("OFFLINE");
                    fillSystemLabel.setStyle("-fx-text-fill: red;");
                    camerasLabel.setText("OFFLINE");
                    camerasLabel.setStyle("-fx-text-fill: red;");
                }
            });
        });

        // Disable all fields when not connected
        connectionService.connectedProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                boolean connected = newVal;
                countdownTimeField.setDisable(!connected);
                fuelValveAngleField.setDisable(!connected);
                firstValveFullOpenField.setDisable(!connected);
                getSettingsField.setDisable(!connected);
                flashEnableField.setDisable(!connected);
                abortTimerResetField.setDisable(!connected);
                secondValveFullOpenField.setDisable(!connected);
                boardResetField.setDisable(!connected);
                secondValveOpenField.setDisable(!connected);
                loraFreqField.setDisable(!connected);
                loraTransmitMsField.setDisable(!connected);
                flashFormatField.setDisable(!connected);
                errorResetField.setDisable(!connected);
                ignitionTimeField.setDisable(!connected);
                oxidizerValveAngleField.setDisable(!connected);
            });
        });
    }

    /**
     * Setup default values
     */
    private void setupDefaultValues() {
        // Set default values for all value labels
        countdownTimeValueLabel.setText("—");
        fuelValveAngleValueLabel.setText("—");
        firstValveFullOpenValueLabel.setText("—");
        getSettingsValueLabel.setText("—");
        flashEnableValueLabel.setText("—");
        abortTimerResetValueLabel.setText("—");
        secondValveFullOpenValueLabel.setText("—");
        boardResetValueLabel.setText("—");
        secondValveOpenValueLabel.setText("—");
        loraFreqValueLabel.setText("—");
        loraTransmitMsValueLabel.setText("—");
        flashFormatValueLabel.setText("—");
        errorResetValueLabel.setText("—");
        ignitionTimeValueLabel.setText("—");
        oxidizerValveAngleValueLabel.setText("—");

        // Set initial system status
        rfFlightLabel.setText("DISCONNECTED");
        rfFlightLabel.setStyle("-fx-text-fill: red;");
        canaryRocketLabel.setText("OFFLINE");
        canaryRocketLabel.setStyle("-fx-text-fill: red;");
        fillSystemLabel.setText("OFFLINE");
        fillSystemLabel.setStyle("-fx-text-fill: red;");
        camerasLabel.setText("OFFLINE");
        camerasLabel.setStyle("-fx-text-fill: red;");
    }

    /**
     * Helper method wykonująca komendę z async feedback
     */
    private void executeCommand(CompletableFuture<Boolean> commandFuture,
                                String commandName,
                                String value,
                                Label valueLabel,
                                TextField field) {
        commandFuture.whenComplete((success, throwable) -> {
            Platform.runLater(() -> {
                if (throwable != null) {
                    valueLabel.setText("ERROR");
                    valueLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                    logService.addErrorLog(commandName + " failed", new RuntimeException(throwable));
                } else if (success) {
                    valueLabel.setText(value.isEmpty() ? "SENT" : value);
                    valueLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                    logService.addInfoLog(commandName + " executed successfully: " + value);

                    // Reset style after 3 seconds
                    javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(3),
                                    e -> valueLabel.setStyle(""))
                    );
                    timeline.play();
                } else {
                    valueLabel.setText("FAILED");
                    valueLabel.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
                    logService.addWarningLog(commandName + " failed or timed out");

                    // Reset style after 3 seconds
                    javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(3),
                                    e -> valueLabel.setStyle(""))
                    );
                    timeline.play();
                }
                field.clear();
            });
        });
    }

    // ================================
    // COMMAND HANDLERS z async support
    // ================================

    @FXML
    private void onSendCountdownTime(ActionEvent evt) {
        String value = countdownTimeField.getText();
        logService.addInfoLog("Setting countdown time: " + value + " seconds");
        executeCommand(
                commandService.setCountdownTime(value),
                "Set Countdown Time",
                value,
                countdownTimeValueLabel,
                countdownTimeField
        );
    }

    @FXML
    private void onSendFuelValveAngle(ActionEvent evt) {
        String value = fuelValveAngleField.getText();
        logService.addInfoLog("Setting fuel valve angle: " + value + "°");
        executeCommand(
                commandService.setFuelValveAngle(value),
                "Set Fuel Valve Angle",
                value + "°",
                fuelValveAngleValueLabel,
                fuelValveAngleField
        );
    }

    @FXML
    private void onSendFirstValveFull(ActionEvent evt) {
        String value = firstValveFullOpenField.getText();
        logService.addInfoLog("Setting first valve full open time: " + value);
        // This would need a specific command in CommandService for this parameter
        firstValveFullOpenValueLabel.setText(value);
        firstValveFullOpenField.clear();
        logService.addInfoLog("First valve full open time set locally: " + value);
    }

    @FXML
    private void onSendGetSettings(ActionEvent evt) {
        String value = getSettingsField.getText();
        logService.addInfoLog("Requesting settings from rocket");
        executeCommand(
                commandService.getSettings(),
                "Get Settings",
                "REQUESTED",
                getSettingsValueLabel,
                getSettingsField
        );
    }

    @FXML
    private void onSendFlashEnable(ActionEvent evt) {
        String value = flashEnableField.getText();
        logService.addInfoLog("Enabling flash memory");
        executeCommand(
                commandService.enableFlash(),
                "Enable Flash",
                "ENABLED",
                flashEnableValueLabel,
                flashEnableField
        );
    }

    @FXML
    private void onSendAbortReset(ActionEvent evt) {
        String value = abortTimerResetField.getText();
        logService.addInfoLog("Resetting abort timer");
        executeCommand(
                commandService.resetAbortTimer(),
                "Reset Abort Timer",
                "RESET",
                abortTimerResetValueLabel,
                abortTimerResetField
        );
    }

    @FXML
    private void onSendSecondValveFull(ActionEvent evt) {
        String value = secondValveFullOpenField.getText();
        logService.addInfoLog("Setting second valve full open time: " + value);
        // This would need a specific command in CommandService
        secondValveFullOpenValueLabel.setText(value);
        secondValveFullOpenField.clear();
        logService.addInfoLog("Second valve full open time set locally: " + value);
    }

    @FXML
    private void onSendBoardReset(ActionEvent evt) {
        String value = boardResetField.getText();

        // Show confirmation dialog for dangerous operation
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
        alert.setTitle("Board Reset");
        alert.setHeaderText("BOARD RESET");
        alert.setContentText("This will reset the rocket's main board. Continue?");

        alert.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                logService.addWarningLog("⚠️ Executing board reset!");
                executeCommand(
                        commandService.resetBoard(),
                        "Board Reset",
                        "RESET",
                        boardResetValueLabel,
                        boardResetField
                );
            }
        });
    }

    @FXML
    private void onSendSecondValveOpen(ActionEvent evt) {
        String value = secondValveOpenField.getText();
        logService.addInfoLog("Setting second valve open time: " + value);
        // This would need a specific command in CommandService
        secondValveOpenValueLabel.setText(value);
        secondValveOpenField.clear();
        logService.addInfoLog("Second valve open time set locally: " + value);
    }

    @FXML
    private void onSendLoraFreq(ActionEvent evt) {
        String value = loraFreqField.getText();
        logService.addInfoLog("Setting LoRa frequency: " + value + " kHz");
        executeCommand(
                commandService.setLoraFreq(value),
                "Set LoRa Frequency",
                value + " kHz",
                loraFreqValueLabel,
                loraFreqField
        );
    }

    @FXML
    private void onSendLoraTransmitMs(ActionEvent evt) {
        String value = loraTransmitMsField.getText();
        logService.addInfoLog("Setting LoRa transmit time: " + value + " ms");
        executeCommand(
                commandService.setLoraTransmitMs(value),
                "Set LoRa Transmit Time",
                value + " ms",
                loraTransmitMsValueLabel,
                loraTransmitMsField
        );
    }

    @FXML
    private void onSendFlashFormat(ActionEvent evt) {
        String value = flashFormatField.getText();

        // Show confirmation dialog for dangerous operation
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
        alert.setTitle("Flash Format");
        alert.setHeaderText("⚠️ FORMAT FLASH MEMORY");
        alert.setContentText("This will erase ALL data on flash memory. This cannot be undone. Continue?");

        alert.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                logService.addWarningLog("⚠️ Formatting flash memory!");
                executeCommand(
                        commandService.formatFlash(),
                        "Format Flash",
                        "FORMATTED",
                        flashFormatValueLabel,
                        flashFormatField
                );
            }
        });
    }

    @FXML
    private void onSendErrorReset(ActionEvent evt) {
        String value = errorResetField.getText();
        logService.addInfoLog("Resetting system errors");
        executeCommand(
                commandService.resetError(),
                "Reset Errors",
                "RESET",
                errorResetValueLabel,
                errorResetField
        );
    }

    @FXML
    private void onSendIgnitionTime(ActionEvent evt) {
        String value = ignitionTimeField.getText();
        logService.addInfoLog("Setting ignition time: " + value + " ms");
        executeCommand(
                commandService.setIgnitionTime(value),
                "Set Ignition Time",
                value + " ms",
                ignitionTimeValueLabel,
                ignitionTimeField
        );
    }

    @FXML
    private void onSendOxidizerAngle(ActionEvent evt) {
        String value = oxidizerValveAngleField.getText();
        logService.addInfoLog("Setting oxidizer valve angle: " + value + "°");
        executeCommand(
                commandService.setOxyValveAngle(value),
                "Set Oxidizer Valve Angle",
                value + "°",
                oxidizerValveAngleValueLabel,
                oxidizerValveAngleField
        );
    }

    // ================================
    // SYSTEM STATUS ACTIONS
    // ================================

    @FXML
    private void onRefreshStatus(ActionEvent evt) {
        logService.addInfoLog("Refreshing system status...");

        // Request fresh telemetry and settings
        commandService.getSettings().whenComplete((success, throwable) -> {
            Platform.runLater(() -> {
                if (success) {
                    logService.addInfoLog("System status refreshed successfully");
                } else {
                    logService.addWarningLog("Failed to refresh system status");
                }
            });
        });

        // Test connection quality
        connectionService.checkConnectionQuality().whenComplete((quality, throwable) -> {
            Platform.runLater(() -> {
                if (quality) {
                    logService.addInfoLog("Connection quality: GOOD");
                } else {
                    logService.addWarningLog("Connection quality: POOR");
                }
            });
        });

        // Update UI immediately with current connection status
        Platform.runLater(() -> {
            boolean connected = connectionService.isConnected();
            if (connected) {
                rfFlightLabel.setText("CONNECTED");
                rfFlightLabel.setStyle("-fx-text-fill: green;");
            } else {
                rfFlightLabel.setText("DISCONNECTED");
                rfFlightLabel.setStyle("-fx-text-fill: red;");
            }
        });
    }

    /**
     * NOWE: Batch commands dla zaawansowanych operacji
     */
    @FXML
    private void onExecuteBatchCommands(ActionEvent evt) {
        logService.addInfoLog("Executing batch command sequence...");

        // Example: Initialize system with multiple commands
        commandService.getSettings()
                .thenCompose(result -> commandService.resetError())
                .thenCompose(result -> commandService.resetAbortTimer())
                .whenComplete((success, throwable) -> {
                    Platform.runLater(() -> {
                        if (success) {
                            logService.addInfoLog("Batch commands executed successfully");
                        } else {
                            logService.addErrorLog("Batch commands failed",
                                    throwable != null ? new RuntimeException(throwable) : new RuntimeException("Batch failed"));
                        }
                    });
                });
    }

    /**
     * NOWE: Emergency system reset
     */
    @FXML
    private void onEmergencySystemReset(ActionEvent evt) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
        alert.setTitle("Emergency System Reset");
        alert.setHeaderText("🚨 EMERGENCY SYSTEM RESET");
        alert.setContentText("This will reset ALL systems and clear errors. Continue?");

        alert.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                // Execute emergency reset sequence
                commandService.emergencyStop(); // Synchronous emergency command

                // Then async cleanup
                commandService.resetError()
                        .thenCompose(result -> commandService.resetAbortTimer())
                        .thenCompose(result -> commandService.getSettings())
                        .whenComplete((success, throwable) -> {
                            Platform.runLater(() -> {
                                if (success) {
                                    logService.addInfoLog("Emergency system reset completed");
                                } else {
                                    logService.addErrorLog("Emergency reset partially failed",
                                            throwable != null ? new RuntimeException(throwable) : new RuntimeException("Reset failed"));
                                }
                            });
                        });
            }
        });
    }
}