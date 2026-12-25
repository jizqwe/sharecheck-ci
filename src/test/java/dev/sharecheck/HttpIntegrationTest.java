package dev.sharecheck;

import java.net.URI;
import java.net.http.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class HttpIntegrationTest {
    @Test public void routeAndSerialization() throws Exception {
        var server = App.create(0);
        server.start();
        try {
            var uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/split/25/2");
            var result = HttpClient.newHttpClient().send(HttpRequest.newBuilder(uri).build(),
                HttpResponse.BodyHandlers.ofString());
            assertEquals(200, result.statusCode());
            assertEquals("{\"total\":25,\"people\":2,\"shares\":[13,12]}", result.body());
        } finally {
            server.stop(0);
        }
    }
}
