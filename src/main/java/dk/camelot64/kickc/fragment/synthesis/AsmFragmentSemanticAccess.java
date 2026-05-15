package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOpSequence;
import dk.camelot64.kickc.fragment.microop.RegisterId;

/**
 * Semantic access object produced from an {@link dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr}.
 * <p>
 * This is a compatibility-first semantic access hierarchy. It still mirrors the current
 * generator-facing location/binding/immediate/preamble data shape so existing generators can
 * migrate incrementally, but the concrete subclasses now distinguish semantic access kinds.
 */
sealed abstract class AsmFragmentSemanticAccess permits
        AsmFragmentRegisterAccess,
        AsmFragmentDirectAccess,
        AsmFragmentIndexedAccess,
        AsmFragmentDerefAccess,
        AsmFragmentLiteralAccess {

    final AsmFragmentGeneratorLocation location;
    final String binding;
    final String immediateValue;
    final MicroOpSequence preamble;

    AsmFragmentSemanticAccess(AsmFragmentGeneratorLocation location, String binding,
                              String immediateValue, MicroOpSequence preamble) {
        this.location = location;
        this.binding = binding;
        this.immediateValue = immediateValue;
        this.preamble = preamble == null ? MicroOpSequence.builder().build() : preamble;
    }

    boolean isMemoryLike() {
        return location == AsmFragmentGeneratorLocation.MEMORY || location == AsmFragmentGeneratorLocation.ZEROPAGE;
    }

    boolean isRegisterLike() {
        return this instanceof AsmFragmentRegisterAccess;
    }

    boolean isIndexedLike() {
        return this instanceof AsmFragmentIndexedAccess;
    }

    boolean isDerefLike() {
        return this instanceof AsmFragmentDerefAccess;
    }

    boolean hasImmediateValue() {
        return immediateValue != null;
    }

    boolean isZeroImmediate() {
        return "0".equals(immediateValue);
    }

    String formatAsmOperand() {
        if (immediateValue != null) return "#" + immediateValue;
        return switch (location) {
            case CONSTANT -> binding == null ? null : "#{" + binding + "}";
            case MEMORY, ZEROPAGE -> binding == null ? null : "{" + binding + "}";
            default -> null;
        };
    }

    Addr toDirectAddr() {
        if (immediateValue != null) return Addr.imm("#" + immediateValue);
        return switch (location) {
            case CONSTANT -> binding == null ? null : Addr.imm("#{" + binding + "}");
            case MEMORY -> binding == null ? null : Addr.abs(binding);
            case ZEROPAGE -> binding == null ? null : Addr.zp(binding);
            default -> null;
        };
    }
}

final class AsmFragmentRegisterAccess extends AsmFragmentSemanticAccess {

    final RegisterId registerId;

    AsmFragmentRegisterAccess(AsmFragmentGeneratorLocation location, RegisterId registerId) {
        super(location, null, null, MicroOpSequence.builder().build());
        this.registerId = registerId;
    }
}

final class AsmFragmentDirectAccess extends AsmFragmentSemanticAccess {

    AsmFragmentDirectAccess(AsmFragmentGeneratorLocation location, String binding) {
        super(location, binding, null, MicroOpSequence.builder().build());
    }

    AsmFragmentDirectAccess(AsmFragmentGeneratorLocation location, String binding, MicroOpSequence preamble) {
        super(location, binding, null, preamble);
    }
}

final class AsmFragmentIndexedAccess extends AsmFragmentSemanticAccess {

    final AsmFragmentGeneratorLocation pointerLocation;
    final AsmFragmentGeneratorLocation indexLocation;
    final String indexBinding;

    AsmFragmentIndexedAccess(AsmFragmentGeneratorLocation location,
                             String binding,
                             AsmFragmentGeneratorLocation pointerLocation,
                             AsmFragmentGeneratorLocation indexLocation,
                             String indexBinding,
                             MicroOpSequence preamble) {
        super(location, binding, null, preamble);
        this.pointerLocation = pointerLocation;
        this.indexLocation = indexLocation;
        this.indexBinding = indexBinding;
    }
}

final class AsmFragmentDerefAccess extends AsmFragmentSemanticAccess {

    final AsmFragmentGeneratorLocation pointerLocation;
    final AsmFragmentGeneratorLocation indexLocation;
    final String indexBinding;

    AsmFragmentDerefAccess(AsmFragmentGeneratorLocation location,
                           String binding,
                           AsmFragmentGeneratorLocation pointerLocation,
                           AsmFragmentGeneratorLocation indexLocation,
                           String indexBinding,
                           MicroOpSequence preamble) {
        super(location, binding, null, preamble);
        this.pointerLocation = pointerLocation;
        this.indexLocation = indexLocation;
        this.indexBinding = indexBinding;
    }
}

final class AsmFragmentLiteralAccess extends AsmFragmentSemanticAccess {

    final String literalValue;

    AsmFragmentLiteralAccess(String literalValue) {
        super(AsmFragmentGeneratorLocation.CONSTANT, null, literalValue, MicroOpSequence.builder().build());
        this.literalValue = literalValue;
    }
}


