package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.runtime.InProcess6502Runtime;
import kickass.KickAssembler65CE02;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Execute MOS6502 ABI mismatches. Usage: Mos6502AbiAudit summary.md special.csv [current].
 * By default replay both saved bodies. With current, regenerate and read the working library.
 * The oracle models stack data and wrapping, procedure entry and return, and interrupt frames. */
public final class Mos6502AbiAudit {
    private static final int MEMORY = 0x600, ZP = 0x20, BASE = 0xe0f0, TARGET = 0xd123;
    private static final int[] OFFSETS = {0, 1, 7, 15, 16, 128, 254, 255};
    private static final int[] LENGTHS = {0, 1, 2, 7, 4, 127, 128, 255};
    private static final int[] STACKS = {0x7d, 0, 1, 0xfe, 0xff};
    private static final Pattern CLOBBER = Pattern.compile("@clob_(none|[axy])");
    private static final Pattern STACK = Pattern.compile("_stack(idx|push|pull)(padding|struct|s?dword|s?word|s?byte|bool|ptr)_([^_=]*)");

    private static final class Result {
        int vectors, failures, bytes, clobbers, edgeFailures;
        long cycles;
        String first = "";

        String columns() {
            return (failures == 0 ? "pass" : "fail") + "," + vectors + "," + failures + "," + bytes
                    + "," + (failures == 0 ? cycles : "") + "," + csv(first);
        }
    }

    private record Row(int index, String directory, String signature, String generated, String reference,
                       Result gen, Result ref) {
        String body(boolean original) { return original ? reference : generated; }
        boolean irq() { return signature.startsWith("isr_"); }
        boolean far() { return signature.startsWith("call_phi_far_"); }
        boolean call() { return signature.startsWith("call__"); }
        boolean store() { return signature.startsWith("_deref_"); }

        String notes() {
            if (irq()) return "Entry and exit exercised as a pair under all A/X/Y masks. Per-half bytes and cycles. No nested IRQ.";
            if (far()) return "JSR dispatch, frame and inline little-endian address/bank checked. No CX16 ROM execution.";
            if (call()) return "Callee reached once and returned with balanced SP. Callee RTS cycles excluded. "
                    + "Argument register changes at entry (informational), generated " + gen.clobbers + ", reference " + ref.clobbers;
            if (store()) return "Nested pointer write and SP. Allows scratch, transient hardware stack and self-patched instruction operands.";
            return "SP and data checked with modulo-256 stack addressing. Zero-size or stack-wrap stress failures, generated "
                    + gen.edgeFailures + ", reference " + ref.edgeFailures;
        }
    }

    private static String csv(String s) { return "\"" + s.replace("\"", "\"\"").replace('\n', ' ') + "\""; }

    private static void audit(Path summary, Path report, boolean current) throws IOException {
        List<Row> rows = new ArrayList<>();
        for (var entry : CorpusMismatch.load(summary.toAbsolutePath().getParent(), CorpusMismatch.Group.ABI)) {
            var bodies = current ? entry.current() : entry.bodies();
            rows.add(new Row(entry.index(), entry.directory(), entry.signature(), bodies.generated(), bodies.reference(),
                    new Result(), new Result()));
        }
        if (rows.isEmpty()) throw new IllegalArgumentException("No ABI cases");
        execute(rows, Files.createDirectories(report.toAbsolutePath().resolveSibling("special")));
        try (var writer = Files.newBufferedWriter(report)) {
            writer.write("index,cpu,directory,signature,generated_status,generated_vectors,generated_failures,generated_bytes,"
                    + "generated_cycles,generated_first_failure,reference_status,reference_vectors,reference_failures,"
                    + "reference_bytes,reference_cycles,reference_first_failure,notes\n");
            for (Row row : rows) writer.write(row.index + ",mos6502," + row.directory + "," + csv(row.signature)
                    + "," + row.gen.columns() + "," + row.ref.columns() + "," + csv(row.notes()) + "\n");
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2 && !(args.length == 3 && args[2].equals("current")))
            throw new IllegalArgumentException("Expected summary.md report.csv [current]");
        audit(Path.of(args[0]), Path.of(args[1]), args.length == 3);
    }

    /** Substitute each physical input before assembly. The branch labels on @outside_flow
     * lines must be reached only by JSR, never by returning into the trampoline. */
    private record Sample(Row row, boolean original, int profile) {
        int offset() { return OFFSETS[profile]; }
        int size() { return LENGTHS[profile]; }
        int ptr() { return (profile & 1) == 0 ? MEMORY : 0x6ff; }
        Result result() { return original ? row.ref : row.gen; }
        int farAddress() { return (row.signature.endsWith("ram") ? 0xa000 : 0xc000) + offset(); }

        String bind(String line) {
            String name = row.signature;
            int c1 = name.contains("struct_vbuc") ? size() : name.contains("derefidx_vbuc1") ? offset()
                    : name.contains("derefidx") ? BASE : name.endsWith("vbsc1") ? (byte) size() : offset();
            return line.replace("STACK_BASE", "$103").replace("{c1}", Integer.toString(c1))
                    .replace("{c2}", name.endsWith("vdsc2") ? "$b644a781" : Integer.toString(offset()))
                    .replace("{z1}", "$20").replace("{m1}", Integer.toString(row.call() ? ptr() : MEMORY))
                    .replace("{la1}", row.far() ? Integer.toString(farAddress()) : "trampoline");
        }

        String irq(String code) {
            StringBuilder kept = new StringBuilder();
            for (String line : code.lines().toList()) {
                var tag = CLOBBER.matcher(line);
                if (tag.find() && (tag.group(1).equals("none") ? profile == 0
                        : (profile & 1 << "axy".indexOf(tag.group(1))) == 0)) continue;
                kept.append(line.replaceAll(" *@\\w+", "")).append('\n');
            }
            return kept.toString();
        }

        String source(Map<String,Row> interrupts) {
            if (row.irq()) {
                return irq(interrupts.get("isr_hardware_all_entry").body(original)) + "split:\n"
                        + irq(interrupts.get("isr_hardware_all_exit").body(original)) + "stop:\nbrk\n";
            }
            StringBuilder body = new StringBuilder("split:\n"), extra = new StringBuilder();
            for (String line : row.body(original).lines().toList()) {
                (line.contains("@outside_flow") ? extra : body).append(bind(line.replace("@outside_flow", ""))).append('\n');
            }
            return body + "stop:\nbrk\n" + extra;
        }
    }

    private record Code(int start, int split, int stop, int end) {}

    private static int word(byte[] ram, int pos) { return (ram[pos] & 255) | ((ram[pos + 1] & 255) << 8); }
    private static void writeWord(byte[] ram, int pos, int value) {
        ram[pos] = (byte) value;
        ram[pos + 1] = (byte) (value >>> 8);
    }

    private static void execute(List<Row> rows, Path dir) throws IOException {
        var samples = new ArrayList<Sample>();
        var interrupts = new HashMap<String, Row>();
        for (Row row : rows) {
            if (row.irq()) interrupts.put(row.signature, row);
            for (boolean ref : new boolean[]{false, true})
                for (int p = 0; p < OFFSETS.length; p++) samples.add(new Sample(row, ref, p));
        }
        StringBuilder text = new StringBuilder("*=$1000\n");
        for (int i = 0; i < samples.size(); i++)
            text.append(".word f").append(i).append(",f").append(i).append(".split,f").append(i)
                    .append(".stop,f").append(i).append(".finish\n");
        for (int i = 0; i < samples.size(); i++)
            text.append("f").append(i).append(": {\n").append(samples.get(i).source(interrupts)).append("finish:\n}\n");
        Path source = Files.writeString(dir.resolve("abi.asm"), text), binary = dir.resolve("abi.prg");
        if (KickAssembler65CE02.main2(new String[]{source.toString(), "-o", binary.toString()}) != 0)
            throw new IOException("Unable to assemble " + source);
        byte[] image = Files.readAllBytes(binary);
        if (image.length + 0x1000 > TARGET || word(image, 0) != 0x1000) throw new IOException("Unexpected code layout");
        var cpu = new InProcess6502Runtime();
        for (int i = 0; i < samples.size(); i++) {
            int pos = 2 + i * 8;
            Code code = new Code(word(image, pos), word(image, pos + 2), word(image, pos + 4), word(image, pos + 6));
            Sample sample = samples.get(i);
            Result result = sample.result();
            int bytes = sample.row.irq() ? (sample.row.signature.endsWith("entry") ? code.split - code.start
                    : code.stop - code.split) : code.end - code.start - 1;
            result.bytes = Math.max(bytes, result.bytes);
            for (int sp : STACKS) for (int carry = 0; carry <= 1; carry++) {
                var vector = new Vector(cpu, image, sample, code, sp, carry);
                result.vectors++;
                try {
                    vector.run();
                } catch (IllegalStateException ex) {
                    result.failures++;
                    if (vector.edge) result.edgeFailures++;
                    if (result.first.isEmpty()) result.first = "profile=" + sample.profile + " offset=" + sample.offset()
                            + " SP=" + sp + " carry=" + carry + " " + ex.getMessage();
                }
            }
        }
    }

    private static void check(int expected, int actual, String label) {
        if (expected != actual) throw new IllegalStateException(label + " expected " + expected + " got " + actual);
    }

    /** Independent execution expectations. A sentinel is placed after each body and excluded from cycles. */
    private static final class Vector {
        final InProcess6502Runtime cpu;
        final byte[] ram;
        final Sample sample;
        final Code code;
        final int sp, carry;
        final String name;
        boolean edge;

        Vector(InProcess6502Runtime cpu, byte[] image, Sample sample, Code code, int sp, int carry) {
            this.cpu = cpu;
            this.ram = cpu.getMemory();
            this.sample = sample;
            this.code = code;
            this.sp = sp;
            this.carry = carry;
            name = sample.row.signature;
            Arrays.fill(ram, (byte) 0x5a);
            // A broken zero-length loop can copy an entire page while preserving SP.
            // Distinct canaries make that visible even when the expected data is empty.
            Arrays.fill(ram, 0x100, 0x200, (byte) 0x3c);
            Arrays.fill(ram, MEMORY, MEMORY + 256, (byte) 0xb1);
            System.arraycopy(image, 2, ram, 0x1000, image.length - 2);
            cpu.resetTo(code.start);
            cpu.setStackPointer(sp);
            cpu.setStatus(0x20 | carry);
            cpu.setAccumulator(name.contains("idxbool") ? carry : 0xa6 ^ sample.offset());
            cpu.setX(0x37 ^ sample.offset());
            cpu.setY(sample.offset());
        }

        void run() {
            if (sample.row.irq()) interrupt();
            else if (sample.row.far()) far();
            else if (sample.row.call() || sample.row.store()) pointer();
            else stack();
        }

        long until(int target) {
            long before = cpu.getCycles();
            for (int steps = 0; steps < 5000; steps++) {
                int pc = cpu.getProgramCounter();
                if (pc == target) return cpu.getCycles() - before;
                if (pc < code.start || pc >= code.end || ram[pc] == 0)
                    throw new IllegalStateException("PC $" + Integer.toHexString(pc) + " instead of $" + Integer.toHexString(target));
                cpu.step();
            }
            throw new IllegalStateException("Instruction limit");
        }

        void memory(byte[] expected) {
            int diff = Arrays.mismatch(expected, ram);
            if (diff >= 0) check(expected[diff] & 255, ram[diff] & 255, "RAM $" + Integer.toHexString(diff));
        }

        int stackAt(int offset) { return 0x100 + ((sp + offset) & 255); }

        void stack() {
            var match = STACK.matcher(name);
            if (!match.find()) throw new IllegalArgumentException("Unmodeled operation " + name);
            boolean push = match.group(1).equals("push"), pull = match.group(1).equals("pull");
            boolean padding = match.group(2).equals("padding"), store = name.startsWith("_stackidx");
            int width = switch (match.group(2)) {
                case "padding" -> Integer.decode(match.group(3).replace("$", "0x"));
                case "struct" -> match.group(3).startsWith("v") ? sample.size() : Integer.parseInt(match.group(3));
                case "dword", "sdword" -> 4;
                case "word", "sword", "ptr" -> 2;
                default -> 1;
            };
            int first = push ? 1 - width : pull ? 1 : 3 + sample.offset();
            edge = width == 0 || sp + first < 0 || sp + first + width > 256;
            boolean indirect = name.contains("derefidx");
            int src = indirect ? BASE + sample.offset() : MEMORY;
            if (indirect) ram[MEMORY] = (byte) sample.offset();
            if (name.contains("struct_vbuyy")) cpu.setY(width);
            if (name.endsWith("vboyy")) cpu.setY(cpu.getAccumulator());
            int actualWidth = indirect || name.endsWith("vwum1") && push ? 2 : name.endsWith("vbuaa") && push ? 1 : width;
            byte[] data = new byte[width];
            for (int i = 0; i < width; i++) {
                int value = 0x81 + 73 * i + 13 * sample.profile + 3 * carry;
                if (name.contains("idxbool")) value = carry;
                if (i >= actualWidth) value = 0;
                if (name.endsWith("aa") || name.endsWith("yy")) value = i == 0 ? cpu.getAccumulator() : 0;
                if (name.endsWith("vdsc2")) value = 0xb644a781 >>> (8 * i);
                if (name.endsWith("vbsc1")) value = (byte) sample.size() >> (8 * i);
                data[i] = (byte) value;
                if (push || store) {
                    if (i < actualWidth) ram[src + i] = data[i];
                } else ram[stackAt(first + i)] = data[i];
            }
            byte[] expected = ram.clone();
            if (!padding) for (int i = 0; i < width; i++) {
                if (push || store) expected[stackAt(first + i)] = data[i];
                else if (name.contains("m1=")) expected[MEMORY + i] = data[i];
            }
            sample.result().cycles += until(code.stop);
            check((sp + (push ? -width : pull ? width : 0)) & 255, cpu.getStackPointer(), "SP");
            if (name.contains("aa=")) check(data[0] & 255, cpu.getAccumulator(), "A");
            if (name.contains("yy=")) check(data[0] & 255, cpu.getY(), "Y");
            memory(expected);
        }

        void pointer() {
            boolean call = sample.row.call(), indexed = name.contains("derefidx");
            int a = cpu.getAccumulator(), x = cpu.getX(), y = cpu.getY();
            int target = TARGET + sample.profile * 0x11;
            if (name.contains("derefidx_vbuc1")) cpu.setY(0x42 ^ sample.offset());
            writeWord(ram, ZP, indexed ? BASE : target);
            writeWord(ram, indexed ? BASE + sample.offset() : sample.ptr(), target);
            ram[target] = 0x60; // RTS for calls or a canary for stores
            byte[] expected = ram.clone();
            if (call) {
                sample.result().cycles += until(target);
                check((sp - 2) & 255, cpu.getStackPointer(), "callee SP");
                if (cpu.getAccumulator() != a || cpu.getX() != x || cpu.getY() != y) sample.result().clobbers++;
                cpu.step();
                check(code.stop, cpu.getProgramCounter(), "RTS destination");
            } else {
                sample.result().cycles += until(code.stop);
                expected[target] = (byte) (name.endsWith("xx") ? x : a);
            }
            check(sp, cpu.getStackPointer(), "SP");
            for (int i = 0xfd; i <= 0xff; i++) expected[i] = ram[i];
            for (int i = 0; i < (call ? 3 : 1); i++) expected[stackAt(-i)] = ram[stackAt(-i)];
            if (sample.original && sample.row.directory.equals("mos6502-selfmod"))
                writeWord(expected, code.stop - 2, target);
            memory(expected);
        }

        void far() {
            int p = code.start;
            check(6, code.stop - p, "far call length");
            check(0x20, ram[p] & 255, "JSR");
            check(sample.farAddress(), word(ram, p + 3), "inline address");
            check(sample.offset(), ram[p + 5] & 255, "inline bank");
            sample.result().cycles += until(0xff6e);
            check((sp - 2) & 255, cpu.getStackPointer(), "ROM SP");
            check(p + 2, (ram[stackAt(-1)] & 255) | ((ram[stackAt(0)] & 255) << 8), "return address");
        }

        void interrupt() {
            int a = cpu.getAccumulator(), x = cpu.getX(), y = cpu.getY(), flags = 0x60 | carry;
            ram[stackAt(1)] = (byte) flags;
            ram[stackAt(2)] = (byte) code.stop;
            ram[stackAt(3)] = (byte) (code.stop >>> 8);
            byte[] expected = ram.clone();
            long entryCycles = until(code.split);
            int mask = sample.profile;
            if ((mask & 1) != 0) cpu.setAccumulator(a ^ 255);
            if ((mask & 2) != 0) cpu.setX(x ^ 255);
            if ((mask & 4) != 0) cpu.setY(y ^ 255);
            long exitCycles = until(code.stop);
            sample.result().cycles += name.endsWith("entry") ? entryCycles : exitCycles;
            check((sp + 3) & 255, cpu.getStackPointer(), "RTI SP");
            check(flags, cpu.getStatus(), "RTI P");
            check(a, cpu.getAccumulator(), "RTI A");
            check(x, cpu.getX(), "RTI X");
            check(y, cpu.getY(), "RTI Y");
            if (sample.original) {
                int field = code.split + 1;
                if ((mask & 1) != 0) { expected[field] = (byte) a; field += 2; }
                if ((mask & 2) != 0) { expected[field] = (byte) x; field += 2; }
                if ((mask & 4) != 0) expected[field] = (byte) y;
            } else for (int i = 0; i < 3; i++) expected[stackAt(-i)] = ram[stackAt(-i)];
            memory(expected);
        }
    }
}
