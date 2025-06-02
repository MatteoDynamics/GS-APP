package pl.pwr.groundstation.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.util.Duration;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.ResourceBundle;

@Component
public class LaunchController implements Initializable {

    // ─────────────── 1. POLE DLA GPS (zmienne, które będziemy aktualizować z zewnątrz) ───────────────
    private volatile double groundStationLat = 52.2297;
    private volatile double groundStationLng = 21.0122;
    private volatile double rocketLat        = 52.2397;
    private volatile double rocketLng        = 21.0122;

    // ─────────────── 2. WEBVIEW DO MAPY ───────────────
    @FXML private WebView mapView;        // fx:id="mapView" w FXML

    // ─────────────── 3. COUNTDOWN UI ───────────────
    @FXML private TextField countdownDurationFieldHours;
    @FXML private TextField countdownDurationFieldMinutes;
    @FXML private TextField countdownDurationFieldSeconds;
    @FXML private Label     countdownLabel;
    @FXML private Button    armButton;
    @FXML private Button    launchButton;
    @FXML private Button    abortButton;
    @FXML private Label     launchStatusLabel;

    // ─────────────── 4. “Engine Thrust” CHART ───────────────
    @FXML private LineChart<Number, Number> thrustChart;
    @FXML private NumberAxis    thrustChartXAxis;
    @FXML private NumberAxis    thrustChartYAxis;
    @FXML private Label         thrustChartYLabel;
    @FXML private Label         thrustChartTimeLabel;

    private XYChart.Series<Number, Number> thrustSeries = new XYChart.Series<>();
    private Timeline                       thrustTimeline;
    private int                            thrustTimeCounter = 0;

    // ─────────────── 5. HARMONOGRAM AKTUALIZACJI MARKERÓW ───────────────
    private Timeline markerUpdateTimeline;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // 1) Załaduj mapę Leaflet/OSM do WebView (z globalnymi markerami)
        loadOpenStreetMap();

        // 2) Uruchom Timeline, który co sekundę aktualizuje pozycje markerów
        startMarkerUpdater();

        // 3) Inicjalizacja countdownLabel
        countdownLabel.setText("00:00:00");

        // 4) Inicjalizacja wykresu thrust
        thrustChart.getData().add(thrustSeries);
        thrustChartXAxis.setAutoRanging(false);
        thrustChartYAxis.setAutoRanging(true);
        installRelativeTickFormatter(thrustChartXAxis);
        thrustChartXAxis.setLowerBound(0);
        thrustChartXAxis.setUpperBound(60);
        installHoverListener(thrustChart, thrustSeries, thrustChartXAxis, thrustChartYLabel);
        startThrustChartUpdates();
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // METODA: loadOpenStreetMap()
    //   Ładuje w WebView prostą stronę Leaflet, definiuje window.gsMarker i window.rocketMarker
    //   oraz funkcję updateMarkerPositions(…) do późniejszej komunikacji z Javą.
    // ─────────────────────────────────────────────────────────────────────────────
    private void loadOpenStreetMap() {
        WebEngine engine = mapView.getEngine();

        String html =
                "<!DOCTYPE html>\n" +
                        "<html>\n" +
                        "<head>\n" +
                        "  <meta charset=\"utf-8\" />\n" +
                        "  <title>OSM Map with Updatable Markers</title>\n" +
                        "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
                        "  <!-- Leaflet CSS -->\n" +
                        "  <link rel=\"stylesheet\" href=\"https://cdn.jsdelivr.net/npm/leaflet@1.7.1/dist/leaflet.css\" />\n" +
                        "  <style>\n" +
                        "    html, body, #map { height: 100%; margin: 0; padding: 0; }\n" +
                        "  </style>\n" +
                        "</head>\n" +
                        "<body>\n" +
                        "  <div id=\"map\"></div>\n" +
                        "\n" +
                        "  <!-- Leaflet JS -->\n" +
                        "  <script src=\"https://cdn.jsdelivr.net/npm/leaflet@1.7.1/dist/leaflet.js\"></script>\n" +
                        "  <script>\n" +
                        "    // Inicjalizuj mapę, środek między punktami\n" +
                        "    var map = L.map('map').setView([52.2347, 21.0122], 13);\n" +
                        "\n" +
                        "    // Warstwa OSM\n" +
                        "    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {\n" +
                        "      maxZoom: 19,\n" +
                        "      attribution: '&copy; OpenStreetMap contributors'\n" +
                        "    }).addTo(map);\n" +
                        "\n" +
                        "    // Blue marker (Ground Station)\n" +
                        "    window.gsMarker = L.marker([52.2297, 21.0122])\n" +
                        "      .addTo(map)\n" +
                        "      .bindTooltip('Ground Station', {\n" +
                        "        permanent: true,\n" +
                        "        direction: 'right',\n" +
                        "        offset: [8, 0],\n" +
                        "        className: 'marker-label'\n" +
                        "      }).openTooltip();\n" +
                        "\n" +
                        "    // Definicja czerwonej ikony (Rocket)\n" +
                        "    var redIcon = L.icon({\n" +
                        "      iconUrl: 'https://raw.githubusercontent.com/pointhi/leaflet-color-markers/master/img/marker-icon-red.png',\n" +
                        "      shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-shadow.png',\n" +
                        "      iconSize:     [25, 41],\n" +
                        "      iconAnchor:   [12, 41],\n" +
                        "      popupAnchor:  [1, -34],\n" +
                        "      shadowSize:   [41, 41]\n" +
                        "    });\n" +
                        "\n" +
                        "    window.rocketMarker = L.marker([52.2397, 21.0122], { icon: redIcon })\n" +
                        "      .addTo(map)\n" +
                        "      .bindTooltip('Rocket', {\n" +
                        "        permanent: true,\n" +
                        "        direction: 'right',\n" +
                        "        offset: [8, 0],\n" +
                        "        className: 'marker-label'\n" +
                        "      }).openTooltip();\n" +
                        "\n" +
                        "    // Funkcja aktualizująca pozycje markerów\n" +
                        "    function updateMarkerPositions(gsLat, gsLng, rLat, rLng) {\n" +
                        "      if (window.gsMarker) {\n" +
                        "        window.gsMarker.setLatLng([gsLat, gsLng]);\n" +
                        "      }\n" +
                        "      if (window.rocketMarker) {\n" +
                        "        window.rocketMarker.setLatLng([rLat, rLng]);\n" +
                        "      }\n" +
                        "    }\n" +
                        "  </script>\n" +
                        "</body>\n" +
                        "</html>";

        engine.loadContent(html);
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // METODA: startMarkerUpdater()
    //   Tworzy Timeline, który co sekundę pobiera bieżące pola GPS z Javy
    //   i wywołuje updateMarkerPositions(...) w warstwie JS.
    // ─────────────────────────────────────────────────────────────────────────────
    private void startMarkerUpdater() {
        WebEngine engine = mapView.getEngine();

        markerUpdateTimeline = new Timeline(
                new KeyFrame(Duration.seconds(1), e -> {
                    double gsLat = groundStationLat;
                    double gsLng = groundStationLng;
                    double rLat  = rocketLat;
                    double rLng  = rocketLng;

                    // Wywołaj JS-ową funkcję updateMarkerPositions
                    String script = String.format(
                            "updateMarkerPositions(%f, %f, %f, %f);",
                            gsLat, gsLng, rLat, rLng
                    );
                    engine.executeScript(script);
                })
        );
        markerUpdateTimeline.setCycleCount(Timeline.INDEFINITE);
        markerUpdateTimeline.play();
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // METODA: onSendCmdSoftDisarm()
    //   Logika “Send” w widoku countdown (pozostawiona tak jak było)
    // ─────────────────────────────────────────────────────────────────────────────
    @FXML
    private void onSendCmdSoftDisarm() {
        int hours   = parseIntOrZero(countdownDurationFieldHours.getText());
        int minutes = parseIntOrZero(countdownDurationFieldMinutes.getText());
        int seconds = parseIntOrZero(countdownDurationFieldSeconds.getText());

        int totalSeconds = hours * 3600 + minutes * 60 + seconds;
        if (totalSeconds <= 0) {
            countdownLabel.setText("00:00:00");
            return;
        }

        countdownLabel.setText(formatAsHms(totalSeconds));
        Timeline countdownTimeline = new Timeline(
                new KeyFrame(Duration.seconds(1), ev -> {
                    int remaining = parseLabelAsSeconds(countdownLabel.getText());
                    if (remaining <= 1) {
                        countdownLabel.setText("00:00:00");
                    } else {
                        countdownLabel.setText(formatAsHms(remaining - 1));
                    }
                })
        );
        countdownTimeline.setCycleCount(Timeline.INDEFINITE);
        countdownTimeline.play();
    }

    private int parseIntOrZero(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String formatAsHms(int totalSeconds) {
        int h = totalSeconds / 3600;
        int m = (totalSeconds % 3600) / 60;
        int s = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", h, m, s);
    }

    private int parseLabelAsSeconds(String labelText) {
        try {
            String[] parts = labelText.split(":");
            if (parts.length != 3) return 0;
            int h = Integer.parseInt(parts[0]);
            int m = Integer.parseInt(parts[1]);
            int s = Integer.parseInt(parts[2]);
            return h * 3600 + m * 60 + s;
        } catch (Exception e) {
            return 0;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // METODY DLA “Engine Thrust” CHART
    // ─────────────────────────────────────────────────────────────────────────────
    private void startThrustChartUpdates() {
        thrustTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, e -> addThrustDataPoint()),
                new KeyFrame(Duration.seconds(1))
        );
        thrustTimeline.setCycleCount(Timeline.INDEFINITE);
        thrustTimeline.play();
    }

    private void addThrustDataPoint() {
        thrustTimeCounter++;
        double thrustValue = 5.0 * thrustTimeCounter;

        appendToSeries(thrustSeries, thrustTimeCounter, thrustValue);
        updateXAxisRange(thrustChartXAxis);
        thrustChartTimeLabel.setText(formatSecondsAsHHMMSS(thrustTimeCounter));
    }

    private void appendToSeries(XYChart.Series<Number, Number> series, int x, double y) {
        ObservableList<XYChart.Data<Number, Number>> data = series.getData();
        data.add(new XYChart.Data<>(x, y));
        if (data.size() > 60) {
            data.remove(0);
        }
    }

    private void updateXAxisRange(NumberAxis xAxis) {
        if (thrustTimeCounter <= 60) {
            xAxis.setLowerBound(0);
            xAxis.setUpperBound(60);
        } else {
            xAxis.setLowerBound(thrustTimeCounter - 60);
            xAxis.setUpperBound(thrustTimeCounter);
        }
    }

    private void installRelativeTickFormatter(NumberAxis xAxis) {
        xAxis.setTickLabelFormatter(new javafx.util.StringConverter<Number>() {
            @Override
            public String toString(Number object) {
                int relative = object.intValue() - thrustTimeCounter;
                return Integer.toString(relative);
            }
            @Override
            public Number fromString(String string) {
                return null;
            }
        });
    }

    private void installHoverListener(
            LineChart<Number, Number> chart,
            XYChart.Series<Number, Number> series,
            NumberAxis xAxis,
            Label yLabel) {
        chart.lookup(".chart-plot-background").addEventHandler(
                MouseEvent.MOUSE_MOVED,
                event -> {
                    double sceneX = event.getSceneX();
                    double localX = xAxis.sceneToLocal(sceneX, 0).getX();
                    Number xValueNum = xAxis.getValueForDisplay(localX);
                    if (xValueNum == null) return;
                    double xValue = xValueNum.doubleValue();

                    double minDiff = Double.MAX_VALUE;
                    double nearestY = Double.NaN;
                    for (XYChart.Data<Number, Number> dataPoint : series.getData()) {
                        double dx = Math.abs(dataPoint.getXValue().doubleValue() - xValue);
                        if (dx < minDiff) {
                            minDiff = dx;
                            nearestY = dataPoint.getYValue().doubleValue();
                        }
                    }
                    if (!Double.isNaN(nearestY)) {
                        yLabel.setText(String.format("Y: %.2f", nearestY));
                    }
                }
        );
    }

    private String formatSecondsAsHHMMSS(int totalSeconds) {
        int hours   = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // PUBLICZNE GETTERY/SETTERY (opcjonalne) – jeśli chcesz zmieniać GPS z innej klasy
    // ─────────────────────────────────────────────────────────────────────────────
    public void setGroundStationCoordinates(double lat, double lng) {
        this.groundStationLat = lat;
        this.groundStationLng = lng;
    }
    public void setRocketCoordinates(double lat, double lng) {
        this.rocketLat = lat;
        this.rocketLng = lng;
    }
    public double getGroundStationLat() { return groundStationLat; }
    public double getGroundStationLng() { return groundStationLng; }
    public double getRocketLat() { return rocketLat; }
    public double getRocketLng() { return rocketLng; }
}
