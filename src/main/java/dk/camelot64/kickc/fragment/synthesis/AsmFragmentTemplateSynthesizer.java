package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.CompileLog;
import dk.camelot64.kickc.fragment.*;
import dk.camelot64.kickc.model.TargetCpu;

import java.io.File;
import java.nio.file.Path;
import java.util.*;

/**
 * Provides fragment templates from their signature.
 * <p>
 * This class is the public facade over the fragment-generation pipeline.
 * It accepts a signature string (or pre-parsed typed signature), delegates to
 * the parse/generate coordinator, and wraps the resulting template in the
 * legacy synthesis-graph/instance APIs. There is no disk loading and no
 * regex-synthesis fallback.
 */
public class AsmFragmentTemplateSynthesizer {

    /**
     * Lightweight synthesis graph — populated lazily when
     * {@link #getOrCreateSynthesis} is called (used by usage-statistics tooling).
     */
    private final Map<String, AsmFragmentSynthesis> synthesisGraph;

    /** Shared parse/generate coordinator used by all public entry points. */
    private final AsmFragmentGenerationCoordinator coordinator;

    /** Create synthesizer. */
    public AsmFragmentTemplateSynthesizer(TargetCpu targetCpu, Path fragmentCacheFolder, Path baseFragmentFolder, CompileLog log) {
        this.synthesisGraph = new LinkedHashMap<>();
        this.coordinator = new AsmFragmentGenerationCoordinator(targetCpu);
    }

    /** No-op — no cache to persist. */
    void finalize(CompileLog log) { }

    /**
     * Get the number of signatures that have been looked up so far.
     */
    public int getSize() {
        return synthesisGraph.size();
    }

    public AsmFragmentInstance getFragmentInstance(AsmFragmentInstanceSpec instanceSpec, CompileLog log) {
        String signature = instanceSpec.getSignature();
        AsmFragmentGenerationCoordinator.Generation generation = coordinator.generate(signature, instanceSpec.getTypedSignature());
        if (generation != null) {
            AsmFragmentSynthesisResult result = generation.toSynthesisResult();
            AsmFragmentTemplateUsages.incUsage(result);
            return new AsmFragmentInstance(
                    instanceSpec.getProgram(),
                    signature,
                    instanceSpec.getCodeScope(),
                    result.getFragment(),
                    instanceSpec.getBindings());
        }
        throw new UnknownFragmentException(signature);
    }

    /**
     * Get the best fragment templates for a signature.
     * Uses the generation coordinator only — no disk loading, no synthesis rules.
     *
     * @param signature The signature string
     * @param log       The compile log
     * @return A single-element list with the generated template, or an empty list
     *         if the generator does not handle this signature.
     */
    public Collection<AsmFragmentSynthesisResult> getBestTemplates(String signature, CompileLog log) {
        AsmFragmentGenerationCoordinator.Generation generation = coordinator.generate(signature, null);
        if (generation != null) {
            // Register in synthesis graph for usage-statistics tooling
            getOrCreateSynthesis(signature, log);
            return Collections.singletonList(generation.toSynthesisResult());
        }
        return Collections.emptyList();
    }

    /**
     * Get the entire synthesis graph. Called by usage statistics.
     */
    public Map<String, AsmFragmentSynthesis> getSynthesisGraph() {
        return synthesisGraph;
    }

    /**
     * Get (or lazily create) the synthesis node for a signature.
     * If the generation coordinator can handle the signature, the generated template is
     * registered as the best candidate on the node.
     *
     * @param signature The signature
     * @param log       The compile log
     * @return The synthesis node (never null)
     */
    public AsmFragmentSynthesis getOrCreateSynthesis(String signature, CompileLog log) {
        AsmFragmentSynthesis synthesis = synthesisGraph.get(signature);
        if (synthesis != null) {
            return synthesis;
        }
        synthesis = new AsmFragmentSynthesis(signature);
        synthesisGraph.put(signature, synthesis);
        AsmFragmentGenerationCoordinator.Generation generation = coordinator.generate(signature, null);
        if (generation != null) {
            synthesis.bestTemplateCandidate(generation.toSynthesisResult());
        }
        return synthesis;
    }

    /**
     * Returns an empty array — disk fragment files are no longer used.
     * Kept for API compatibility with {@link AsmFragmentTemplateUsages}.
     */
    public File[] allFragmentFiles() {
        return new File[0];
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
