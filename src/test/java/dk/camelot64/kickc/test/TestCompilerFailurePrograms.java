package dk.camelot64.kickc.test;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;

/**
 * Negative programs must fail with the expected diagnostic before execution.
 */
public class TestCompilerFailurePrograms extends TestPrograms {

   @BeforeAll
   public static void setUp() {
      ReferenceHelper.initTestOutput("testcompilerfailureprograms");
      dk.camelot64.kickc.TmpDirManager.init(new java.io.File("").toPath());
   }

   @AfterAll
   public static void tearDown() {
      if (dk.camelot64.kickc.TmpDirManager.MANAGER != null)
         dk.camelot64.kickc.TmpDirManager.MANAGER.cleanup();
   }

   @Test
   public void testLabelGoto4() throws IOException {
      assertError("failure/labelgoto-4.c", "goto label undefined 'skip'");
   }

   @Test
   public void testLabelGoto1() throws IOException {
      assertError("failure/labelgoto-1.c", "label already defined 'label1'.");
   }

   @Test
   public void testMainWrong3() throws IOException {
      assertError("failure/main-wrong-3.c", "return of main() must be 'void' or of type 'int'");
   }

   @Test
   public void testMainWrong2() throws IOException {
      assertError("failure/main-wrong-2.c", "second parameter of main() must be of type 'char **'");
   }

   @Test
   public void testMainWrong1() throws IOException {
      assertError("failure/main-wrong-1.c", "first parameter of main() must be of type 'int'");
   }

   @Test
   public void testMainWrong0() throws IOException {
      assertError("failure/main-wrong-0.c", "main() has wrong number of parameters. It must have zero or 2 parameters");
   }

   @Test
   public void testMainMissing() throws IOException {
      assertError("failure/main-missing.c", "Required main() not defined in program.", false);
   }

   @Test
   public void testMakeLong42() throws IOException {
      assertError("failure/makelong4-2.c", "Wrong number of parameters in call. Expected 4.");
   }

   @Test
   public void testProcedureDeclare7() throws IOException {
      assertError("failure/procedure-declare-7.c", "Conflicting declarations for procedure: f");
   }

   @Test
   public void testProcedureDeclare6() throws IOException {
      assertError("failure/procedure-declare-6.c", "Conflicting declarations for procedure: f");
   }

   @Test
   public void testProblemArraySizeDecl() throws IOException {
      assertError("failure/problem-arraysize-decl.c", "BAR is not constant or is not defined");
   }

   @Test
   public void testLocalVarShadowingProcedure() throws IOException {
      assertError("failure/local-var-shadowing-procedure.c", "Called object is not a function or function pointer main::doit");
   }

   @Test
   public void testUnknownVarProblem2() throws IOException {
      assertError("failure/unknown-var-problem-2.c", "error: Initializer is not a constant value.");
   }

   @Test
   public void testErrorFormatter() throws IOException {
      // Error on a char
      assertError("failure/printf-error-6.c", "printf-error-6.c:7:5: error: printf missing parameter with index 1");
      // Error on a line
      assertError("failure/library-constructor-error-2.c", "library-constructor-error-2.c:4: error: Procedure not found print");
      // Error without a line
      assertError("failure/cstyle-decl-function-missing.c", "Error! Function body is never defined: sum", false);
   }

   @Test
   public void testLibraryConstructorError2() throws IOException {
      assertError("failure/library-constructor-error-2.c", "Procedure not found print");
   }

   @Test
   public void testLibraryConstructorError1() throws IOException {
      assertError("failure/library-constructor-error-1.c", "Constructor procedure not found my_init");
   }

   @Test
   public void testLibraryConstructorError0() throws IOException {
      assertError("failure/library-constructor-error-0.c", "#pragma constructor_for requires at least 2 parameters.");
   }

   @Test
   public void testDoubleCallProblem() throws IOException {
      assertError("failure/double-call-problem.c", "Function clrscr does not return a value! ");
   }

   @Test
   public void testPrintfError6() throws IOException {
      assertError("failure/printf-error-6.c", "printf missing parameter with index 1");
   }

   @Test
   public void testPrintfError5() throws IOException {
      assertError("failure/printf-error-5.c", "printf() format parameter must be a string!");
   }

   @Test
   public void testPrintfError4() throws IOException {
      assertError("failure/printf-error-4.c", "Only constant printf() format parameter supported!");
   }

   @Test
   public void testPrintfError3() throws IOException {
      assertError("failure/printf-error-3.c", "If any single printf() placeholder specifies a parameter, all the rest of the placeholders must also specify a parameter!");
   }

   @Test
   public void testPrintfError2() throws IOException {
      assertError("failure/printf-error-2.c", "If any single printf() placeholder specifies a parameter, all the rest of the placeholders must also specify a parameter!");
   }

   @Test
   public void testPrintfError1() throws IOException {
      assertError("failure/printf-error-1.c", "Needed printf sub-procedure not found");
   }

   @Test
   public void testPostIncrementProblem5() throws IOException {
      assertError("failure/post-increment-problem-5.c", "Constants can not be modified");
   }

   @Test
   public void testCStyleDeclVarMissing() throws IOException {
      assertError("failure/cstyle-decl-var-missing.c", "Variable is declared but never defined: SCREEN", false);
   }

   @Test
   public void testCStyleDeclVarMismatch() throws IOException {
      assertError("failure/cstyle-decl-var-mismatch.c", "Conflicting declarations for: SCREEN");
   }

   @Test
   public void testCStyleDeclVarRedefinition() throws IOException {
      assertError("failure/cstyle-decl-var-redefinition.c", "Redefinition of variable: SCREEN");
   }

   @Test
   public void testCStyleDeclFunctionMissing() throws IOException {
      assertError("failure/cstyle-decl-function-missing.c", "Error! Function body is never defined: sum", false);
   }

   @Test
   public void testCStyleDeclFunctionRedefinition() throws IOException {
      assertError("failure/cstyle-decl-function-redefinition.c", "Redefinition of procedure sum");
   }

   @Test
   public void testCStyleDeclFunctionMismatch() throws IOException {
      assertError("failure/cstyle-decl-function-mismatch.c", "Conflicting declarations for procedure: sum");
   }

   @Test
   public void testPreprocessor15() throws IOException {
      assertError("failure/preprocessor-15.c", "Error parsing file: extraneous input 'X' ");
   }

   @Test
   public void testPreprocessor10() throws IOException {
      assertError("failure/preprocessor-10.c", "Preprocessor causing an error!");
   }

   @Test
   public void testVarModelUnknown() throws IOException {
      assertError("failure/varmodel-unknown.c", "Malformed var_model parameter");
   }

   @Test
   public void testRegister1() throws IOException {
      assertError("failure/register-1.c", "Unknown register");
   }

   @Test
   public void testAddress10() throws IOException {
      assertError("failure/address-10.c", "Error! Local array variables with __address() not allowed.", false);
   }

   @Test
   public void testNomodify5() throws IOException {
      assertError("failure/nomodify-5.c", "const variable may not be modified");
   }

   @Test
   public void testNomodify2() throws IOException {
      assertError("failure/nomodify-2.c", "const variable may not be modified");
   }

   @Test
   public void testNomodify1() throws IOException {
      assertError("failure/nomodify-1.c", "const variable may not be modified");
   }

   @Test
   public void testNomodify0() throws IOException {
      assertError("failure/nomodify-0.c", "const variable may not be modified");
   }

   @Test
   public void testConstantWithPrePost() throws IOException {
      assertError("failure/constant-prepost.c", "Constant value contains a pre/post-modifier");
   }

   @Test
   public void testBankedStackCase5Far0() throws IOException {
      assertError("failure/call-banked-stack-case-5-far-0.c", "Stack far call not supported in banked mode");
   }

   @Test
   public void testParameterAutocastWrong() throws IOException {
      assertError("failure/parameter-autocast-wrong.c", "Parameters type mismatch in call");
   }

   @Test
   public void testFloatErrorMessage() throws IOException {
      assertError("failure/float-error-message.c", "Non-integer numbers are not supported");
   }

   @Test
   public void testFunctionAsArray() throws IOException {
      assertError("failure/function-as-array.c", "Dereferencing a non-pointer type void (char)");
   }

   @Test
   public void testStringEscapesErr3() throws IOException {
      assertError("failure/string-escapes-err-3.c", "Unfinished string escape sequence at end of string");
   }

   @Test
   public void testStringEscapesErr2() throws IOException {
      assertError("failure/string-escapes-err-2.c", "Unfinished string escape sequence at end of string");
   }

   @Test
   public void testStringEscapesErr1() throws IOException {
      assertError("failure/string-escapes-err-1.c", "Illegal string escape sequence");
   }

   @Test
   public void testStringEscapesErr0() throws IOException {
      assertError("failure/string-escapes-err-0.c", "Unfinished string escape sequence at end of string");
   }

   @Test
   public void testSwitch3Err() throws IOException {
      assertError("failure/switch-3-err.c", "Continue not inside a loop!");
   }

   @Test
   public void testCastError() throws IOException {
      assertError("failure/cast-error.c", "Type mismatch");
   }

   @Test
   public void testPlatformUnknown() throws IOException {
      assertError("failure/platform-unknown.c", "Unknown target platform 'unknown'. Supported: ", false);
   }

   @Test
   public void testProblemCallIllegal() throws IOException {
      assertError("failure/problem-call-illegal.c", "Called object is not a function or function pointer");
   }

   @Test
   public void testUnsignedVoidError() throws IOException {
      assertError("failure/unsigned-void-error.c", "Unknown type 'unsigned void'");
   }

   @Test
   public void testPointerVoidErr0() throws IOException {
      assertError("failure/pointer-void-err-0.c", "Void pointer math not allowed.");
   }

   @Test
   public void testEnumErr2() throws IOException {
      assertError("failure/enum-err-2.c", "Enum value not constant");
   }

   @Test
   public void testEnumErr1() throws IOException {
      assertError("failure/enum-err-1.c", "Symbol already declared");
   }

   @Test
   public void testEnumErr0() throws IOException {
      assertError("failure/enum-err-0.c", "Symbol already declared");
   }

   @Test
   public void testInitializerUnsupported0() throws IOException {
      assertError("failure/initializer-unsupported-0.c", "Initializer list not supported.");
   }

   @Test
   public void testStructError7() throws IOException {
      assertError("failure/struct-err-7.c", "Type mismatch (int) cannot be assigned from '*main::per.qwe'");
   }

   @Test
   public void testStructError6() throws IOException {
      assertError("failure/struct-err-6.c", "Value list cannot initialize type");
   }

   @Test
   public void testStructError5() throws IOException {
      assertError("failure/struct-err-5.c", "Unknown struct member");
   }

   @Test
   public void testStructError4() throws IOException {
      assertError("failure/struct-err-4.c", "Unknown struct member");
   }

   @Test
   public void testStructError3() throws IOException {
      assertError("failure/struct-err-3.c", "Parameters type mismatch in call");
   }

   @Test
   public void testStructError2() throws IOException {
      assertError("failure/struct-err-2.c", "Type mismatch");
   }

   @Test
   public void testStructError1() throws IOException {
      assertError("failure/struct-err-1.c", "Type mismatch");
   }

   @Test
   public void testStructError0() throws IOException {
      assertError("failure/struct-err-0.c", "Unknown struct type");
   }

   @Test
   public void testStringUnknownEncoding() throws IOException {
      assertError("failure/string-encoding-unknown.c", "Unknown string encoding");
   }

   @Test
   public void testStringEncodingMixError() throws IOException {
      assertError("failure/string-encoding-mix-error.c", "Cannot mix encodings in concatenated strings");
   }

   @Test
   public void testForRangedNoVar() throws IOException {
      assertError("failure/for-ranged-novar.c", "extraneous input");
   }

   @Test
   public void testIllegalVoidParameter() throws IOException {
      assertError("failure/illegal-void-parameter.c", "Illegal void parameter");
   }

   @Test
   public void testIllegalUnnamedParameter() throws IOException {
      assertError("failure/illegal-unnamed-parameter.c", "Illegal unnamed parameter");
   }

   @Test
   public void testInlineAsmRefoutUndef() throws IOException {
      assertError("failure/inline-asm-refout-undef.c", "Unknown variable qwe");
   }

   @Test
   public void testIllegalLValue2() throws IOException {
      assertError("failure/illegallvalue2.c", "Illegal assignment Lvalue");
   }

   @Test
   public void testUnrollInfinite() throws IOException {
      assertError("failure/unroll-infinite.c", "Loop cannot be unrolled.");
   }

   @Test
   public void testIrqUnknownType() throws IOException {
      assertError("failure/irq-unknown-type.c", "Interrupt type not supported unknown", false);
   }

   @Test
   public void testKasmPcError() throws IOException {
      assertError("failure/test-kasm-pc-error.c", "Unknown ASM directive 'pc'");
   }

   @Test
   public void testLongJump3() throws IOException {
      assertError("failure/longjump3.c", "Error! Failed to compile using KickAss", false);
   }

   @Test
   public void testArraysNonstandardSyntax() throws IOException {
      assertError("failure/arrays-nonstandard-syntax.c", "Error parsing file: no viable alternative at input 'char['");
   }

   @Test
   public void testAssignConst() throws IOException {
      assertError("failure/assign-const.c", "const variable may not be modified");
   }

   @Test
   public void testStmtOutsideMethod() throws IOException {
      assertError("failure/stmt-outside-method.c", "Error parsing");
   }

   @Test
   public void testUseUndeclared() throws IOException {
      assertError("failure/useundeclared.c", "Unknown variable");
   }

   @Test
   public void testassignUndeclared() throws IOException {
      assertError("failure/assignundeclared.c", "Unknown variable");
   }

   @Test
   public void testUseUninitialized2() throws IOException {
      assertError("failure/useuninitialized2.c", "Variable used before being defined");
   }

   @Test
   public void testToManyParams() throws IOException {
      assertError("failure/tomanyparams.c", "Wrong number of parameters in call");
   }

   @Test
   public void testToFewParams() throws IOException {
      assertError("failure/tofewparams.c", "Wrong number of parameters in call");
   }

   @Test
   public void testToFewParamsVarlength() throws IOException {
      assertError("failure/tofewparams-varlength.c", "Wrong number of parameters in call");
   }

   @Test
   public void testVarlengthError() throws IOException {
      assertError("failure/varlength-error.c", "Variable length parameter list is only legal as the last parameter.");
   }

   @Test
   public void testNoReturn() throws IOException {
      assertError("failure/noreturn.c", "Method must end with a return statement", false);
   }

   @Test
   public void testReturnFromVoid() throws IOException {
      assertError("failure/returnfromvoid.c", "Return value from void function");
   }

   @Test
   public void testProcedureNotFound() throws IOException {
      assertError("failure/procedurenotfound.c", "Called procedure not found");
   }

   @Test
   public void testIllegalLValue() throws IOException {
      assertError("failure/illegallvalue.c", "LValue is illegal");
   }

   @Test
   public void testInvalidConstType() throws IOException {
      assertError("failure/invalid-consttype.c", "Constant init-value has a non-matching type");
   }

   @Test
   public void testArrayUninitialized() throws IOException {
      assertError("failure/array-uninitialized.c", "Array has no declared size.");
   }

   @Test
   public void testArrayLengthMismatch() throws IOException {
      assertError("failure/array-length-mismatch.c", "Array length mismatch", false);
   }

   @Test
   public void testStringLengthMismatch() throws IOException {
      assertError("failure/string-length-mismatch.c", "Array length mismatch", false);
   }

   @Test
   public void testIllegalAlignment() throws IOException {
      assertError("failure/illegal-alignment.c", "Cannot align variable");
   }

   @Test
   public void testRegisterClobber() throws IOException {
      assertError("failure/register-clobber.c", "register clobber problem", false);
   }

   @Test
   public void testRecursionError() throws IOException {
      assertError("failure/recursion-error.c", "Recursion", false);
   }

   @Test
   public void testRecursionComplexError() throws IOException {
      assertError("failure/recursion-error-complex.c", "Recursion", false);
   }

   @Test
   public void testConstPointerModifyError() throws IOException {
      assertError("failure/const-pointer-modify.c", "Constants can not be modified");
   }

   @Test
   public void testNoMulRuntime() throws IOException {
      assertError("failure/no-mul-runtime.c", "Runtime multiplication not supported");
   }

   @Test
   public void testNoDivRuntime() throws IOException {
      assertError("failure/no-div-runtime.c", "Runtime division not supported");
   }

   @Test
   public void testNoModRuntime() throws IOException {
      assertError("failure/no-mod-runtime.c", "Runtime modulo not supported");
   }

   @Test
   public void testNoInlineInterrupt() throws IOException {
      assertError("failure/no-inlineinterrupt.c", "Interrupts cannot be inlined", false);
   }

   @Test
   public void testNoCalledInterrupt() throws IOException {
      assertError("failure/no-calledinterrupt.c", "Interrupts cannot be called.");
   }

   @Test
   public void testNoParamInterrupt() throws IOException {
      assertError("failure/no-paraminterrupt.c", "Interrupts cannot have parameters.", false);
   }

   @Test
   public void testNoReturnInterrupt() throws IOException {
      assertError("failure/no-returninterrupt.c", "Interrupts cannot return anything.", false);
   }
}
