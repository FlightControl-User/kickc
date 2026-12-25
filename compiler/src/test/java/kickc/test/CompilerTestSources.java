package kickc.test;

import kickc.parser.CParser;
import kickc.parser.KickCLexer;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Token;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;

/** Entry programs under src/test/kc/compiler declare their own machine. */
final class CompilerTestSources {
    static final String DIRECTORY = "compiler/";

    private CompilerTestSources() {}

    private static CommonTokenStream tokens(Path file) {
        try {
            var lexer = new KickCLexer(CharStreams.fromPath(file), new CParser(null));
            lexer.removeErrorListeners();
            return new CommonTokenStream(lexer);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read test source " + file, e);
        }
    }

    /** Read the target header without expanding includes, comments or strings. */
    static String target(Path file) {
        var tokens = tokens(file);
        while (tokens.LA(1) != Token.EOF) {
            if (tokens.LA(1) == KickCLexer.PRAGMA && CParser.PRAGMA_TARGET.equals(tokens.LT(2).getText())) {
                boolean parentheses = tokens.LA(3) == KickCLexer.PAR_BEGIN;
                int name = parentheses ? 4 : 3;
                if (tokens.LA(name) != KickCLexer.NAME) return null;
                if (parentheses && tokens.LA(5) != KickCLexer.PAR_END) return null;
                int last = parentheses ? 5 : 3;
                int line = tokens.LT(1).getLine();
                if (tokens.LT(last).getLine() != line) return null;
                if (tokens.LA(last + 1) != Token.EOF && tokens.LT(last + 1).getLine() == line) return null;
                return tokens.LT(name).getText();
            }
            tokens.consume();
        }
        return null;
    }

    /** An include can mention main() in a comment without being an entry. */
    static boolean hasMain(Path file) {
        var tokens = tokens(file);
        while (tokens.LA(1) != Token.EOF) {
            if ("main".equals(tokens.LT(1).getText()) && tokens.LA(2) == KickCLexer.PAR_BEGIN)
                return true;
            tokens.consume();
        }
        return false;
    }

    static boolean isRuntime(String target) {
        return "rt".equals(target) || "rtx".equals(target);
    }
}
