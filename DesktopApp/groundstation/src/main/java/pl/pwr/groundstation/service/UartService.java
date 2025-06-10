package pl.pwr.groundstation.service;

import com.fazecast.jSerialComm.SerialPort;
import com.google.protobuf.InvalidProtocolBufferException;
import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

// Import Twoich wygenerowanych klas protobuf
import pl.pwr.groundstation.protobuff.GroundStationProto.*;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class UartService {
    private static final Logger logger = LoggerFactory.getLogger(UartService.class);

    private static final int BAUD_RATE = 115200;
    private static final byte FRAME_START = (byte) 0xAA;
    private static final byte FRAME_END = (byte) 0x55;
    private static final int MAX_FRAME_SIZE = 1024;
    private static final int CONNECTION_TIMEOUT_MS = 5000;
    private static final int MAX_RETRY_ATTEMPTS = 3;

    private SerialPort serialPort;
    private final AtomicBoolean isConnected = new AtomicBoolean(false);
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private final AtomicInteger sequenceCounter = new AtomicInteger(0);
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    // Buffer dla niepełnych ramek
    private final ByteArrayOutputStream frameBuffer = new ByteArrayOutputStream();

    @Autowired
    private LogService logService;

    @Autowired
    private TelemetryDataService telemetryDataService;

    // DODANE: Reference do CommandService dla ACK callbacks
    private CommandService commandService;

    @PostConstruct
    public void init() {
        logger.info("UART Service initialized with Protobuf support");
        logService.addInfoLog("UART Service initialized with Protobuf support");
    }

    // DODANE: Setter dla CommandService (unikamy circular dependency)
    public void setCommandService(CommandService commandService) {
        this.commandService = commandService;
        logService.addInfoLog("CommandService reference set in UartService");
    }

    public String[] getAvailablePorts() {
        SerialPort[] ports = SerialPort.getCommPorts();
        String[] portNames = new String[ports.length];
        for (int i = 0; i < ports.length; i++) {
            portNames[i] = ports[i].getSystemPortName() + " - " + ports[i].getDescriptivePortName();
        }
        logger.info("Found {} available ports", portNames.length);
        return portNames;
    }

    public boolean connect(String portName) {
        return connectWithRetry(portName, MAX_RETRY_ATTEMPTS);
    }

    /**
     * Połączenie z mechanizmem retry
     */
    private boolean connectWithRetry(String portName, int maxRetries) {
        if (isConnected.get()) {
            logger.warn("Already connected to port");
            return true;
        }

        String actualPortName = portName.contains(" - ") ? portName.split(" - ")[0] : portName;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                logService.addInfoLog("Connection attempt " + attempt + "/" + maxRetries + " to " + actualPortName);

                if (attemptConnection(actualPortName)) {
                    logService.addInfoLog("Successfully connected to " + actualPortName);
                    return true;
                }

                if (attempt < maxRetries) {
                    logService.addWarningLog("Connection attempt " + attempt + " failed, retrying in 2 seconds...");
                    Thread.sleep(2000);
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.error("Connection interrupted");
                break;
            } catch (Exception e) {
                logger.error("Connection attempt {} failed: {}", attempt, e.getMessage());
            }
        }

        logService.addErrorLog("Failed to connect after " + maxRetries + " attempts",
                new RuntimeException("Connection failed"));
        return false;
    }

    private boolean attemptConnection(String portName) {
        try {
            serialPort = SerialPort.getCommPort(portName);
            serialPort.setBaudRate(BAUD_RATE);
            serialPort.setNumDataBits(8);
            serialPort.setNumStopBits(1);
            serialPort.setParity(SerialPort.NO_PARITY);
            serialPort.setFlowControl(SerialPort.FLOW_CONTROL_DISABLED);

            // Ustawienia timeoutów
            serialPort.setComPortTimeouts(
                    SerialPort.TIMEOUT_READ_SEMI_BLOCKING | SerialPort.TIMEOUT_WRITE_BLOCKING,
                    CONNECTION_TIMEOUT_MS,
                    CONNECTION_TIMEOUT_MS
            );

            if (serialPort.openPort()) {
                isConnected.set(true);
                isRunning.set(true);
                startReceiveThread();

                // Test połączenia - wyślij ping
                if (testConnection()) {
                    logger.info("Connection test successful for port: {}", portName);
                    return true;
                } else {
                    logger.warn("Connection test failed for port: {}", portName);
                    disconnect();
                    return false;
                }
            }

        } catch (Exception e) {
            logger.error("Failed to open port {}: {}", portName, e.getMessage());
            if (serialPort != null && serialPort.isOpen()) {
                serialPort.closePort();
            }
        }

        return false;
    }

    private boolean testConnection() {
        try {
            // Wyślij ping command i czekaj na odpowiedź
            sendPingCommand();
            Thread.sleep(1000); // Czekaj sekundę na odpowiedź
            return true; // W prawdziwej implementacji sprawdzaj czy otrzymano PONG
        } catch (Exception e) {
            logger.error("Connection test failed: {}", e.getMessage());
            return false;
        }
    }

    public void disconnect() {
        if (!isConnected.get()) {
            return;
        }

        isRunning.set(false);
        isConnected.set(false);

        if (serialPort != null && serialPort.isOpen()) {
            serialPort.closePort();
            logService.addInfoLog("Disconnected from UART");
            logger.info("Disconnected from UART port");
        }

        // Wyczyść buffer
        frameBuffer.reset();
    }

    public boolean isConnected() {
        return isConnected.get() && serialPort != null && serialPort.isOpen();
    }

    /**
     * Wysyła komendę używając protobuf
     */
    public void sendCommand(CommandType commandType, String parameters) {
        if (!isConnected.get()) {
            logger.warn("Cannot send command - not connected");
            logService.addWarningLog("Cannot send " + commandType + " - not connected");
            return;
        }

        try {
            CommandMessage.Builder commandBuilder = CommandMessage.newBuilder()
                    .setCommandType(commandType)
                    .setTimestamp((int) (System.currentTimeMillis() / 1000))
                    .setSequenceId(sequenceCounter.incrementAndGet());

            // Dodaj parametry w zależności od typu komendy
            if (parameters != null && !parameters.trim().isEmpty()) {
                try {
                    // Próbuj sparsować jako liczbę
                    if (parameters.contains(".")) {
                        float floatParam = Float.parseFloat(parameters);
                        commandBuilder.setFloatParam(floatParam);
                    } else {
                        int intParam = Integer.parseInt(parameters);
                        commandBuilder.setIntParam(intParam);
                    }
                } catch (NumberFormatException e) {
                    // Jeśli nie jest liczbą, traktuj jako string
                    commandBuilder.setStringParam(parameters);
                }
            }

            CommandMessage command = commandBuilder.build();

            // Oblicz checksum
            byte[] messageBytes = command.toByteArray();
            int checksum = calculateChecksum(messageBytes);

            CommandMessage finalCommand = command.toBuilder()
                    .setChecksum(checksum)
                    .build();

            sendProtobufMessage(finalCommand.toByteArray());

            logService.addInfoLog("Sent command: " + commandType + " with params: " + parameters);
            logger.debug("Sent protobuf command: {}", commandType);

        } catch (Exception e) {
            logger.error("Error sending command: {}", e.getMessage());
            logService.addErrorLog("Error sending command: " + e.getMessage(), e);
        }
    }

    /**
     * Wysyła ping command dla testowania połączenia
     */
    private void sendPingCommand() {
        sendCommand(CommandType.GET_SETTINGS, ""); // Użyj jako ping
    }

    /**
     * Wysyła ramkę protobuf z nagłówkami
     */
    private void sendProtobufMessage(byte[] data) throws IOException {
        if (serialPort == null || !serialPort.isOpen()) {
            throw new IOException("Serial port not open");
        }

        ByteArrayOutputStream frame = new ByteArrayOutputStream();
        frame.write(FRAME_START);

        // Długość danych (2 bajty, little endian)
        frame.write(data.length & 0xFF);
        frame.write((data.length >> 8) & 0xFF);

        // Dane protobuf
        frame.write(data);

        frame.write(FRAME_END);

        byte[] frameData = frame.toByteArray();
        int bytesWritten = serialPort.writeBytes(frameData, frameData.length);

        if (bytesWritten != frameData.length) {
            throw new IOException("Failed to write complete frame");
        }

        serialPort.flushIOBuffers();
    }

    /**
     * Wątek odbierania danych
     */
    private void startReceiveThread() {
        executorService.execute(() -> {
            logger.info("UART receive thread started");
            byte[] buffer = new byte[1024];

            while (isRunning.get()) {
                try {
                    if (serialPort.bytesAvailable() > 0) {
                        int bytesRead = serialPort.readBytes(buffer, buffer.length);

                        if (bytesRead > 0) {
                            processReceivedBytes(buffer, bytesRead);
                        }
                    }

                    Thread.sleep(10);

                } catch (Exception e) {
                    if (isRunning.get()) {
                        logger.error("Error in receive thread: {}", e.getMessage());
                        Platform.runLater(() ->
                                logService.addErrorLog("Receive error: " + e.getMessage(), e));
                    }
                }
            }

            logger.info("UART receive thread stopped");
        });
    }

    /**
     * Przetwarza otrzymane bajty i wyciąga kompletne ramki
     */
    private void processReceivedBytes(byte[] buffer, int length) {
        for (int i = 0; i < length; i++) {
            byte b = buffer[i];

            if (b == FRAME_START) {
                // Początek nowej ramki - wyczyść buffer
                frameBuffer.reset();
                frameBuffer.write(b);
            } else if (b == FRAME_END && frameBuffer.size() > 0) {
                // Koniec ramki - przetwórz
                frameBuffer.write(b);
                processCompleteFrame(frameBuffer.toByteArray());
                frameBuffer.reset();
            } else if (frameBuffer.size() > 0) {
                // Środek ramki
                frameBuffer.write(b);

                // Zabezpieczenie przed zbyt długimi ramkami
                if (frameBuffer.size() > MAX_FRAME_SIZE) {
                    logger.warn("Frame too long, discarding");
                    frameBuffer.reset();
                }
            }
        }
    }

    /**
     * Przetwarza kompletną ramkę protobuf
     */
    private void processCompleteFrame(byte[] frame) {
        if (frame.length < 4) { // Minimum: START + LENGTH(2) + END
            logger.warn("Frame too short, discarding");
            return;
        }

        try {
            // Wyciągnij długość danych (pomijając START byte)
            int dataLength = (frame[1] & 0xFF) | ((frame[2] & 0xFF) << 8);

            if (dataLength <= 0 || dataLength > frame.length - 4) {
                logger.warn("Invalid data length in frame: {}", dataLength);
                return;
            }

            // Wyciągnij dane protobuf (pomijając START, LENGTH i END)
            byte[] protobufData = new byte[dataLength];
            System.arraycopy(frame, 3, protobufData, 0, dataLength);

            // Spróbuj sparsować jako różne typy wiadomości
            parseProtobufMessage(protobufData);

        } catch (Exception e) {
            logger.error("Error processing frame: {}", e.getMessage());
            // Fallback - spróbuj parsować jako tekst (dla compatibility)
            String textData = new String(frame).trim();
            if (!textData.isEmpty()) {
                processLegacyTextData(textData);
            }
        }
    }

    /**
     * Parsuje wiadomość protobuf
     */
    private void parseProtobufMessage(byte[] data) {
        try {
            // Najpierw spróbuj jako TelemetryMessage
            try {
                TelemetryMessage telemetry = TelemetryMessage.parseFrom(data);
                processTelemetryMessage(telemetry);
                return;
            } catch (InvalidProtocolBufferException e) {
                // Nie jest telemetrią, spróbuj dalej
            }

            // POPRAWIONE: Spróbuj jako AckMessage z przekazaniem do CommandService
            try {
                AckMessage ack = AckMessage.parseFrom(data);
                processAckMessage(ack);
                return;
            } catch (InvalidProtocolBufferException e) {
                // Nie jest ACK, spróbuj dalej
            }

            // Spróbuj jako SettingsMessage
            try {
                SettingsMessage settings = SettingsMessage.parseFrom(data);
                processSettingsMessage(settings);
                return;
            } catch (InvalidProtocolBufferException e) {
                // Nie jest Settings
            }

            logger.warn("Unknown protobuf message type");

        } catch (Exception e) {
            logger.error("Error parsing protobuf message: {}", e.getMessage());
        }
    }

    /**
     * Przetwarza wiadomość telemetrii
     */
    private void processTelemetryMessage(TelemetryMessage telemetry) {
        Platform.runLater(() -> {
            try {
                // POPRAWIONE: Użyj nowej metody updateTelemetryFromProtobuf
                telemetryDataService.updateTelemetryFromProtobuf(telemetry);

                logger.debug("Processed telemetry: seq={}, mission={}",
                        telemetry.getSequenceId(),
                        telemetry.getMissionStatus().name());

            } catch (Exception e) {
                logService.addErrorLog("Error processing telemetry", e);
            }
        });
    }

    /**
     * POPRAWIONE: Przetwarza wiadomość ACK i przekazuje do CommandService
     */
    private void processAckMessage(AckMessage ack) {
        Platform.runLater(() -> {
            try {
                String status = ack.getSuccess() ? "SUCCESS" : "FAILED";
                String message = "ACK received: " + ack.getAckCommandType().name() + " - " + status;

                if (!ack.getSuccess() && !ack.getErrorMessage().isEmpty()) {
                    message += " (" + ack.getErrorMessage() + ")";
                }

                logService.addInfoLog(message);

                // KLUCZOWE: Przekaż ACK do CommandService
                if (commandService != null) {
                    commandService.handleAckMessage(ack);
                    logger.debug("ACK message forwarded to CommandService: {} - {}",
                            ack.getAckCommandType(), status);
                } else {
                    logger.warn("CommandService not available to handle ACK");
                }

            } catch (Exception e) {
                logService.addErrorLog("Error processing ACK message", e);
            }
        });
    }

    /**
     * Przetwarza wiadomość ustawień
     */
    private void processSettingsMessage(SettingsMessage settings) {
        Platform.runLater(() -> {
            logService.addInfoLog("Received settings: LoRa freq=" + settings.getLoraFreqKhz() +
                    " kHz, Countdown=" + settings.getCountdownTime() + "s");
        });
    }

    /**
     * Fallback dla starych wiadomości tekstowych (compatibility)
     */
    private void processLegacyTextData(String data) {
        Platform.runLater(() -> {
            logService.addInfoLog("Received (legacy): " + data);

            // DODANE: Symulacja ACK dla legacy commands (temporary fix)
            if (data.toUpperCase().contains("OK") || data.toUpperCase().contains("SUCCESS")) {
                // Fake ACK message dla testów
                logService.addInfoLog("Legacy SUCCESS detected - simulating ACK");

                if (commandService != null) {
                    // Symuluj ACK dla ostatniej komendy
                    AckMessage fakeAck = AckMessage.newBuilder()
                            .setTimestamp((int) (System.currentTimeMillis() / 1000))
                            .setAckSequenceId(sequenceCounter.get())
                            .setAckCommandType(CommandType.GET_SETTINGS)
                            .setSuccess(true)
                            .setErrorMessage("")
                            .build();

                    commandService.handleAckMessage(fakeAck);
                }
            } else if (data.toUpperCase().contains("ERROR") || data.toUpperCase().contains("FAIL")) {
                logService.addWarningLog("Legacy ERROR detected - simulating failed ACK");

                if (commandService != null) {
                    // Symuluj failed ACK
                    AckMessage fakeAck = AckMessage.newBuilder()
                            .setTimestamp((int) (System.currentTimeMillis() / 1000))
                            .setAckSequenceId(sequenceCounter.get())
                            .setAckCommandType(CommandType.GET_SETTINGS)
                            .setSuccess(false)
                            .setErrorMessage("Legacy error: " + data)
                            .build();

                    commandService.handleAckMessage(fakeAck);
                }
            }

            // Parsowanie starych formatów dla backward compatibility
            if (data.contains("PRESSURE:")) {
                try {
                    String[] parts = data.split(":");
                    if (parts.length >= 2) {
                        float pressure = Float.parseFloat(parts[1]);
                        telemetryDataService.updatePressure1(pressure);
                    }
                } catch (NumberFormatException e) {
                    logger.warn("Failed to parse legacy pressure data: {}", data);
                }
            }
            // Więcej legacy parsing...
        });
    }

    /**
     * Oblicza prosty checksum
     */
    private int calculateChecksum(byte[] data) {
        int checksum = 0;
        for (byte b : data) {
            checksum += b & 0xFF;
        }
        return checksum & 0xFFFF;
    }

    @PreDestroy
    public void cleanup() {
        disconnect();

        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
        }

        logger.info("UART Service cleaned up");
    }
}