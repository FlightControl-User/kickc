package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.CompileLog;
import dk.camelot64.kickc.fragment.*;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;

import java.io.File;
import java.nio.file.Path;
import java.util.*;

/**
 * Provides fragment templates from their signature.
 * <p>
 * Fragment templates are created exclusively by the table-driven
 * {@link AsmFragmentTableGenerator}. There is no disk loading and no
 * regex-synthesis fallback.
 */
public class AsmFragmentTemplateSynthesizer {

    /** Create synthesizer. */
    public AsmFragmentTemplateSynthesizer(TargetCpu targetCpu, Path fragmentCacheFolder, Path baseFragmentFolder, CompileLog log) {
        this.targetCpu = targetCpu;
        this.baseFragmentFolder = baseFragmentFolder;
        this.synthesisGraph = new LinkedHashMap<>();
    }

    /** The Target CPU. */
    private final TargetCpu targetCpu;

    /** Kept for API compatibility; no longer used for disk loading. */
    private final Path baseFragmentFolder;

    /**
     * Lightweight synthesis graph — populated lazily when
     * {@link #getOrCreateSynthesis} is called (used by usage-statistics tooling).
     */
    private final Map<String, AsmFragmentSynthesis> synthesisGraph;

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
        // Prefer the already-typed signature carried by the spec
        AsmFragmentSignature typedSignature = instanceSpec.getTypedSignature();
        if (typedSignature == null) {
            try {
                typedSignature = AsmFragmentSignature.parse(signature);
            } catch (Exception ignored) { }
        }
        if (typedSignature != null) {
            AsmFragmentTemplate tableTemplate = AsmFragmentTableGenerator.generate(typedSignature, targetCpu);
            if (tableTemplate != null) {
                AsmFragmentTemplateUsages.incUsage(new AsmFragmentSynthesisResult(tableTemplate, false, false, null, new ArrayList<>()));
                return new AsmFragmentInstance(
                        instanceSpec.getProgram(),
                        signature,
                        instanceSpec.getCodeScope(),
                        tableTemplate,
                        instanceSpec.getBindings());
            }
        }
        throw new UnknownFragmentException(signature);
    }

    /**
     * Get the best fragment templates for a signature.
     * Uses the table-driven generator only — no disk loading, no synthesis rules.
     *
     * @param signature The signature string
     * @param log       The compile log
     * @return A single-element list with the generated template, or an empty list
     *         if the table generator does not handle this signature.
     */
    public Collection<AsmFragmentSynthesisResult> getBestTemplates(String signature, CompileLog log) {
        AsmFragmentTemplate tableTemplate = generateFromSignatureString(signature);
        if (tableTemplate != null) {
            AsmFragmentSynthesisResult result =
                    new AsmFragmentSynthesisResult(tableTemplate, false, false, null, new ArrayList<>());
            // Register in synthesis graph for usage-statistics tooling
            getOrCreateSynthesis(signature, log);
            return Collections.singletonList(result);
        }
        return Collections.emptyList();
    }

    /**
     * Parse a signature string and attempt to generate a template via the table generator.
     *
     * @param signature The signature string
     * @return Generated template, or null
     */
    private AsmFragmentTemplate generateFromSignatureString(String signature) {
        try {
            AsmFragmentSignature typedSignature = AsmFragmentSignature.parse(signature);
            return AsmFragmentTableGenerator.generate(typedSignature, targetCpu);
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * Get the entire synthesis graph. Called by usage statistics.
     */
    public Map<String, AsmFragmentSynthesis> getSynthesisGraph() {
        return synthesisGraph;
    }

    /**
     * Get (or lazily create) the synthesis node for a signature.
     * If the table generator can handle the signature, the generated template is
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
        // Populate best-template from the table generator
        AsmFragmentTemplate template = generateFromSignatureString(signature);
        if (template != null) {
            AsmFragmentSynthesisResult result =
                    new AsmFragmentSynthesisResult(template, false, false, null, new ArrayList<>());
            synthesis.bestTemplateCandidate(result);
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
