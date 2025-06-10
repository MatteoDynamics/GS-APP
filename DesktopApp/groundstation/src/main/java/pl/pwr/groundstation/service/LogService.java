// src/main/java/pl/pwr/groundstation/service/LogService.java
package pl.pwr.groundstation.service;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class LogService {
    private static final DateTimeFormatter LOG_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private static final int MAX_LOG_ENTRIES = 1000; // Limit dla wydajności

    private final ObservableList<String> logs = FXCollections.observableArrayList();
    private final ConcurrentLinkedQueue<String> pendingLogs = new ConcurrentLinkedQueue<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public LogService() {
        // Batch update logów do UI dla lepszej wydajności
        scheduler.scheduleAtFixedRate(this::flushPendingLogs, 0, 100, TimeUnit.MILLISECONDS);
    }

    /**
     * Dodaje log z timestamp
     */
    public void addLog(String message) {
        String timestamp = LocalDateTime.now().format(LOG_FORMATTER);
        String logEntry = String.format("[%s] %s", timestamp, message);

        // Dodaj do kolejki zamiast bezpośrednio do UI dla lepszej wydajności
        pendingLogs.offer(logEntry);
    }

    /**
     * Dodaje log z poziomem (INFO, WARN, ERROR)
     */
    public void addLog(String level, String message) {
        String timestamp = LocalDateTime.now().format(LOG_FORMATTER);
        String logEntry = String.format("[%s] [%s] %s", timestamp, level, message);
        pendingLogs.offer(logEntry);
    }

    /**
     * Dodaje log błędu z wyjątkiem
     */
    public void addErrorLog(String message, Exception e) {
        addLog("ERROR", message + ": " + e.getMessage());
    }

    /**
     * Dodaje log informacyjny
     */
    public void addInfoLog(String message) {
        addLog("INFO", message);
    }

    /**
     * Dodaje log ostrzeżenia
     */
    public void addWarningLog(String message) {
        addLog("WARN", message);
    }

    /**
     * Flush pending logs to UI
     */
    private void flushPendingLogs() {
        if (pendingLogs.isEmpty()) {
            return;
        }

        Platform.runLater(() -> {
            String logEntry;
            while ((logEntry = pendingLogs.poll()) != null) {
                logs.add(logEntry);

                // Usuń stare wpisy żeby zapobiec problemom z pamięcią
                if (logs.size() > MAX_LOG_ENTRIES) {
                    logs.remove(0);
                }
            }
        });
    }

    /**
     * Zwraca observable list logów dla UI binding
     */
    public ObservableList<String> getLogs() {
        return logs;
    }

    /**
     * Zwraca logi jako string dla TextArea
     */
    public String getLogsAsString() {
        return String.join("\n", logs);
    }

    /**
     * Czyści wszystkie logi
     */
    public void clearLogs() {
        Platform.runLater(() -> {
            logs.clear();
            pendingLogs.clear();
        });
        addInfoLog("Logs cleared");
    }

    /**
     * Zwraca liczbę logów
     */
    public int getLogCount() {
        return logs.size();
    }

    /**
     * Eksportuje logi do stringa (dla zapisu do pliku)
     */
    public String exportLogs() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Ground Station Logs Export ===\n");
        sb.append("Export time: ").append(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\n");
        sb.append("Total entries: ").append(logs.size()).append("\n\n");

        for (String log : logs) {
            sb.append(log).append("\n");
        }

        return sb.toString();
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdown();
    }
}