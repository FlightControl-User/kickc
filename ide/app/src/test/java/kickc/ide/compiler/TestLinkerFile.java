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

class TestLinkerFile {
    @TempDir Path temp;
    private Path root, sdk;
    private static final String ORIGINAL = "// original\r\n.segment Code\r\n";
    private static final String EDIT = "// changed\n.segment Code\n";
    private final JsonObject base = Json.createObjectBuilder()
            .add("cpu", "MOS6502").add("link", "rt.ld").add("extension", "prg").build();

    @BeforeEach
    void setup() throws IOException {
        root = Files.createDirectory(temp.resolve("my project"));
        sdk = Files.createDirectories(temp.resolve("sdk/target"));
        Files.writeString(sdk.resolve("rt.tgt"), base.toString());
        Files.writeString(sdk.resolve("rtx.tgt"), base.toString());
        Files.writeString(sdk.resolve("rt.ld"), ORIGINAL);
    }

    private MachineFile open(String id) throws IOException { return MachineFile.load(root, sdk, id); }

    @Test
    void createsTargetSpecificSdkCopiesAndPreservesCrlf() throws IOException {
        var machine = open("rtx");
        var script = machine.linker("rt.ld");
        assertTrue(script.fromSdk());
        assertEquals("rt.ld", script.name());
        assertEquals("rtx.ld", script.projectName());
        assertEquals(root.resolve("target/rtx.ld"), script.destination());
        assertEquals(sdk.resolve("rt.ld"), script.source());
        assertEquals(ORIGINAL.replace("\r\n", "\n"), script.text());
        machine.save(base, script, EDIT);
        assertEquals("rtx.ld", open("rtx").values().getString("link"));
        assertEquals(EDIT.replace("\n", "\r\n"), Files.readString(script.destination()));
        assertEquals(ORIGINAL, Files.readString(script.source()));
        assertEquals(base, MachineFile.read(sdk.resolve("rtx.tgt")));
        assertEquals(sdk.resolve("rt.ld"), open("rt").linker("rt.ld").source());
    }

    @Test
    void avoidsShadowingOtherTargetsAndOccupiedNames() throws IOException {
        var machine = open("rt");
        var shared = machine.linker("rt.ld");
        assertEquals("rt-local.ld", shared.projectName());
        Path reserved = Files.writeString(root.resolve("rt-local.ld"), "// user content");
        assertThrows(IOException.class, () -> machine.save(base, shared, EDIT));
        assertEquals("rt-local-2.ld", machine.linker("rt.ld").projectName());
        assertEquals("// user content", Files.readString(reserved));

        Files.writeString(sdk.resolve("rtx.ld"), "// unrelated script");
        assertEquals("rtx-local.ld", open("rtx").linker("rt.ld").projectName());
    }

    @Test
    void unchangedScriptAndMachineDoNotCreateOverrides() throws IOException {
        var machine = open("rt");
        var script = machine.linker("rt.ld");
        machine.save(base, script, script.text());
        machine.save(base, null, null);
        assertFalse(Files.exists(root.resolve("target")));
        var settings = Json.createObjectBuilder(base).add("cpu", "MOS6502X").build();
        machine.save(settings, script, script.text());
        assertEquals(settings, open("rt").values());
        assertFalse(Files.exists(script.destination()));
    }

    @Test
    void editsProjectScriptInPlaceAndLeavesUnchangedTargetAlone() throws IOException {
        Path nested = Files.createDirectory(root.resolve("scripts")).resolve("main.ld");
        Files.writeString(nested, ORIGINAL);
        var settings = Json.createObjectBuilder(base).add("link", "scripts/main.ld").build();
        Path local = Files.writeString(root.resolve("rt.tgt"), settings.toString());
        var machine = open("rt");
        var script = machine.linker("scripts/main.ld");
        assertFalse(script.fromSdk());
        assertEquals(nested, script.destination());
        assertEquals("scripts/main.ld", script.projectName());
        machine.save(settings, script, EDIT);
        assertEquals(EDIT.replace("\n", "\r\n"), Files.readString(nested));
        assertEquals(settings.toString(), Files.readString(local));
    }

    @Test
    void protectsBothFilesOnValidationFailureAndStaleSnapshots() throws IOException {
        Path local = Files.writeString(root.resolve("rt.ld"), ORIGINAL);
        var machine = open("rt");
        var script = machine.linker("rt.ld");
        var invalid = Json.createObjectBuilder(base).add("cpu", "bad").build();
        assertThrows(IOException.class, () -> machine.save(invalid, script, EDIT));
        assertEquals(ORIGINAL, Files.readString(local));
        Files.writeString(local, "// external edits");
        var settings = Json.createObjectBuilder(base).add("cpu", "MOS6502X").build();
        assertThrows(IOException.class, () -> machine.save(settings, script, EDIT));
        assertEquals("// external edits", Files.readString(local));
        assertFalse(Files.exists(machine.destination()));

        var fresh = machine.linker("rt.ld");
        Files.writeString(root.resolve("rt.tgt"), base.toString());
        assertThrows(IOException.class, () -> machine.save(settings, fresh, EDIT));
        assertEquals("// external edits", Files.readString(local));
    }

    @Test
    void rollbackRestoresLocalScriptIfTargetCannotBeWritten() throws IOException {
        Path local = Files.writeString(root.resolve("rt.ld"), ORIGINAL);
        var machine = open("rt");
        var script = machine.linker("rt.ld");
        Files.createFile(root.resolve("target"));
        var settings = Json.createObjectBuilder(base).add("cpu", "MOS6502X").build();
        assertThrows(IOException.class, () -> machine.save(settings, script, EDIT));
        assertEquals(ORIGINAL, Files.readString(local));
        assertFalse(Files.exists(machine.destination()));
    }

    @Test
    void excludesExternalScriptsAndTraversalFromEditing() throws IOException {
        Path outside = Files.writeString(temp.resolve("outside.ld"), ORIGINAL);
        var machine = open("rt");
        assertThrows(IOException.class, () -> machine.linker("../outside.ld"));
        assertThrows(IOException.class, () -> machine.linker(outside.toString()));
        assertThrows(IOException.class, () -> machine.linker("rt.tgt"));
        assertEquals(ORIGINAL, Files.readString(outside));
    }
}
