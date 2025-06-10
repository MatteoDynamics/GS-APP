package pl.pwr.groundstation.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pl.pwr.groundstation.service.ConnectionService;
import pl.pwr.groundstation.service.LogService;
import pl.pwr.groundstation.service.TelemetryDataService;
import pl.pwr.groundstation.service.CommandService;

import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

@Component
public class MainController implements Initializable {

    @Autowired
    private ConnectionService connectionService;

    @Autowired
    private LogService logService;

    @Autowired
    private TelemetryDataService telemetryDataService;

    @Autowired
    private CommandService commandService;

    // UI Elements
    @FXML private Label clockLabel;
    @FXML private Label connectionStatusLabel;
    @FXML private Button ConnectBurron; // Original naming preserved
    @FXML private Button DisconnectButton;
    @FXML private Button HoldButton;
    @FXML private Label FreqLabelText;
    @FXML private Label FreqLabelValue;
    @FXML private Label FreqLabelUntis;
    @FXML private Label secondTimerLabel;
    @FXML private Label missionStatusLabel;
    @FXML private TabPane mainTabPane;
    @FXML private TextArea logTextArea;
    @FXML private Button ClearLogsButton;
    @FXML private Button ExportLogsButton;

    // PCB Status Panels (updated from Circle to Pane for better styling)
    @FXML private Pane PCB1Panel;
    @FXML private Pane PCB2Panel;
    @FXML private Pane PCB3Panel;
    @FXML private Pane PCB4Panel;
    @FXML private Pane PCB5Panel;
    @FXML private Pane PCB6Panel;
    @FXML private Pane PCB7Panel;
    @FXML private Pane PCB8Panel;

    // Internal state
    private Timeline clockTimeline;
    private Timeline missionStatusUpdater; // DODANE: Timeline dla periodic update
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // DODANE: Sprawdź czy missionStatusLabel istnieje
        if (missionStatusLabel == null) {
            System.err.println("ERROR: missionStatusLabel is NULL! Check FXML fx:id");
            return;
        }

        logService.addInfoLog("missionStatusLabel found, initial text: '" + missionStatusLabel.getText() + "'");

        startClock();
        setupUIBindings();
        setupLogTextArea();
        setupPCBStatusBindings();
        setupConnectionHandling();

        logService.addInfoLog("Ground Station Application started");
        logService.addInfoLog("Initializing systems...");
        logService.addInfoLog("UI components bound successfully");

        // DODANE: Force initial mission status
        Platform.runLater(() -> {
            String initialStatus = telemetryDataService.getMissionStatus();
            logService.addInfoLog("Initial mission status from service: '" + initialStatus + "'");
            missionStatusLabel.setText(initialStatus);
            updateMissionStatusStyle(initialStatus);
        });
    }

    /**
     * Uruchamia zegar w czasie rzeczywistym
     */
    private void startClock() {
        clockTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, e -> updateClockLabel()),
                new KeyFrame(Duration.seconds(1))
        );
        clockTimeline.setCycleCount(Timeline.INDEFINITE);
        clockTimeline.play();
    }

    private void updateClockLabel() {
        String now = LocalTime.now().format(TIME_FORMATTER);
        clockLabel.setText(now);
    }

    /**
     * POPRAWIONE: Setupuje advanced UI bindings z debugging
     */
    private void setupUIBindings() {
        // Bind connection status z visual feedback
        connectionService.connectionStatusProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                connectionStatusLabel.setText(newVal);
                updateConnectionStatusColor(newVal);
            });
        });

        // Bind connection attempts counter
        connectionService.connectionAttemptsProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                if (newVal.intValue() > 0 && connectionService.isConnecting()) {
                    connectionStatusLabel.setText("Connecting... (" + newVal + "/" + connectionService.getCurrentRetryCount() + ")");
                }
            });
        });

        // Bind RSSI/frequency value z real-time updates
        telemetryDataService.rssiProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                FreqLabelValue.setText(String.valueOf(newVal.intValue()));
                updateSignalQuality(newVal.intValue());
            });
        });

        // POPRAWIONE: Enhanced mission status binding z debugging
        telemetryDataService.missionStatusProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                logService.addInfoLog("MISSION STATUS CHANGE: '" + oldVal + "' → '" + newVal + "'");

                if (missionStatusLabel != null) {
                    missionStatusLabel.setText(newVal);
                    updateMissionStatusStyle(newVal);
                    logService.addInfoLog("Mission status label updated to: '" + missionStatusLabel.getText() + "'");
                } else {
                    logService.addErrorLog("missionStatusLabel is NULL during update!", new RuntimeException("Label is null"));
                }
            });
        });

        // DODANE: Periodic force update dla mission status (backup)
        missionStatusUpdater = new Timeline(
                new KeyFrame(Duration.seconds(3), e -> {
                    String currentServiceStatus = telemetryDataService.getMissionStatus();
                    String currentLabelText = missionStatusLabel != null ? missionStatusLabel.getText() : "NULL_LABEL";

                    if (!currentLabelText.equals(currentServiceStatus)) {
                        logService.addInfoLog("FORCE UPDATE: Label='" + currentLabelText + "' Service='" + currentServiceStatus + "'");

                        if (missionStatusLabel != null) {
                            missionStatusLabel.setText(currentServiceStatus);
                            updateMissionStatusStyle(currentServiceStatus);
                        }
                    }
                })
        );
        missionStatusUpdater.setCycleCount(Timeline.INDEFINITE);
        missionStatusUpdater.play();

        // Bind countdown timer
        telemetryDataService.countdownSecondsProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                secondTimerLabel.setText(String.valueOf(newVal.intValue()));
                if (newVal.intValue() <= 10 && newVal.intValue() > 0) {
                    secondTimerLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                } else {
                    secondTimerLabel.setStyle("-fx-text-fill: white;");
                }
            });
        });

        // Button state management
        connectionService.connectedProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                ConnectBurron.setDisable(newVal);
                DisconnectButton.setDisable(!newVal);
            });
        });

        connectionService.connectingProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                if (newVal) {
                    ConnectBurron.setText("Connecting...");
                    ConnectBurron.setDisable(true);
                } else {
                    ConnectBurron.setText("Connect");
                    ConnectBurron.setDisable(connectionService.isConnected());
                }
            });
        });

        // Auto-reconnect status
        connectionService.autoReconnectEnabledProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                if (newVal && !connectionService.isConnected()) {
                    logService.addInfoLog("Auto-reconnect enabled - monitoring connection");
                }
            });
        });
    }

    /**
     * Setup advanced connection handling z retry mechanism
     */
    private void setupConnectionHandling() {
        // Monitor last error
        connectionService.lastErrorProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                if (newVal != null && !newVal.isEmpty()) {
                    logService.addErrorLog("Connection error: " + newVal, new RuntimeException(newVal));
                }
            });
        });

        // Initial connection attempt przy starcie - POPRAWIONE!
        Timeline delayedStart = new Timeline(
                new KeyFrame(Duration.seconds(2), e -> attemptInitialConnection())
        );
        delayedStart.play();
    }

    /**
     * Próbuje initial connection po uruchomieniu
     */
    private void attemptInitialConnection() {
        if (!connectionService.isConnected()) {
            logService.addInfoLog("Attempting initial auto-connection...");
            connectionService.connectToFirstAvailable();
        }
    }

    /**
     * Aktualizuje kolor connection status
     */
    private void updateConnectionStatusColor(String status) {
        String statusLower = status.toLowerCase();
        if (statusLower.equals("connected")) {
            connectionStatusLabel.setStyle("-fx-text-fill: #00ff00; -fx-font-weight: bold;");
        } else if (statusLower.equals("connecting...") || statusLower.equals("auto-reconnecting...")) {
            connectionStatusLabel.setStyle("-fx-text-fill: #ffaa00; -fx-font-weight: bold;");
        } else if (statusLower.equals("disconnected")) {
            connectionStatusLabel.setStyle("-fx-text-fill: #ff0000; -fx-font-weight: bold;");
        } else if (statusLower.equals("connection lost")) {
            connectionStatusLabel.setStyle("-fx-text-fill: #ff6600; -fx-font-weight: bold; -fx-background-color: yellow;");
        } else if (statusLower.equals("failed") || statusLower.equals("auto-reconnect failed")) {
            connectionStatusLabel.setStyle("-fx-text-fill: #ff0000; -fx-font-weight: bold; -fx-background-color: yellow;");
        } else {
            connectionStatusLabel.setStyle("-fx-text-fill: #cccccc;");
        }
    }

    /**
     * Aktualizuje signal quality visualization
     */
    private void updateSignalQuality(int rssi) {
        Color signalColor;
        if (rssi >= -50) {
            signalColor = Color.GREEN;
        } else if (rssi >= -70) {
            signalColor = Color.YELLOW;
        } else {
            signalColor = Color.RED;
        }

        FreqLabelValue.setStyle("-fx-text-fill: " + toHexString(signalColor) + "; -fx-font-weight: bold;");
    }

    /**
     * POPRAWIONE: Aktualizuje mission status style z debugging
     */
    private void updateMissionStatusStyle(String status) {
        if (status == null || status.isEmpty()) {
            logService.addWarningLog("updateMissionStatusStyle called with null/empty status");
            return;
        }

        logService.addInfoLog("Updating mission status style for: '" + status + "'");

        String statusUpper = status.toUpperCase();
        if (statusUpper.equals("STANDBY")) {
            missionStatusLabel.setStyle("-fx-background-color: #333333; -fx-text-fill: #00aacc; -fx-font-size: 22px; -fx-padding: 5 15; -fx-border-radius: 5; -fx-background-radius: 5;");
        } else if (statusUpper.equals("FILLING")) {
            missionStatusLabel.setStyle("-fx-background-color: #ffaa00; -fx-text-fill: black; -fx-font-size: 22px; -fx-padding: 5 15; -fx-border-radius: 5; -fx-background-radius: 5;");
        } else if (statusUpper.equals("ARMED")) {
            missionStatusLabel.setStyle("-fx-background-color: #ff3333; -fx-text-fill: white; -fx-font-size: 22px; -fx-padding: 5 15; -fx-border-radius: 5; -fx-background-radius: 5; -fx-font-weight: bold;");
        } else if (statusUpper.equals("LAUNCH") || statusUpper.equals("FLIGHT")) {
            missionStatusLabel.setStyle("-fx-background-color: #ff6600; -fx-text-fill: white; -fx-font-size: 22px; -fx-padding: 5 15; -fx-border-radius: 5; -fx-background-radius: 5; -fx-font-weight: bold;");
        } else if (statusUpper.equals("RECOVERY")) {
            missionStatusLabel.setStyle("-fx-background-color: #00ff00; -fx-text-fill: black; -fx-font-size: 22px; -fx-padding: 5 15; -fx-border-radius: 5; -fx-background-radius: 5;");
        } else if (statusUpper.equals("ERROR") || statusUpper.equals("ERROR_MISSION")) {
            missionStatusLabel.setStyle("-fx-background-color: #ff0000; -fx-text-fill: yellow; -fx-font-size: 22px; -fx-padding: 5 15; -fx-border-radius: 5; -fx-background-radius: 5; -fx-font-weight: bold;");
        } else {
            missionStatusLabel.setStyle("-fx-background-color: #666666; -fx-text-fill: white; -fx-font-size: 22px; -fx-padding: 5 15; -fx-border-radius: 5; -fx-background-radius: 5;");
            logService.addWarningLog("Unknown mission status: '" + status + "' - using default style");
        }
    }

    /**
     * Setup log text area z auto-scroll i performance optimization
     */
    private void setupLogTextArea() {
        logService.getLogs().addListener((javafx.collections.ListChangeListener<String>) change -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    Platform.runLater(() -> {
                        for (String log : change.getAddedSubList()) {
                            logTextArea.appendText(log + "\n");
                        }
                        // Auto-scroll do dołu
                        logTextArea.setScrollTop(Double.MAX_VALUE);

                        // Limit text area size dla performance
                        if (logTextArea.getText().length() > 50000) {
                            String text = logTextArea.getText();
                            logTextArea.setText(text.substring(text.length() - 40000));
                        }
                    });
                }
            }
        });
    }

    /**
     * Setup PCB status bindings z advanced visualization
     */
    private void setupPCBStatusBindings() {
        Pane[] pcbPanels = {PCB1Panel, PCB2Panel, PCB3Panel, PCB4Panel,
                PCB5Panel, PCB6Panel, PCB7Panel, PCB8Panel};

        // Bind system online status
        telemetryDataService.systemOnlineProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                String bgColor = newVal ? "#00ff00" : "#ff0000";

                for (Pane panel : pcbPanels) {
                    if (panel != null) {
                        panel.setStyle("-fx-background-color: " + bgColor + "; -fx-border-color: #333333; -fx-border-width: 2;");
                    }
                }
            });
        });

        // Set initial offline state
        for (Pane panel : pcbPanels) {
            if (panel != null) {
                panel.setStyle("-fx-background-color: #ff0000; -fx-border-color: #333333; -fx-border-width: 2;");
            }
        }

        // Simulate individual PCB status updates based on telemetry
        telemetryDataService.systemHealthProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                int health = newVal.intValue();
                updatePCBPanelsBasedOnHealth(pcbPanels, health);
            });
        });
    }

    /**
     * Aktualizuje PCB panels na podstawie system health
     */
    private void updatePCBPanelsBasedOnHealth(Pane[] panels, int health) {
        for (int i = 0; i < panels.length; i++) {
            if (panels[i] != null) {
                String color;
                if (health > 80) {
                    color = "#00ff00"; // Green - OK
                } else if (health > 50) {
                    color = "#ffaa00"; // Orange - Warning
                } else {
                    color = "#ff0000"; // Red - Error
                }

                // Add some randomization untuk individual PCB status
                if (Math.random() < 0.1) { // 10% chance of individual PCB issue
                    color = "#ff6600"; // Orange for individual issues
                }

                panels[i].setStyle("-fx-background-color: " + color + "; -fx-border-color: #333333; -fx-border-width: 2;");
            }
        }
    }

    // ================================
    // BUTTON HANDLERS z advanced connection management
    // ================================

    @FXML
    private void onToggleConnection(ActionEvent event) {
        if (!connectionService.isConnected() && !connectionService.isConnecting()) {
            // Try to connect
            logService.addInfoLog("Initiating connection sequence...");

            connectionService.scanAndConnect().whenComplete((success, throwable) -> {
                Platform.runLater(() -> {
                    if (success) {
                        logService.addInfoLog("Connection established successfully");

                        // Test connection quality
                        connectionService.checkConnectionQuality().whenComplete((quality, qualityThrowable) -> {
                            Platform.runLater(() -> {
                                if (quality) {
                                    logService.addInfoLog("Connection quality: EXCELLENT");
                                } else {
                                    logService.addWarningLog("Connection quality: POOR - Consider reconnecting");
                                }
                            });
                        });

                    } else {
                        logService.addErrorLog("Failed to establish connection",
                                throwable != null ? new RuntimeException(throwable) : new RuntimeException("Connection failed"));

                        // Offer manual port selection
                        Platform.runLater(() -> showPortSelectionDialog());
                    }
                });
            });
        } else if (connectionService.isConnected()) {
            // Disconnect
            logService.addInfoLog("Disconnecting...");
            connectionService.disconnect();
        }
    }

    /**
     * Pokazuje dialog wyboru portu
     */
    private void showPortSelectionDialog() {
        String[] ports = connectionService.getAvailablePorts();

        if (ports.length == 0) {
            logService.addWarningLog("No COM ports available");
            return;
        }

        javafx.scene.control.ChoiceDialog<String> dialog = new javafx.scene.control.ChoiceDialog<>(ports[0], ports);
        dialog.setTitle("Port Selection");
        dialog.setHeaderText("Select COM Port");
        dialog.setContentText("Choose a port to connect to:");

        dialog.showAndWait().ifPresent(selectedPort -> {
            logService.addInfoLog("Manual connection to: " + selectedPort);
            connectionService.connectAsync(selectedPort).whenComplete((success, throwable) -> {
                Platform.runLater(() -> {
                    if (success) {
                        logService.addInfoLog("Manual connection successful");
                    } else {
                        logService.addErrorLog("Manual connection failed",
                                throwable != null ? new RuntimeException(throwable) : new RuntimeException("Manual connection failed"));
                    }
                });
            });
        });
    }

    @FXML
    private void onHoldButton(ActionEvent event) {
        logService.addWarningLog("🛑 EMERGENCY HOLD ACTIVATED");

        // Emergency stop all operations
        commandService.emergencyStop();

        // Disconnect if connected
        if (connectionService.isConnected()) {
            connectionService.disconnect();
            logService.addWarningLog("Connection terminated due to emergency hold");
        }

        // Visual feedback
        Platform.runLater(() -> {
            HoldButton.setStyle("-fx-background-color: #ff0000; -fx-text-fill: white;");

            Timeline resetButton = new Timeline(
                    new KeyFrame(Duration.seconds(3), e -> HoldButton.setStyle(""))
            );
            resetButton.play();
        });
    }

    @FXML
    private void onClearLogs(ActionEvent event) {
        logTextArea.clear();
        logService.clearLogs();
        logService.addInfoLog("Logs cleared by user");
    }

    @FXML
    private void onExportLogs(ActionEvent event) {
        logService.addInfoLog("Export logs requested");

        try {
            String logsContent = logService.exportLogs();

            // Show file save dialog
            javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
            fileChooser.setTitle("Save Logs");
            fileChooser.setInitialFileName("ground_station_logs_" +
                    java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt");
            fileChooser.getExtensionFilters().add(
                    new javafx.stage.FileChooser.ExtensionFilter("Text Files", "*.txt")
            );

            javafx.stage.Stage stage = (javafx.stage.Stage) ExportLogsButton.getScene().getWindow();
            java.io.File file = fileChooser.showSaveDialog(stage);

            if (file != null) {
                java.nio.file.Files.write(file.toPath(), logsContent.getBytes());
                logService.addInfoLog("Logs exported successfully to: " + file.getAbsolutePath());
            }

        } catch (Exception e) {
            logService.addErrorLog("Failed to export logs", e);
        }
    }

    // ================================
    // DODANE: TEST METHODS dla debugging
    // ================================

    /**
     * DODANE: Test method do manualnego zmieniania mission status
     */
    @FXML
    private void testMissionStatus() {
        logService.addInfoLog("TEST: Manual mission status change triggered");

        String[] statuses = {"STANDBY", "FILLING", "ARMED", "LAUNCH", "FLIGHT", "RECOVERY", "ERROR"};
        String randomStatus = statuses[(int)(Math.random() * statuses.length)];

        logService.addInfoLog("TEST: Setting mission status to: " + randomStatus);
        telemetryDataService.updateMissionStatus(randomStatus);

        // Force update label
        Platform.runLater(() -> {
            String currentStatus = telemetryDataService.getMissionStatus();
            logService.addInfoLog("TEST: Service reports status as: '" + currentStatus + "'");
            logService.addInfoLog("TEST: Label currently shows: '" + (missionStatusLabel != null ? missionStatusLabel.getText() : "NULL") + "'");
        });
    }

    /**
     * DODANE: Force update mission status
     */
    public void forceUpdateMissionStatus() {
        Platform.runLater(() -> {
            String currentStatus = telemetryDataService.getMissionStatus();
            logService.addInfoLog("FORCE: Updating mission status to: '" + currentStatus + "'");

            if (missionStatusLabel != null) {
                missionStatusLabel.setText(currentStatus);
                updateMissionStatusStyle(currentStatus);
            } else {
                logService.addErrorLog("FORCE: missionStatusLabel is NULL!", new RuntimeException("Label is null"));
            }
        });
    }

    // ================================
    // PUBLIC METHODS dla external access
    // ================================

    /**
     * Aktualizuje status konkretnego PCB
     */
    public void updatePCBStatus(int pcbIndex, boolean isOk) {
        Platform.runLater(() -> {
            Pane pcbPanel = getPCBPanel(pcbIndex);

            if (pcbPanel != null) {
                String color = isOk ? "#00ff00" : "#ff0000";
                pcbPanel.setStyle("-fx-background-color: " + color + "; -fx-border-color: #333333; -fx-border-width: 2;");

                String status = isOk ? "OK" : "ERROR";
                logService.addInfoLog("PCB" + pcbIndex + " status: " + status);
            }
        });
    }

    private Pane getPCBPanel(int index) {
        switch (index) {
            case 1: return PCB1Panel;
            case 2: return PCB2Panel;
            case 3: return PCB3Panel;
            case 4: return PCB4Panel;
            case 5: return PCB5Panel;
            case 6: return PCB6Panel;
            case 7: return PCB7Panel;
            case 8: return PCB8Panel;
            default: return null;
        }
    }

    /**
     * Test połączenia z advanced feedback
     */
    public void testConnection() {
        if (connectionService.isConnected()) {
            logService.addInfoLog("Testing connection quality...");

            connectionService.checkConnectionQuality().whenComplete((quality, throwable) -> {
                Platform.runLater(() -> {
                    if (quality) {
                        logService.addInfoLog("✅ Connection test: PASSED - Excellent quality");

                        // Send test ping
                        commandService.sendPing().whenComplete((pingSuccess, pingThrowable) -> {
                            Platform.runLater(() -> {
                                if (pingSuccess) {
                                    logService.addInfoLog("🏓 Ping test: SUCCESS");
                                } else {
                                    logService.addWarningLog("🏓 Ping test: FAILED");
                                }
                            });
                        });
                    } else {
                        logService.addWarningLog("⚠️ Connection test: POOR QUALITY");
                    }
                });
            });
        } else {
            logService.addWarningLog("Cannot test connection - not connected");
        }
    }

    /**
     * Shutdown method dla clean cleanup
     */
    public void shutdown() {
        logService.addInfoLog("Ground Station shutting down...");

        // Stop timelines
        if (clockTimeline != null) {
            clockTimeline.stop();
        }

        // DODANE: Stop mission status updater
        if (missionStatusUpdater != null) {
            missionStatusUpdater.stop();
        }

        // Disconnect gracefully
        if (connectionService.isConnected()) {
            connectionService.disconnect();
        }

        logService.addInfoLog("Ground Station shutdown complete");
    }

    // ================================
    // UTILITY METHODS
    // ================================

    private String toHexString(Color color) {
        return String.format("#%02X%02X%02X",
                (int) (color.getRed() * 255),
                (int) (color.getGreen() * 255),
                (int) (color.getBlue() * 255));
    }
}