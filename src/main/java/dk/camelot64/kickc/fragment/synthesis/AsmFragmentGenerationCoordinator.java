package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;

import java.util.ArrayList;

/**
 * Shared entry-point coordinator for fragment generation.
 * <p>
 * This is the single integration seam between the public synthesizer facade and
 * the internal generation pipeline. The facade hands over either a signature
 * string or an already-typed signature, and this coordinator performs the
 * canonical parse → generate hand-off before the lower layers return the final
 * template.
 * <p>
 * Today the lower pipeline is still implemented by {@link AsmFragmentTableGenerator};
 * as Stage 8 migrates template-emitting generators into direct goal builders, that
 * evolution stays behind this seam instead of leaking back into
 * {@link AsmFragmentTemplateSynthesizer}.
 */
final class AsmFragmentGenerationCoordinator {

    private final TargetCpu targetCpu;

    AsmFragmentGenerationCoordinator(TargetCpu targetCpu) {
        this.targetCpu = targetCpu;
    }

    Generation generate(String signature, AsmFragmentSignature typedSignature) {
        AsmFragmentSignature effectiveSignature = typedSignature;
        if (effectiveSignature == null) {
            effectiveSignature = parse(signature);
        }
        if (effectiveSignature == null) {
            return null;
        }
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(effectiveSignature, targetCpu);
        if (template == null) {
            return null;
        }
        return new Generation(effectiveSignature, template);
    }

    private AsmFragmentSignature parse(String signature) {
        try {
            return AsmFragmentSignature.parse(signature);
        } catch (Exception ignored) {
            return null;
        }
    }

    record Generation(AsmFragmentSignature typedSignature, AsmFragmentTemplate template) {
        AsmFragmentSynthesisResult toSynthesisResult() {
            return new AsmFragmentSynthesisResult(template, false, false, null, new ArrayList<>());
        }
    }
}

