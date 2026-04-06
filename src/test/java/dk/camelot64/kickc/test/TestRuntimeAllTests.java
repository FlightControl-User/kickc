package dk.camelot64.kickc.test;

import org.junit.jupiter.api.Test;

/**
 * Bridges the standard runtime {@code @Test} battery (identical to {@link TestRuntime})
 * into the four-mode batch execution loop from {@link TestRuntimeAll}.
 *
 * <p>Concrete subclasses ({@link TestRuntimeAllOnce}, {@link TestRuntimeAllFive}) inherit
 * the {@code @Test} methods declared here; each method is driven through all four
 * optimization modes by the overridden {@code compileAndRuntime} in {@link TestRuntimeAll}.
 *
 * <p>The AOT subclass tree ({@link TestAotLinker}) extends {@link TestRuntimeAll} directly
 * and therefore does <em>not</em> inherit these RT test cases.
 */
public abstract class TestRuntimeAllTests extends TestRuntimeAll {

    @Test public void testFillscreen1()          throws Exception { compileAndRuntime("rt/fillscreen-1.c"); }
    @Test public void testFillscreen2()          throws Exception { compileAndRuntime("rt/fillscreen-2.c"); }
    @Test public void testFillscreen3()          throws Exception { compileAndRuntime("rt/fillscreen-3.c"); }
    @Test public void testHelloworld0()          throws Exception { compileAndRuntime("rt/helloworld0.c"); }
    @Test public void testHelloworld2()          throws Exception { compileAndRuntime("rt/helloworld2.c"); }
    @Test public void testLoopBreakContinue()    throws Exception { compileAndRuntime("rt/loop-break-continue.c"); }
    @Test public void testLoopBreakNested()      throws Exception { compileAndRuntime("rt/loop-break-nested.c"); }
    @Test public void testLoopBreak()            throws Exception { compileAndRuntime("rt/loop-break.c"); }
    @Test public void testLoopContinue()         throws Exception { compileAndRuntime("rt/loop-continue.c"); }
    @Test public void testLoopForContinue()      throws Exception { compileAndRuntime("rt/loop-for-continue.c"); }
    @Test public void testLoopForEmptyBody()     throws Exception { compileAndRuntime("rt/loop-for-empty-body.c", new RuntimeOptions().illegalOpcodes()); }
    @Test public void testLoopForSideeffect()    throws Exception { compileAndRuntime("rt/loop-for-sideeffect.c"); }
    @Test public void testLoopMemsetMin()        throws Exception { compileAndRuntime("rt/loop-memset-min.c"); }
    @Test public void testLoopProblem()          throws Exception { compileAndRuntime("rt/loop-problem.c"); }
    @Test public void testLoopProblem2()         throws Exception { compileAndRuntime("rt/loop-problem2.c"); }
    @Test public void testLoopProblem3()         throws Exception { compileAndRuntime("rt/loop-problem3.c"); }
    @Test public void testLoopWhileContinue()    throws Exception { compileAndRuntime("rt/loop-while-continue.c"); }
    @Test public void testLoopWhileMin()         throws Exception { compileAndRuntime("rt/loop-while-min.c"); }
    @Test public void testLoopWhileSideeffect()  throws Exception { compileAndRuntime("rt/loop-while-sideeffect.c"); }
    @Test public void testLoop100()              throws Exception { compileAndRuntime("rt/loop100.c"); }
    @Test public void testLoopheadProblem()      throws Exception { compileAndRuntime("rt/loophead-problem.c"); }
    @Test public void testLoopheadTrivial1()     throws Exception { compileAndRuntime("rt/loophead-trivial-1.c"); }
    @Test public void testLoopmin()              throws Exception { compileAndRuntime("rt/loopmin.c"); }
    @Test public void testLoopnest()             throws Exception { compileAndRuntime("rt/loopnest.c"); }
    @Test public void testLoopnest2()            throws Exception { compileAndRuntime("rt/loopnest2.c"); }
    @Test public void testLoopnest3()            throws Exception { compileAndRuntime("rt/loopnest3.c"); }
    @Test public void testLoopsplit()            throws Exception { compileAndRuntime("rt/loopsplit.c"); }
    @Test public void testCoalesceZpNearLimit()  throws Exception { compileAndRuntime("rt/coalesce-zp-near-limit.c"); }
    @Test public void testCoalesceSpeedLongPhase() throws Exception { compileAndRuntime("rt/coalesce-speed-long-phase.c"); }
    @Test public void testKnightTour()           throws Exception { compileAndRuntime("rt/knight-tour.c", new RuntimeOptions().showScreen().screenScale(2)); }
    @Test public void testEightQueens()          throws Exception { compileAndRuntime("rt/eightqueens.c", new RuntimeOptions().showScreen().screenScale(2)); }

}

