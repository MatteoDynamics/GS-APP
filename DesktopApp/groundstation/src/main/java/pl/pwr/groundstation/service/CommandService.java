package pl.pwr.groundstation.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

// Import protobuf classes
import pl.pwr.groundstation.protobuff.GroundStationProto.*;

import jakarta.annotation.PostConstruct;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class CommandService {

    @Autowired
    private UartService uartService;

    @Autowired
    private LogService logService;

    @Autowired
    private ConnectionService connectionService;

    private final AtomicInteger commandCounter = new AtomicInteger(0);
    private final ConcurrentHashMap<Integer, PendingCommand> pendingCommands = new ConcurrentHashMap<>();

    // Timeout dla komend (w sekundach)
    private static final int COMMAND_TIMEOUT_SECONDS = 10;

    @PostConstruct
    public void initialize() {

        logService.addInfoLog("Command Service initialized with Protobuf support");
        uartService.setCommandService(this);
    }

    /**
     * Klasa reprezentująca oczekującą komendę
     */
    private static class PendingCommand {
        final CommandType commandType;
        final String description;
        final long timestamp;
        final CompletableFuture<Boolean> future;

        PendingCommand(CommandType commandType, String description) {
            this.commandType = commandType;
            this.description = description;
            this.timestamp = System.currentTimeMillis();
            this.future = new CompletableFuture<>();
        }
    }

    /**
     * Sprawdza czy można wysłać komendę
     */
    private boolean canSendCommand() {
        if (!connectionService.isConnected()) {
            logService.addWarningLog("Cannot send command - not connected to rocket");
            return false;
        }
        return true;
    }

    /**
     * Wysyła komendę protobuf z automatycznym logowaniem i timeout
     */
    private CompletableFuture<Boolean> sendCommand(CommandType commandType, String parameters, String description) {
        if (!canSendCommand()) {
            return CompletableFuture.completedFuture(false);
        }

        int commandId = commandCounter.incrementAndGet();
        PendingCommand pendingCommand = new PendingCommand(commandType, description);
        pendingCommands.put(commandId, pendingCommand);

        logService.addInfoLog("Sending command [" + commandId + "]: " + description);

        try {
            // Wyślij komendę przez UART jako protobuf
            uartService.sendCommand(commandType, parameters);
            logService.addInfoLog("Command [" + commandId + "] sent successfully");

            // Ustaw timeout dla komendy
            setupCommandTimeout(commandId, pendingCommand);

            return pendingCommand.future;

        } catch (Exception e) {
            logService.addErrorLog("Failed to send command [" + commandId + "]", e);
            pendingCommands.remove(commandId);
            return CompletableFuture.completedFuture(false);
        }
    }

    /**
     * Ustawia timeout dla komendy
     */
    private void setupCommandTimeout(int commandId, PendingCommand pendingCommand) {
        CompletableFuture.delayedExecutor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .execute(() -> {
                    if (pendingCommands.containsKey(commandId)) {
                        pendingCommands.remove(commandId);
                        if (!pendingCommand.future.isDone()) {
                            pendingCommand.future.complete(false);
                            logService.addWarningLog("Command [" + commandId + "] timed out: " + pendingCommand.description);
                        }
                    }
                });
    }

    /**
     * Obsługuje ACK message z STM32
     */
    public void handleAckMessage(AckMessage ack) {
        // Znajdź odpowiednią pending command
        pendingCommands.entrySet().removeIf(entry -> {
            PendingCommand pending = entry.getValue();
            if (pending.commandType == ack.getAckCommandType()) {
                if (!pending.future.isDone()) {
                    pending.future.complete(ack.getSuccess());

                    String status = ack.getSuccess() ? "SUCCESS" : "FAILED";
                    String message = "Command ACK [" + entry.getKey() + "]: " + pending.description + " - " + status;

                    if (!ack.getSuccess() && !ack.getErrorMessage().isEmpty()) {
                        message += " (" + ack.getErrorMessage() + ")";
                        logService.addErrorLog(message, new RuntimeException(ack.getErrorMessage()));
                    } else {
                        logService.addInfoLog(message);
                    }
                }
                return true; // Remove this entry
            }
            return false;
        });
    }

    // Helper method dla komend bez parametrów
    private CompletableFuture<Boolean> sendCommand(CommandType commandType, String description) {
        return sendCommand(commandType, "", description);
    }

    // ================================
    // VALVE CONTROL COMMANDS
    // ================================

    /**
     * Otwiera górny zawór wentylacyjny
     */
    public CompletableFuture<Boolean> openVvTop() {
        return sendCommand(CommandType.VV_TOP_OPEN, "Open VV Top Valve");
    }

    /**
     * Zamyka górny zawór wentylacyjny
     */
    public CompletableFuture<Boolean> closeVvTop() {
        return sendCommand(CommandType.VV_TOP_CLOSE, "Close VV Top Valve");
    }

    /**
     * Otwiera dolny zawór wentylacyjny
     */
    public CompletableFuture<Boolean> openVvBottom() {
        return sendCommand(CommandType.VV_BOTTOM_OPEN, "Open VV Bottom Valve");
    }

    /**
     * Zamyka dolny zawór wentylacyjny
     */
    public CompletableFuture<Boolean> closeVvBottom() {
        return sendCommand(CommandType.VV_BOTTOM_CLOSE, "Close VV Bottom Valve");
    }

    /**
     * Włącza ogrzewanie górnego zaworu
     */
    public CompletableFuture<Boolean> turnOnVvTopHeating() {
        return sendCommand(CommandType.VV_TOP_HEATING_ON, "Turn ON VV Top Heating");
    }

    /**
     * Wyłącza ogrzewanie górnego zaworu
     */
    public CompletableFuture<Boolean> turnOffVvTopHeating() {
        return sendCommand(CommandType.VV_TOP_HEATING_OFF, "Turn OFF VV Top Heating");
    }

    /**
     * Włącza ogrzewanie dolnego zaworu
     */
    public CompletableFuture<Boolean> turnOnVvBottomHeating() {
        return sendCommand(CommandType.VV_BOTTOM_HEATING_ON, "Turn ON VV Bottom Heating");
    }

    /**
     * Wyłącza ogrzewanie dolnego zaworu
     */
    public CompletableFuture<Boolean> turnOffVvBottomHeating() {
        return sendCommand(CommandType.VV_BOTTOM_HEATING_OFF, "Turn OFF VV Bottom Heating");
    }

    /**
     * Otwiera zawór napełniania N2O
     */
    public CompletableFuture<Boolean> openN2oFillValve() {
        return sendCommand(CommandType.N2O_FILL_VALVE_OPEN, "Open N2O Fill Valve");
    }

    /**
     * Zamyka zawór napełniania N2O
     */
    public CompletableFuture<Boolean> closeN2oFillValve() {
        return sendCommand(CommandType.N2O_FILL_VALVE_CLOSE, "Close N2O Fill Valve");
    }

    /**
     * Otwiera zawór napełniania N2
     */
    public CompletableFuture<Boolean> openN2FillValve() {
        return sendCommand(CommandType.N2_FILL_VALVE_OPEN, "Open N2 Fill Valve");
    }

    /**
     * Zamyka zawór napełniania N2
     */
    public CompletableFuture<Boolean> closeN2FillValve() {
        return sendCommand(CommandType.N2_FILL_VALVE_CLOSE, "Close N2 Fill Valve");
    }

    // ================================
    // ENGINE CONTROL COMMANDS
    // ================================

    /**
     * Otwiera zawór paliwa
     */
    public CompletableFuture<Boolean> openFuelValve() {
        return sendCommand(CommandType.FUEL_VALVE_OPEN, "Open Fuel Valve");
    }

    /**
     * Zamyka zawór paliwa
     */
    public CompletableFuture<Boolean> closeFuelValve() {
        return sendCommand(CommandType.FUEL_VALVE_CLOSE, "Close Fuel Valve");
    }

    /**
     * Ustawia kąt zaworu paliwa
     */
    public CompletableFuture<Boolean> setFuelValveAngle(String angle) {
        return sendCommand(CommandType.FUEL_VALVE_ANGLE, angle, "Set Fuel Valve Angle to " + angle + "°");
    }

    /**
     * Otwiera zawór utleniacza
     */
    public CompletableFuture<Boolean> openOxyValve() {
        return sendCommand(CommandType.OXY_VALVE_OPEN, "Open Oxidizer Valve");
    }

    /**
     * Zamyka zawór utleniacza
     */
    public CompletableFuture<Boolean> closeOxyValve() {
        return sendCommand(CommandType.OXY_VALVE_CLOSE, "Close Oxidizer Valve");
    }

    /**
     * Ustawia kąt zaworu utleniacza
     */
    public CompletableFuture<Boolean> setOxyValveAngle(String angle) {
        return sendCommand(CommandType.OXY_VALVE_ANGLE, angle, "Set Oxidizer Valve Angle to " + angle + "°");
    }

    // ================================
    // LAUNCH SEQUENCE COMMANDS
    // ================================

    /**
     * Uzbrajanie programowe (soft arm)
     */
    public CompletableFuture<Boolean> softArm() {
        return sendCommand(CommandType.SOFT_ARM, "⚠️ SOFT ARM - System Armed");
    }

    /**
     * Rozbrojenie programowe (soft disarm)
     */
    public CompletableFuture<Boolean> softDisarm() {
        return sendCommand(CommandType.SOFT_DISARM, "✅ SOFT DISARM - System Disarmed");
    }

    /**
     * Komenda Hold In
     */
    public CompletableFuture<Boolean> holdIn() {
        return sendCommand(CommandType.HOLD_IN, "Hold In Command");
    }

    /**
     * Komenda Hold Out
     */
    public CompletableFuture<Boolean> holdOut() {
        return sendCommand(CommandType.HOLD_OUT, "Hold Out Command");
    }

    /**
     * Zmiana stanu / Trigger launch sequence
     */
    public CompletableFuture<Boolean> stateChange() {
        return sendCommand(CommandType.STATE_CHANGE, "🚀 STATE CHANGE - Launch Sequence Triggered");
    }

    /**
     * Ground Station Now command
     */
    public CompletableFuture<Boolean> gsNow() {
        return sendCommand(CommandType.GS_NOW, "Ground Station Now Command");
    }

    // ================================
    // SETTINGS COMMANDS
    // ================================

    /**
     * Ustawia czas countdown
     */
    public CompletableFuture<Boolean> setCountdownTime(String seconds) {
        return sendCommand(CommandType.COUNTDOWN_TIME, seconds, "Set Countdown Time to " + seconds + " seconds");
    }

    /**
     * Ustawia czas zapłonu
     */
    public CompletableFuture<Boolean> setIgnitionTime(String milliseconds) {
        return sendCommand(CommandType.IGNITION_TIME, milliseconds, "Set Ignition Time to " + milliseconds + " ms");
    }

    /**
     * Ustawia częstotliwość LoRa
     */
    public CompletableFuture<Boolean> setLoraFreq(String khz) {
        return sendCommand(CommandType.LORA_FREQ, khz, "Set LoRa Frequency to " + khz + " kHz");
    }

    /**
     * Ustawia czas transmisji LoRa
     */
    public CompletableFuture<Boolean> setLoraTransmitMs(String ms) {
        return sendCommand(CommandType.LORA_TRANSMIT_MS, ms, "Set LoRa Transmit Time to " + ms + " ms");
    }

    /**
     * Włącza flash memory
     */
    public CompletableFuture<Boolean> enableFlash() {
        return sendCommand(CommandType.FLASH_ENABLE, "Enable Flash Memory");
    }

    /**
     * Formatuje flash memory
     */
    public CompletableFuture<Boolean> formatFlash() {
        return sendCommand(CommandType.FLASH_FORMAT, "⚠️ Format Flash Memory");
    }

    /**
     * Resetuje płytkę
     */
    public CompletableFuture<Boolean> resetBoard() {
        return sendCommand(CommandType.BOARD_RESET, "⚠️ Reset Board");
    }

    /**
     * Resetuje timer abort
     */
    public CompletableFuture<Boolean> resetAbortTimer() {
        return sendCommand(CommandType.ABORT_TIMER_RESET, "Reset Abort Timer");
    }

    /**
     * Resetuje błędy
     */
    public CompletableFuture<Boolean> resetError() {
        return sendCommand(CommandType.ERROR_RESET, "Reset System Errors");
    }

    /**
     * Pobiera ustawienia z rakiety
     */
    public CompletableFuture<Boolean> getSettings() {
        return sendCommand(CommandType.GET_SETTINGS, "📥 Request Settings from Rocket");
    }

    // ================================
    // EMERGENCY COMMANDS (synchroniczne dla bezpieczeństwa)
    // ================================

    /**
     * Awaryjne wentowanie wszystkiego - wykonuje się synchronicznie!
     */
    public void emergencyVentAll() {
        logService.addWarningLog("🚨 EMERGENCY VENT ALL - Executing immediately!");

        // Wykonaj natychmiast bez czekania na ACK
        try {
            uartService.sendCommand(CommandType.VV_TOP_OPEN, "");
            Thread.sleep(100);
            uartService.sendCommand(CommandType.VV_BOTTOM_OPEN, "");
            logService.addWarningLog("Emergency vent commands sent");
        } catch (Exception e) {
            logService.addErrorLog("Failed to send emergency vent commands", e);
        }
    }

    /**
     * Awaryjny stop wszystkich operacji - wykonuje się synchronicznie!
     */
    public void emergencyStop() {
        logService.addErrorLog("🛑 EMERGENCY STOP - Executing immediately!", new RuntimeException("Emergency stop triggered"));

        // Wykonaj natychmiast bez czekania na ACK
        try {
            uartService.sendCommand(CommandType.SOFT_DISARM, "");
            Thread.sleep(100);
            uartService.sendCommand(CommandType.FUEL_VALVE_CLOSE, "");
            Thread.sleep(100);
            uartService.sendCommand(CommandType.OXY_VALVE_CLOSE, "");
            logService.addErrorLog("Emergency stop commands sent", new RuntimeException("System emergency stopped"));
        } catch (Exception e) {
            logService.addErrorLog("Failed to send emergency stop commands", e);
        }
    }

    // ================================
    // ADVANCED COMMANDS WITH ASYNC SUPPORT
    // ================================

    /**
     * Wysyła sekwencję komend z opóźnieniem - teraz z async support
     */
    public CompletableFuture<Boolean> sendCommandSequence(CommandType[] commands, String[] descriptions, int delayMs) {
        if (!canSendCommand()) {
            return CompletableFuture.completedFuture(false);
        }

        logService.addInfoLog("Starting async command sequence with " + commands.length + " commands");

        return CompletableFuture.supplyAsync(() -> {
            boolean allSuccess = true;

            for (int i = 0; i < commands.length; i++) {
                try {
                    CompletableFuture<Boolean> result = sendCommand(commands[i], descriptions[i]);
                    boolean success = result.get(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS);

                    if (!success) {
                        allSuccess = false;
                        logService.addWarningLog("Command sequence failed at step " + (i + 1) + ": " + descriptions[i]);
                        break;
                    }

                    if (i < commands.length - 1) {
                        Thread.sleep(delayMs);
                    }

                } catch (Exception e) {
                    logService.addErrorLog("Command sequence interrupted at step " + (i + 1), e);
                    allSuccess = false;
                    break;
                }
            }

            String status = allSuccess ? "completed successfully" : "failed";
            logService.addInfoLog("Command sequence " + status);
            return allSuccess;
        });
    }

    /**
     * Sekwencja N2O vent - teraz async
     */
    public CompletableFuture<Boolean> n2oVentSequence() {
        CommandType[] commands = {
                CommandType.VV_TOP_OPEN,
                CommandType.VV_BOTTOM_OPEN,
                CommandType.VV_TOP_CLOSE,
                CommandType.VV_BOTTOM_CLOSE
        };
        String[] descriptions = {
                "Open VV Top",
                "Open VV Bottom",
                "Close VV Top",
                "Close VV Bottom"
        };
        return sendCommandSequence(commands, descriptions, 2000);
    }

    /**
     * Aktywuje wszystkie ogrzewanie - teraz async
     */
    public CompletableFuture<Boolean> activateAllHeating() {
        CommandType[] commands = {
                CommandType.VV_TOP_HEATING_ON,
                CommandType.VV_BOTTOM_HEATING_ON
        };
        String[] descriptions = {
                "Turn ON VV Top Heating",
                "Turn ON VV Bottom Heating"
        };
        return sendCommandSequence(commands, descriptions, 500);
    }

    /**
     * Deaktywuje wszystkie ogrzewanie - teraz async
     */
    public CompletableFuture<Boolean> deactivateAllHeating() {
        CommandType[] commands = {
                CommandType.VV_TOP_HEATING_OFF,
                CommandType.VV_BOTTOM_HEATING_OFF
        };
        String[] descriptions = {
                "Turn OFF VV Top Heating",
                "Turn OFF VV Bottom Heating"
        };
        return sendCommandSequence(commands, descriptions, 500);
    }

    // ================================
    // STATUS AND MONITORING
    // ================================

    /**
     * Zwraca liczbę oczekujących komend
     */
    public int getPendingCommandsCount() {
        return pendingCommands.size();
    }

    /**
     * Czyści listę oczekujących komend
     */
    public void clearPendingCommands() {
        // Complete all pending futures as failed
        pendingCommands.values().forEach(pending -> {
            if (!pending.future.isDone()) {
                pending.future.complete(false);
            }
        });

        pendingCommands.clear();
        logService.addWarningLog("Cleared pending commands list - " + pendingCommands.size() + " commands cancelled");
    }

    /**
     * Sprawdza status połączenia przed wysłaniem komendy
     */
    public boolean isReadyToSendCommands() {
        return connectionService.isConnected() && !connectionService.isConnecting();
    }

    /**
     * Wysyła ping do sprawdzenia połączenia
     */
    public CompletableFuture<Boolean> sendPing() {
        return sendCommand(CommandType.GET_SETTINGS, "🏓 Ping - Connection Test");
    }

    // ================================
    // COMPATIBILITY METHODS (dla starych wywołań)
    // ================================

    // Metody void dla backward compatibility - wykonują się async w tle
    public void openVvTopVoid() { openVvTop(); }
    public void closeVvTopVoid() { closeVvTop(); }
    public void openVvBottomVoid() { openVvBottom(); }
    public void closeVvBottomVoid() { closeVvBottom(); }
    public void turnOnVvTopHeatingVoid() { turnOnVvTopHeating(); }
    public void turnOffVvTopHeatingVoid() { turnOffVvTopHeating(); }
    public void turnOnVvBottomHeatingVoid() { turnOnVvBottomHeating(); }
    public void turnOffVvBottomHeatingVoid() { turnOffVvBottomHeating(); }
    public void openN2oFillValveVoid() { openN2oFillValve(); }
    public void closeN2oFillValveVoid() { closeN2oFillValve(); }
    public void openN2FillValveVoid() { openN2FillValve(); }
    public void closeN2FillValveVoid() { closeN2FillValve(); }
    public void openFuelValveVoid() { openFuelValve(); }
    public void closeFuelValveVoid() { closeFuelValve(); }
    public void openOxyValveVoid() { openOxyValve(); }
    public void closeOxyValveVoid() { closeOxyValve(); }
    public void softArmVoid() { softArm(); }
    public void softDisarmVoid() { softDisarm(); }
    public void holdInVoid() { holdIn(); }
    public void holdOutVoid() { holdOut(); }
    public void stateChangeVoid() { stateChange(); }
    public void gsNowVoid() { gsNow(); }
    public void getSettingsVoid() { getSettings(); }
    public void setCountdownTimeVoid(String seconds) { setCountdownTime(seconds); }
    public void setIgnitionTimeVoid(String milliseconds) { setIgnitionTime(milliseconds); }
    public void setLoraFreqVoid(String khz) { setLoraFreq(khz); }
    public void setLoraTransmitMsVoid(String ms) { setLoraTransmitMs(ms); }
    public void enableFlashVoid() { enableFlash(); }
    public void formatFlashVoid() { formatFlash(); }
    public void resetBoardVoid() { resetBoard(); }
    public void resetAbortTimerVoid() { resetAbortTimer(); }
    public void resetErrorVoid() { resetError(); }
    public void sendPingVoid() { sendPing(); }

    // Metody z callback dla async results
    public void setFuelValveAngleWithCallback(String angle, java.util.function.Consumer<Boolean> callback) {
        setFuelValveAngle(angle).thenAccept(callback);
    }

    public void setOxyValveAngleWithCallback(String angle, java.util.function.Consumer<Boolean> callback) {
        setOxyValveAngle(angle).thenAccept(callback);
    }
}