package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentClobber;
import dk.camelot64.kickc.fragment.AsmFragmentTemplate;

/** The template selected for a signature and whether it came from an explicit file override. */
public final class AsmFragmentSynthesisResult {
    private final AsmFragmentTemplate fragment;
    private final boolean file;

    AsmFragmentSynthesisResult(AsmFragmentTemplate fragment, boolean file) {
        this.fragment = fragment;
        this.file = file;
    }

    public boolean isFile() {
        return file;
    }

    public AsmFragmentTemplate getFragment() {
        return fragment;
    }

    public String getName() {
        return fragment.getSignature();
    }

    public AsmFragmentClobber getClobber() {
        return fragment.getClobber();
    }

    public double getCycles() {
        return fragment.getCycles();
    }

    public String getBody() {
        return fragment.getBody();
    }

    public String getSignature() {
        return fragment.getSignature();
    }
}
