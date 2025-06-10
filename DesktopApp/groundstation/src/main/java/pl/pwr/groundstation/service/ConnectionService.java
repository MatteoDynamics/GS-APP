package pl.pwr.groundstation.service;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.application.Platform;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ConnectionService {

    @Autowired
    private UartService uartService;

    @Autowired
    private LogService logService;

    // Properties for UI binding
    private final BooleanProperty connected = new SimpleBooleanProperty(false);
    private final StringProperty connectionStatus = new SimpleStringProperty("Disconnected");
    private final StringProperty selectedPort = new SimpleStringProperty("");
    private final BooleanProperty connecting = new SimpleBooleanProperty(false);
    private final BooleanProperty autoReconnectEnabled = new SimpleBooleanProperty(true);
    private final IntegerProperty connectionAttempts = new SimpleIntegerProperty(0);
    private final StringProperty lastError = new SimpleStringProperty("");

    // Connection parameters
    private static final int MAX_RETRY_ATTEMPTS = 5;
    private static final int RETRY_DELAY_SECONDS = 3;
    private static final int CONNECTION_MONITOR_INTERVAL_SECONDS = 2;
    private static final int CONNECTION_TIMEOUT_MS = 5000;

    // Internal state
    private final AtomicBoolean shouldReconnect = new AtomicBoolean(false);
    private final AtomicInteger retryCount = new AtomicInteger(0);
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private String lastSuccessfulPort = "";

    @PostConstruct
    public void initialize() {
        // Monitor connection status
        scheduler.scheduleAtFixedRate(this::monitorConnection,
                CONNECTION_MONITOR_INTERVAL_SECONDS,
                CONNECTION_MONITOR_INTERVAL_SECONDS,
                TimeUnit.SECONDS);

        logService.addInfoLog("Connection Service initialized with retry mechanism");
    }

    /**
     * Łączy z wybranym portem z retry mechanism
     */
    public boolean connect(String portName) {
        return connectAsync(portName).join();
    }

    /**
     * Asynchroniczne łączenie z retry mechanism
     */
    public CompletableFuture<Boolean> connectAsync(String portName) {
        if (connecting.get()) {
            logService.addWarningLog("Connection already in progress");
            return CompletableFuture.completedFuture(false);
        }

        if (connected.get()) {
            logService.addWarningLog("Already connected to port");
            return CompletableFuture.completedFuture(true);
        }

        if (portName == null || portName.trim().isEmpty()) {
            String error = "No port selected for connection";
            updateConnectionError(error);
            return CompletableFuture.completedFuture(false);
        }

        return CompletableFuture.supplyAsync(() -> {
            Platform.runLater(() -> {
                connecting.set(true);
                selectedPort.set(portName);
                connectionAttempts.set(0);
                lastError.set("");
            });

            boolean success = connectWithRetry(portName, MAX_RETRY_ATTEMPTS);

            Platform.runLater(() -> {
                connecting.set(false);
                if (success) {
                    setConnected(true);
                    lastSuccessfulPort = portName;
                    shouldReconnect.set(true);
                    retryCount.set(0);
                } else {
                    setConnected(false);
                }
            });

            return success;
        });
    }

    /**
     * Mechanizm retry dla połączenia
     */
    private boolean connectWithRetry(String portName, int maxAttempts) {
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            int finalAttempt = attempt;
            Platform.runLater(() -> {
                connectionAttempts.set(finalAttempt);
                connectionStatus.set("Connecting... (" + finalAttempt + "/" + maxAttempts + ")");
            });

            logService.addInfoLog("Connection attempt " + attempt + "/" + maxAttempts + " to " + portName);

            try {
                if (attemptSingleConnection(portName)) {
                    logService.addInfoLog("Successfully connected to " + portName + " on attempt " + attempt);
                    Platform.runLater(() -> connectionStatus.set("Connected"));
                    return true;
                }

                if (attempt < maxAttempts) {
                    logService.addWarningLog("Connection attempt " + attempt + " failed, retrying in " +
                            RETRY_DELAY_SECONDS + " seconds...");
                    Thread.sleep(RETRY_DELAY_SECONDS * 1000);
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logService.addErrorLog("Connection interrupted", e);
                updateConnectionError("Connection interrupted");
                break;
            } catch (Exception e) {
                logService.addErrorLog("Connection attempt " + attempt + " failed", e);
                updateConnectionError("Attempt " + attempt + " failed: " + e.getMessage());
            }
        }

        String error = "Failed to connect after " + maxAttempts + " attempts";
        logService.addErrorLog(error, new RuntimeException("Connection failed"));
        updateConnectionError(error);
        Platform.runLater(() -> connectionStatus.set("Failed"));
        return false;
    }

    /**
     * Pojedyncza próba połączenia
     */
    private boolean attemptSingleConnection(String portName) {
        try {
            boolean success = uartService.connect(portName);

            if (success) {
                // Test połączenia
                if (testConnection()) {
                    return true;
                } else {
                    logService.addWarningLog("Connection test failed");
                    uartService.disconnect();
                    return false;
                }
            }

            return false;

        } catch (Exception e) {
            logService.addErrorLog("Single connection attempt failed", e);
            return false;
        }
    }

    /**
     * Test połączenia - sprawdza czy komunikacja działa
     */
    private boolean testConnection() {
        try {
            // Wyślij test command i sprawdź czy port jest responsywny
            // W prawdziwej implementacji można wysłać ping i czekać na odpowiedź
            return uartService.isConnected();
        } catch (Exception e) {
            logService.addErrorLog("Connection test failed", e);
            return false;
        }
    }

    /**
     * Rozłącza połączenie
     */
    public void disconnect() {
        if (!connected.get() && !connecting.get()) {
            logService.addWarningLog("Not connected - cannot disconnect");
            return;
        }

        shouldReconnect.set(false);

        logService.addInfoLog("Disconnecting from " + selectedPort.get());

        try {
            uartService.disconnect();
            setConnected(false);
            Platform.runLater(() -> {
                connecting.set(false);
                connectionStatus.set("Disconnected");
            });
            logService.addInfoLog("Successfully disconnected");
        } catch (Exception e) {
            logService.addErrorLog("Error during disconnection", e);
            updateConnectionError("Disconnect error: " + e.getMessage());
        }
    }

    /**
     * Monitoruje połączenie i automatycznie reconnect
     */
    private void monitorConnection() {
        try {
            boolean isActuallyConnected = uartService.isConnected();

            Platform.runLater(() -> {
                if (connected.get() != isActuallyConnected) {
                    if (!isActuallyConnected && connected.get()) {
                        // Połączenie zostało utracone
                        logService.addWarningLog("Connection lost unexpectedly");
                        setConnected(false);
                        connectionStatus.set("Connection Lost");

                        // Automatyczny reconnect jeśli włączony
                        if (autoReconnectEnabled.get() && shouldReconnect.get() &&
                                !lastSuccessfulPort.isEmpty() && !connecting.get()) {
                            attemptAutoReconnect();
                        }
                    } else if (isActuallyConnected && !connected.get()) {
                        // Połączenie zostało przywrócone
                        setConnected(true);
                        retryCount.set(0);
                    }
                }
            });

        } catch (Exception e) {
            logService.addErrorLog("Error monitoring connection", e);
        }
    }

    /**
     * Próbuje automatycznego ponownego połączenia
     */
    private void attemptAutoReconnect() {
        int currentRetryCount = retryCount.incrementAndGet();

        if (currentRetryCount > MAX_RETRY_ATTEMPTS) {
            logService.addErrorLog("Max auto-reconnect attempts reached, giving up",
                    new RuntimeException("Auto-reconnect failed"));
            shouldReconnect.set(false);
            Platform.runLater(() -> connectionStatus.set("Auto-reconnect Failed"));
            return;
        }

        logService.addInfoLog("Attempting auto-reconnect " + currentRetryCount + "/" + MAX_RETRY_ATTEMPTS +
                " to " + lastSuccessfulPort);

        Platform.runLater(() -> connectionStatus.set("Auto-reconnecting... (" + currentRetryCount + "/" + MAX_RETRY_ATTEMPTS + ")"));

        // Wykonaj reconnect w osobnym wątku
        scheduler.schedule(() -> {
            try {
                if (shouldReconnect.get() && !connected.get() && !connecting.get()) {
                    connectAsync(lastSuccessfulPort);
                }
            } catch (Exception e) {
                logService.addErrorLog("Auto-reconnect error", e);
            }
        }, RETRY_DELAY_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * Zwraca dostępne porty
     */
    public String[] getAvailablePorts() {
        try {
            String[] ports = uartService.getAvailablePorts();
            logService.addInfoLog("Found " + ports.length + " available ports");
            return ports;
        } catch (Exception e) {
            logService.addErrorLog("Error getting available ports", e);
            return new String[0];
        }
    }

    /**
     * Próbuje połączyć z pierwszym dostępnym portem
     */
    public boolean connectToFirstAvailable() {
        String[] ports = getAvailablePorts();

        if (ports.length == 0) {
            logService.addWarningLog("No COM ports available for auto-connection");
            updateConnectionError("No ports available");
            return false;
        }

        logService.addInfoLog("Auto-connecting to first available port: " + ports[0]);
        return connect(ports[0]);
    }

    /**
     * Próbuje połączyć z ostatnio używanym portem
     */
    public CompletableFuture<Boolean> reconnectToLastPort() {
        if (lastSuccessfulPort.isEmpty()) {
            logService.addWarningLog("No previous successful connection to reconnect to");
            return CompletableFuture.completedFuture(false);
        }

        logService.addInfoLog("Reconnecting to last successful port: " + lastSuccessfulPort);
        return connectAsync(lastSuccessfulPort);
    }

    /**
     * Skanuje i łączy z pierwszym działającym portem
     */
    public CompletableFuture<Boolean> scanAndConnect() {
        return CompletableFuture.supplyAsync(() -> {
            String[] ports = getAvailablePorts();

            for (String port : ports) {
                logService.addInfoLog("Testing port: " + port);

                Platform.runLater(() -> connectionStatus.set("Scanning " + port + "..."));

                if (attemptSingleConnection(port)) {
                    Platform.runLater(() -> {
                        selectedPort.set(port);
                        setConnected(true);
                        lastSuccessfulPort = port;
                        shouldReconnect.set(true);
                    });
                    return true;
                }

                try {
                    Thread.sleep(1000); // Krótka pauza między testami portów
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            updateConnectionError("No working ports found");
            Platform.runLater(() -> connectionStatus.set("Scan Failed"));
            return false;
        });
    }

    /**
     * Aktualizuje błąd połączenia
     */
    private void updateConnectionError(String error) {
        Platform.runLater(() -> lastError.set(error));
        logService.addErrorLog("Connection error: " + error, new RuntimeException(error));
    }

    /**
     * Ustawia status połączenia
     */
    public void setConnected(boolean isConnected) {
        connected.set(isConnected);
        if (isConnected) {
            connectionStatus.set("Connected");
            lastError.set("");
        } else {
            if (!connecting.get()) {
                connectionStatus.set("Disconnected");
            }
        }
    }

    /**
     * Ustawia wybrany port
     */
    public void setSelectedPort(String port) {
        selectedPort.set(port);
        logService.addInfoLog("Selected port: " + port);
    }

    /**
     * Włącza/wyłącza automatyczne reconnect
     */
    public void setAutoReconnectEnabled(boolean enabled) {
        autoReconnectEnabled.set(enabled);
        logService.addInfoLog("Auto-reconnect " + (enabled ? "enabled" : "disabled"));

        if (!enabled) {
            shouldReconnect.set(false);
        }
    }

    /**
     * Resetuje licznik retry
     */
    public void resetRetryCount() {
        retryCount.set(0);
        Platform.runLater(() -> connectionAttempts.set(0));
        logService.addInfoLog("Retry count reset");
    }

    /**
     * Sprawdza jakość połączenia
     */
    public CompletableFuture<Boolean> checkConnectionQuality() {
        return CompletableFuture.supplyAsync(() -> {
            if (!connected.get()) {
                return false;
            }

            try {
                // Wykonaj test jakości połączenia
                // W prawdziwej implementacji można wysłać ping i zmierzyć czas odpowiedzi
                return testConnection();
            } catch (Exception e) {
                logService.addErrorLog("Connection quality check failed", e);
                return false;
            }
        });
    }

    // Property getters for UI binding
    public BooleanProperty connectedProperty() { return connected; }
    public StringProperty connectionStatusProperty() { return connectionStatus; }
    public StringProperty selectedPortProperty() { return selectedPort; }
    public BooleanProperty connectingProperty() { return connecting; }
    public BooleanProperty autoReconnectEnabledProperty() { return autoReconnectEnabled; }
    public IntegerProperty connectionAttemptsProperty() { return connectionAttempts; }
    public StringProperty lastErrorProperty() { return lastError; }

    // Value getters
    public boolean isConnected() { return connected.get(); }
    public String getConnectionStatus() { return connectionStatus.get(); }
    public String getSelectedPort() { return selectedPort.get(); }
    public boolean isConnecting() { return connecting.get(); }
    public boolean isAutoReconnectEnabled() { return autoReconnectEnabled.get(); }
    public int getConnectionAttempts() { return connectionAttempts.get(); }
    public String getLastError() { return lastError.get(); }
    public int getCurrentRetryCount() { return retryCount.get(); }
    public String getLastSuccessfulPort() { return lastSuccessfulPort; }

    @PreDestroy
    public void shutdown() {
        shouldReconnect.set(false);
        disconnect();
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
        }
        logService.addInfoLog("Connection Service shutdown");
    }
}