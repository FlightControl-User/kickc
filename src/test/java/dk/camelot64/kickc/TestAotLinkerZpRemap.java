package dk.camelot64.kickc;

import dk.camelot64.kickc.linker.LinkObjectFile;
import dk.camelot64.kickc.linker.LinkProcedure;
import dk.camelot64.kickc.model.CompileError;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AOT4 unit tests for link-time ABI ZP remap and unresolved-extern validation.
 *
 * <p>Covers the AOT4 test-gate items from {@code aot_linker.md}:
 * <ul>
 *   <li>Link-fail: unresolved imported function missing.</li>
 *   <li>Link-fail: unresolved imported function ambiguous.</li>
 *   <li>Link-pass: remapped ABI {@code zp_addr} appears correctly after the unified remap.</li>
 *   <li>Link-pass: {@code MEM} {@code mem_ref} passes through unchanged.</li>
 * </ul>
 *
 * <p>Tests in this package ({@code dk.camelot64.kickc}) can access the package-private
 * {@link Linker#validateUnresolvedExternsImpl} helper directly so that extern validation
 * is exercised without requiring a full linker run (no {@code .o} files on disk needed).
 *
 * <p>ZP-remap tests exercise {@link LinkProcedure.ProcedureAbi#withRemappedZpBindings}
 * directly — this is the core logic reused from the existing linker ZP allocation path
 * (see [AOT-ZP-ALLOC-01]).
 */
public class TestAotLinkerZpRemap {

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /** Builds a ZP ABI binding with the given object-relative address. */
    private static LinkProcedure.ProcedureAbi.AbiBinding zpBinding(String name, int zpAddr) {
        return new LinkProcedure.ProcedureAbi.AbiBinding(name, "vbu", "ZP", 1, zpAddr, null);
    }

    /** Builds a CPU-register ABI binding (A/X/Y). */
    private static LinkProcedure.ProcedureAbi.AbiBinding regBinding(String name, String reg) {
        return new LinkProcedure.ProcedureAbi.AbiBinding(name, "vbu", reg, 1);
    }

    /** Builds a MEM ABI binding with the given mem_ref label. */
    private static LinkProcedure.ProcedureAbi.AbiBinding memBinding(String name, String memRef) {
        return new LinkProcedure.ProcedureAbi.AbiBinding(name, "vbu", "MEM", 1, null, memRef);
    }

    /** Builds an unresolved-extern entry. */
    private static LinkObjectFile.UnresolvedExtern extern(String name, String sig) {
        return new LinkObjectFile.UnresolvedExtern(name, sig);
    }

    // -----------------------------------------------------------------------
    // ABI ZP remap — withRemappedZpBindings() unit tests  [AOT-ZP-ALLOC-01]
    // -----------------------------------------------------------------------

    /**
     * Link-pass: a ZP param binding is remapped when its old address appears in the old→new map.
     * This verifies that the unified remap applied to {@code local.fields[]} also reaches the ABI.
     */
    @Test
    public void testRemapZpParamGetsNewAddress() {
        // Param "b" was at ZP 6 in the .o file; linker remaps it to ZP 10.
        LinkProcedure.ProcedureAbi abi = new LinkProcedure.ProcedureAbi(
                "varcall",
                List.of(regBinding("a", "X"), zpBinding("b", 6)),
                regBinding("return", "A"));

        LinkProcedure.ProcedureAbi remapped = abi.withRemappedZpBindings(Map.of(6, 10));

        // ZP param remapped: old 6 → new 10
        LinkProcedure.ProcedureAbi.AbiBinding bParam = remapped.getParams().get(1);
        assertEquals("ZP", bParam.getRegister(), "register kind must remain ZP");
        assertEquals(10, bParam.getZpAddr(), "ZP address must be remapped from 6 to 10");

        // CPU-register param is unchanged
        assertEquals("X", remapped.getParams().get(0).getRegister());

        // Returns (CPU register A) is unchanged
        assertEquals("A", remapped.getReturns().getRegister());
    }

    /**
     * Link-pass: a ZP return binding is also remapped via the unified old→new map.
     */
    @Test
    public void testRemapZpReturnGetsNewAddress() {
        LinkProcedure.ProcedureAbi abi = new LinkProcedure.ProcedureAbi(
                "varcall",
                List.of(regBinding("a", "A")),
                zpBinding("return", 5));

        LinkProcedure.ProcedureAbi remapped = abi.withRemappedZpBindings(Map.of(5, 12));

        assertEquals(12, remapped.getReturns().getZpAddr(),
                "ZP return address must be remapped from 5 to 12");
    }

    /**
     * Link-pass: if the old ZP address is not in the remap map the binding is returned unchanged
     * (e.g. hard-coded ZP addresses or addresses not owned by this procedure).
     */
    @Test
    public void testRemapZpAddrNotInMapPassesThrough() {
        LinkProcedure.ProcedureAbi abi = new LinkProcedure.ProcedureAbi(
                "varcall",
                List.of(zpBinding("b", 6)),
                null);

        // Map does not contain key 6 — binding must pass through unchanged
        LinkProcedure.ProcedureAbi remapped = abi.withRemappedZpBindings(Map.of(7, 15));

        assertEquals(6, remapped.getParams().get(0).getZpAddr(),
                "ZP address not in remap map must pass through unchanged");
    }

    /**
     * Link-pass: MEM bindings carry a symbolic {@code mem_ref} label and are never numerically
     * remapped by the linker (see [AOT-VAR-MODEL-01]).
     */
    @Test
    public void testMemBindingPassesThroughUnchanged() {
        LinkProcedure.ProcedureAbi abi = new LinkProcedure.ProcedureAbi(
                "varcall",
                List.of(memBinding("buf", "my_buffer")),
                null);

        LinkProcedure.ProcedureAbi remapped = abi.withRemappedZpBindings(Map.of(0, 99, 1, 100));

        LinkProcedure.ProcedureAbi.AbiBinding binding = remapped.getParams().get(0);
        assertEquals("MEM", binding.getRegister(), "MEM binding register must stay MEM");
        assertEquals("my_buffer", binding.getMemRef(), "mem_ref must pass through unchanged");
        assertNull(binding.getZpAddr(), "MEM binding must have no zpAddr");
    }

    /**
     * Link-pass: CPU-register bindings (A, X, Y, Z) are unaffected by the ZP remap.
     */
    @Test
    public void testCpuRegisterBindingPassesThroughUnchanged() {
        LinkProcedure.ProcedureAbi abi = new LinkProcedure.ProcedureAbi(
                "varcall",
                List.of(regBinding("a", "X"), regBinding("b", "A")),
                regBinding("return", "A"));

        // Any remap map — CPU bindings must be unaffected
        LinkProcedure.ProcedureAbi remapped = abi.withRemappedZpBindings(Map.of(3, 8, 4, 9));

        assertEquals("X",  remapped.getParams().get(0).getRegister());
        assertEquals("A",  remapped.getParams().get(1).getRegister());
        assertEquals("A",  remapped.getReturns().getRegister());
        assertNull(remapped.getParams().get(0).getZpAddr());
    }

    /**
     * Link-pass: remapping an empty ABI (void procedure, no params) is a no-op.
     */
    @Test
    public void testRemapEmptyAbiIsNoOp() {
        LinkProcedure.ProcedureAbi abi = new LinkProcedure.ProcedureAbi("varcall", List.of(), null);
        LinkProcedure.ProcedureAbi remapped = abi.withRemappedZpBindings(Map.of(5, 10));
        assertTrue(remapped.getParams().isEmpty());
        assertNull(remapped.getReturns());
    }

    // -----------------------------------------------------------------------
    // Unresolved-extern validation  [AOT-UNRESOLVED-01]
    // -----------------------------------------------------------------------

    /**
     * Link-pass: a single extern satisfied by exactly one exported function — no error.
     */
    @Test
    public void testSatisfiedExternPassesValidation() {
        assertDoesNotThrow(() ->
                Linker.validateUnresolvedExternsImpl(
                        Map.of("plus", 1),
                        List.of(extern("plus", "vbu(vbu,vbu)"))),
                "Satisfied extern must not throw");
    }

    /**
     * Link-pass: empty unresolved-externs list is always valid (no consumer dependencies).
     */
    @Test
    public void testNoExternsPassesValidation() {
        assertDoesNotThrow(() ->
                Linker.validateUnresolvedExternsImpl(Map.of("plus", 1), List.of()),
                "Empty unresolved-externs list must not throw");
    }

    /**
     * Link-fail: an extern with no matching export → {@link CompileError} containing the function
     * name and a hint about the missing export.
     */
    @Test
    public void testMissingExportThrowsCompileError() {
        CompileError err = assertThrows(CompileError.class, () ->
                Linker.validateUnresolvedExternsImpl(
                        Map.of("init", 1),                  // only "init" is exported
                        List.of(extern("missing_fn", "vvo()"))),
                "Missing export must throw CompileError");

        assertTrue(err.getMessage().contains("missing_fn"),
                "Error message must mention the missing function name; got: " + err.getMessage());
        assertTrue(err.getMessage().toLowerCase().contains("no loaded library"),
                "Error message must explain that no library provides the function");
    }

    /**
     * Link-fail: the same function name is exported by two different loaded libraries
     * → {@link CompileError} describing the ambiguity.
     */
    @Test
    public void testAmbiguousExportThrowsCompileError() {
        // "plus" exported by 2 libraries → count = 2
        CompileError err = assertThrows(CompileError.class, () ->
                Linker.validateUnresolvedExternsImpl(
                        Map.of("plus", 2),
                        List.of(extern("plus", "vbu(vbu,vbu)"))),
                "Ambiguous export must throw CompileError");

        assertTrue(err.getMessage().contains("plus"),
                "Error message must mention the ambiguous function name; got: " + err.getMessage());
        assertTrue(err.getMessage().toLowerCase().contains("ambiguous"),
                "Error message must use the word 'ambiguous'");
    }

    /**
     * Link-fail: multiple unresolved externs — error on the first unsatisfied one.
     */
    @Test
    public void testFirstMissingExternIsReportedFirst() {
        List<LinkObjectFile.UnresolvedExtern> externs = List.of(
                extern("plus", "vbu(vbu,vbu)"),   // satisfied
                extern("missing", "vvo()"),        // missing — should throw
                extern("init", "vvo()")            // not reached
        );
        CompileError err = assertThrows(CompileError.class, () ->
                Linker.validateUnresolvedExternsImpl(
                        Map.of("plus", 1, "init", 1),
                        externs));
        assertTrue(err.getMessage().contains("missing"),
                "Error must report the first unsatisfied extern");
    }

    /**
     * Link-pass: type signature is included in the error message when present.
     */
    @Test
    public void testMissingExternErrorIncludesTypeSignature() {
        CompileError err = assertThrows(CompileError.class, () ->
                Linker.validateUnresolvedExternsImpl(
                        Map.of(),
                        List.of(extern("foo", "vbu(vbu)"))));
        assertTrue(err.getMessage().contains("vbu(vbu)"),
                "Error message must include the type signature when available");
    }

    /**
     * Link-pass: extern entry with null type signature — no NPE, still reports missing.
     */
    @Test
    public void testMissingExternWithNullSignatureNoNpe() {
        CompileError err = assertThrows(CompileError.class, () ->
                Linker.validateUnresolvedExternsImpl(
                        Map.of(),
                        List.of(extern("bar", null))));
        assertTrue(err.getMessage().contains("bar"),
                "Error must still mention the function name when type signature is null");
    }

    // -----------------------------------------------------------------------
    // withZpAddr() delegation test  [AOT-ZP-ALLOC-01]
    // -----------------------------------------------------------------------

    /**
     * Verifies that {@link LinkProcedure.ProcedureAbi.AbiBinding#withZpAddr} produces a copy with
     * the new address and preserves all other fields (name, type, register, size, memRef).
     */
    @Test
    public void testWithZpAddrPreservesOtherFields() {
        LinkProcedure.ProcedureAbi.AbiBinding original = zpBinding("myVar", 6);
        LinkProcedure.ProcedureAbi.AbiBinding copy = original.withZpAddr(20);

        assertEquals("myVar", copy.getName());
        assertEquals("vbu",   copy.getType());
        assertEquals("ZP",    copy.getRegister());
        assertEquals(1,        copy.getSize());
        assertEquals(20,       copy.getZpAddr(), "new ZP address must be 20");
        assertNull(copy.getMemRef());
    }
}

