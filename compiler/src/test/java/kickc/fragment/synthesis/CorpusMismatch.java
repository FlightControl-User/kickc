package kickc.fragment.synthesis;

import kickc.fragment.signature.AsmFragmentSignature;
import kickc.model.TargetCpu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** A row in the strict reproduction report. Keep directory and ID to distinguish repeated signatures. */
record CorpusMismatch(int index, String cpu, String directory, String signature, Path file) {
    enum Group { OPERANDS, ABI, EXTENDED }

    private Group group() {
        if (!cpu.equals("mos6502")) return Group.EXTENDED;
        if (directory.equals("mos6502-selfmod") || signature.contains("_stack")
                || signature.startsWith("call_") || signature.startsWith("isr_")) return Group.ABI;
        return Group.OPERANDS;
    }

    static List<CorpusMismatch> load(Path root, Group selected) throws IOException {
        var reports = new HashMap<Integer, Path>();
        try (var files = Files.newDirectoryStream(root.resolve("cases"), "*.md")) {
            for (Path path : files) {
                String filename = path.getFileName().toString();
                if (!filename.matches("[0-9]+__.*")) continue;
                int id = Integer.parseInt(filename.substring(0, filename.indexOf("__")));
                if (reports.put(id, path) != null) throw new IOException("Duplicate case " + id);
            }
        }
        var rows = new ArrayList<CorpusMismatch>();
        for (String line : Files.readAllLines(root.resolve("summary.md"))) {
            String[] fields = line.split("[|]", 6);
            if (fields.length < 5 || !fields[1].equals("ASM_MISMATCH")) continue;
            int id = Integer.parseInt(fields[0]);
            Path file = reports.remove(id);
            if (file == null) throw new IOException("Missing or repeated case " + id);
            var row = new CorpusMismatch(id, fields[2], fields[3], fields[4], file);
            if (row.group() == selected) rows.add(row);
        }
        if (rows.isEmpty()) throw new IOException("No " + selected + " mismatches in " + root);
        return rows;
    }

    record Bodies(String generated, String reference) {}

    Bodies current() throws IOException {
        var target = TargetCpu.getTargetCpu(cpu, false);
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), target);
        if (template == null) throw new IOException("No generated template for " + signature);
        String reference = Files.readString(Path.of("src/main/fragment", directory, signature + ".asm"));
        return new Bodies(template.render(0xff), FragmentAssembly.template(signature, reference, target).render(0xff));
    }

    Bodies bodies() throws IOException {
        String text = Files.readString(file).replace("\r\n", "\n");
        if (!text.contains("\nsignature: " + signature + "\n") || !text.contains("\ndirectory: " + directory + "\n")
                || !text.contains("\ncpu: " + cpu + "\n") || !text.contains("\ncase_index: " + index + "\n"))
            throw new IOException("Mismatched case " + file);
        return new Bodies(body(text, "generated"), body(text, "reference"));
    }

    private String body(String text, String kind) throws IOException {
        String start = "---- asm_" + kind + "_begin ----\n";
        int pos = text.indexOf(start), end = text.indexOf("---- asm_" + kind + "_end ----", pos);
        if (pos < 0 || end < pos + start.length()) throw new IOException("Missing " + kind + " in " + file);
        return String.join("\n", text.substring(pos + start.length(), end).lines().toList());
    }
}
