package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.asm.fragment.signature.AsmFragmentSignatureLexer;
import dk.camelot64.kickc.asm.fragment.signature.AsmFragmentSignatureParser;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.Token;

/** Require one complete signature before handing browser input to the compiler. */
final class FragmentDesignParser {
    private static final BaseErrorListener FAIL = new BaseErrorListener() {
        @Override
        public void syntaxError(Recognizer<?, ?> recognizer, Object symbol, int line, int column,
                                String message, RecognitionException cause) {
            throw new IllegalArgumentException("Invalid signature at line " + line + ", column " + (column + 1)
                    + ". " + message, cause);
        }
    };

    static AsmFragmentSignature parse(String name) {
        var lexer = new AsmFragmentSignatureLexer(CharStreams.fromString(name));
        lexer.removeErrorListeners();
        lexer.addErrorListener(FAIL);
        var tokens = new CommonTokenStream(lexer);
        var parser = new AsmFragmentSignatureParser(tokens);
        parser.removeErrorListeners();
        parser.addErrorListener(FAIL);
        parser.signature();
        if (tokens.LA(1) != Token.EOF)
            throw new IllegalArgumentException("Unexpected text after the signature at character "
                    + (tokens.LT(1).getStartIndex() + 1) + ".");

        // The typed visitor is private to the signature package. Reuse its normalization of literals.
        AsmFragmentSignature signature;
        try {
            signature = AsmFragmentSignature.parse(name);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Cannot interpret this fragment signature.", e);
        }
        // Padding is the only numeric token without a length bound. StackAccess uses an 8-bit count.
        if (signature instanceof AsmFragmentSignature.ExprSideEffect effect) {
            var expr = AsmFragmentSignatureExpr.unwrapPar(effect.getExpr());
            if (expr instanceof AsmFragmentSignatureExpr.StackPushPadding push) checkPadding(push.getBytes().getInteger());
            if (expr instanceof AsmFragmentSignatureExpr.StackPullPadding pull) checkPadding(pull.getBytes().getInteger());
        }
        return signature;
    }

    private static void checkPadding(long bytes) {
        if (bytes < 1 || bytes > 255)
            throw new IllegalArgumentException("Stack padding must be between 1 and 255 bytes.");
    }
}
