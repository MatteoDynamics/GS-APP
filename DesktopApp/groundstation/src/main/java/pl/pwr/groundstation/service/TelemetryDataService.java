package pl.pwr.groundstation.service;

import javafx.beans.property.*;
import javafx.application.Platform;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

// Import protobuf enums
import pl.pwr.groundstation.protobuff.GroundStationProto.*;

import jakarta.annotation.PostConstruct;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;

@Service
public class TelemetryDataService {

    @Autowired
    private LogService logService;

    // Pressure sensors (bar)
    private final FloatProperty pressure1 = new SimpleFloatProperty(0.0f);
    private final FloatProperty pressure2 = new SimpleFloatProperty(0.0f);
    private final FloatProperty pressure3 = new SimpleFloatProperty(0.0f);
    private final FloatProperty pressure4 = new SimpleFloatProperty(0.0f);
    private final FloatProperty pressure5 = new SimpleFloatProperty(0.0f);
    private final FloatProperty pressure6 = new SimpleFloatProperty(0.0f);

    // Temperature sensors (°C)
    private final FloatProperty temperature1 = new SimpleFloatProperty(22.0f);
    private final FloatProperty temperature2 = new SimpleFloatProperty(22.0f);
    private final FloatProperty temperature3 = new SimpleFloatProperty(22.0f);

    // Valve statuses - ZMIENIONE na StringProperty dla UI compatibility
    private final StringProperty vvTopStatus = new SimpleStringProperty("CLOSED");
    private final StringProperty vvBottomStatus = new SimpleStringProperty("CLOSED");
    private final StringProperty n2oFillValveStatus = new SimpleStringProperty("CLOSED");
    private final StringProperty n2FillValveStatus = new SimpleStringProperty("CLOSED");

    // Heating statuses - ZMIENIONE na StringProperty dla UI compatibility
    private final StringProperty vvTopHeatingStatus = new SimpleStringProperty("OFF");
    private final StringProperty vvBottomHeatingStatus = new SimpleStringProperty("OFF");

    // Mission status - ZMIENIONE na StringProperty dla UI compatibility
    private final StringProperty missionStatus = new SimpleStringProperty("STANDBY");

    // Battery and system health
    private final FloatProperty batteryVoltage = new SimpleFloatProperty(12.0f);
    private final FloatProperty batteryCurrent = new SimpleFloatProperty(0.0f);
    private final IntegerProperty systemHealth = new SimpleIntegerProperty(100);

    // GPS and altitude
    private final FloatProperty latitude = new SimpleFloatProperty(52.2297f);
    private final FloatProperty longitude = new SimpleFloatProperty(21.0122f);
    private final FloatProperty altitude = new SimpleFloatProperty(0.0f);
    private final FloatProperty velocity = new SimpleFloatProperty(0.0f);

    // Engine/thrust data
    private final FloatProperty thrust = new SimpleFloatProperty(0.0f);

    // Communication signal strength
    private final IntegerProperty rssi = new SimpleIntegerProperty(-50);

    // Countdown timer
    private final IntegerProperty countdownSeconds = new SimpleIntegerProperty(0);

    // System status flags
    private final BooleanProperty systemOnline = new SimpleBooleanProperty(false);
    private final LongProperty lastUpdateTime = new SimpleLongProperty(0);
    private final IntegerProperty sequenceId = new SimpleIntegerProperty(0);

    // NOWE: Internal enum storage dla protobuf compatibility
    private ValveStatus internalVvTopStatus = ValveStatus.CLOSED;
    private ValveStatus internalVvBottomStatus = ValveStatus.CLOSED;
    private ValveStatus internalN2oFillValveStatus = ValveStatus.CLOSED;
    private ValveStatus internalN2FillValveStatus = ValveStatus.CLOSED;
    private HeatingStatus internalVvTopHeatingStatus = HeatingStatus.OFF;
    private HeatingStatus internalVvBottomHeatingStatus = HeatingStatus.OFF;
    private MissionStatus internalMissionStatus = MissionStatus.STANDBY;

    // Listeners for telemetry updates
    private final List<TelemetryUpdateListener> listeners = new CopyOnWriteArrayList<>();

    public interface TelemetryUpdateListener {
        void onTelemetryUpdate(TelemetryData telemetry);
    }

    @PostConstruct
    public void initialize() {
        logService.addInfoLog("Telemetry Data Service initialized with Protobuf support");

        // Setup change listeners for important values
        missionStatus.addListener((obs, oldVal, newVal) -> {
            if (oldVal != null && !oldVal.equals(newVal)) {
                logService.addInfoLog("Mission status changed: " + oldVal + " → " + newVal);
            }
        });

        systemHealth.addListener((obs, oldVal, newVal) -> {
            if (newVal.intValue() < 80 && oldVal.intValue() >= 80) {
                logService.addWarningLog("System health degraded: " + newVal + "%");
            }
        });

        // Monitor connection freshness
        lastUpdateTime.addListener((obs, oldVal, newVal) -> {
            systemOnline.set((System.currentTimeMillis() - newVal.longValue()) < 5000);
        });
    }

    /**
     * Dodaje listener aktualizacji telemetrii
     */
    public void addTelemetryListener(TelemetryUpdateListener listener) {
        listeners.add(listener);
    }

    public void removeTelemetryListener(TelemetryUpdateListener listener) {
        listeners.remove(listener);
    }

    /**
     * NOWE: Aktualizuje telemetrię z protobuf message
     */
    public void updateTelemetryFromProtobuf(TelemetryMessage protobufMessage) {
        Platform.runLater(() -> {
            try {
                // Update basic values
                if (protobufMessage.getPressure1() >= 0) pressure1.set(protobufMessage.getPressure1());
                if (protobufMessage.getPressure2() >= 0) pressure2.set(protobufMessage.getPressure2());
                if (protobufMessage.getPressure3() >= 0) pressure3.set(protobufMessage.getPressure3());
                if (protobufMessage.getPressure4() >= 0) pressure4.set(protobufMessage.getPressure4());
                if (protobufMessage.getPressure5() >= 0) pressure5.set(protobufMessage.getPressure5());
                if (protobufMessage.getPressure6() >= 0) pressure6.set(protobufMessage.getPressure6());

                if (protobufMessage.getTemperature1() > -100) temperature1.set(protobufMessage.getTemperature1());
                if (protobufMessage.getTemperature2() > -100) temperature2.set(protobufMessage.getTemperature2());
                if (protobufMessage.getTemperature3() > -100) temperature3.set(protobufMessage.getTemperature3());

                // Update valve statuses - konwersja enum -> string
                updateValveStatus(protobufMessage.getVvTopStatus(), vvTopStatus,
                        (status) -> internalVvTopStatus = status);
                updateValveStatus(protobufMessage.getVvBottomStatus(), vvBottomStatus,
                        (status) -> internalVvBottomStatus = status);
                updateValveStatus(protobufMessage.getN2OFillValveStatus(), n2oFillValveStatus,
                        (status) -> internalN2oFillValveStatus = status);
                updateValveStatus(protobufMessage.getN2FillValveStatus(), n2FillValveStatus,
                        (status) -> internalN2FillValveStatus = status);

                // Update heating statuses - konwersja enum -> string
                updateHeatingStatus(protobufMessage.getVvTopHeatingStatus(), vvTopHeatingStatus,
                        (status) -> internalVvTopHeatingStatus = status);
                updateHeatingStatus(protobufMessage.getVvBottomHeatingStatus(), vvBottomHeatingStatus,
                        (status) -> internalVvBottomHeatingStatus = status);

                // Update mission status - konwersja enum -> string
                updateMissionStatus(protobufMessage.getMissionStatus(), missionStatus,
                        (status) -> internalMissionStatus = status);

                // Update other fields
                if (protobufMessage.getBatteryVoltage() > 0) batteryVoltage.set(protobufMessage.getBatteryVoltage());
                if (protobufMessage.getBatteryCurrent() >= 0) batteryCurrent.set(protobufMessage.getBatteryCurrent());
                if (protobufMessage.getSystemHealth() > 0) systemHealth.set(protobufMessage.getSystemHealth());
                if (protobufMessage.getLatitude() != 0) latitude.set(protobufMessage.getLatitude());
                if (protobufMessage.getLongitude() != 0) longitude.set(protobufMessage.getLongitude());
                if (protobufMessage.getAltitude() >= 0) altitude.set(protobufMessage.getAltitude());
                if (protobufMessage.getVelocity() >= 0) velocity.set(protobufMessage.getVelocity());
                if (protobufMessage.getThrust() >= 0) thrust.set(protobufMessage.getThrust());
                if (protobufMessage.getRssi() != 0) rssi.set(protobufMessage.getRssi());
                if (protobufMessage.getCountdownSeconds() >= 0) countdownSeconds.set(protobufMessage.getCountdownSeconds());

                // Update metadata
                sequenceId.set(protobufMessage.getSequenceId());
                systemOnline.set(true);
                lastUpdateTime.set(System.currentTimeMillis());

                // Create TelemetryData for listeners
                TelemetryData telemetryData = new TelemetryData(protobufMessage);
                listeners.forEach(listener -> listener.onTelemetryUpdate(telemetryData));

            } catch (Exception e) {
                logService.addErrorLog("Error updating telemetry from protobuf", e);
            }
        });
    }

    /**
     * Helper methods dla konwersji enum -> string
     */
    private void updateValveStatus(ValveStatus enumStatus, StringProperty stringProperty,
                                   java.util.function.Consumer<ValveStatus> internalSetter) {
        if (enumStatus != null) {
            stringProperty.set(enumStatus.name());
            internalSetter.accept(enumStatus);
        }
    }

    private void updateHeatingStatus(HeatingStatus enumStatus, StringProperty stringProperty,
                                     java.util.function.Consumer<HeatingStatus> internalSetter) {
        if (enumStatus != null) {
            stringProperty.set(enumStatus.name());
            internalSetter.accept(enumStatus);
        }
    }

    private void updateMissionStatus(MissionStatus enumStatus, StringProperty stringProperty,
                                     java.util.function.Consumer<MissionStatus> internalSetter) {
        if (enumStatus != null) {
            stringProperty.set(enumStatus.name());
            internalSetter.accept(enumStatus);
        }
    }

    /**
     * POPRAWIONA: Stara metoda dla backward compatibility
     */
    public void updateTelemetry(TelemetryData data) {
        Platform.runLater(() -> {
            // Update pressures - POPRAWIONE: dodano brakujące pressure5
            if (data.getPressure1() >= 0) pressure1.set(data.getPressure1());
            if (data.getPressure2() >= 0) pressure2.set(data.getPressure2());
            if (data.getPressure3() >= 0) pressure3.set(data.getPressure3());
            if (data.getPressure4() >= 0) pressure4.set(data.getPressure4());
            if (data.getPressure5() >= 0) pressure5.set(data.getPressure5()); // TO BYŁO BRAKUJĄCE!
            if (data.getPressure6() >= 0) pressure6.set(data.getPressure6());

            // Update temperatures
            if (data.getTemperature1() > -100) temperature1.set(data.getTemperature1());
            if (data.getTemperature2() > -100) temperature2.set(data.getTemperature2());
            if (data.getTemperature3() > -100) temperature3.set(data.getTemperature3());

            // Update valve statuses - POPRAWIONE: używaj enum jeśli dostępne, inaczej string
            if (data.getVvTopStatus() != null) {
                vvTopStatus.set(data.getVvTopStatus().name());
                internalVvTopStatus = data.getVvTopStatus();
            } else if (data.getVvTopStatusString() != null) {
                vvTopStatus.set(data.getVvTopStatusString());
            }

            if (data.getVvBottomStatus() != null) {
                vvBottomStatus.set(data.getVvBottomStatus().name());
                internalVvBottomStatus = data.getVvBottomStatus();
            } else if (data.getVvBottomStatusString() != null) {
                vvBottomStatus.set(data.getVvBottomStatusString());
            }

            if (data.getN2oFillValveStatus() != null) {
                n2oFillValveStatus.set(data.getN2oFillValveStatus().name());
                internalN2oFillValveStatus = data.getN2oFillValveStatus();
            } else if (data.getN2oFillValveStatusString() != null) {
                n2oFillValveStatus.set(data.getN2oFillValveStatusString());
            }

            if (data.getN2FillValveStatus() != null) {
                n2FillValveStatus.set(data.getN2FillValveStatus().name());
                internalN2FillValveStatus = data.getN2FillValveStatus();
            } else if (data.getN2FillValveStatusString() != null) {
                n2FillValveStatus.set(data.getN2FillValveStatusString());
            }

            // Update heating statuses - POPRAWIONE
            if (data.getVvTopHeatingStatus() != null) {
                vvTopHeatingStatus.set(data.getVvTopHeatingStatus().name());
                internalVvTopHeatingStatus = data.getVvTopHeatingStatus();
            } else if (data.getVvTopHeatingStatusString() != null) {
                vvTopHeatingStatus.set(data.getVvTopHeatingStatusString());
            }

            if (data.getVvBottomHeatingStatus() != null) {
                vvBottomHeatingStatus.set(data.getVvBottomHeatingStatus().name());
                internalVvBottomHeatingStatus = data.getVvBottomHeatingStatus();
            } else if (data.getVvBottomHeatingStatusString() != null) {
                vvBottomHeatingStatus.set(data.getVvBottomHeatingStatusString());
            }

            // Update mission status - POPRAWIONE
            if (data.getMissionStatus() != null) {
                missionStatus.set(data.getMissionStatus().name());
                internalMissionStatus = data.getMissionStatus();
            } else if (data.getMissionStatusString() != null) {
                missionStatus.set(data.getMissionStatusString());
            }

            // Update other data
            if (data.getBatteryVoltage() > 0) batteryVoltage.set(data.getBatteryVoltage());
            if (data.getBatteryCurrent() >= 0) batteryCurrent.set(data.getBatteryCurrent());
            if (data.getLatitude() != 0) latitude.set(data.getLatitude());
            if (data.getLongitude() != 0) longitude.set(data.getLongitude());
            if (data.getAltitude() >= 0) altitude.set(data.getAltitude());
            if (data.getVelocity() >= 0) velocity.set(data.getVelocity());
            if (data.getThrust() >= 0) thrust.set(data.getThrust());
            if (data.getRssi() != 0) rssi.set(data.getRssi());
            if (data.getCountdownSeconds() >= 0) countdownSeconds.set(data.getCountdownSeconds());

            // Update system status
            systemOnline.set(true);
            lastUpdateTime.set(System.currentTimeMillis());
            sequenceId.set(data.getSequenceId());

            // Notify listeners
            listeners.forEach(listener -> listener.onTelemetryUpdate(data));
        });
    }

    /**
     * NOWE: Getter methods dla internal enum values (for protobuf export)
     */
    public ValveStatus getVvTopStatusEnum() { return internalVvTopStatus; }
    public ValveStatus getVvBottomStatusEnum() { return internalVvBottomStatus; }
    public ValveStatus getN2oFillValveStatusEnum() { return internalN2oFillValveStatus; }
    public ValveStatus getN2FillValveStatusEnum() { return internalN2FillValveStatus; }
    public HeatingStatus getVvTopHeatingStatusEnum() { return internalVvTopHeatingStatus; }
    public HeatingStatus getVvBottomHeatingStatusEnum() { return internalVvBottomHeatingStatus; }
    public MissionStatus getMissionStatusEnum() { return internalMissionStatus; }

    /**
     * Aktualizuje pojedyncze wartości - ZACHOWANE dla compatibility
     */
    public void updatePressure1(float value) {
        Platform.runLater(() -> pressure1.set(value));
    }

    public void updatePressure2(float value) {
        Platform.runLater(() -> pressure2.set(value));
    }

    public void updateTemperature1(float value) {
        Platform.runLater(() -> temperature1.set(value));
    }

    public void updateMissionStatus(String status) {
        Platform.runLater(() -> {
            missionStatus.set(status);
            // Also update internal enum
            try {
                internalMissionStatus = MissionStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                // Keep current value if invalid
            }
        });
    }

    public void updateRssi(int value) {
        Platform.runLater(() -> rssi.set(value));
    }

    public void updateBatteryVoltage(float value) {
        Platform.runLater(() -> batteryVoltage.set(value));
    }

    public void updateSystemHealth(int percentage) {
        Platform.runLater(() -> systemHealth.set(percentage));
    }

    /**
     * Resetuje wszystkie dane do wartości domyślnych
     */
    public void resetTelemetry() {
        Platform.runLater(() -> {
            pressure1.set(0.0f);
            pressure2.set(0.0f);
            pressure3.set(0.0f);
            pressure4.set(0.0f);
            pressure5.set(0.0f);
            pressure6.set(0.0f);

            temperature1.set(22.0f);
            temperature2.set(22.0f);
            temperature3.set(22.0f);

            vvTopStatus.set("CLOSED");
            vvBottomStatus.set("CLOSED");
            n2oFillValveStatus.set("CLOSED");
            n2FillValveStatus.set("CLOSED");

            vvTopHeatingStatus.set("OFF");
            vvBottomHeatingStatus.set("OFF");

            missionStatus.set("STANDBY");

            batteryVoltage.set(12.0f);
            batteryCurrent.set(0.0f);
            systemHealth.set(100);

            thrust.set(0.0f);
            rssi.set(-50);
            countdownSeconds.set(0);
            sequenceId.set(0);

            systemOnline.set(false);
            lastUpdateTime.set(0);

            // Reset internal enums
            internalVvTopStatus = ValveStatus.CLOSED;
            internalVvBottomStatus = ValveStatus.CLOSED;
            internalN2oFillValveStatus = ValveStatus.CLOSED;
            internalN2FillValveStatus = ValveStatus.CLOSED;
            internalVvTopHeatingStatus = HeatingStatus.OFF;
            internalVvBottomHeatingStatus = HeatingStatus.OFF;
            internalMissionStatus = MissionStatus.STANDBY;

            logService.addInfoLog("Telemetry data reset to defaults");
        });
    }

    /**
     * Sprawdza czy dane są aktualne (ostatnia aktualizacja < 5 sekund)
     */
    public boolean isDataFresh() {
        return (System.currentTimeMillis() - lastUpdateTime.get()) < 5000;
    }

    /**
     * Zwraca snapshot aktualnych danych - ZAKTUALIZOWANY dla protobuf
     */
    public TelemetryData getCurrentSnapshot() {
        return new TelemetryData(
                pressure1.get(), pressure2.get(), pressure3.get(),
                pressure4.get(), pressure5.get(), pressure6.get(),
                temperature1.get(), temperature2.get(), temperature3.get(),
                vvTopStatus.get(), vvBottomStatus.get(),
                n2oFillValveStatus.get(), n2FillValveStatus.get(),
                vvTopHeatingStatus.get(), vvBottomHeatingStatus.get(),
                missionStatus.get(), batteryVoltage.get(), batteryCurrent.get(),
                latitude.get(), longitude.get(), altitude.get(), velocity.get(),
                thrust.get(), rssi.get(), countdownSeconds.get()
        );
    }

    /**
     * NOWE: Zwraca protobuf message z aktualnych danych
     */
    public TelemetryMessage getCurrentProtobufSnapshot() {
        return TelemetryMessage.newBuilder()
                .setTimestamp((int) (System.currentTimeMillis() / 1000))
                .setSequenceId(sequenceId.get())
                .setPressure1(pressure1.get())
                .setPressure2(pressure2.get())
                .setPressure3(pressure3.get())
                .setPressure4(pressure4.get())
                .setPressure5(pressure5.get())
                .setPressure6(pressure6.get())
                .setTemperature1(temperature1.get())
                .setTemperature2(temperature2.get())
                .setTemperature3(temperature3.get())
                .setVvTopStatus(internalVvTopStatus)
                .setVvBottomStatus(internalVvBottomStatus)
                .setN2OFillValveStatus(internalN2oFillValveStatus)
                .setN2FillValveStatus(internalN2FillValveStatus)
                .setVvTopHeatingStatus(internalVvTopHeatingStatus)
                .setVvBottomHeatingStatus(internalVvBottomHeatingStatus)
                .setMissionStatus(internalMissionStatus)
                .setBatteryVoltage(batteryVoltage.get())
                .setBatteryCurrent(batteryCurrent.get())
                .setSystemHealth(systemHealth.get())
                .setLatitude(latitude.get())
                .setLongitude(longitude.get())
                .setAltitude(altitude.get())
                .setVelocity(velocity.get())
                .setThrust(thrust.get())
                .setRssi(rssi.get())
                .setCountdownSeconds(countdownSeconds.get())
                .build();
    }

    // Property getters dla UI binding - NIEZMIENIONE
    public FloatProperty pressure1Property() { return pressure1; }
    public FloatProperty pressure2Property() { return pressure2; }
    public FloatProperty pressure3Property() { return pressure3; }
    public FloatProperty pressure4Property() { return pressure4; }
    public FloatProperty pressure5Property() { return pressure5; }
    public FloatProperty pressure6Property() { return pressure6; }

    public FloatProperty temperature1Property() { return temperature1; }
    public FloatProperty temperature2Property() { return temperature2; }
    public FloatProperty temperature3Property() { return temperature3; }

    public StringProperty vvTopStatusProperty() { return vvTopStatus; }
    public StringProperty vvBottomStatusProperty() { return vvBottomStatus; }
    public StringProperty n2oFillValveStatusProperty() { return n2oFillValveStatus; }
    public StringProperty n2FillValveStatusProperty() { return n2FillValveStatus; }

    public StringProperty vvTopHeatingStatusProperty() { return vvTopHeatingStatus; }
    public StringProperty vvBottomHeatingStatusProperty() { return vvBottomHeatingStatus; }

    public StringProperty missionStatusProperty() { return missionStatus; }

    public FloatProperty batteryVoltageProperty() { return batteryVoltage; }
    public FloatProperty batteryCurrentProperty() { return batteryCurrent; }
    public IntegerProperty systemHealthProperty() { return systemHealth; }

    public FloatProperty latitudeProperty() { return latitude; }
    public FloatProperty longitudeProperty() { return longitude; }
    public FloatProperty altitudeProperty() { return altitude; }
    public FloatProperty velocityProperty() { return velocity; }

    public FloatProperty thrustProperty() { return thrust; }
    public IntegerProperty rssiProperty() { return rssi; }
    public IntegerProperty countdownSecondsProperty() { return countdownSeconds; }

    public BooleanProperty systemOnlineProperty() { return systemOnline; }
    public IntegerProperty sequenceIdProperty() { return sequenceId; }

    // Value getters - NIEZMIENIONE
    public float getPressure1() { return pressure1.get(); }
    public float getPressure2() { return pressure2.get(); }
    public float getPressure3() { return pressure3.get(); }
    public float getPressure4() { return pressure4.get(); }
    public float getPressure5() { return pressure5.get(); }
    public float getPressure6() { return pressure6.get(); }

    public float getTemperature1() { return temperature1.get(); }
    public float getTemperature2() { return temperature2.get(); }
    public float getTemperature3() { return temperature3.get(); }

    public String getVvTopStatus() { return vvTopStatus.get(); }
    public String getVvBottomStatus() { return vvBottomStatus.get(); }
    public String getN2oFillValveStatus() { return n2oFillValveStatus.get(); }
    public String getN2FillValveStatus() { return n2FillValveStatus.get(); }

    public String getVvTopHeatingStatus() { return vvTopHeatingStatus.get(); }
    public String getVvBottomHeatingStatus() { return vvBottomHeatingStatus.get(); }

    public String getMissionStatus() { return missionStatus.get(); }
    public float getBatteryVoltage() { return batteryVoltage.get(); }
    public float getBatteryCurrent() { return batteryCurrent.get(); }
    public int getSystemHealth() { return systemHealth.get(); }

    public float getLatitude() { return latitude.get(); }
    public float getLongitude() { return longitude.get(); }
    public float getAltitude() { return altitude.get(); }
    public float getVelocity() { return velocity.get(); }

    public float getThrust() { return thrust.get(); }
    public int getRssi() { return rssi.get(); }
    public int getCountdownSeconds() { return countdownSeconds.get(); }

    public boolean isSystemOnline() { return systemOnline.get(); }
    public long getLastUpdateTime() { return lastUpdateTime.get(); }
    public int getSequenceId() { return sequenceId.get(); }
}