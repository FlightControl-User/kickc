package kickc.ide.compiler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.json.Json;
import javax.json.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TestMachineFile {
    @TempDir Path temp;
    private Path root, sdk;
    private final JsonObject base = Json.createObjectBuilder()
            .add("cpu", "MOS6502").add("link", "common.ld").add("extension", "prg")
            .add("custom", Json.createObjectBuilder().add("keep", true)).build();

    @BeforeEach
    void setup() throws IOException {
        root = Files.createDirectory(temp.resolve("my project"));
        sdk = Files.createDirectories(temp.resolve("sdk/target"));
        Files.writeString(sdk.resolve("example.tgt"), base.toString());
        Files.writeString(sdk.resolve("common.ld"), "// SDK linker script");
    }

    private MachineFile open() throws IOException { return MachineFile.load(root, sdk, "example"); }

    @Test
    void savesLocalOverrideAndRespectsCompilerSearchOrder() throws IOException {
        MachineFile initial = open();
        assertEquals(sdk.resolve("example.tgt"), initial.source());
        assertEquals(root.resolve("target/example.tgt"), initial.destination());
        assertFalse(Files.exists(initial.destination().getParent()));
        var edited = Json.createObjectBuilder(initial.values())
                .add("cpu", "WDC65C02").add("start_address", "$080d")
                .add("zp_reserve", Json.createArrayBuilder().add(0).add("0x10..$ff"))
                .add("defines", Json.createObjectBuilder().add("PLATFORM", 1)).build();
        initial.save(edited);
        assertEquals(base.toString(), Files.readString(initial.source()));
        assertEquals(edited, open().values());
        assertEquals(initial.destination(), open().source());
        assertTrue(Files.readAllLines(initial.destination()).size() > 1);

        Path direct = Files.writeString(root.resolve("example.tgt"), base.toString());
        Files.createFile(root.resolve("target/local.ld"));
        MachineFile preferred = open();
        assertEquals(direct, preferred.source());
        assertEquals(direct, preferred.destination());
        preferred.save(Json.createObjectBuilder(preferred.values()).add("link", "local.ld").build());
        assertEquals("local.ld", open().values().getString("link"));
        assertTrue(open().values().getJsonObject("custom").getBoolean("keep"));
        assertEquals(edited, MachineFile.read(initial.destination()));
    }

    @Test
    void rejectsExternalEditsAndNewOverrides() throws IOException {
        var sdkCopy = open();
        Path added = Files.writeString(root.resolve("example.tgt"), base.toString());
        assertThrows(IOException.class, () -> sdkCopy.save(base));
        assertFalse(Files.exists(sdkCopy.destination()));
        var local = open();
        Files.writeString(added, "external change");
        assertThrows(IOException.class, () -> local.save(base));
        assertEquals("external change", Files.readString(added));
        assertThrows(IOException.class, this::open);
    }

    @Test
    void protectsSdkAndRejectsDirectoryTraversal() throws IOException {
        assertThrows(IOException.class, () -> MachineFile.load(root, sdk, "../sdk/target/example"));
        var sdkProject = MachineFile.load(sdk.getParent(), sdk, "example");
        assertThrows(IOException.class, () -> sdkProject.save(base));
        assertEquals(base.toString(), Files.readString(sdk.resolve("example.tgt")));
    }

    @Test
    void invalidPropertiesCannotReplaceATarget() throws IOException {
        var machine = open();
        for (var invalid : new JsonObject[]{
                Json.createObjectBuilder(base).add("cpu", "other").build(),
                Json.createObjectBuilder(base).add("extension", "../prg").build(),
                Json.createObjectBuilder(base).add("link", "absent.ld").build(),
                Json.createObjectBuilder(base).add("start_address", "0x10000").build(),
                Json.createObjectBuilder(base).add("zp_reserve", Json.createArrayBuilder().add("5..4")).build(),
                Json.createObjectBuilder(base).add("zp_reserve", Json.createArrayBuilder().add(256)).build(),
                Json.createObjectBuilder(base).add("defines", Json.createObjectBuilder().add("bad name", 1)).build(),
                Json.createObjectBuilder(base).add("encoding", "unknown").build()
        }) {
            assertThrows(IOException.class, () -> machine.save(invalid), invalid.toString());
        }
        assertFalse(Files.exists(machine.destination()));
        assertEquals(base.toString(), Files.readString(machine.source()));
    }
}
