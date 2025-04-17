package pl.pwr.groundstation.model;


import lombok.Data;
import java.time.LocalDateTime;


@Data
public class TemperatureData {
    private double value;
    private String unit = "°C";
    private LocalDateTime timestamp = LocalDateTime.now();

}
