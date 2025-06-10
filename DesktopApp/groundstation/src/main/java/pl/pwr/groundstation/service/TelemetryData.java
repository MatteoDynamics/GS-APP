package pl.pwr.groundstation.service;

import lombok.Getter;
import pl.pwr.groundstation.protobuff.GroundStationProto.*;

/**
 * Data class dla telemetrii - zgodna z protobuf
 */
public class TelemetryData {
    // Gettery i settery - AKTUALIZOWANE dla enum
    @Getter
    private int timestamp;
    private int sequenceId;

    // Pressure sensors (bar)
    private float pressure1, pressure2, pressure3, pressure4, pressure5, pressure6;

    // Temperature sensors (°C)
    private float temperature1, temperature2, temperature3;

    // Valve statuses - używamy enum z protobuf
    private ValveStatus vvTopStatus, vvBottomStatus, n2oFillValveStatus, n2FillValveStatus;

    // Heating statuses - używamy enum z protobuf
    private HeatingStatus vvTopHeatingStatus, vvBottomHeatingStatus;

    // Mission status - używamy enum z protobuf
    private MissionStatus missionStatus;

    // Battery and system health
    private float batteryVoltage, batteryCurrent;
    private int systemHealth;

    // GPS and altitude
    private float latitude, longitude, altitude, velocity;

    // Engine/thrust data
    private float thrust;

    // Communication signal strength
    private int rssi;

    // Countdown timer
    private int countdownSeconds;

    // Checksum
    private int checksum;

    // Konstruktor domyślny
    public TelemetryData() {
        this.timestamp = (int) (System.currentTimeMillis() / 1000);
        this.sequenceId = 0;
        this.vvTopStatus = ValveStatus.CLOSED;
        this.vvBottomStatus = ValveStatus.CLOSED;
        this.n2oFillValveStatus = ValveStatus.CLOSED;
        this.n2FillValveStatus = ValveStatus.CLOSED;
        this.vvTopHeatingStatus = HeatingStatus.OFF;
        this.vvBottomHeatingStatus = HeatingStatus.OFF;
        this.missionStatus = MissionStatus.STANDBY;
        this.batteryVoltage = 12.0f;
        this.batteryCurrent = 0.0f;
        this.systemHealth = 100;
        this.latitude = 52.2297f;
        this.longitude = 21.0122f;
        this.altitude = 0.0f;
        this.velocity = 0.0f;
        this.thrust = 0.0f;
        this.rssi = -50;
        this.countdownSeconds = 0;
    }

    // Konstruktor z wszystkimi parametrami (zachowuję Twój oryginalny dla compatibility)
    public TelemetryData(float pressure1, float pressure2, float pressure3,
                         float pressure4, float pressure5, float pressure6,
                         float temperature1, float temperature2, float temperature3,
                         String vvTopStatus, String vvBottomStatus,
                         String n2oFillValveStatus, String n2FillValveStatus,
                         String vvTopHeatingStatus, String vvBottomHeatingStatus,
                         String missionStatus, float batteryVoltage, float batteryCurrent,
                         float latitude, float longitude, float altitude, float velocity,
                         float thrust, int rssi, int countdownSeconds) {

        this.timestamp = (int) (System.currentTimeMillis() / 1000);
        this.sequenceId = 0;
        this.pressure1 = pressure1;
        this.pressure2 = pressure2;
        this.pressure3 = pressure3;
        this.pressure4 = pressure4;
        this.pressure5 = pressure5;
        this.pressure6 = pressure6;
        this.temperature1 = temperature1;
        this.temperature2 = temperature2;
        this.temperature3 = temperature3;

        // Konwersja String -> Enum z protobuf
        this.vvTopStatus = parseValveStatus(vvTopStatus);
        this.vvBottomStatus = parseValveStatus(vvBottomStatus);
        this.n2oFillValveStatus = parseValveStatus(n2oFillValveStatus);
        this.n2FillValveStatus = parseValveStatus(n2FillValveStatus);
        this.vvTopHeatingStatus = parseHeatingStatus(vvTopHeatingStatus);
        this.vvBottomHeatingStatus = parseHeatingStatus(vvBottomHeatingStatus);
        this.missionStatus = parseMissionStatus(missionStatus);

        this.batteryVoltage = batteryVoltage;
        this.batteryCurrent = batteryCurrent;
        this.latitude = latitude;
        this.longitude = longitude;
        this.altitude = altitude;
        this.velocity = velocity;
        this.thrust = thrust;
        this.rssi = rssi;
        this.countdownSeconds = countdownSeconds;
        this.systemHealth = 100; // Default
    }

    // Nowy konstruktor bezpośrednio z protobuf message
    public TelemetryData(TelemetryMessage protobufMessage) {
        this.timestamp = protobufMessage.getTimestamp();
        this.sequenceId = protobufMessage.getSequenceId();
        this.pressure1 = protobufMessage.getPressure1();
        this.pressure2 = protobufMessage.getPressure2();
        this.pressure3 = protobufMessage.getPressure3();
        this.pressure4 = protobufMessage.getPressure4();
        this.pressure5 = protobufMessage.getPressure5();
        this.pressure6 = protobufMessage.getPressure6();
        this.temperature1 = protobufMessage.getTemperature1();
        this.temperature2 = protobufMessage.getTemperature2();
        this.temperature3 = protobufMessage.getTemperature3();
        this.vvTopStatus = protobufMessage.getVvTopStatus();
        this.vvBottomStatus = protobufMessage.getVvBottomStatus();
        this.n2oFillValveStatus = protobufMessage.getN2OFillValveStatus();
        this.n2FillValveStatus = protobufMessage.getN2FillValveStatus();
        this.vvTopHeatingStatus = protobufMessage.getVvTopHeatingStatus();
        this.vvBottomHeatingStatus = protobufMessage.getVvBottomHeatingStatus();
        this.missionStatus = protobufMessage.getMissionStatus();
        this.batteryVoltage = protobufMessage.getBatteryVoltage();
        this.batteryCurrent = protobufMessage.getBatteryCurrent();
        this.systemHealth = protobufMessage.getSystemHealth();
        this.latitude = protobufMessage.getLatitude();
        this.longitude = protobufMessage.getLongitude();
        this.altitude = protobufMessage.getAltitude();
        this.velocity = protobufMessage.getVelocity();
        this.thrust = protobufMessage.getThrust();
        this.rssi = protobufMessage.getRssi();
        this.countdownSeconds = protobufMessage.getCountdownSeconds();
        this.checksum = protobufMessage.getChecksum();
    }

    // Utility methods dla konwersji String -> Enum
    private ValveStatus parseValveStatus(String status) {
        if (status == null) return ValveStatus.CLOSED;
        try {
            return ValveStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ValveStatus.CLOSED; // Default
        }
    }

    private HeatingStatus parseHeatingStatus(String status) {
        if (status == null) return HeatingStatus.OFF;
        try {
            return HeatingStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return HeatingStatus.OFF; // Default
        }
    }

    private MissionStatus parseMissionStatus(String status) {
        if (status == null) return MissionStatus.STANDBY;
        try {
            return MissionStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return MissionStatus.STANDBY; // Default
        }
    }

    // Konwersja do protobuf message
    public TelemetryMessage toProtobufMessage() {
        return TelemetryMessage.newBuilder()
                .setTimestamp(timestamp)
                .setSequenceId(sequenceId)
                .setPressure1(pressure1)
                .setPressure2(pressure2)
                .setPressure3(pressure3)
                .setPressure4(pressure4)
                .setPressure5(pressure5)
                .setPressure6(pressure6)
                .setTemperature1(temperature1)
                .setTemperature2(temperature2)
                .setTemperature3(temperature3)
                .setVvTopStatus(vvTopStatus)
                .setVvBottomStatus(vvBottomStatus)
                .setN2OFillValveStatus(n2oFillValveStatus)
                .setN2FillValveStatus(n2FillValveStatus)
                .setVvTopHeatingStatus(vvTopHeatingStatus)
                .setVvBottomHeatingStatus(vvBottomHeatingStatus)
                .setMissionStatus(missionStatus)
                .setBatteryVoltage(batteryVoltage)
                .setBatteryCurrent(batteryCurrent)
                .setSystemHealth(systemHealth)
                .setLatitude(latitude)
                .setLongitude(longitude)
                .setAltitude(altitude)
                .setVelocity(velocity)
                .setThrust(thrust)
                .setRssi(rssi)
                .setCountdownSeconds(countdownSeconds)
                .setChecksum(checksum)
                .build();
    }

    // GETTERY I SETTERY - KOMPLETNE

    public void setTimestamp(int timestamp) {
        this.timestamp = timestamp;
    }

    public int getSequenceId() {
        return sequenceId;
    }

    public void setSequenceId(int sequenceId) {
        this.sequenceId = sequenceId;
    }

    // Pressure getters/setters
    public float getPressure1() {
        return pressure1;
    }

    public void setPressure1(float pressure1) {
        this.pressure1 = pressure1;
    }

    public float getPressure2() {
        return pressure2;
    }

    public void setPressure2(float pressure2) {
        this.pressure2 = pressure2;
    }

    public float getPressure3() {
        return pressure3;
    }

    public void setPressure3(float pressure3) {
        this.pressure3 = pressure3;
    }

    public float getPressure4() {
        return pressure4;
    }

    public void setPressure4(float pressure4) {
        this.pressure4 = pressure4;
    }

    public float getPressure5() {
        return pressure5;
    }

    public void setPressure5(float pressure5) {
        this.pressure5 = pressure5;
    }

    public float getPressure6() {
        return pressure6;
    }

    public void setPressure6(float pressure6) {
        this.pressure6 = pressure6;
    }

    // Temperature getters/setters
    public float getTemperature1() {
        return temperature1;
    }

    public void setTemperature1(float temperature1) {
        this.temperature1 = temperature1;
    }

    public float getTemperature2() {
        return temperature2;
    }

    public void setTemperature2(float temperature2) {
        this.temperature2 = temperature2;
    }

    public float getTemperature3() {
        return temperature3;
    }

    public void setTemperature3(float temperature3) {
        this.temperature3 = temperature3;
    }

    // Valve status getters (enum) - NOWE
    public ValveStatus getVvTopStatus() {
        return vvTopStatus;
    }

    public ValveStatus getVvBottomStatus() {
        return vvBottomStatus;
    }

    public ValveStatus getN2oFillValveStatus() {
        return n2oFillValveStatus;
    }

    public ValveStatus getN2FillValveStatus() {
        return n2FillValveStatus;
    }

    // Heating status getters (enum) - NOWE
    public HeatingStatus getVvTopHeatingStatus() {
        return vvTopHeatingStatus;
    }

    public HeatingStatus getVvBottomHeatingStatus() {
        return vvBottomHeatingStatus;
    }

    // Mission status getter (enum) - NOWE
    public MissionStatus getMissionStatus() {
        return missionStatus;
    }

    // String getters dla backward compatibility - ZACHOWANE
    public String getVvTopStatusString() {
        return vvTopStatus != null ? vvTopStatus.name() : "CLOSED";
    }

    public String getVvBottomStatusString() {
        return vvBottomStatus != null ? vvBottomStatus.name() : "CLOSED";
    }

    public String getN2oFillValveStatusString() {
        return n2oFillValveStatus != null ? n2oFillValveStatus.name() : "CLOSED";
    }

    public String getN2FillValveStatusString() {
        return n2FillValveStatus != null ? n2FillValveStatus.name() : "CLOSED";
    }

    public String getVvTopHeatingStatusString() {
        return vvTopHeatingStatus != null ? vvTopHeatingStatus.name() : "OFF";
    }

    public String getVvBottomHeatingStatusString() {
        return vvBottomHeatingStatus != null ? vvBottomHeatingStatus.name() : "OFF";
    }

    public String getMissionStatusString() {
        return missionStatus != null ? missionStatus.name() : "STANDBY";
    }

    // Valve status setters
    public void setVvTopStatus(ValveStatus vvTopStatus) {
        this.vvTopStatus = vvTopStatus;
    }

    public void setVvBottomStatus(ValveStatus vvBottomStatus) {
        this.vvBottomStatus = vvBottomStatus;
    }

    public void setN2oFillValveStatus(ValveStatus n2oFillValveStatus) {
        this.n2oFillValveStatus = n2oFillValveStatus;
    }

    public void setN2FillValveStatus(ValveStatus n2FillValveStatus) {
        this.n2FillValveStatus = n2FillValveStatus;
    }

    // Heating status setters
    public void setVvTopHeatingStatus(HeatingStatus vvTopHeatingStatus) {
        this.vvTopHeatingStatus = vvTopHeatingStatus;
    }

    public void setVvBottomHeatingStatus(HeatingStatus vvBottomHeatingStatus) {
        this.vvBottomHeatingStatus = vvBottomHeatingStatus;
    }

    // Mission status setter
    public void setMissionStatus(MissionStatus missionStatus) {
        this.missionStatus = missionStatus;
    }

    // Battery getters/setters
    public float getBatteryVoltage() {
        return batteryVoltage;
    }

    public void setBatteryVoltage(float batteryVoltage) {
        this.batteryVoltage = batteryVoltage;
    }

    public float getBatteryCurrent() {
        return batteryCurrent;
    }

    public void setBatteryCurrent(float batteryCurrent) {
        this.batteryCurrent = batteryCurrent;
    }

    public int getSystemHealth() {
        return systemHealth;
    }

    public void setSystemHealth(int systemHealth) {
        this.systemHealth = systemHealth;
    }

    // GPS getters/setters
    public float getLatitude() {
        return latitude;
    }

    public void setLatitude(float latitude) {
        this.latitude = latitude;
    }

    public float getLongitude() {
        return longitude;
    }

    public void setLongitude(float longitude) {
        this.longitude = longitude;
    }

    public float getAltitude() {
        return altitude;
    }

    public void setAltitude(float altitude) {
        this.altitude = altitude;
    }

    public float getVelocity() {
        return velocity;
    }

    public void setVelocity(float velocity) {
        this.velocity = velocity;
    }

    // Engine getters/setters
    public float getThrust() {
        return thrust;
    }

    public void setThrust(float thrust) {
        this.thrust = thrust;
    }

    // Communication getters/setters
    public int getRssi() {
        return rssi;
    }

    public void setRssi(int rssi) {
        this.rssi = rssi;
    }

    // Countdown getters/setters
    public int getCountdownSeconds() {
        return countdownSeconds;
    }

    public void setCountdownSeconds(int countdownSeconds) {
        this.countdownSeconds = countdownSeconds;
    }

    // Checksum getters/setters
    public int getChecksum() {
        return checksum;
    }

    public void setChecksum(int checksum) {
        this.checksum = checksum;
    }
}

