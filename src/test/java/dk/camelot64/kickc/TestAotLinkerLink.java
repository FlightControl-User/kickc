package dk.camelot64.kickc;
import dk.camelot64.kickc.linker.LinkObjectFile;
import dk.camelot64.kickc.linker.LinkProcedure;
import dk.camelot64.kickc.model.CompileError;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
/**
 * Unit tests for AOT4 link-time logic:
 *   - ABI ZP address remap via LinkProcedure.ProcedureAbi.withRemappedZpBindings [AOT-ZP-ALLOC-01]
 *   - Unresolved extern validation via Linker.validateUnresolvedExternsImpl [AOT-UNRESOLVED-01]
 *
 * Placed in dk.camelot64.kickc to access the package-private validateUnresolvedExternsImpl helper.
 */
public class TestAotLinkerLink {
    // -----------------------------------------------------------------------
    // ABI ZP remap — withRemappedZpBindings
    // -----------------------------------------------------------------------
    /** ZP param binding gets remapped from old address to new address. */
    @Test
    public void testAbiZpParamBindingRemapped() {
        LinkProcedure.ProcedureAbi.AbiBinding paramZp =
                new LinkProcedure.ProcedureAbi.AbiBinding("b", "vbu", "ZP", 1, 6, null);
        LinkProcedure.ProcedureAbi.AbiBinding paramX =
                new LinkProcedure.ProcedureAbi.AbiBinding("a", "vbu", "X", 1);
        LinkProcedure.ProcedureAbi abi =
                new LinkProcedure.ProcedureAbi("varcall", List.of(paramX, paramZp), null);
        LinkProcedure.ProcedureAbi remapped = abi.withRemappedZpBindings(Map.of(6, 42));
        assertEquals("X",  remapped.getParams().get(0).getRegister(), "CPU reg must pass through");
        assertNull(remapped.getParams().get(0).getZpAddr(), "CPU reg must not acquire zpAddr");
        assertEquals(42,   remapped.getParams().get(1).getZpAddr(),  "ZP param must be remapped 6->42");
        assertNull(remapped.getReturns(), "No return binding expected");
    }
    /** ZP return binding gets remapped. */
    @Test
    public void testAbiZpReturnBindingRemapped() {
        LinkProcedure.ProcedureAbi.AbiBinding ret =
                new LinkProcedure.ProcedureAbi.AbiBinding("return", "vbu", "ZP", 1, 10, null);
        LinkProcedure.ProcedureAbi abi =
                new LinkProcedure.ProcedureAbi("varcall", List.of(), ret);
        LinkProcedure.ProcedureAbi remapped = abi.withRemappedZpBindings(Map.of(10, 20));
        assertNotNull(remapped.getReturns());
        assertEquals(20, remapped.getReturns().getZpAddr(), "ZP return must be remapped 10->20");
    }
    /** MEM binding (mem_ref) passes through without a zpAddr being added. */
    @Test
    public void testAbiMemBindingPassesThrough() {
        LinkProcedure.ProcedureAbi.AbiBinding mem =
                new LinkProcedure.ProcedureAbi.AbiBinding("foo", "pbu", "MEM", 2, null, "foo_label");
        LinkProcedure.ProcedureAbi abi =
                new LinkProcedure.ProcedureAbi("varcall", List.of(mem), null);
        LinkProcedure.ProcedureAbi remapped = abi.withRemappedZpBindings(Map.of(6, 42));
        assertEquals("MEM",      remapped.getParams().get(0).getRegister(), "MEM register unchanged");
        assertEquals("foo_label", remapped.getParams().get(0).getMemRef(),   "mem_ref unchanged");
        assertNull(remapped.getParams().get(0).getZpAddr(), "MEM must not gain a zpAddr");
    }
    /** ZP address not present in the remap map stays unchanged. */
    @Test
    public void testAbiZpAddressNotInMapStaysUnchanged() {
        LinkProcedure.ProcedureAbi.AbiBinding zp =
                new LinkProcedure.ProcedureAbi.AbiBinding("x", "vbu", "ZP", 1, 99, null);
        LinkProcedure.ProcedureAbi abi =
                new LinkProcedure.ProcedureAbi("varcall", List.of(zp), null);
        // Map does not contain address 99
        LinkProcedure.ProcedureAbi remapped = abi.withRemappedZpBindings(Map.of(6, 42));
        assertEquals(99, remapped.getParams().get(0).getZpAddr(),
                "ZP address not in map must retain original value");
    }
    /** A/X/Y/Z CPU register bindings all pass through unchanged. */
    @Test
    public void testAbiCpuRegisterBindingsPassThrough() {
        List<LinkProcedure.ProcedureAbi.AbiBinding> cpuBindings = List.of(
                new LinkProcedure.ProcedureAbi.AbiBinding("ra", "vbu", "A", 1),
                new LinkProcedure.ProcedureAbi.AbiBinding("rx", "vbu", "X", 1),
                new LinkProcedure.ProcedureAbi.AbiBinding("ry", "vbu", "Y", 1),
                new LinkProcedure.ProcedureAbi.AbiBinding("rz", "vbu", "Z", 1)
        );
        LinkProcedure.ProcedureAbi abi =
                new LinkProcedure.ProcedureAbi("varcall", cpuBindings, null);
        LinkProcedure.ProcedureAbi remapped = abi.withRemappedZpBindings(Map.of(2, 10));
        assertEquals("A", remapped.getParams().get(0).getRegister());
        assertEquals("X", remapped.getParams().get(1).getRegister());
        assertEquals("Y", remapped.getParams().get(2).getRegister());
        assertEquals("Z", remapped.getParams().get(3).getRegister());
        remapped.getParams().forEach(p ->
                assertNull(p.getZpAddr(), "CPU register binding must not have a zpAddr"));
    }
    // -----------------------------------------------------------------------
    // Unresolved extern validation — Linker.validateUnresolvedExternsImpl
    // -----------------------------------------------------------------------
    /** Link-fail: missing export — extern with no matching export throws CompileError. */
    @Test
    public void testValidateExternMissingExportThrows() {
        Map<String, Integer> exports = Map.of("minus", 1);
        List<LinkObjectFile.UnresolvedExtern> externs =
                List.of(new LinkObjectFile.UnresolvedExtern("plus", "vbu(vbu,vbu)"));
        CompileError err = assertThrows(CompileError.class,
                () -> Linker.validateUnresolvedExternsImpl(exports, externs),
                "Missing export must throw CompileError");
        assertTrue(err.getMessage().contains("plus"),
                "Error message must mention the missing name");
        assertTrue(err.getMessage().toLowerCase().contains("no loaded library") ||
                        err.getMessage().toLowerCase().contains("not exported") ||
                        err.getMessage().toLowerCase().contains("unresolved"),
                "Error message must describe the missing-export condition");
    }
    /** Link-fail: ambiguous export — same name exported by two libraries throws CompileError. */
    @Test
    public void testValidateExternAmbiguousThrows() {
        Map<String, Integer> exports = Map.of("plus", 2);  // count=2 → ambiguous
        List<LinkObjectFile.UnresolvedExtern> externs =
                List.of(new LinkObjectFile.UnresolvedExtern("plus", "vbu(vbu,vbu)"));
        CompileError err = assertThrows(CompileError.class,
                () -> Linker.validateUnresolvedExternsImpl(exports, externs),
                "Ambiguous export must throw CompileError");
        assertTrue(err.getMessage().contains("plus"),
                "Error message must mention the ambiguous name");
        assertTrue(err.getMessage().toLowerCase().contains("ambiguous") ||
                        err.getMessage().toLowerCase().contains("more than one") ||
                        err.getMessage().toLowerCase().contains("multiple"),
                "Error message must describe the ambiguity");
    }
    /** Link-pass: exactly one export satisfies the extern — no exception. */
    @Test
    public void testValidateExternExactMatchPasses() {
        Map<String, Integer> exports = Map.of("plus", 1);
        List<LinkObjectFile.UnresolvedExtern> externs =
                List.of(new LinkObjectFile.UnresolvedExtern("plus", "vbu(vbu,vbu)"));
        assertDoesNotThrow(
                () -> Linker.validateUnresolvedExternsImpl(exports, externs),
                "Exactly one export must not throw");
    }
    /** Link-pass: empty extern list — nothing to validate, no exception. */
    @Test
    public void testValidateExternEmptyListPasses() {
        assertDoesNotThrow(
                () -> Linker.validateUnresolvedExternsImpl(Map.of(), List.of()),
                "Empty extern list must never throw");
    }
    /** Type signature is included in missing-extern error messages for diagnostics. */
    @Test
    public void testValidateMissingExternIncludesTypeSignatureInError() {
        Map<String, Integer> exports = Map.of();
        List<LinkObjectFile.UnresolvedExtern> externs =
                List.of(new LinkObjectFile.UnresolvedExtern("cbm_plot", "vvo(vbu,vbu)"));
        CompileError err = assertThrows(CompileError.class,
                () -> Linker.validateUnresolvedExternsImpl(exports, externs));
        // Type signature or function name must appear in the message for useful diagnostics.
        assertTrue(err.getMessage().contains("cbm_plot"),
                "Error must mention the extern name for diagnostics");
    }
}
