package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.TargetCpu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** An explicit allowlist. No directory scanning, feature inheritance or signature patterns. */
record FragmentOverrides(Map<String, Entry> entries) {
    record Entry(Path path, AsmFragmentTemplate template) {}

    static FragmentOverrides load(Path base, String platform, TargetCpu cpu) {
        if (base == null || platform == null || platform.isBlank()) return new FragmentOverrides(Map.of());
        Path file = base.resolve("overrides.txt");
        if (Files.notExists(file)) return new FragmentOverrides(Map.of());
        int line = 0;
        try {
            Path root = base.toRealPath();
            if (!file.toRealPath().startsWith(root)) throw new IOException("Manifest outside fragment directory");
            Map<String, Entry> entries = new LinkedHashMap<>();
            for (String raw : Files.readAllLines(file)) {
                line++;
                String row = raw.strip();
                if (row.isEmpty() || row.startsWith("#")) continue;
                String[] fields = row.split("\\s+");
                if (fields.length != 3 || !fields[2].matches("[a-z0-9-]+/[A-Za-z0-9_()=]+\\.asm"))
                    throw new IOException("Expected platform cpu feature/signature.asm");
                if (!fields[0].equals(platform)) continue;
                if (Arrays.stream(TargetCpu.values()).noneMatch(c -> c.getName().equals(fields[1])))
                    throw new IOException("Unknown CPU " + fields[1]);
                if (!fields[1].equals(cpu.getName())) continue;
                String[] parts = fields[2].split("/");
                if (cpu.getFeatures().stream().noneMatch(f -> f.getName().equals(parts[0])))
                    throw new IOException("Unsupported feature " + parts[0] + " on " + fields[1]);
                String signature = parts[1].substring(0, parts[1].length() - 4);
                if (signature.toLowerCase(Locale.ROOT).endsWith("_temp") || entries.containsKey(signature))
                    throw new IOException("Temporary or duplicate override " + signature);
                Path path = root.resolve(fields[2]);
                if (!path.toRealPath().equals(path)) throw new IOException("Redirected override " + path);
                String body = AsmFragmentTemplateSynthesizer.fixNewlines(Files.readString(path));
                if (body.isBlank()) throw new IOException("Empty override " + path);
                AsmFragmentTemplate template = new AsmFragmentTemplate(signature, body, cpu);
                template.getClobber(); // Validate the selected file against this target before use.
                entries.put(signature, new Entry(path, template));
            }
            return new FragmentOverrides(Map.copyOf(entries));
        } catch (IOException | RuntimeException e) {
            throw new CompileError("Invalid fragment override at " + file + " line " + line + " (" + e.getMessage() + ")", e);
        }
    }
}
