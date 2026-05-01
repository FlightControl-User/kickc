package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.Operators;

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

    /**
     * List all wide assignment signatures where at least one side is indexed/indirect
     * (deref / derefidx), eg. {@code pduc1_derefidx_vbuyy=vduc2}.
     * <p>
     * This complements {@link #listSimpleMultiByteAssignmentSignatures(Path)} by covering
     * non-simple Phase 5a signatures.
     */
    public static List<String> listWideIndexedIndirectMultiByteAssignmentSignatures(Path fragmentDir) {
        List<String> result = new ArrayList<>();
        File dir = fragmentDir.toFile();
        if (!dir.isDirectory()) return result;
        File[] files = dir.listFiles((d, name) -> name.endsWith(".asm") && name.contains("="));
        if (files != null) {
            for (File file : files) {
                String sig = file.getName().replace(".asm", "");
                if (!isLikelyWideSignature(sig)) continue;
                AsmFragmentSignature parsed;
                try {
                    parsed = AsmFragmentSignature.parse(sig);
                } catch (RuntimeException ex) {
                    continue;
                }
                if (!(parsed instanceof AsmFragmentSignature.Assignment)) continue;
                AsmFragmentSignature.Assignment assignment = (AsmFragmentSignature.Assignment) parsed;
                AsmFragmentSignatureExpr lhs = assignment.getLValue();
                AsmFragmentSignatureExpr rhs = assignment.getRValue();
                if (!isWideAssignableExpr(lhs) || !isWideAssignableExpr(rhs)) continue;
                if (!isIndexedOrIndirectExpr(lhs) && !isIndexedOrIndirectExpr(rhs)) continue;
                result.add(sig);
            }
        }
        result.sort(String::compareTo);
        return result;
    }

    /**
     * List all Phase 5b multi-byte ALU assignment signatures:
     * {@code dst = left OP right} where dst/left/right are wide operands and
     * OP is one of plus/minus/and/or/xor.
     */
    public static List<String> listMultiByteAluAssignmentSignatures(Path fragmentDir) {
        List<String> result = new ArrayList<>();
        File dir = fragmentDir.toFile();
        if (!dir.isDirectory()) return result;
        File[] files = dir.listFiles((d, name) -> name.endsWith(".asm") && name.contains("="));
        if (files != null) {
            for (File file : files) {
                String sig = file.getName().replace(".asm", "");
                if (!isLikelyWideSignature(sig)) continue;
                AsmFragmentSignature parsed;
                try {
                    parsed = AsmFragmentSignature.parse(sig);
                } catch (RuntimeException ex) {
                    continue;
                }
                if (!(parsed instanceof AsmFragmentSignature.Assignment)) continue;
                AsmFragmentSignature.Assignment assignment = (AsmFragmentSignature.Assignment) parsed;
                AsmFragmentSignatureExpr lhs = assignment.getLValue();
                AsmFragmentSignatureExpr rhs = assignment.getRValue();
                // Phase 5b assignment dispatch currently requires a simple variable LHS.
                if (!(lhs instanceof AsmFragmentSignatureExpr.Variable)) continue;
                if (!(rhs instanceof AsmFragmentSignatureExpr.Binary)) continue;
                AsmFragmentSignatureExpr.Binary binary = (AsmFragmentSignatureExpr.Binary) rhs;
                if (!isPhase5bAluOp(binary.getOperator())) continue;
                if (!isWideAssignableExpr(lhs)) continue;
                if (!isWideAssignableExpr(binary.getLeft())) continue;
                if (!isWideAssignableExpr(binary.getRight())) continue;
                Integer lhsWidth = getWideExprWidth(lhs);
                Integer leftWidth = getWideExprWidth(binary.getLeft());
                Integer rightWidth = getWideExprWidth(binary.getRight());
                if (lhsWidth == null || leftWidth == null || rightWidth == null) continue;
                if (!lhsWidth.equals(leftWidth) || !lhsWidth.equals(rightWidth)) continue;
                // Exclude patterns that require addressing modes unsupported by the table generator:
                // - _temp variables (convention-based, not generatable)
                // - DerefIdx with ZP ptr + constant index (needs per-byte Y reload)
                // - DerefIdx with MEM ptr + constant index (needs per-byte Y reload + ZP copy)
                // - DerefIdx with MEM ptr + X index (needs txa→tay + dual ZP scratch)
                // These complex patterns are better handled by the A* synthesis path.
                if (!isPhase5bTableGeneratorSupportedOperand(binary.getLeft())) continue;
                if (!isPhase5bTableGeneratorSupportedOperand(binary.getRight())) continue;
                result.add(sig);
            }
        }
        result.sort(String::compareTo);
        return result;
    }

    /**
     * List all Phase 5c multi-byte shift assignment signatures:
     * {@code dst = dst_rol_1} or {@code dst = dst_ror_1} where dst is a
     * wide memory/zeropage variable and the operation is in-place.
     */
    public static List<String> listMultiByteShiftAssignmentSignatures(Path fragmentDir) {
        List<String> result = new ArrayList<>();
        File dir = fragmentDir.toFile();
        if (!dir.isDirectory()) return result;
        File[] files = dir.listFiles((d, name) -> name.endsWith(".asm") && name.contains("="));
        if (files != null) {
            for (File file : files) {
                String sig = file.getName().replace(".asm", "");
                if (!isLikelyWideSignature(sig)) continue;
                AsmFragmentSignature parsed;
                try {
                    parsed = AsmFragmentSignature.parse(sig);
                } catch (RuntimeException ex) {
                    continue;
                }
                if (!(parsed instanceof AsmFragmentSignature.Assignment)) continue;
                AsmFragmentSignature.Assignment assignment = (AsmFragmentSignature.Assignment) parsed;
                AsmFragmentSignatureExpr lhs = assignment.getLValue();
                AsmFragmentSignatureExpr rhs = assignment.getRValue();
                if (!(lhs instanceof AsmFragmentSignatureExpr.Variable)) continue;
                if (!(rhs instanceof AsmFragmentSignatureExpr.Binary)) continue;
                AsmFragmentSignatureExpr.Binary binary = (AsmFragmentSignatureExpr.Binary) rhs;
                if (binary.getOperator() != Operators.SHIFT_LEFT && binary.getOperator() != Operators.SHIFT_RIGHT) continue;
                if (!(binary.getLeft() instanceof AsmFragmentSignatureExpr.Variable)) continue;
                if (!(binary.getRight() instanceof AsmFragmentSignatureExpr.Number)) continue;
                if (!"1".equals(((AsmFragmentSignatureExpr.Number) binary.getRight()).getName())) continue;
                String lhsName = ((AsmFragmentSignatureExpr.Variable) lhs).getName();
                String leftName = ((AsmFragmentSignatureExpr.Variable) binary.getLeft()).getName();
                if (!isWideVarName(lhsName) || !isWideVarName(leftName)) continue;
                if (!lhsName.equals(leftName)) continue;
                result.add(sig);
            }
        }
        result.sort(String::compareTo);
        return result;
    }

    /**
     * List all Phase 5d multi-byte inc/dec assignment signatures:
     * {@code dst = _inc_dst} or {@code dst = _dec_dst} where dst is a
     * wide memory/zeropage variable and the operation is in-place.
     */
    public static List<String> listMultiByteIncDecAssignmentSignatures(Path fragmentDir) {
        List<String> result = new ArrayList<>();
        File dir = fragmentDir.toFile();
        if (!dir.isDirectory()) return result;
        File[] files = dir.listFiles((d, name) -> name.endsWith(".asm") && name.contains("="));
        if (files != null) {
            for (File file : files) {
                String sig = file.getName().replace(".asm", "");
                if (!isLikelyWideSignature(sig)) continue;
                AsmFragmentSignature parsed;
                try {
                    parsed = AsmFragmentSignature.parse(sig);
                } catch (RuntimeException ex) {
                    continue;
                }
                if (!(parsed instanceof AsmFragmentSignature.Assignment)) continue;
                AsmFragmentSignature.Assignment assignment = (AsmFragmentSignature.Assignment) parsed;
                AsmFragmentSignatureExpr lhs = assignment.getLValue();
                AsmFragmentSignatureExpr rhs = assignment.getRValue();
                if (!(lhs instanceof AsmFragmentSignatureExpr.Variable)) continue;
                if (!(rhs instanceof AsmFragmentSignatureExpr.Unary)) continue;
                AsmFragmentSignatureExpr.Unary unary = (AsmFragmentSignatureExpr.Unary) rhs;
                if (unary.getOperator() != Operators.INCREMENT && unary.getOperator() != Operators.DECREMENT) continue;
                if (!(unary.getOperand() instanceof AsmFragmentSignatureExpr.Variable)) continue;
                String lhsName = ((AsmFragmentSignatureExpr.Variable) lhs).getName();
                String operandName = ((AsmFragmentSignatureExpr.Variable) unary.getOperand()).getName();
                if (!isWideVarName(lhsName) || !isWideVarName(operandName)) continue;
                if (!lhsName.equals(operandName)) continue;
                result.add(sig);
            }
        }
        result.sort(String::compareTo);
        return result;
    }

    private static boolean isPhase5bAluOp(OperatorBinary op) {
        return op == Operators.PLUS
                || op == Operators.MINUS
                || op == Operators.BOOL_AND
                || op == Operators.BOOL_OR
                || op == Operators.BOOL_XOR;
    }

    /**
     * Returns {@code true} if a Phase 5b binary operand expression is supported by the
     * table generator, so it should be included in the coverage gate.
     * <p>
     * Excluded (returns {@code false}):
     * <ul>
     *   <li>Variables with {@code _temp} in their name (convention-based operands).</li>
     *   <li>{@code DerefIdx} with ZP ptr + constant index: needs per-byte Y reload — not generatable.</li>
     *   <li>{@code DerefIdx} with MEM ptr + constant index: needs per-byte Y reload + ZP copy.</li>
     *   <li>{@code DerefIdx} with MEM ptr + X index: needs {@code txa→tay} + dual ZP scratch.</li>
     * </ul>
     * The excluded patterns are better handled by the A* synthesis path.
     */
    private static boolean isPhase5bTableGeneratorSupportedOperand(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable) {
            String name = ((AsmFragmentSignatureExpr.Variable) expr).getName();
            return !name.contains("_temp");
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr.DerefIdx di = (AsmFragmentSignatureExpr.DerefIdx) expr;
            if (!(di.getPointer() instanceof AsmFragmentSignatureExpr.Variable)) return false;
            if (!(di.getIndex() instanceof AsmFragmentSignatureExpr.Variable)) return false;
            String ptrName = ((AsmFragmentSignatureExpr.Variable) di.getPointer()).getName();
            String idxName = ((AsmFragmentSignatureExpr.Variable) di.getIndex()).getName();
            AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
            AsmFragmentGeneratorLocation idxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
            if (ptrLoc == null || idxLoc == null) return false;
            // Supported: CONSTANT ptr + any index (X, Y, ZP — all handled)
            if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT) return true;
            // Supported: ZP ptr + X or Y register index
            if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                    && (idxLoc == AsmFragmentGeneratorLocation.REG_X
                        || idxLoc == AsmFragmentGeneratorLocation.REG_Y)) return true;
            // Supported: MEM ptr + Y register index (DEREF_MEM_Y)
            if (ptrLoc == AsmFragmentGeneratorLocation.MEMORY
                    && idxLoc == AsmFragmentGeneratorLocation.REG_Y) return true;
            // NOT supported: ZP ptr + constant (per-byte Y reload)
            // NOT supported: MEM ptr + constant (per-byte Y reload + ZP copy)
            // NOT supported: MEM ptr + X (txa→tay + dual ZP scratch)
            return false;
        }
        // DerefSimple is always supported (DEREF_ZP, DEREF_MEM)
        return true;
    }

    /**
     * Cheap text filter to avoid parsing non-wide signatures (eg. stack bool ops)
     * that are outside the subset these Phase 5 enumerators care about.
     */
    private static boolean isLikelyWideSignature(String sig) {
        if (isKnownUnparsableSignature(sig)) return false;
        return sig.contains("vw")
                || sig.contains("vt")
                || sig.contains("vd")
                || sig.contains("pw")
                || sig.contains("pt")
                || sig.contains("pd")
                || sig.contains("qw")
                || sig.contains("qt")
                || sig.contains("qd")
                || sig.contains("vo");
    }

    public static boolean isKnownUnparsableSignature(String sig) {
        if (sig == null || hasWhitespace(sig)) return true;
        return sig.contains("stackidxbool") || sig.contains("stackpullbool");
    }

    private static boolean hasWhitespace(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isWhitespace(text.charAt(i))) return true;
        }
        return false;
    }

    private static boolean isIndexedOrIndirectExpr(AsmFragmentSignatureExpr expr) {
        return expr instanceof AsmFragmentSignatureExpr.DerefSimple
                || expr instanceof AsmFragmentSignatureExpr.DerefIdx;
    }

    private static boolean isWideAssignableExpr(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable) {
            return isWideVarName(((AsmFragmentSignatureExpr.Variable) expr).getName());
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple) {
            AsmFragmentSignatureExpr ptr = ((AsmFragmentSignatureExpr.DerefSimple) expr).getPointer();
            return ptr instanceof AsmFragmentSignatureExpr.Variable
                    && isWideVarName(((AsmFragmentSignatureExpr.Variable) ptr).getName());
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr ptr = ((AsmFragmentSignatureExpr.DerefIdx) expr).getPointer();
            return ptr instanceof AsmFragmentSignatureExpr.Variable
                    && isWideVarName(((AsmFragmentSignatureExpr.Variable) ptr).getName());
        }
        return false;
    }

    private static boolean isWideVarName(String name) {
        if (name == null || name.length() < 3) return false;
        char lead = name.charAt(0);
        if (lead != 'v' && lead != 'p' && lead != 'q') return false;
        String typePrefix = name.substring(1, 3);
        return "wu".equals(typePrefix)
                || "ws".equals(typePrefix)
                || "tu".equals(typePrefix)
                || "ts".equals(typePrefix)
                || "du".equals(typePrefix)
                || "ds".equals(typePrefix)
                || "vo".equals(typePrefix);
    }

    private static Integer getWideExprWidth(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable) {
            return getWideVarWidth(((AsmFragmentSignatureExpr.Variable) expr).getName());
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple) {
            AsmFragmentSignatureExpr ptr = ((AsmFragmentSignatureExpr.DerefSimple) expr).getPointer();
            if (ptr instanceof AsmFragmentSignatureExpr.Variable) {
                return getWideVarWidth(((AsmFragmentSignatureExpr.Variable) ptr).getName());
            }
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr ptr = ((AsmFragmentSignatureExpr.DerefIdx) expr).getPointer();
            if (ptr instanceof AsmFragmentSignatureExpr.Variable) {
                return getWideVarWidth(((AsmFragmentSignatureExpr.Variable) ptr).getName());
            }
        }
        return null;
    }

    private static Integer getWideVarWidth(String name) {
        if (name == null || name.length() < 3) return null;
        String tp = name.substring(1, 3);
        if ("wu".equals(tp) || "ws".equals(tp) || "vo".equals(tp)) return 2;
        if ("tu".equals(tp) || "ts".equals(tp)) return 3;
        if ("du".equals(tp) || "ds".equals(tp)) return 4;
        return null;
    }
}

