package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.kickc.asm.fragment.signature.AsmFragmentSignatureLexer;
import dk.camelot64.kickc.asm.fragment.signature.AsmFragmentSignatureParser;
import dk.camelot64.kickc.fragment.TemporaryFragments;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.statements.StatementSource;
import dk.camelot64.kickc.parser.AsmParser;
import dk.camelot64.kickc.parser.KickCParser;
import dk.camelot64.kickc.parser.KickCParserBaseVisitor;
import org.antlr.v4.runtime.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static dk.camelot64.cpufamily6502.CpuAddressingMode.*;
import static dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.*;

/**
 * Offline analysis of TestHandCodedCorpusReproduction output. Arguments are summary path and output folder.
 * The original run has 915 missing production rows and five missing provisional rows. Run from the repository root in PowerShell.
 * <pre>
 * $out = 'target/fragment-verification/missing'
 * $cp = 'target/classes;' + (Get-Content -Raw target/test.classpath.txt).Trim()
 * javac -encoding UTF-8 -proc:none -cp $cp -d $out -sourcepath src/test/java src/test/java/dk/camelot64/kickc/fragment/synthesis/MissingFragmentAnalysis.java
 * java -cp ($out + ';' + $cp) dk.camelot64.kickc.fragment.synthesis.MissingFragmentAnalysis
 * </pre>
 */
public final class MissingFragmentAnalysis {
    private static final String STATUS = "MISSING_SOLVER_OR_EDGE";
    private static final Pattern SOLVE = Pattern.compile("A\\* SOLVE\\s+kind=(\\w+)");
    private static final Pattern ZEROPAGE = Pattern.compile("(?:\\{z\\d+}|\\$[\\da-fA-F]{1,2}|\\d{1,3})(?:[+-]\\d+)?");
    private static final List<String> STAGES = List.of("parse", "noGoal", "noSolution", "timeout", "expansionLimit", "other");
    private static final List<String> PROFILES = List.of("Mixed", "Indirect", "Indexed", "Direct", "Other", "Empty");
    private static final List<String> WIDTHS = List.of("8", "16", "24", "32", "block", "n/a", "unknown");

    private record Expression(String family, String operator, String width, String operands, String access) {}
    private record Case(int index, String cpu, String dir, String signature, Expression expr, String parseIssue,
                        String traceStage, String reason, String kind, int iterations, int edges, Assembly asm) {
        String stage() { return parseIssue.isEmpty() ? traceStage : "parse"; }
        String parser() { return parseIssue.isEmpty() ? "Clean" : parseIssue.startsWith("trailing") ? "Trailing" : "Recovery"; }
        String profile() { return asm.profile(); }
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new IllegalStateException(message);
    }

    /** The corpus parser permits recovery and does not require EOF. Audit both conditions separately. */
    private static String parseIssue(String signature) {
        var problems = new ArrayList<String>();
        var listener = new BaseErrorListener() {
            @Override public void syntaxError(Recognizer<?, ?> recognizer, Object token, int line, int offset,
                                              String message, RecognitionException error) {
                problems.add(offset + " " + message.split(" expecting ", 2)[0]);
            }
        };
        var lexer = new AsmFragmentSignatureLexer(CharStreams.fromString(signature));
        lexer.removeErrorListeners();
        lexer.addErrorListener(listener);
        var tokens = new CommonTokenStream(lexer);
        var parser = new AsmFragmentSignatureParser(tokens);
        parser.removeErrorListeners();
        parser.addErrorListener(listener);
        parser.signature();
        if (tokens.LA(1) != Token.EOF) problems.add("trailing input " + tokens.LT(1).getText());
        return String.join(" / ", problems);
    }

    private static String op(String asm) {
        return asm.replace("_", "");
    }

    private static boolean deref(AsmFragmentSignatureExpr value) {
        return value instanceof DerefIdx || value instanceof DerefSimple;
    }

    private static String bits(int bytes) {
        return bytes < 1 ? "block" : Integer.toString(8 * bytes);
    }

    // Parsed variables currently carry SymbolType.VOID. Decode the declared type on the variable leaf only.
    private static String width(AsmFragmentSignatureExpr expr) {
        expr = unwrapPar(expr);
        int depth = 0;
        while (deref(expr)) {
            depth++;
            expr = unwrapPar(expr instanceof DerefIdx d ? d.getPointer() : ((DerefSimple) expr).getPointer());
        }
        if (expr instanceof Variable v) {
            String name = v.getName();
            int pointers = name.startsWith("q") ? 2 : name.startsWith("p") ? 1 : 0;
            if (depth < pointers) return "16";
            if (depth > pointers) return "unknown";
            return switch (name.charAt(1)) {
                case 'b' -> "8";
                case 'w', 'p' -> "16";
                case 't' -> "24";
                case 'd' -> "32";
                case 's', 'v' -> "block";
                default -> "unknown";
            };
        }
        if (expr instanceof StackPush s) return bits(s.getType().getSizeBytes());
        if (expr instanceof StackPull s) return bits(s.getType().getSizeBytes());
        if (expr instanceof StackIdx s) return bits(s.getType().getSizeBytes());
        if (expr instanceof AsmFragmentSignatureExpr.Number) return "literal";
        if (expr instanceof Makelong4) return "32";
        if (expr instanceof Unary u) return switch (op(u.getOperator().getAsmOperator())) {
            case "byte", "sbyte", "byte0", "byte1", "byte2", "byte3" -> "8";
            case "word", "sword", "word0", "word1", "ptr" -> "16";
            case "dword", "sdword" -> "32";
            default -> width(u.getOperand());
        };
        return "unknown";
    }

    private static String access(AsmFragmentSignatureExpr expr) {
        expr = unwrapPar(expr);
        if (expr instanceof Variable v) {
            var location = AsmFragmentGeneratorLocation.fromSignatureVar(v.getName());
            return location == null ? "unknown" : location.name();
        }
        if (expr instanceof DerefIdx d) return access(d.getPointer()) + "[" + access(d.getIndex()) + "]";
        if (expr instanceof DerefSimple d) return "*" + access(d.getPointer());
        if (expr instanceof Binary b) return access(b.getLeft()) + " / " + access(b.getRight());
        if (expr instanceof Unary u) return access(u.getOperand());
        if (expr instanceof Memcpy m) return access(m.getSource()) + " size " + access(m.getSize());
        if (expr instanceof Memset m) return "fill size " + access(m.getSize());
        if (expr instanceof Makelong4 m) return String.join(" / ", access(m.getByte0()), access(m.getByte1()),
                access(m.getByte2()), access(m.getByte3()));
        if (expr instanceof AsmFragmentSignatureExpr.Number) return "literal";
        return expr.getClass().getSimpleName();
    }

    private static String family(String operator, AsmFragmentSignatureExpr dst, AsmFragmentSignatureExpr src) {
        if (src instanceof Memcpy || src instanceof Memset) return "Block memory";
        if (src instanceof StackPull || src instanceof StackIdx || dst instanceof StackPush || dst instanceof StackIdx)
            return "Stack";
        if (src instanceof Makelong4) return "Compose or replace";
        if (src instanceof Binary) return switch (operator) {
            case "plus", "minus" -> "Add or subtract";
            case "band", "bor", "bxor", "and", "or" -> "Bitwise or logical";
            case "eq", "neq", "lt", "le", "gt", "ge" -> "Boolean comparison";
            case "rol", "ror" -> "Shift";
            case "word", "dword", "setbyte0", "setbyte1", "setbyte2", "setbyte3", "setword0", "setword1" -> "Compose or replace";
            default -> "Other binary";
        };
        if (src instanceof Unary) return switch (operator) {
            case "inc", "dec", "neg", "bnot" -> "Unary arithmetic";
            default -> "Cast or extract";
        };
        if (deref(dst)) return deref(src) ? "Indirect copy" : "Indirect store";
        return deref(src) ? "Indirect load" : "Assignment";
    }

    private static Expression classify(String signature, String issue) {
        if (!issue.isEmpty() && !issue.startsWith("trailing")) {
            String family = signature.startsWith("call_") ? "Call" : signature.contains("stack") ? "Stack" : "Malformed";
            return new Expression(family, "unparsed", "n/a", "", "");
        }
        AsmFragmentSignature parsed = AsmFragmentSignature.parse(signature);
        boolean branch = parsed instanceof AsmFragmentSignature.ConditionalJump;
        AsmFragmentSignatureExpr dst = null;
        AsmFragmentSignatureExpr src;
        if (parsed instanceof AsmFragmentSignature.Assignment a) {
            dst = unwrapPar(a.getLValue());
            src = unwrapPar(a.getRValue());
        } else if (parsed instanceof AsmFragmentSignature.ConditionalJump j) {
            src = unwrapPar(j.getCondition());
        } else {
            String kind = parsed instanceof AsmFragmentSignature.Isr ? "ISR"
                    : parsed instanceof AsmFragmentSignature.ExprSideEffect && signature.contains("stack") ? "Stack"
                    : parsed instanceof AsmFragmentSignature.Call || parsed instanceof AsmFragmentSignature.CallBanked ? "Call"
                    : "Side effect";
            return new Expression(kind, parsed.getClass().getSimpleName(), "n/a", "", "");
        }
        String operator = src instanceof Binary b ? op(b.getOperator().getAsmOperator())
                : src instanceof Unary u ? op(u.getOperator().getAsmOperator()) : src.getClass().getSimpleName();
        String operands = src instanceof Memcpy copy ? "block / " + width(copy.getSize())
                : src instanceof Memset fill ? "block / " + width(fill.getSize())
                : src instanceof Binary b ? width(b.getLeft()) + " / " + width(b.getRight())
                : src instanceof Unary u ? width(u.getOperand()) : width(src);
        String width;
        if (branch && src instanceof Binary b) {
            String left = width(b.getLeft()), right = width(b.getRight());
            width = left.equals("literal") ? right : right.equals("literal") ? left
                    : WIDTHS.get(Math.max(WIDTHS.indexOf(left), WIDTHS.indexOf(right)));
        } else if (src instanceof Memcpy || src instanceof Memset) width = "block";
        else width = width(branch ? src : dst);
        String family = branch ? "Conditional branch" : family(operator, dst, src);
        return new Expression(family, operator, width, operands, branch ? access(src) : access(dst) + " <- " + access(src));
    }

    /** Decode reference instruction syntax with KickC's assembler grammar and the CPU's opcode table. */
    private static final class Assembly extends KickCParserBaseVisitor<Void> {
        final TargetCpu cpu;
        final Map<String, Integer> modes = new TreeMap<>();
        final Set<String> issues = new LinkedHashSet<>();
        final boolean empty;

        Assembly(TargetCpu cpu, String reference) {
            this.cpu = cpu;
            empty = reference.isBlank();
            if (empty) return;
            try {
                visit(AsmParser.parseAsm(reference, new StatementSource("reference.asm", 1, 1, reference, -1, -1)));
            } catch (RuntimeException ex) {
                issues.add(ex.getMessage().split("\\R")[0]);
            }
        }

        String profile() {
            if (empty) return "Empty";
            boolean indirect = !Collections.disjoint(modes.keySet(), List.of("IND", "INZ", "IZX", "IZY", "IZZ", "ISY", "IAX"));
            boolean indexed = !Collections.disjoint(modes.keySet(), List.of("ABX", "ABY", "ZPX", "ZPY"));
            if (indirect) return indexed ? "Mixed" : "Indirect";
            if (indexed) return "Indexed";
            if (modes.containsKey("ABS") || modes.containsKey("ZP")) return "Direct";
            return "Other";
        }

        @Override public Void visitAsmInstruction(KickCParser.AsmInstructionContext ins) {
            String mnemonic = ins.ASM_MNEMONIC().getText();
            var arg = ins.asmParamMode();
            String text = arg == null ? "" : arg.getText().toLowerCase(Locale.ROOT);
            CpuAddressingMode mode;
            if (arg == null) mode = NON;
            else if (arg instanceof KickCParser.AsmModeAbsContext) mode = ABS;
            else if (arg instanceof KickCParser.AsmModeImmContext) mode = IMM;
            else if (arg instanceof KickCParser.AsmModeAbs2Context) mode = text.endsWith(",x") ? ABX : text.endsWith(",y") ? ABY : REZ;
            else if (arg instanceof KickCParser.AsmModeIndIdxXYContext) mode = text.endsWith(",z") ? IZZ : IZY;
            else if (arg instanceof KickCParser.AsmModeIdxIndXYContext) mode = IAX;
            else if (arg instanceof KickCParser.AsmModeIndContext) mode = IND;
            else if (arg instanceof KickCParser.AsmModeSPIndIdxContext) mode = ISY;
            else {
                issues.add(ins.getText());
                return null;
            }
            String base = text.split(",", 2)[0].replace("(", "").replace(")", "");
            boolean zp = ZEROPAGE.matcher(base).matches() && (!base.matches("\\d+") || Integer.parseInt(base) < 256);
            var opcode = cpu.getCpu65xx().getOpcode(mnemonic, mode, zp);
            if (opcode == null) opcode = cpu.getCpu65xx().getOpcode(mnemonic, mode, true);
            if (opcode == null) issues.add(mnemonic + " " + text + " (" + mode + ")");
            else modes.merge(opcode.getAddressingMode().name(), 1, Integer::sum);
            return null;
        }
    }

    private static String between(String text, String begin, String end) {
        int start = text.indexOf(begin);
        int stop = text.indexOf(end, start + begin.length());
        require(start >= 0 && stop >= 0, "Missing case section " + begin);
        return text.substring(start + begin.length(), stop).trim();
    }

    private static Case read(String[] fields, Path path) throws IOException {
        String text = Files.readString(path).replace("\r", "");
        String cpu = fields[2], signature = fields[4];
        int index = Integer.parseInt(fields[0]);
        require(text.contains("\ncase_index: " + index + "\n") && text.contains("\nsignature: " + signature + "\n")
                && text.contains("\ncpu: " + cpu + "\n") && text.contains("\nstatus: " + STATUS + "\n"),
                "Case file mismatch " + path);
        String trace = between(text, "---- solver_trace_begin ----", "---- solver_trace_end ----");
        String reference = between(text, "---- asm_reference_begin ----", "---- asm_reference_end ----");
        var asm = new Assembly(TargetCpu.getTargetCpu(cpu, false), reference);
        int iterations = Integer.parseInt(between(text, "astar.iterations:", "\n"));
        int edges = Integer.parseInt(between(text, "astar.edgesWalked:", "\n"));
        var solve = SOLVE.matcher(trace);
        String kind = solve.find() ? solve.group(1) : "";
        String issue = parseIssue(signature);
        Expression expr = classify(signature, issue);
        String stage, reason;
        if (trace.contains("EXPANSION LIMIT")) {
            stage = "expansionLimit";
            reason = "Search reached the expansion limit";
        } else if (trace.contains("TIMEOUT")) {
            stage = "timeout";
            reason = "Search timed out";
        } else if (trace.contains("NO SOLUTION")) {
            stage = "noSolution";
            reason = edges == 0 ? "No candidates evaluated"
                    : iterations == 1 ? "One iteration with candidates" : "Multiple search iterations";
        } else if (trace.isBlank() && iterations == 0 && edges == 0) {
            stage = "noGoal";
            reason = switch (expr.family()) {
                        case "Call", "ISR", "Side effect" -> "Unsupported signature type";
                        case "Stack" -> "Stack form without a goal";
                        case "Block memory" -> "Block operation without a goal";
                        default -> "No matching goal builder";
                    };
        } else {
            stage = "other";
            reason = "Incomplete trace";
        }
        return new Case(index, cpu, fields[3], signature, expr, issue, stage, reason, kind, iterations, edges, asm);
    }

    private static String quote(Object value) {
        return "\"" + value.toString().replace("\"", "\"\"") + "\"";
    }

    private static String csv(Case c) {
        return Arrays.stream(new Object[]{c.index, c.cpu, c.dir, c.signature, c.expr.family, c.expr.operator,
                c.expr.width, c.expr.operands, c.expr.access, c.stage(), c.traceStage, c.reason, c.kind, c.iterations, c.edges, c.profile(),
                c.asm.modes, String.join(" / ", c.asm.issues), c.parseIssue})
                .map(MissingFragmentAnalysis::quote).collect(Collectors.joining(","));
    }

    private static Map<String, List<Case>> group(List<Case> cases, Function<Case, String> key) {
        return cases.stream().collect(Collectors.groupingBy(key, TreeMap::new, Collectors.toList()));
    }

    private static void table(StringBuilder md, List<Case> cases, String label, Function<Case, String> group,
                              List<String> columns, Function<Case, String> split, boolean examples) {
        md.append("\n| ").append(label).append(" | ").append(String.join(" | ", columns)).append(" | Total |")
                .append(examples ? " Example |\n" : "\n").append("|---|").append("---:|".repeat(columns.size() + 1))
                .append(examples ? "---|\n" : "\n");
        var rows = group(cases, group);
        rows.put("**All**", cases);
        rows.entrySet().stream().sorted(Comparator.<Map.Entry<String, List<Case>>>comparingInt(e ->
                e.getKey().equals("**All**") ? -1 : e.getValue().size()).reversed()).forEach(row -> {
            var values = row.getValue();
            var counts = group(values, split);
            require(columns.containsAll(counts.keySet()), "Missing column in " + label + " " + counts.keySet());
            md.append("| ").append(row.getKey()).append(" |");
            for (String col : columns) md.append(' ').append(counts.getOrDefault(col, List.of()).size()).append(" |");
            md.append(' ').append(values.size()).append(" |");
            if (examples && row.getKey().equals("**All**")) md.append(" |");
            else if (examples) {
                var example = values.get(0);
                md.append(" #").append(example.index).append(" `").append(example.signature).append("` |");
            }
            md.append('\n');
        });
    }

    private static String report(List<Case> cases, Path summary, long parseErrors) {
        StringBuilder md = new StringBuilder("# Missing fragment analysis\n\n");
        md.append("Source `").append(summary.toString().replace('\\', '/')).append("`. ")
                .append("All ").append(cases.size()).append(" missing rows have a matching case file. They cover ")
                .append(cases.stream().map(Case::signature).distinct().count()).append(" distinct signatures. ")
                .append("The ").append(parseErrors).append(" original PARSE_ERROR cases are outside this population.\n\n")
                .append("`stage` records the first problem. `parse` takes precedence for recovery or trailing tokens under the current grammar. ")
                .append("`noGoal` means no search was recorded. `noSolution` requires an explicit NO SOLUTION marker. ")
                .append("`traceStage` preserves the archived outcome even when an incomplete parse reached search. ")
                .append("The archived run used the permissive signature parser. This report does not run the solver again.\n");
        table(md, cases, "CPU", Case::cpu, STAGES, Case::stage, false);
        table(md, cases, "Archived search outcome", Case::traceStage, List.of("Clean", "Trailing", "Recovery"), Case::parser, false);
        md.append("\nThe grammar audit checks lexer errors, parser errors and unconsumed input. ")
                .append("Provisional signatures ending in `_temp` are listed separately in `temporary.txt` and excluded from totals. ")
                .append("For recovery cases the family is based on the signature prefix. ")
                .append("A failed search by itself cannot identify a missing instruction or prove impossibility.\n");
        table(md, cases, "Trace evidence", Case::reason, STAGES, Case::stage, true);
        table(md, cases, "Expression family", c -> c.expr.family, STAGES, Case::stage, true);
        md.append("\n## Operand widths\n\nWidths are in bits. The table uses the assignment destination or the widest typed comparison operand for branches. ")
                .append("An untyped literal takes the other operand's width. Block includes aggregates and variable-length memory effects. ")
                .append("The CSV lists source operand widths separately. Pointer addresses are 16 bits and dereferences use the element width.\n");
        table(md, cases, "Expression family", c -> c.expr.family, WIDTHS, c -> c.expr.width, false);
        table(md, cases, "Width", c -> c.expr.width, STAGES, Case::stage, false);
        table(md, cases, "Archived goal", c -> c.kind.isEmpty() ? "None recorded" : c.kind, STAGES, Case::stage, false);
        md.append("\n## Reference instructions\n\nKickC parses the archived reference assembly. Its CPU opcode table resolves addressing modes. ")
                .append("Zero-page bindings and byte addresses select zero-page opcodes where legal. Unresolved constant addresses use the absolute form. ")
                .append("The CSV also records the source and destination locations derived from each expression.\n\n")
                .append("Each row below assigns each reference to one profile. Mixed uses both indirect and direct indexed opcodes. ")
                .append("Indirect includes (zp),Y and (zp),Z. Indexed includes abs,X and abs,Y. ")
                .append("Direct uses ABS or ZP without either of those profiles. Other covers the remaining nonempty bodies. ")
                .append("Empty means the archived reference body has no instructions.\n");
        table(md, cases, "Expression family", c -> c.expr.family, PROFILES, Case::profile, false);
        table(md, cases, "Address profile", Case::profile, STAGES, Case::stage, false);
        md.append("\nEach mode below counts every case using it once. These rows overlap. NON includes implied and accumulator operations.\n\n")
                .append("| Mode | Cases | Instructions | Example |\n|---|---:|---:|---|\n");
        var modes = new TreeMap<String, Integer>();
        for (Case c : cases) c.asm.modes.forEach((mode, n) -> modes.merge(mode, n, Integer::sum));
        for (var entry : modes.entrySet()) {
            var relevant = cases.stream().filter(c -> c.asm.modes.containsKey(entry.getKey())).toList();
            var example = relevant.get(0);
            md.append("| ").append(entry.getKey()).append(" | ").append(relevant.size()).append(" | ")
                    .append(entry.getValue()).append(" | #").append(example.index).append(" `").append(example.signature).append("` |\n");
        }
        md.append("\nDecoded ").append(modes.values().stream().mapToInt(Integer::intValue).sum())
                .append(" instructions. ").append(cases.stream().filter(c -> c.asm.empty).count())
                .append(" reference bodies were empty.\n");
        for (Case c : cases) if (!c.asm.issues.isEmpty())
            md.append("\nReference #").append(c.index).append(" `").append(c.signature).append("` on ")
                    .append(c.cpu).append(" has unresolved reference syntax or an unavailable opcode ")
                    .append('`').append(String.join(" / ", c.asm.issues)).append("`. This is excluded from mode totals.\n");
        md.append("\n## Priorities for the generator\n\n");
        var noGoal = cases.stream().filter(c -> c.stage().equals("noGoal")).toList();
        List<String> priority = List.of("Add or subtract", "Conditional branch", "Shift");
        var wide = noGoal.stream().filter(c -> priority.contains(c.expr.family)
                && List.of("16", "24", "32").contains(c.expr.width)).toList();
        long indexed = wide.stream().filter(c -> List.of("Indexed", "Indirect", "Mixed").contains(c.profile())).count();
        if (wide.isEmpty()) {
            md.append("No cleanly parsed wide additions, subtractions, conditional branches or shifts remain in the no-goal group.\n\n");
        } else {
            md.append("These three families account for **").append(wide.size()).append(" wide cases without a goal**. ")
                    .append(indexed).append(" use indexed or indirect instructions.\n\n");
        }
        for (String family : priority) {
            var group = wide.stream().filter(c -> c.expr.family.equals(family)).toList();
            if (!group.isEmpty()) md.append("- **").append(family).append("** covers ").append(group.size())
                    .append(" cases, including #").append(group.get(0).index).append(" `").append(group.get(0).signature).append("`.\n");
        }
        var zero = cases.stream().filter(c -> c.traceStage.equals("noSolution") && c.edges == 0).toList();
        md.append("\n**").append(zero.size()).append(" searches evaluated zero edges.** Inspect producer eligibility and width guards.");
        group(zero, Case::kind).forEach((kind, rows) -> md.append(" ").append(kind).append(" accounts for ").append(rows.size()).append("."));
        md.append("\n");
        md.append("\n- Check any parse errors and trailing tokens before adding producer rules. ")
                .append("Keep ISR and stack calling conventions separate from scalar arithmetic.\n")
                .append("- Verify candidates against instruction semantics, including carries and index values at page boundaries. A reference template alone does not establish correctness.\n");
        return md.toString();
    }

    public static void main(String[] args) throws IOException {
        Path summary = Path.of(args.length > 0 ? args[0] : "src/test/.target/20261221-172616/summary.md");
        Path out = Path.of(args.length > 1 ? args[1] : "target/fragment-verification/missing");
        Files.createDirectories(out);
        var lines = Files.readAllLines(summary);
        int expected = Integer.parseInt(lines.stream().filter(s -> s.startsWith("missing_solver_or_edge:"))
                .findFirst().orElseThrow().split(":")[1].trim());
        Map<Integer, Path> files;
        try (var paths = Files.list(summary.resolveSibling("cases"))) {
            files = paths.filter(p -> p.getFileName().toString().matches("\\d+__.*\\.md"))
                    .collect(Collectors.toMap(p -> Integer.parseInt(p.getFileName().toString().split("__", 2)[0]), Function.identity()));
        }
        var cases = new ArrayList<Case>();
        var temporary = new TemporaryFragments();
        int parseErrors = 0;
        for (String line : lines) {
            String[] fields = line.split("\\|", 6);
            if (fields.length != 6) continue;
            if (temporary.exclude(fields[4])) {
                // Older archives counted temporary cases in their status totals.
                if (fields[1].equals(STATUS)) expected--;
                continue;
            }
            if (fields[1].equals("PARSE_ERROR")) parseErrors++;
            if (fields[1].equals(STATUS))
                cases.add(read(fields, Objects.requireNonNull(files.get(Integer.valueOf(fields[0])), line)));
        }
        require(cases.size() == expected && cases.stream().map(Case::index).distinct().count() == expected, "Count mismatch");
        temporary.writeFromArchive(summary, out);
        var rows = new ArrayList<String>();
        rows.add("index,cpu,directory,signature,family,operator,widthBits,operandWidths,locations,stage,traceStage,reason,goalKind,iterations,edgesEvaluated,profile,referenceModes,assemblyIssues,parseIssue");
        cases.stream().map(MissingFragmentAnalysis::csv).forEach(rows::add);
        Files.write(out.resolve("missing.csv"), rows);
        var groups = group(cases, c -> String.join(",", c.cpu, c.expr.family, c.expr.width, c.profile(), c.stage(), c.traceStage));
        var cross = new ArrayList<String>();
        cross.add("cpu,family,widthBits,profile,stage,traceStage,cases,exampleIndex");
        groups.forEach((key, items) -> cross.add(key + "," + items.size() + "," + items.get(0).index));
        require(groups.values().stream().mapToInt(List::size).sum() == expected, "Cross-table count mismatch");
        Files.write(out.resolve("cross-table.csv"), cross);
        String report = report(cases, summary, parseErrors);
        Files.writeString(out.resolve("missing.md"), report);
        System.out.println(report);
    }
}
