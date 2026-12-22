package dk.camelot64.kickc.fragment.synthesis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Execute the common memory, arithmetic and branch cases in a strict reproduction report. */
public final class Mos6502MismatchAudit {
    private Mos6502MismatchAudit() {}

    public static void main(String[] args) throws IOException {
        if (args.length != 3 || !List.of("snapshot", "current", "snapshot-alias", "current-alias").contains(args[0]))
            throw new IllegalArgumentException("snapshot|current[-alias] corpus-run-directory output-directory");
        Path root = Path.of(args[1]), output = Files.createDirectories(Path.of(args[2]));
        var names = new LinkedHashMap<String, CorpusMismatch>();
        for (var row : CorpusMismatch.load(root, CorpusMismatch.Group.OPERANDS))
            if (names.put(row.signature(), row) != null)
                throw new IOException("Duplicate common signature " + row.signature());
        Consumer<SignatureInputs> initialize = input -> {};
        if (args[0].endsWith("-alias")) {
            Map<String, List<AliasScenario>> variants = new LinkedHashMap<>();
            for (String name : names.keySet()) variants.put(name, AliasScenario.forAssignment(name));
            names.keySet().removeIf(name -> variants.get(name).isEmpty());
            if (names.isEmpty()) throw new IllegalArgumentException("No relocatable operands");
            initialize = input -> {
                var options = variants.get(input.signature);
                var scenario = options.get(input.sample / 3 % options.size());
                scenario.relocate(input, input.sample % 3 - 1);
            };
        }
        if (args[0].startsWith("current")) {
            Mos6502CorpusVerifier.verify(List.copyOf(names.keySet()), output, true, initialize);
        } else {
            var pairs = new LinkedHashMap<String, CorpusMismatch.Bodies>();
            for (var row : names.values()) pairs.put(row.signature(), row.bodies());
            Mos6502CorpusVerifier.replay(pairs, output, initialize);
        }
    }
}
