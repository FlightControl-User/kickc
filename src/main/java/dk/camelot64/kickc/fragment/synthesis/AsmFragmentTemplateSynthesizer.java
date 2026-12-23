package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.CompileLog;
import dk.camelot64.kickc.fragment.*;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses;
import dk.camelot64.kickc.fragment.synthesis.graph.ConsumerRequirement;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.TargetCpu;

import java.io.File;
import java.nio.file.Path;
import java.util.*;

/**
 * Provides fragment templates from their signature.
 * <p>
 * This class is the public facade over the fragment-generation pipeline.
 * Exact platform and CPU overrides win. The compiler supplies packaged ABI
 * assembly for calls and interrupts and synthesizes value operations.
 */
public class AsmFragmentTemplateSynthesizer {

    /** Signature-only queries can reuse the result without reparsing. Bound instances may need different schedules. */
    private final Map<String, AsmFragmentSynthesisResult> lookups = new HashMap<>();

    /** Successful templates are shared only for the same shape and proven address facts. */
    private final Map<TemplateKey, AsmFragmentTemplate> generated = new HashMap<>();

    /** Target CPU used by the generation pipeline. */
    private final TargetCpu targetCpu;
    private final FragmentOverrides overrides;

    public AsmFragmentTemplateSynthesizer(TargetCpu targetCpu, Path baseFragmentFolder) {
        this(targetCpu, baseFragmentFolder, null);
    }

    AsmFragmentTemplateSynthesizer(TargetCpu targetCpu, Path baseFragmentFolder, String platform) {
        this.overrides = FragmentOverrides.load(baseFragmentFolder, platform, targetCpu);
        this.targetCpu = targetCpu;
    }

    /** Number of successful signature-only lookups cached for diagnostics. */
    public int getSize() {
        return lookups.size();
    }

    public AsmFragmentInstance getFragmentInstance(AsmFragmentInstanceSpec instanceSpec, CompileLog log) {
        return getFragmentInstance(instanceSpec, log, null);
    }

    /** Existing statement liveness can select a register-preserving arithmetic schedule. */
    public AsmFragmentInstance getFragmentInstance(AsmFragmentInstanceSpec instanceSpec, CompileLog log,
                                                   Integer statementIndex) {
        String signature = instanceSpec.getSignature();
        AsmFragmentTemplate template = generateTemplate(signature, instanceSpec.getTypedSignature(), instanceSpec, statementIndex);
        if (template != null) {
            return new AsmFragmentInstance(
                    instanceSpec.getProgram(),
                    signature,
                    instanceSpec.getCodeScope(),
                    template,
                    instanceSpec.getBindings());
        }
        var stats = FragmentAStarSolver.generationStats();
        if (stats != null && stats.budgetExhausted())
            throw new SearchLimitException(signature, stats.expanded());
        throw new UnknownFragmentException(signature);
    }

    /** The selected override or generated template, if one exists. Failed searches remain retryable. */
    public Collection<AsmFragmentSynthesisResult> getBestTemplates(String signature, CompileLog log) {
        var result = lookups.get(signature);
        if (result != null && !FragmentAStarSolver.detailedDiagnosticsEnabled()) {
            AsmFragmentTableGenerator.resetThreadDiagnostics();
            return List.of(result);
        }
        AsmFragmentTemplate template = generateTemplate(signature, null);
        if (template == null) return List.of();
        result = new AsmFragmentSynthesisResult(template, overrides.entries().containsKey(signature));
        lookups.put(signature, result);
        return List.of(result);
    }

    /**
     * Shared parse -> generate seam used by facade methods and diagnostics tooling.
     */
    AsmFragmentTemplate generateTemplate(String signature, AsmFragmentSignature typedSignature) {
        return generateTemplate(signature, typedSignature, null, null);
    }

    private AsmFragmentTemplate generateTemplate(String signature, AsmFragmentSignature typedSignature,
                                                  AsmFragmentInstanceSpec instance, Integer statementIndex) {
        AsmFragmentTableGenerator.resetThreadDiagnostics();
        var entry = overrides.entries().get(signature);
        if (entry != null) return entry.template();
        AsmFragmentSignature effective = typedSignature != null && signature.equals(typedSignature.getName())
                ? typedSignature : parse(signature);
        if (effective == null) return null;
        var facts = instance != null && effective instanceof AsmFragmentSignature.Assignment
                ? FragmentBindingAddresses.resolve(instance) : FragmentAddresses.UNKNOWN;
        var addresses = FragmentIndexRanges.forSignature(effective, facts);
        boolean trace = FragmentAStarSolver.detailedDiagnosticsEnabled();
        var next = effective instanceof AsmFragmentSignature.Assignment a
                && AsmFragmentSignatureExpr.unwrapPar(a.getLValue()) instanceof AsmFragmentSignatureExpr.Variable
                ? FragmentRegisterPressure.consumer(instance, statementIndex) : null;
        var key = TemplateKey.of(signature, effective, addresses, next);
        // computeIfAbsent leaves failures (including incomplete searches) eligible for retry.
        var normal = trace ? AsmFragmentTableGenerator.generate(effective, targetCpu, addresses, next)
                : generated.computeIfAbsent(key, k -> AsmFragmentTableGenerator.generate(effective, targetCpu, addresses, next));
        if (normal == null || statementIndex == null || !(effective instanceof AsmFragmentSignature.Assignment assignment)
                || next == null && !(AsmFragmentSignatureExpr.unwrapPar(assignment.getRValue()) instanceof AsmFragmentSignatureExpr.Binary))
            return normal;

        var live = FragmentRegisterPressure.conflicts(instance, statementIndex, normal);
        if (live.isEmpty()) return normal;
        var preferred = trace ? AsmFragmentTableGenerator.generateAssignment(assignment, targetCpu, addresses, live, next)
                : generated.computeIfAbsent(key.preserving(live),
                        k -> AsmFragmentTableGenerator.generateAssignment(assignment, targetCpu, addresses, live, next));
        // When the pressure cannot be relieved, keep the original clobber visible
        // to the allocator, which can reject that register allocation as before.
        return preferred == null ? normal : preferred;
    }

    /** A rendered binary expression can omit grouping. Keep the typed tree shape as well. */
    private record TemplateKey(String signature, Object left, Object right, FragmentAddresses addresses,
                               ConsumerRequirement next, Set<ResourceNode> live) {
        TemplateKey preserving(Set<ResourceNode> registers) {
            return new TemplateKey(signature, left, right, addresses, next, registers);
        }

        static TemplateKey of(String name, AsmFragmentSignature sig, FragmentAddresses addresses, ConsumerRequirement next) {
            if (sig instanceof AsmFragmentSignature.Assignment a)
                return new TemplateKey(name, shape(a.getLValue()), shape(a.getRValue()), addresses, next, Set.of());
            if (sig instanceof AsmFragmentSignature.ConditionalJump j)
                return new TemplateKey(name, shape(j.getCondition()), shape(j.getLabel()), addresses, next, Set.of());
            return new TemplateKey(name, sig.getClass(), null, addresses, next, Set.of());
        }

        private record Branch(Class<?> type, Object first, Object second) {}

        private static Object shape(AsmFragmentSignatureExpr expr) {
            if (expr == null) return null;
            if (expr instanceof AsmFragmentSignatureExpr.Binary b)
                return new Branch(b.getClass(), shape(b.getLeft()), shape(b.getRight()));
            if (expr instanceof AsmFragmentSignatureExpr.Unary u)
                return new Branch(u.getClass(), shape(u.getOperand()), null);
            if (expr instanceof AsmFragmentSignatureExpr.DerefIdx i)
                return new Branch(i.getClass(), shape(i.getPointer()), shape(i.getIndex()));
            if (expr instanceof AsmFragmentSignatureExpr.DerefSimple d)
                return new Branch(d.getClass(), shape(d.getPointer()), null);
            if (expr instanceof AsmFragmentSignatureExpr.Par p)
                return new Branch(p.getClass(), shape(p.getInner()), null);
            return expr.getClass();
        }
    }

    private static AsmFragmentSignature parse(String signature) {
        try {
            return AsmFragmentSignature.parse(signature);
        } catch (Exception ignored) {
            return null;
        }
    }

    /** Only explicitly selected templates are part of the production file inventory. */
    public File[] allFragmentFiles() {
        return overrides.entries().values().stream().map(entry -> entry.path().toFile()).sorted().toArray(File[]::new);
    }

    /**
     * Fix all newlines in the body.
     * - Removes all '\r'
     * - Removes all trailing newlines
     *
     * @param body The body
     * @return The body with fixed newlines
     */
    public static String fixNewlines(String body) {
        body = body.replace("\r", "");
        while (body.length() > 0 && body.charAt(body.length() - 1) == '\n') {
            body = body.substring(0, body.length() - 1);
        }
        return body;
    }

    /** An incomplete search must never be memoized as an unsupported register allocation. */
    public static class SearchLimitException extends CompileError {
        SearchLimitException(String signature, int expanded) {
            super("A* fragment search reached the expansion limit for " + signature
                    + " (" + expanded + " expanded states)");
        }
    }

    public static class UnknownFragmentException extends RuntimeException {

        private final String signature;

        public UnknownFragmentException(String signature) {
            super("Fragment not found " + signature);
            this.signature = signature;
        }

        public String getFragmentSignature() {
            return signature;
        }
    }
}
