package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;

import javax.json.Json;
import javax.json.JsonArray;
import javax.json.JsonObject;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Builds the offline guide. The compiler supplies the forms and their metadata.
 * The design sources supply grouping, worked examples and explanations. */
final class FragmentDesign {
    private static final Pattern SLOT = Pattern.compile("\\{\\{([a-zA-Z.]+)}}");
    private static final String GRAPH = "../src/main/java/dk/camelot64/kickc/fragment/synthesis/graph/";

    private record Form(String name, String details) {
        String label() {
            return code(name) + (details.isEmpty() ? "" : "<span class=\"schema\">" + details + "</span>");
        }
    }

    // Consume every definition exactly once. A renamed or newly added form must never disappear silently.
    private final Map<String, Map<String, Form>> forms = new TreeMap<>();
    private final Map<String, String> slots = new LinkedHashMap<>();

    static String render(Path source) throws IOException {
        var guide = new FragmentDesign();
        guide.slots.put("searchGraph", Files.readString(source.resolve("search-graph.js")).replace("\r\n", "\n"));
        guide.slots.put("graphStyle", Files.readString(source.resolve("search-graph.css")).replace("\r\n", "\n"));
        try (var reader = Json.createReader(Files.newBufferedReader(source.resolve("reference.json")))) {
            guide.tables(reader.readObject());
        }
        String template = Files.readString(source.resolve("fragment-generator.html")).replace("\r\n", "\n");
        String html = SLOT.matcher(template).replaceAll(match -> {
            String name = match.group(1);
            String content = guide.slots.remove(name);
            if (content == null) throw new IllegalStateException("Unknown or repeated design placeholder " + name);
            return Matcher.quoteReplacement(content);
        });
        if (!guide.slots.isEmpty())
            throw new IllegalStateException("Missing design placeholders for " + guide.slots.keySet());
        return html;
    }

    private FragmentDesign() {
        types("signature", AsmFragmentSignature.class);
        types("expression", AsmFragmentSignatureExpr.class);
        types("operation", MicroOp.class);
        types("address", Addr.class);
        types("value", ValueSlot.class);
        types("memory", MemKey.class);
        constants("branch", BranchCond.values());
        constants("quad", MicroOp.QInstruction.values());
        constants("goal", FragmentGoal.Kind.values());
        SignatureReference.unaryTokens().forEach(name -> add("unary", name, ""));
        SignatureReference.binaryTokens().forEach(name -> add("binary", name, ""));
        SignatureReference.bindings().forEach((name, samples) -> add("bindings", name, codes(samples)));
        slots.put("stack", SignatureReference.stackSuffixes().stream().map(suffix ->
                row("", code("stackpush" + suffix), code("stackpull" + suffix), code("stackidx" + suffix)))
                .collect(Collectors.joining("\n")));

        for (var rule : ProducerRegistry.descriptions()) {
            String goals = rule.goals().size() == FragmentGoal.Kind.values().length
                    ? "all" : codes(rule.goals());
            String details = "<details><summary>Selection criteria</summary>Group · " + code(rule.group())
                    + "<br>Goal kinds · " + goals
                    + "<br>Required input · " + (rule.input() == null ? "none" : code(rule.input().name()))
                    + "<br>Row guards · " + (rule.guards().isEmpty() ? "none" : codes(rule.guards())) + "</details>";
            add("rule", rule.name(), details);
        }
        for (var mode : CpuAddressingMode.values()) {
            String syntax = mode.getName().isEmpty() ? "implied" : mode.getName();
            add("mode", mode.name(), mode.getBytes() + " operand " + (mode.getBytes() == 1 ? "byte" : "bytes")
                    + "<br>" + code(syntax));
        }
        var requested = InstructionReference.requestedModes();
        requested.forEach((mode, sources) -> add("requested", mode.name(), codes(sources)));
        slots.put("otherModes", codes(Arrays.stream(CpuAddressingMode.values())
                .filter(mode -> !requested.containsKey(mode)).toList()));
        slots.put("lookup", InstructionReference.lookup());
        slots.put("targets", Arrays.stream(TargetCpu.values())
                .map(cpu -> "<option>" + cpu.name() + "</option>").collect(Collectors.joining()));
        slots.put("walkthrough", FragmentWalkthrough.example().toString().replace("<", "\\u003c"));
    }

    private void add(String family, String name, String details) {
        var entries = forms.computeIfAbsent(family, key -> new TreeMap<>());
        if (entries.put(name, new Form(name, details)) != null)
            throw new IllegalStateException("Duplicate " + family + " definition " + name);
    }

    private void constants(String family, Enum<?>[] values) {
        for (var value : values) add(family, value.name(), "");
    }

    private void types(String family, Class<?> base) {
        Class<?>[] classes = base.isSealed() ? base.getPermittedSubclasses() : base.getDeclaredClasses();
        for (Class<?> type : classes) {
            if (!base.isAssignableFrom(type) || Modifier.isAbstract(type.getModifiers())) continue;
            String details;
            if (base == ValueSlot.class) {
                var kind = ValueProducerTable.ProducerKind.forType(type);
                details = kind == null ? "No direct request" : code(kind.name());
            } else if (type.isRecord()) {
                // Constructor order is meaningful for records.
                details = Arrays.stream(type.getRecordComponents())
                        .map(c -> code(c.getType().getSimpleName() + " " + c.getName()))
                        .collect(Collectors.joining(", "));
            } else {
                // Ordinary class fields have no guaranteed reflection order.
                details = Arrays.stream(type.getDeclaredFields())
                        .filter(f -> !f.isSynthetic() && !Modifier.isStatic(f.getModifiers()))
                        .sorted(Comparator.comparing(java.lang.reflect.Field::getName))
                        .map(f -> code(f.getName())).collect(Collectors.joining(", "));
            }
            add(family, type.getSimpleName(), details);
        }
    }

    private void tables(JsonObject annotations) {
        for (String table : annotations.keySet()) {
            var rows = new StringJoiner("\n");
            String family = table.split("\\.", 2)[0];
            var entries = forms.get(family);
            if (entries == null) throw new IllegalStateException("Unknown reference table " + table);
            var notes = annotations.getJsonObject(table);
            for (String group : notes.keySet()) {
                List<Form> members = new ArrayList<>();
                for (String name : group.split(",")) {
                    Form definition = entries.remove(name);
                    if (definition == null)
                        throw new IllegalStateException("Stale or repeated reference.json key " + table + " / " + name);
                    members.add(definition);
                }
                rows.add(renderRow(family, members, notes.getJsonArray(group)));
            }
            slots.put(table, rows.toString());
        }
        forms.values().removeIf(Map::isEmpty);
        if (!forms.isEmpty()) {
            var missing = forms.entrySet().stream().map(e -> e.getKey() + " " + e.getValue().keySet()).toList();
            throw new IllegalStateException("Add examples and explanations to design/src/reference.json for " + missing);
        }
    }

    private static String renderRow(String family, List<Form> members, JsonArray notes) {
        Form first = members.get(0);
        String label = members.stream().map(Form::label).collect(Collectors.joining("<br>"));
        String description = notes.getString(notes.size() - 1);
        return switch (family) {
            case "rule" -> {
                String owner = notes.getString(0);
                String link = "<a href=\"" + GRAPH + owner + ".java\">" + owner + "</a>";
                yield row("", code(first.name()), description + " " + link + first.details());
            }
            case "mode" -> row("mode-" + first.name(), label, notes.getString(0), description);
            case "bindings", "value" -> row("", code(first.name()), first.details(), description);
            case "memory", "goal", "requested" -> row("", label, description);
            default -> row("", label, notes.getString(0), description);
        };
    }

    private static String row(String id, String... cells) {
        String tag = id.isEmpty() ? "<tr>" : "<tr id=\"" + id + "\">";
        return "    " + tag + "<td>" + String.join("</td><td>", cells) + "</td></tr>";
    }

    private static String codes(Collection<?> values) {
        return values.stream().map(value -> code(value.toString())).collect(Collectors.joining(", "));
    }

    private static String code(String value) {
        return "<code>" + value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + "</code>";
    }
}
