package dk.camelot64.kickc.fragment.synthesis.graph;

import org.junit.jupiter.api.Test;

import javax.json.Json;
import javax.json.JsonObject;
import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

class TestFragmentDesignServer {
    @Test
    void truncatedTracePreservesTheWinningPathBeyondTheRecordedEvents() {
        var full = FragmentWalkthrough.solve("vbuxx=vbuyy", "MOS6502", "SIZE").getJsonObject("run");
        var cut = FragmentWalkthrough.solve("vbuxx=vbuyy", "MOS6502", "SIZE", 2).getJsonObject("run");
        assertFalse(full.containsKey("winnerPath"));
        assertTrue(cut.getBoolean("truncated"));
        assertEquals(2, cut.getJsonArray("events").size());
        assertEquals(1, cut.getJsonArray("entries").size());
        assertEquals(full.getString("assembly"), cut.getString("assembly"));

        var path = cut.getJsonArray("winnerPath").getValuesAs(JsonObject.class);
        assertEquals(3, path.size());
        assertFalse(path.get(0).containsKey("edge"));
        assertEquals("tya", path.get(1).getJsonObject("edge").getString("asm"));
        assertEquals("tax", path.get(2).getJsonObject("edge").getString("asm"));
        var events = full.getJsonArray("events");
        int id = events.getJsonObject(events.size() - 1).getInt("id");
        for (int i = path.size() - 1; i >= 0; i--) {
            var actual = path.get(i);
            assertEquals(id, actual.getInt("id"));
            var expected = full.getJsonArray("entries").getJsonObject(id);
            for (String field : new String[]{"parent", "g", "h", "cycles", "goal"})
                assertEquals(expected.get(field), actual.get(field), field);
            id = actual.getInt("parent");
        }
        assertEquals(-1, id);
    }

    @Test
    void liveWalkthroughDistinguishesSearchFromDirectOrEmptyTemplates() {
        var branch = FragmentWalkthrough.solve("vbuz1_eq_vbuc1_then_la1", "WDC65C02", "SPEED");
        var search = branch.getJsonObject("run");
        assertEquals("SOLVED", search.getString("status"));
        assertTrue(search.getString("assembly").contains("{la1}"));
        var entries = search.getJsonArray("entries").getValuesAs(JsonObject.class);
        assertFalse(entries.isEmpty());
        assertTrue(entries.stream().allMatch(entry -> entry.getInt("h") == 0));

        var call = FragmentWalkthrough.solve("call_vprc1", "MOS6502", "SIZE").getJsonObject("run");
        assertEquals("DIRECT", call.getString("status"));
        assertEquals("jsr {c1}", call.getString("assembly"));
        assertFalse(call.containsKey("events"));
        var noop = FragmentWalkthrough.solve("vbuaa=vbuaa", "MOS6502", "SIZE").getJsonObject("run");
        assertEquals("SOLVED", noop.getString("status"));
        assertEquals("", noop.getString("assembly"));
        assertTrue(noop.getJsonArray("events").isEmpty());

        for (String invalid : new String[]{"vbuxx=vbuyy@", "vbuxx=vbuyy_vbuaa", "_stackpullpadding_256"})
            assertThrows(IllegalArgumentException.class, () -> FragmentWalkthrough.solve(invalid, "MOS6502", "SIZE"));
    }

    @Test
    void servesTheGuideAndSolvesOnlyLocalJsonRequests() throws Exception {
        var server = FragmentDesignServer.start(0);
        try {
            var client = HttpClient.newHttpClient();
            var base = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
            var page = send(client, HttpRequest.newBuilder(base.resolve("/")));
            assertEquals(200, page.statusCode());
            assertTrue(page.body().contains("id=\"walkthrough\""));
            assertEquals(404, send(client, HttpRequest.newBuilder(base.resolve("/pom.xml"))).statusCode());
            var api = base.resolve("/solve");
            String copy = "{\"signature\":\"vbuxx=vbuyy\"}";
            var response = send(client, post(api, copy).header("Origin", base.toString()));
            assertEquals(200, response.statusCode(), response::body);
            assertEquals("tya\ntax", json(response).getJsonObject("run").getString("assembly"));
            assertEquals(403, send(client, post(api, copy).header("Origin", "https://example.org")).statusCode());
            assertEquals(413, send(client, post(api, " ".repeat(8193))).statusCode());
            for (String invalid : new String[]{"{", "{}", "{\"signature\":42}", "{\"signature\":\"=\"}"}) {
                var failure = send(client, post(api, invalid));
                assertEquals(400, failure.statusCode(), invalid);
                assertFalse(json(failure).getString("error").isBlank());
            }
        } finally {
            server.stop(0);
        }
    }

    private static HttpRequest.Builder post(URI uri, String body) {
        return HttpRequest.newBuilder(uri).header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(body));
    }

    private static HttpResponse<String> send(HttpClient client, HttpRequest.Builder request)
            throws IOException, InterruptedException {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static JsonObject json(HttpResponse<String> response) {
        try (var reader = Json.createReader(new StringReader(response.body()))) {
            return reader.readObject();
        }
    }
}
