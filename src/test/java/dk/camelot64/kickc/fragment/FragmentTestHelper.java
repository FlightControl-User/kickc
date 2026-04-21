package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.model.TargetCpu;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared test utilities for fragment generator tests.
 * Provides methods to load .asm files, enumerate signatures, and compare output.
 */
public class FragmentTestHelper {

    /** Path to the mos6502-common fragment directory. */
    public static final Path MOS6502_COMMON_DIR = Paths.get("src/main/fragment/mos6502-common");

    /**
     * Load the body of a .asm fragment file.
     *
     * @param fragmentDir The directory containing fragment files
     * @param signature   The fragment signature (used as filename without .asm)
     * @return The file body with fixed newlines, or null if file doesn't exist
     */
    public static String loadFragmentBody(Path fragmentDir, String signature) {
        File file = fragmentDir.resolve(signature + ".asm").toFile();
        if (!file.exists()) return null;
        try {
            String body = new String(Files.readAllBytes(file.toPath()));
            // Normalize: remove \r, strip trailing newlines
            body = body.replace("\r", "");
            while (body.endsWith("\n")) {
                body = body.substring(0, body.length() - 1);
            }
            return body;
        } catch (IOException e) {
            throw new RuntimeException("Error reading fragment file: " + file, e);
        }
    }

    /**
     * Generate a fragment body using the table generator for a given signature string.
     * Parses the signature, runs the generator, and returns the body or null if not handled.
     *
     * @param signatureStr The signature string (e.g. "vbuaa=vbuc1")
     * @param targetCpu    The target CPU
     * @return The generated body, or null if the generator doesn't handle this signature
     */
    public static String generateFromTable(String signatureStr, TargetCpu targetCpu) {
        AsmFragmentSignature sig = AsmFragmentSignature.parse(signatureStr);
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(sig, targetCpu);
        return template != null ? template.getBody() : null;
    }

    /**
     * List all .asm files in a directory that match a given prefix pattern.
     *
     * @param fragmentDir The directory to scan
     * @param prefix      The signature prefix to match (e.g. "vbu" for byte variables)
     * @return List of signature strings (filenames without .asm extension)
     */
    public static List<String> listSignatures(Path fragmentDir, String prefix) {
        List<String> signatures = new ArrayList<>();
        File dir = fragmentDir.toFile();
        if (!dir.isDirectory()) return signatures;
        File[] files = dir.listFiles((d, name) -> name.startsWith(prefix) && name.endsWith(".asm"));
        if (files != null) {
            for (File file : files) {
                String name = file.getName();
                signatures.add(name.substring(0, name.length() - 4)); // remove .asm
            }
        }
        signatures.sort(String::compareTo);
        return signatures;
    }

    /**
     * List all byte assignment signatures (dst=src where both are simple byte variables).
     * These are signatures matching the pattern: vbu??=vbu?? (or vbs??=vbs??)
     * without any operators (_plus_, _band_, _deref_, etc.)
     *
     * @param fragmentDir The directory to scan
     * @return List of simple byte assignment signature strings
     */
    public static List<String> listSimpleByteAssignmentSignatures(Path fragmentDir) {
        List<String> result = new ArrayList<>();
        File dir = fragmentDir.toFile();
        if (!dir.isDirectory()) return result;
        File[] files = dir.listFiles((d, name) -> name.endsWith(".asm"));
        if (files != null) {
            for (File file : files) {
                String sig = file.getName().replace(".asm", "");
                // Must contain exactly one '=' and no operators
                if (!sig.contains("=")) continue;
                String[] parts = sig.split("=", 2);
                if (parts.length != 2) continue;
                String lhs = parts[0];
                String rhs = parts[1];
                // Both sides must be simple byte variables (no underscores = no operators/derefs)
                if (lhs.contains("_") || rhs.contains("_")) continue;
                // Must be byte-size (vbu or vbs prefix)
                if (!(lhs.startsWith("vbu") || lhs.startsWith("vbs"))) continue;
                if (!(rhs.startsWith("vbu") || rhs.startsWith("vbs"))) continue;
                result.add(sig);
            }
        }
        result.sort(String::compareTo);
        return result;
    }

    /**
     * List all simple multi-byte assignment signatures (dst=src where both sides are
     * multi-byte variables — word/tword/dword — without any operators).
     * <p>
     * Matches files whose LHS and RHS each start with {@code vw}, {@code vt}, or {@code vd}
     * and contain no underscores (no operators/derefs).
     *
     * @param fragmentDir The directory to scan
     * @return List of simple multi-byte assignment signature strings, sorted
     */
    public static List<String> listSimpleMultiByteAssignmentSignatures(Path fragmentDir) {
        List<String> result = new ArrayList<>();
        File dir = fragmentDir.toFile();
        if (!dir.isDirectory()) return result;
        File[] files = dir.listFiles((d, name) -> name.endsWith(".asm"));
        if (files != null) {
            for (File file : files) {
                String sig = file.getName().replace(".asm", "");
                // Must contain exactly one '=' and no operators
                if (!sig.contains("=")) continue;
                String[] parts = sig.split("=", 2);
                if (parts.length != 2) continue;
                String lhs = parts[0];
                String rhs = parts[1];
                // Neither side may contain underscores (no operators/derefs)
                if (lhs.contains("_") || rhs.contains("_")) continue;
                // Both sides must be multi-byte variables (vw, vt, or vd prefix)
                if (!isMultiByteVarName(lhs)) continue;
                if (!isMultiByteVarName(rhs)) continue;
                result.add(sig);
            }
        }
        result.sort(String::compareTo);
        return result;
    }

    /**
     * Returns true if {@code varName} starts with a recognized multi-byte type prefix
     * ({@code vw}, {@code vt}, or {@code vd}).
     */
    private static boolean isMultiByteVarName(String varName) {
        return varName.startsWith("vw") || varName.startsWith("vt") || varName.startsWith("vd");
    }
}

