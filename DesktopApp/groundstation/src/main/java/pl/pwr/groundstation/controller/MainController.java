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
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.URL;
import java.nio.file.Paths;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedList;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
public class MainController implements Initializable {

    // --- Top bar ---
    @FXML private Label clockLabel;
    @FXML private Label connectionStatusLabel;
    @FXML private Button ConnectButton;
    @FXML private Button DisconnectButton;
    @FXML private Button HoldButton;
    @FXML private Label FreqLabelText;
    @FXML private Label FreqLabelValue;
    @FXML private Label FreqLabelUnits;
    @FXML private Label secondTimerLabel;
    @FXML private Label missionStatusLabel;

    // --- Center tabs ---
    @FXML private TabPane mainTabPane;

    // --- Bottom logs ---
    @FXML private TextArea logTextArea;
    @FXML private Button ClearLogsButton;
    @FXML private Button ExportLogsButton;

    // --- Right-hand indicators ---
    @FXML private javafx.scene.shape.Circle PCB1;
    @FXML private javafx.scene.shape.Circle PCB2;
    @FXML private javafx.scene.shape.Circle PCB3;
    @FXML private javafx.scene.shape.Circle PCB4;
    @FXML private javafx.scene.shape.Circle PCB5;
    @FXML private javafx.scene.shape.Circle PCB6;
    @FXML private javafx.scene.shape.Circle PCB7;

    // --- Terminal-related variables ---
    private int promptStartIndex = 0;
    private final LinkedList<String> commandHistory = new LinkedList<>();
    private int historyIndex = -1;
    private String currentCommandBuffer = "";
    private Process powershellProcess;
    private BufferedWriter processInput;
    private BufferedReader processOutput;
    private BufferedReader processError;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    // --- Temporary variables ---
    private int connectionState = 0;          // 0 = disconnected, 1 = connected
    private String missionValue = "testing";  // will be shown in missionStatusLabel
    private int secondsRemaining = 60;
    private Timeline countdownTimeline;

    // Formatter for HH:mm:ss
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // 1) Start clock update
        startClock();

        // 2) Initialize connectionStatusLabel
        updateConnectionStatus();

        // 3) Initialize missionStatusLabel
        missionStatusLabel.setText(missionValue);

        // 4) Setup PowerShell terminal
        setupPowerShellTerminal();
    }

    private void startClock() {
        Timeline clockTimeline = new Timeline(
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

    private void updateConnectionStatus() {
        if (connectionState == 1) {
            connectionStatusLabel.setText("connected");
            connectionStatusLabel.setTextFill(Color.GREEN);
        } else {
            connectionStatusLabel.setText("disconnected");
            connectionStatusLabel.setTextFill(Color.RED);
        }
    }

    @FXML
    private void onToggleConnection(ActionEvent event) {
        connectionState = 1 - connectionState;
        updateConnectionStatus();
    }

    @FXML
    private void onClearLogs(ActionEvent event) {
        logTextArea.clear();
        logTextArea.setText("Windows PowerShell\nCopyright (C) Microsoft Corporation. All rights reserved.\n\nPS> ");
        promptStartIndex = logTextArea.getText().length();
    }

    @FXML
    private void onExportLogs(ActionEvent event) {
        // TODO: implement export logic
    }

    private void setupPowerShellTerminal() {
        try {
            // Start PowerShell process
            powershellProcess = new ProcessBuilder("powershell.exe", "-NoExit", "-Command", "-")
                    .redirectErrorStream(true)
                    .start();

            processInput = new BufferedWriter(new OutputStreamWriter(powershellProcess.getOutputStream()));
            processOutput = new BufferedReader(new InputStreamReader(powershellProcess.getInputStream()));
            processError = new BufferedReader(new InputStreamReader(powershellProcess.getErrorStream()));

            // Thread to read PowerShell output
            executor.execute(() -> {
                try {
                    String line;
                    while ((line = processOutput.readLine()) != null) {
                        final String outputLine = line;
                        Platform.runLater(() -> {
                            logTextArea.appendText("\n" + outputLine);
                            promptStartIndex = logTextArea.getText().length();
                        });
                    }
                } catch (IOException e) {
                    Platform.runLater(() ->
                            logTextArea.appendText("\nError reading PowerShell output: " + e.getMessage()));
                }
            });

            // Thread to read PowerShell errors
            executor.execute(() -> {
                try {
                    String line;
                    while ((line = processError.readLine()) != null) {
                        final String errorLine = line;
                        Platform.runLater(() -> {
                            logTextArea.appendText("\n" + errorLine);
                            promptStartIndex = logTextArea.getText().length();
                        });
                    }
                } catch (IOException e) {
                    Platform.runLater(() ->
                            logTextArea.appendText("\nError reading PowerShell errors: " + e.getMessage()));
                }
            });

            // Configure the terminal UI
            logTextArea.setEditable(true);
            logTextArea.setText("Windows PowerShell\nCopyright (C) Microsoft Corporation. All rights reserved.\n\nPS> ");
            promptStartIndex = logTextArea.getText().length();
            logTextArea.setOnKeyPressed(this::handleTerminalInput);

            // Protect text before the prompt
            logTextArea.textProperty().addListener((obs, oldText, newText) -> {
                if (newText.length() < promptStartIndex) {
                    logTextArea.setText(oldText);
                    logTextArea.positionCaret(oldText.length());
                } else if (logTextArea.getCaretPosition() < promptStartIndex) {
                    logTextArea.positionCaret(promptStartIndex);
                }
            });

        } catch (IOException e) {
            logTextArea.setText("Failed to start PowerShell: " + e.getMessage());
        }
    }

    private void handleTerminalInput(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER) {
            handleEnterKey();
            event.consume();
        } else if (event.getCode() == KeyCode.UP) {
            handleUpArrow();
            event.consume();
        } else if (event.getCode() == KeyCode.DOWN) {
            handleDownArrow();
            event.consume();
        }
    }

    private void handleEnterKey() {
        String text = logTextArea.getText();
        String[] lines = text.split("\n");
        String lastLine = lines[lines.length - 1];
        String command = lastLine.substring(lastLine.indexOf(">") + 1).trim();

        if (!command.isEmpty()) {
            // Add to command history
            commandHistory.addFirst(command);
            historyIndex = -1;

            try {
                processInput.write(command + "\n");
                processInput.flush();
                logTextArea.appendText("\n");
                promptStartIndex = logTextArea.getText().length();
            } catch (IOException e) {
                logTextArea.appendText("\nError sending command to PowerShell: " + e.getMessage());
            }
        } else {
            logTextArea.appendText("\nPS> ");
            promptStartIndex = logTextArea.getText().length();
        }
    }

    private void handleUpArrow() {
        if (commandHistory.isEmpty()) return;

        if (historyIndex == -1) {
            // Save current command if we're at the bottom of history
            String currentText = logTextArea.getText();
            String[] lines = currentText.split("\n");
            String lastLine = lines[lines.length - 1];
            currentCommandBuffer = lastLine.substring(lastLine.indexOf(">") + 1).trim();
        }

        if (historyIndex < commandHistory.size() - 1) {
            historyIndex++;
            replaceLastCommandLine(commandHistory.get(historyIndex));
        }
    }

    private void handleDownArrow() {
        if (commandHistory.isEmpty() || historyIndex == -1) return;

        historyIndex--;
        if (historyIndex >= 0) {
            replaceLastCommandLine(commandHistory.get(historyIndex));
        } else {
            // Restore the original command buffer
            replaceLastCommandLine(currentCommandBuffer);
            historyIndex = -1;
        }
    }

    private void replaceLastCommandLine(String newCommand) {
        String text = logTextArea.getText();
        String[] lines = text.split("\n");
        String lastLine = lines[lines.length - 1];

        // Replace the command portion (after >)
        int promptIndex = lastLine.indexOf(">");
        String newLine = lastLine.substring(0, promptIndex + 1) + " " + newCommand;

        // Rebuild the text
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length - 1; i++) {
            sb.append(lines[i]).append("\n");
        }
        sb.append(newLine);

        logTextArea.setText(sb.toString());
        logTextArea.positionCaret(logTextArea.getText().length());
    }

    public void shutdown() {
        try {
            if (powershellProcess != null) {
                processInput.write("exit\n");
                processInput.flush();
                powershellProcess.destroy();
            }
            executor.shutdownNow();
        } catch (IOException e) {
            System.err.println("Error shutting down PowerShell: " + e.getMessage());
        }
    }
}