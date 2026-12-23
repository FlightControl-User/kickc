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
                if (fields.length != 3 || !fields[2].matches("(?:[a-z0-9_-]+/)?[a-z0-9-]+/[A-Za-z0-9_()=]+\\.asm"))
                    throw new IOException("Expected platform cpu [platform/]feature/signature.asm");
                if (!fields[0].equals(platform)) continue;
                if (Arrays.stream(TargetCpu.values()).noneMatch(c -> c.getName().equals(fields[1])))
                    throw new IOException("Unknown CPU " + fields[1]);
                if (!fields[1].equals(cpu.getName())) continue;
                String[] parts = fields[2].split("/");
                if (parts.length == 3 && !parts[0].equals(platform))
                    throw new IOException("Wrong platform directory " + parts[0] + " for " + platform);
                String feature = parts[parts.length - 2];
                if (cpu.getFeatures().stream().noneMatch(f -> f.getName().equals(feature)))
                    throw new IOException("Unsupported feature " + feature + " on " + fields[1]);
                String filename = parts[parts.length - 1];
                String signature = filename.substring(0, filename.length() - 4);
                if (signature.toLowerCase(Locale.ROOT).endsWith("_temp") || entries.containsKey(signature))
                    throw new IOException("Temporary or duplicate override " + signature);
                Path path = root.resolve(fields[2]);
                if (!path.toRealPath().equals(path)) throw new IOException("Redirected override " + path);
                String body = AsmFragmentTemplateSynthesizer.fixNewlines(Files.readString(path));
                // ROM handlers may already have saved the entire frame.
                if (body.isBlank() && !(signature.startsWith("isr_") && signature.endsWith("_entry")))
                    throw new IOException("Empty override " + path);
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
