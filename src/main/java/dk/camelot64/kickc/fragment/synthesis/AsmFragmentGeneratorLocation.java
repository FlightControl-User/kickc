package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;

import java.util.Map;

/** Storage locations encoded by the suffix of a signature variable. */
public enum AsmFragmentGeneratorLocation {
    REG_A(ResourceNode.A), REG_X(ResourceNode.X), REG_Y(ResourceNode.Y), REG_Z(ResourceNode.Z),
    ZEROPAGE(ResourceNode.M), MEMORY(ResourceNode.M), CONSTANT(null);

    private static final Map<String, AsmFragmentGeneratorLocation> REGISTERS = Map.of(
            "aa", REG_A, "xx", REG_X, "yy", REG_Y, "zz", REG_Z);

    private final ResourceNode destination;

    AsmFragmentGeneratorLocation(ResourceNode destination) { this.destination = destination; }

    public ResourceNode destination() { return destination; }

    public static AsmFragmentGeneratorLocation fromSignatureVar(String varName) {
        if (varName == null || varName.length() < 2) return null;
        var register = REGISTERS.get(varName.substring(varName.length() - 2));
        if (register != null) return register;
        char index = varName.charAt(varName.length() - 1);
        if (index < '1' || index > '6') return null;
        return switch (varName.charAt(varName.length() - 2)) {
            case 'z' -> ZEROPAGE;
            case 'm' -> MEMORY;
            case 'c' -> CONSTANT;
            default -> null;
        };
    }

    public boolean isRegister() {
        return destination != null && destination != ResourceNode.M;
    }
}
