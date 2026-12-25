package kickc.fragment.synthesis.graph;

import org.junit.jupiter.api.Test;

import javax.json.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** The ordinary test lifecycle refreshes the local guide. CI verifies the committed copy. */
class TestFragmentDesign {
    private static final Path DESIGN = Path.of("../design");
    private static final Path GUIDE = DESIGN.resolve("fragment-generator.html");

    @Test
    void generateGuide() throws IOException {
        String html = FragmentDesign.render(DESIGN.resolve("src"));
        checkLinks(html);
        String existing = Files.exists(GUIDE) ? Files.readString(GUIDE).replace("\r\n", "\n") : "";
        if (existing.equals(html)) return;
        String action = System.getProperty("kickc.design", System.getenv("CI") == null ? "update" : "check");
        if (!action.equals("update"))
            fail(GUIDE + " is stale. Run mvn -pl :KickC-Compiler -am \"-Dsurefire.failIfNoSpecifiedTests=false\" -Dtest=TestFragmentDesign \"-Dkickc.design=update\" test and commit the regenerated file.");
        Files.writeString(GUIDE, html);
    }

    private static void checkLinks(String html) {
        var ids = new HashSet<String>();
        var id = Pattern.compile(" id=\"([^\"]+)\"").matcher(html);
        while (id.find()) assertTrue(ids.add(id.group(1)), "Duplicate guide ID " + id.group(1));
        var links = Pattern.compile(" href=\"([^\"]+)\"").matcher(html);
        while (links.find()) {
            String link = links.group(1);
            if (link.startsWith("#")) assertTrue(ids.contains(link.substring(1)), "Missing guide anchor " + link);
            else if (!link.contains("://")) assertTrue(Files.exists(DESIGN.resolve(link)), "Missing guide link " + link);
        }
    }

    @Test
    void walkthroughShowsWhyTheFirstCompletePathCanLose() {
        var example = FragmentWalkthrough.example();
        assertEquals(example, FragmentWalkthrough.example());
        assertEquals("BYTE_ASSIGN", example.getString("kind"));
        assertEquals(example.getString("input"), example.getString("target"));
        var free = example.getJsonObject("free");
        var protectedA = example.getJsonObject("protected");
        checkSearch(free, "tya\ntax", 2, 4);
        checkSearch(protectedA, "sty {s1}\nldx {s1}", 4, 6);
        assertTrue(protectedA.getJsonArray("events").getValuesAs(JsonObject.class).stream()
                .filter(e -> e.containsKey("edge")).map(e -> e.getJsonObject("edge"))
                .anyMatch(edge -> edge.getString("rule").equals("register.scratch")
                        && edge.getString("asm").equalsIgnoreCase(protectedA.getString("assembly"))));
        var entries = free.getJsonArray("entries");
        var events = free.getJsonArray("events").getValuesAs(JsonObject.class);
        var firstGoal = events.stream().filter(e -> e.getString("action").equals("QUEUE")
                && entries.getJsonObject(e.getInt("id")).getBoolean("goal")).findFirst().orElseThrow();
        var queue = firstGoal.getJsonArray("queue");
        assertTrue(queue.size() > 1);
        assertFalse(entries.getJsonObject(queue.getInt(0)).getBoolean("goal"));
        assertTrue(entries.getJsonObject(firstGoal.getInt("id")).getInt("g") > free.getInt("bytes"));
        assertTrue(protectedA.getJsonArray("events").getValuesAs(JsonObject.class).stream().anyMatch(e ->
                e.getString("action").equals("POLICY") && e.getJsonObject("edge").getString("asm").equalsIgnoreCase("tya")));
    }

    private static void checkSearch(JsonObject run, String body, int bytes, int cycles) {
        var events = run.getJsonArray("events").getValuesAs(JsonObject.class);
        var entries = run.getJsonArray("entries");
        assertEquals(run.getInt("evaluated"), events.stream().filter(e -> e.containsKey("edge")).count());
        assertEquals(run.getInt("expanded"), events.stream().filter(e -> e.getString("action").equals("EXPAND")).count());
        assertEquals(run.getInt("accepted") + 1, entries.size());
        var last = events.get(events.size() - 1);
        assertEquals("GOAL", last.getString("action"));
        var winner = entries.getJsonObject(last.getInt("id"));
        assertTrue(winner.getBoolean("goal"));
        assertEquals(bytes, winner.getInt("g"));
        assertEquals(cycles, winner.getInt("cycles"));
        assertEquals(body, run.getString("assembly").toLowerCase(java.util.Locale.ROOT));
    }

    @Test
    void instructionLookupPreservesNativeWidthsAndPrefixes() {
        var lookup = InstructionReference.lookup();
        assertTrue(lookup.contains("lda=B1/2/"));
        assertTrue(lookup.contains("ldq=4242EAB2/5/"));
        assertEquals(lookup, InstructionReference.lookup());
    }
}
