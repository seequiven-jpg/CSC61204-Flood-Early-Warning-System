package com.group.floodwarning.WaterLevel;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import javax.net.ssl.HttpsURLConnection;

// Download station readings
final class WaterLevelDataFetcher {
    private static final String URL = "https://publicinfobanjir.water.gov.my/index.php/aras-air-data-cognos/";

    private WaterLevelDataFetcher() {}

    static Map<String, List<String>> load(String state) throws IOException {
        // Request all stations for the selected state
        String url = URL + "?state=" + state + "&district=ALL&station=ALL";
        var connection = (HttpsURLConnection) URI.create(url).toURL().openConnection();
        // Set time limits for connecting and reading the response
        connection.setConnectTimeout(8_000);
        connection.setReadTimeout(12_000);
        connection.setRequestProperty("User-Agent", "KlFloodIndicator/1.0");
        connection.setRequestProperty("Accept", "text/html");
        // Read the HTML as UTF-8 and pass it to the table parser
        try (var body = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
            return WaterLevelTableParser.parse(body);
        } finally {
            connection.disconnect();
        }
    }
}
