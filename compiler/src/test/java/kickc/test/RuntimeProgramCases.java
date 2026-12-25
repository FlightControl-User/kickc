package kickc.test;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Names are relative to src/test/kc/compiler. Fixtures are shared across compiler modes. */
final class RuntimeProgramCases {
    private RuntimeProgramCases() {}

    static final Map<String, RuntimeExpectations> ALL = cases();

    private static Map<String, RuntimeExpectations> cases() {
        var cases = new LinkedHashMap<String, RuntimeExpectations>() {
            @Override
            public RuntimeExpectations put(String name, RuntimeExpectations fixture) {
                if (containsKey(name)) throw new IllegalStateException("Duplicate RT case " + name);
                return super.put(name, fixture);
            }
        };
        RuntimeProgramsA.register(cases);
        RuntimeProgramsB.register(cases);
        RuntimeProgramsC.register(cases);
        RuntimeProgramsD.register(cases);
        RuntimeDisplayCases.register(cases);
        RuntimeColorCases.register(cases);
        RuntimeConsoleCases.register(cases);
        RuntimeScreenCases.register(cases);
        RuntimeAssemblyCases.register(cases);
        RuntimeStructureCases.register(cases);
        RuntimeTextCases.register(cases);
        RuntimeIndexCases.register(cases);
        RuntimeOutputCases.register(cases);
        RuntimeMemoryCases.register(cases);
        if (cases.size() != 722)
            throw new IllegalStateException("Expected 722 migrated RT cases, found " + cases.size());
        return Collections.unmodifiableMap(cases);
    }

    static RuntimeExpectations screen() {
        return new RuntimeExpectations().fillMemory(0x0400, 1024, 0xa5)
                .guard(0x03ff, 1).guard(0x0800, 1).limitStack(64);
    }

    static RuntimeExpectations bytes(int... values) {
        return screen().expectBytes(0x0400, values);
    }

    static RuntimeExpectations hex(String hex) {
        return screen().expectHex(0x0400, hex);
    }

    static RuntimeExpectations text(String text) {
        return screen().expectText(0x0400, text);
    }
}
