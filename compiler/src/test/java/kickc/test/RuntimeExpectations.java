package kickc.test;

import kickc.runtime.RuntimeTestResult;
import kickc.runtime.RuntimeMemoryMonitor;
import kickc.runtime.RuntimeTestResult.Observation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.HexFormat;
import java.util.Map;
import java.util.HashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Inputs are applied after loading the PRG. Checks are reused for every mode and repetition. */
final class RuntimeExpectations {
    private final List<Consumer<byte[]>> inputs = new ArrayList<>();
    private final List<Check> checks = new ArrayList<>();
    private final List<Consumer<RuntimeMemoryMonitor>> permissions = new ArrayList<>();
    private final List<BiConsumer<RuntimeExpectations, Map<String, Integer>>> linked = new ArrayList<>();
    private boolean writesResult;

    RuntimeExpectations stackParameters() {
        permissions.add(RuntimeMemoryMonitor::allowStackParameters);
        return this;
    }

    RuntimeExpectations allowWrites(int address, int count) {
        permissions.add(monitor -> monitor.allow(address, count));
        return this;
    }

    RuntimeExpectations expectWord(int address, int value) {
        return expectBytes(address, value & 255, (value >>> 8) & 255);
    }

    RuntimeExpectations expectHex(int address, String hex) {
        return expectBytes(address, HexFormat.of().parseHex(hex.replaceAll("\\s+", "")));
    }

    RuntimeExpectations expectText(int address, String text) {
        byte[] codes = new byte[text.length()];
        for (int i = 0; i < codes.length; i++)
            codes[i] = (byte) RuntimeAlgorithmChecks.screenCode(text.charAt(i));
        return expectBytes(address, codes);
    }

    RuntimeExpectations expectPointer(int address, String symbol, int offset) {
        linked.add((run, symbols) -> run.expectWord(address, lookup(symbols, symbol) + offset));
        return this;
    }

    RuntimeExpectations expectLowByte(int address, String symbol, int offset) {
        linked.add((run, symbols) -> run.expectBytes(address, (lookup(symbols, symbol) + offset) & 255));
        return this;
    }

    RuntimeExpectations expectSymbolBytes(String symbol, int... values) {
        return expectSymbolBytes(symbol, bytes(values));
    }

    RuntimeExpectations expectSymbolBytes(String symbol, byte[] values) {
        byte[] copy = values.clone();
        linked.add((run, symbols) -> run.expectBytes(lookup(symbols, symbol), copy));
        return this;
    }

    RuntimeExpectations expectSymbolFill(String symbol, int offset, int count, int value) {
        linked.add((run, symbols) -> run.expectFill(lookup(symbols, symbol) + offset, count, value));
        return this;
    }

    RuntimeExpectations expectPageAligned(String symbol) {
        linked.add((run, symbols) -> {
            int address = lookup(symbols, symbol);
            if ((address & 255) != 0)
                throw new AssertionError(symbol + " is not page-aligned at $" + Integer.toHexString(address));
        });
        return this;
    }

    /** Sparse counts in a zero-initialized array. Require stores for nonzero bytes. */
    RuntimeExpectations expectSymbolSnapshot(String symbol, byte[] values) {
        byte[] copy = values.clone();
        linked.add((run, symbols) -> {
            int address = lookup(symbols, symbol);
            run.expectSnapshot(address, copy);
            for (int i = 0; i < copy.length; i++) {
                if (copy[i] != 0) run.requireWrites(address + i, 1);
            }
        });
        return this;
    }

    private static int lookup(Map<String, Integer> symbols, String name) {
        Integer address = symbols.get(name);
        if (address == null) throw new AssertionError("Missing linked symbol " + name);
        return address;
    }

    /** Resolve addresses afresh for each compilation. Never mutate the shared case. */
    RuntimeExpectations resolve(java.io.File symbolFile) throws java.io.IOException {
        if (linked.isEmpty()) return this;
        var symbols = new HashMap<String, Integer>();
        var label = java.util.regex.Pattern.compile("\\.label\\s+([^\\s=]+)\\s*=\\s*\\$([a-fA-F0-9]+)");
        String scope = "";
        for (String line : java.nio.file.Files.readAllLines(symbolFile.toPath())) {
            if (line.strip().equals("}")) {
                scope = scope.substring(0, scope.lastIndexOf('.', scope.length() - 2) + 1);
                continue;
            }
            var match = label.matcher(line);
            if (match.find()) {
                String name = scope + match.group(1);
                symbols.put(name, Integer.parseInt(match.group(2), 16));
                if (line.stripTrailing().endsWith("{")) scope = name + ".";
            }
        }
        var run = new RuntimeExpectations();
        run.inputs.addAll(inputs);
        run.checks.addAll(checks);
        run.permissions.addAll(permissions);
        run.writesResult = writesResult;
        linked.forEach(bind -> bind.accept(run, symbols));
        return run;
    }

    RuntimeExpectations requireWrites(int address, int count) {
        permissions.add(monitor -> monitor.requireWrites(address, count));
        return this;
    }

    RuntimeExpectations guard(int address, int count) {
        permissions.add(monitor -> monitor.guard(address, count));
        return this;
    }

    RuntimeExpectations limitStack(int bytes) {
        permissions.add(monitor -> monitor.limitStack(bytes));
        return this;
    }

    void configure(RuntimeMemoryMonitor monitor, List<TestRuntimeBase.MemoryRegion> result) {
        permissions.forEach(permission -> permission.accept(monitor));
        // A mapped screen may also appear in Result. Only the explicit Result
        // checks authorize writing an entire segment.
        if (writesResult) {
            if (result.size() != 1) throw new AssertionError("Expected one Result range, got " + result);
            var range = result.get(0);
            monitor.requireWrites(range.start(), range.end() - range.start() + 1);
            if (range.end() < 0xffff) monitor.guard(range.end() + 1, 1);
        }
    }

    @FunctionalInterface
    private interface Check {
        Observation evaluate(byte[] before, byte[] after, List<TestRuntimeBase.MemoryRegion> result);
    }

    RuntimeExpectations initialize(int address, byte[] values) {
        byte[] copy = values.clone();
        inputs.add(ram -> System.arraycopy(copy, 0, ram, address, copy.length));
        return this;
    }

    RuntimeExpectations initialize(int address, int... values) {
        return initialize(address, bytes(values));
    }

    RuntimeExpectations fillMemory(int address, int count, int value) {
        byte[] block = new byte[count];
        Arrays.fill(block, checkedByte(value));
        return initialize(address, block);
    }

    RuntimeExpectations expectBytes(int address, int... values) {
        return expectBytes(address, bytes(values));
    }

    RuntimeExpectations expectBytes(int address, byte[] values) {
        return requireWrites(address, values.length).expectSnapshot(address, values);
    }

    /** Compare a sparse output buffer whose writable cells are declared separately. */
    RuntimeExpectations expectSnapshot(int address, byte[] values) {
        byte[] copy = values.clone();
        checks.add((before, after, result) -> compare("bytes", address, copy, 0, after, copy.length));
        return this;
    }

    RuntimeExpectations expectFill(int address, int count, int value) {
        byte[] block = new byte[count];
        Arrays.fill(block, checkedByte(value));
        return expectBytes(address, block);
    }

    RuntimeExpectations expectUnchanged(int address, int count) {
        guard(address, count);
        checks.add((before, after, result) -> compare("unchanged", address, before, address, after, count));
        return this;
    }

    RuntimeExpectations expectResult(int... values) {
        byte[] expected = bytes(values);
        return resultCheck(expected.length, (ram, address) ->
                compare("Result", address, expected, 0, ram, expected.length));
    }

    RuntimeExpectations check(String name, Consumer<byte[]> assertion) {
        checks.add((before, after, result) -> assertion(name, null, () -> assertion.accept(after)));
        return this;
    }

    RuntimeExpectations checkResult(String name, int length, java.util.function.ObjIntConsumer<byte[]> assertion) {
        return resultCheck(length, (ram, address) -> assertion(name, address, () -> assertion.accept(ram, address)));
    }

    private RuntimeExpectations resultCheck(int length, java.util.function.BiFunction<byte[], Integer, Observation> check) {
        writesResult = true;
        checks.add((before, after, ranges) -> {
            if (ranges.size() != 1 || ranges.get(0).end() - ranges.get(0).start() + 1 != length)
                return new Observation("Result segment", null, "one range of " + length + " bytes", ranges.toString());
            return check.apply(after, ranges.get(0).start());
        });
        return this;
    }

    void seed(byte[] ram) {
        if (checks.isEmpty()) throw new IllegalStateException("Runtime case has no expectations");
        inputs.forEach(input -> input.accept(ram));
    }

    List<Observation> evaluate(byte[] before, byte[] after, List<TestRuntimeBase.MemoryRegion> result) {
        return checks.stream().map(check -> check.evaluate(before, after, result)).toList();
    }

    private static Observation assertion(String name, Integer address, Runnable check) {
        try {
            check.run();
            return new Observation(name, address, "pass", "pass");
        } catch (AssertionError failure) {
            return new Observation(name, address, "pass", failure.toString());
        }
    }

    private static Observation compare(String name, int address, byte[] expected, int offset, byte[] actual, int length) {
        if (length <= 0) throw new IllegalArgumentException("Expected a non-empty range");
        Objects.checkFromIndexSize(address, length, actual.length);
        int mismatch = Arrays.mismatch(expected, offset, offset + length, actual, address, address + length);
        // Keep large reports readable and identify the first wrong byte even in a 1 KB region.
        if (mismatch >= 0)
            return new Observation(name, address + mismatch, RuntimeTestResult.hex(expected, offset + mismatch, 1),
                    RuntimeTestResult.hex(actual, address + mismatch, 1));
        String value = length > 32 ? length + " matching bytes" : RuntimeTestResult.hex(expected, offset, length);
        return new Observation(name, address, value, value);
    }

    private static byte checkedByte(int value) {
        if (value < 0 || value > 255) throw new IllegalArgumentException("Expected unsigned byte, got " + value);
        return (byte) value;
    }

    private static byte[] bytes(int[] values) {
        byte[] bytes = new byte[values.length];
        for (int i = 0; i < values.length; i++) bytes[i] = checkedByte(values[i]);
        return bytes;
    }
}
