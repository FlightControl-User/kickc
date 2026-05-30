package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdge;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSet;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.Operators;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Generates assignments whose LHS is an indexed or indirect dereference.
 */
final class AsmFragmentIndexedDerefAssignmentGenerator {

    private AsmFragmentIndexedDerefAssignmentGenerator() {
    }

    static AsmFragmentTemplate generateLoad(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        IndexedDerefGoalBuilder goalBuilder = new IndexedDerefGoalBuilder();
        AsmFragmentTemplate nestedQDerefIdxLoadGraph = tryGenerateNestedQDerefIdxByteLoadViaGraph(lValue, rValue, sigName, targetCpu);
        if (nestedQDerefIdxLoadGraph != null) return nestedQDerefIdxLoadGraph;

        AsmFragmentTemplate nestedQIndexedPtrLoadGraph = tryGenerateNestedQIndexedPointerByteLoadViaGraph(lValue, rValue, sigName, targetCpu);
        if (nestedQIndexedPtrLoadGraph != null) return nestedQIndexedPtrLoadGraph;

        AsmFragmentTemplate nestedLoadGraph = tryGenerateNestedPointerByteLoadViaGraph(goalBuilder, lValue, rValue, sigName, targetCpu);
        if (nestedLoadGraph != null) return nestedLoadGraph;

        String dstName = lValue.getName();
        if (!isByteVar(dstName)) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc == null) return null;

        var cpuTarget = dk.camelot64.kickc.fragment.microop.CpuTargetRegistry.of(targetCpu);
        String graphBody = generateByteAssignBodyViaGraph(dstLoc, extractBinding(dstName), rValue, targetCpu, cpuTarget);
        if (graphBody != null) return AsmFragmentSolutionLowerer.template(sigName, graphBody, targetCpu);

        AsmFragmentSemanticAccess src = resolveSemanticAccess(rValue);
        if (src == null) return null;
        if (!AsmFragmentIndexedDerefOps.isIndexedDerefLocation(src.location)
                && !src.isMemoryLike()) return null;

        graphBody = generateByteAssignBodyViaGraph(dstLoc, extractBinding(dstName), src, targetCpu, cpuTarget);
        return graphBody == null ? null : AsmFragmentSolutionLowerer.template(sigName, graphBody, targetCpu);
    }

    static AsmFragmentTemplate generate(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue,
            String sigName, TargetCpu targetCpu) {

        AsmFragmentTemplate graphTemplate = tryGenerateNestedQByteStoreViaGraph(lValue, rValue, sigName, targetCpu);
        if (graphTemplate != null) return graphTemplate;

        graphTemplate = tryGenerateMixedNestedQByteStoreCanonical(lValue, rValue, sigName, targetCpu);
        if (graphTemplate != null) return graphTemplate;

        graphTemplate = tryGenerateNestedQDerefIdxByteStoreViaGraph(lValue, rValue, sigName, targetCpu);
        if (graphTemplate != null) return graphTemplate;

        graphTemplate = tryGenerateNestedQDerefIdxWideStoreViaGraph(lValue, rValue, sigName, targetCpu);
        if (graphTemplate != null) return graphTemplate;

        graphTemplate = tryGenerateNestedQDerefIdxWideStoreCanonical(lValue, rValue, sigName, targetCpu);
        if (graphTemplate != null) return graphTemplate;

        graphTemplate = tryGenerateNestedQDerefIdxByteRmwCanonical(lValue, rValue, sigName, targetCpu);
        if (graphTemplate != null) return graphTemplate;

        graphTemplate = tryGenerateNestedIndexedPointerByteStoreCanonical(lValue, rValue, sigName, targetCpu);
        if (graphTemplate != null) return graphTemplate;

        graphTemplate = tryGenerateNestedIndexedPointerWideStoreCanonical(lValue, rValue, sigName, targetCpu);
        if (graphTemplate != null) return graphTemplate;

        graphTemplate = tryGenerateAtomicIndexedByteStoreViaGraph(lValue, rValue, sigName, targetCpu);
        if (graphTemplate != null) return graphTemplate;

        graphTemplate = tryGenerateCrossMemMemYViaGraph(lValue, rValue, sigName, targetCpu);
        if (graphTemplate != null) return graphTemplate;

        // -------- Special: pbuc1_derefidx_(pbuz1_derefidx_vbuc2) = rhs ----
        // Destination outer index is itself a computed dereference.
        // resolveOperand cannot model DerefIdx-inside-DerefIdx for the index,
        // so we handle it here directly.
        if (lValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr.DerefIdx outerDi = (AsmFragmentSignatureExpr.DerefIdx) lValue;
            if (outerDi.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx) {
                AsmFragmentTemplate graphComputedIdxStore = tryGenerateComputedIdxStoreViaGraph(outerDi, rValue, sigName, targetCpu);
                if (graphComputedIdxStore != null) return graphComputedIdxStore;
            }
        }

        AsmFragmentSemanticAccess dst = resolveSemanticAccess(lValue);
        if (dst == null || !AsmFragmentIndexedDerefOps.isIndexedDerefLocation(dst.location) || dst.binding == null) {
            return tryGenerateStructuralIndirectStoreViaGraph(lValue, rValue, sigName, targetCpu);
        }

        if (rValue instanceof AsmFragmentSignatureExpr.Variable) {
            String rhsName = ((AsmFragmentSignatureExpr.Variable) rValue).getName();
            AsmFragmentGeneratorLocation rLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rhsName);
            if (rLoc != null && isByteVar(rhsName)) {
                var cpuTarget = CpuTargetRegistry.of(targetCpu);
                boolean prepareMemPtrBeforeLoad = dst.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y
                        && dst.preamble.isEmpty()
                        && rLoc != AsmFragmentGeneratorLocation.REG_A;
                String loadBody = "";
                if (rLoc != AsmFragmentGeneratorLocation.REG_A) {
                    loadBody = generateByteAssignBodyViaGraph(
                            AsmFragmentGeneratorLocation.REG_A,
                            null,
                            rValue,
                            targetCpu,
                            cpuTarget);
                    if (loadBody == null) {
                        String rBinding = extractBinding(rhsName);
                        var loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(rLoc, rBinding);
                        if (loadOps == null) return tryGenerateStructuralIndirectStoreViaGraph(lValue, rValue, sigName, targetCpu);
                        loadBody = cpuTarget.lowerAll(loadOps).toAsmBody();
                    }
                }
                String preambleBody = "";
                String storeBody;
                if (prepareMemPtrBeforeLoad) {
                    AsmFragmentIndexedDerefOps.AddrPrep storePrep = AsmFragmentIndexedDerefOps
                            .buildIndexedDerefPreambleAndAddr(dst.location, dst.binding);
                    if (storePrep == null) return tryGenerateStructuralIndirectStoreViaGraph(lValue, rValue, sigName, targetCpu);
                    preambleBody = cpuTarget.lowerAll(storePrep.preamble()).toAsmBody();
                    storeBody = cpuTarget.lowerAll(MicroOps.of(
                                    new MicroOp.Store(RegisterId.A, storePrep.addr())))
                            .toAsmBody();
                } else {
                    var storeOps = AsmFragmentIndexedDerefOps.isMemPtrConstIdx(dst)
                            ? AsmFragmentIndexedDerefOps.buildStoreFromAOps(dst)
                            : AsmFragmentIndexedDerefOps.buildStoreFromAOps(dst.location, dst.binding);
                    if (storeOps == null) return tryGenerateStructuralIndirectStoreViaGraph(lValue, rValue, sigName, targetCpu);
                    if (!AsmFragmentIndexedDerefOps.isMemPtrConstIdx(dst) && !dst.preamble.isEmpty()) {
                        preambleBody = cpuTarget.lowerAll(dst.preamble).toAsmBody();
                    }
                    storeBody = cpuTarget.lowerAll(storeOps).toAsmBody();
                }
                StringBuilder body = new StringBuilder();
                if (preambleBody != null && !preambleBody.isEmpty()) body.append(preambleBody);
                if (loadBody != null && !loadBody.isEmpty()) {
                    if (body.length() > 0) body.append("\n");
                    body.append(loadBody);
                }
                if (storeBody != null && !storeBody.isEmpty()) {
                    if (body.length() > 0) body.append("\n");
                    body.append(storeBody);
                }
                if (!body.isEmpty()) return AsmFragmentSolutionLowerer.template(sigName, body.toString(), targetCpu);
            }
        }

        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx
                || rValue instanceof AsmFragmentSignatureExpr.DerefSimple) {
            AsmFragmentTemplate copyTemplate = AsmFragmentIndexedDerefCopyGenerator.generate(dst, rValue, sigName, targetCpu);
            if (copyTemplate != null) return copyTemplate;
        }

        if (rValue instanceof AsmFragmentSignatureExpr.Unary) {
            AsmFragmentSignatureExpr.Unary un = (AsmFragmentSignatureExpr.Unary) rValue;
            boolean isInc = un.getOperator() == Operators.INCREMENT;
            boolean isDec = un.getOperator() == Operators.DECREMENT;
            if ((isInc || isDec) && exprsEqual(un.getOperand(), lValue)) {
                return AsmFragmentSolutionLowerer.lower(sigName, AsmFragmentIndexedDerefOps.buildIndexedDerefInPlaceIncDecPlan(dst, isInc), targetCpu);
            }
            MicroOps plan = AsmFragmentIndexedDerefOps.buildIndexedDerefUnaryPlan(dst, un);
            if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
        }

        if (rValue instanceof AsmFragmentSignatureExpr.Binary) {
            AsmFragmentSignatureExpr.Binary bin = (AsmFragmentSignatureExpr.Binary) rValue;
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
            if (aluOp != null && exprsEqual(bin.getLeft(), lValue)) {
                if (bin.getRight() instanceof AsmFragmentSignatureExpr.Number number) {
                    String n = number.getName();
                    if ("1".equals(n) && (aluOp == AsmFragmentGeneratorAluOp.PLUS
                            || aluOp == AsmFragmentGeneratorAluOp.MINUS)) {
                        return AsmFragmentSolutionLowerer.lower(
                                sigName,
                                AsmFragmentIndexedDerefOps.buildIndexedDerefInPlaceIncDecPlan(dst, aluOp == AsmFragmentGeneratorAluOp.PLUS),
                                targetCpu);
                    }
                }
                MicroOps plan = AsmFragmentIndexedDerefOps.buildIndexedDerefRmwPlan(dst, aluOp, bin.getRight());
                if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
            } else if (aluOp != null) {
                MicroOps plan = AsmFragmentIndexedDerefOps.buildIndexedDerefBinaryNonRmwPlan(
                        dst, aluOp, bin.getLeft(), bin.getRight());
                if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
            }
        }

        return tryGenerateStructuralIndirectStoreViaGraph(lValue, rValue, sigName, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedPointerByteLoadViaGraph(
            IndexedDerefGoalBuilder goalBuilder,
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(lValue.getName());
        if (dstLoc == null || !isByteVar(lValue.getName())) return null;
        AsmFragmentSignatureExpr pointerExpr;
        ValueSlot indexValue;
        if (rValue instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
            pointerExpr = derefSimple.getPointer();
            indexValue = new ValueSlot.Const(0);
        } else if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            pointerExpr = derefIdx.getPointer();
            indexValue = goalBuilder.byteValue(derefIdx.getIndex());
        } else {
            return null;
        }
        if (pointerExpr instanceof AsmFragmentSignatureExpr.Variable) return null;
        ValueSlot pointerValue = goalBuilder.pointerWord(pointerExpr);
        if (pointerValue == null || indexValue == null) return null;
        ValueSlot goalValue = new ValueSlot.IndexedLoad(pointerValue, indexValue);
        ResourceNode targetNode = switch (dstLoc) {
            case REG_A -> ResourceNode.A;
            case REG_X -> ResourceNode.X;
            case REG_Y -> ResourceNode.Y;
            case MEMORY, ZEROPAGE -> ResourceNode.M;
            default -> null;
        };
        if (targetNode == null) return null;
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                targetNode,
                (dstLoc == AsmFragmentGeneratorLocation.MEMORY || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE)
                        ? extractBinding(lValue.getName())
                        : null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return new FragmentSolveCoordinator(targetCpu).solveToTemplate(sigName, goal);
    }

    private static AsmFragmentTemplate tryGenerateNestedQDerefIdxByteLoadViaGraph(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (AsmFragmentGeneratorLocation.fromSignatureVar(lValue.getName()) != AsmFragmentGeneratorLocation.REG_A) return null;
        ValueSlot goalValue = new IndexedDerefGoalBuilder().nestedQDerefIdxByteLoad(rValue);
        if (goalValue == null) return null;
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return new FragmentSolveCoordinator(targetCpu).solveToTemplate(sigName, goal);
    }

    private static AsmFragmentTemplate tryGenerateNestedQIndexedPointerByteLoadViaGraph(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (AsmFragmentGeneratorLocation.fromSignatureVar(lValue.getName()) != AsmFragmentGeneratorLocation.REG_A) return null;
        ValueSlot goalValue = new IndexedDerefGoalBuilder().nestedQIndexedPointerLoad(rValue);
        if (goalValue == null) return null;
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return new FragmentSolveCoordinator(targetCpu).solveToTemplate(sigName, goal);
    }

    private static AsmFragmentTemplate tryGenerateStructuralIndirectStoreViaGraph(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        IndexedDerefGoalBuilder goalBuilder = new IndexedDerefGoalBuilder();
        AsmFragmentSignatureExpr pointerExpr;
        ValueSlot indexValue;
        if (lValue instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
            pointerExpr = derefSimple.getPointer();
            indexValue = new ValueSlot.Const(0);
        } else if (lValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            pointerExpr = derefIdx.getPointer();
            indexValue = goalBuilder.byteValue(derefIdx.getIndex());
        } else {
            return null;
        }
        ValueSlot pointerValue = goalBuilder.pointerWord(pointerExpr);
        ValueSlot storedValue = goalBuilder.byteValue(rValue);
        if (pointerValue == null || indexValue == null || storedValue == null) return null;
        return solveScratchIndirectStore(pointerValue, indexValue, storedValue, sigName, targetCpu);
    }

    private static AsmFragmentTemplate solveScratchIndirectStore(
            ValueSlot pointerValue,
            ValueSlot indexValue,
            ValueSlot storedValue,
            String sigName,
            TargetCpu targetCpu) {
        FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0,
                pointerValue,
                indexValue,
                RegisterId.Y,
                storedValue,
                ResourceSet.of(ResourceNode.A, ResourceNode.Y),
                targetCpu.getCpu65xx());
        return new FragmentSolveCoordinator(targetCpu).solveToTemplate(sigName, goal);
    }

    private static AsmFragmentTemplate tryGenerateNestedQByteStoreViaGraph(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        IndexedDerefGoalBuilder goalBuilder = new IndexedDerefGoalBuilder();
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefSimple outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple inner)) return null;
        if (!(inner.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        String ptrName = ptrVar.getName();
        if (!ptrName.startsWith("q")) return null;
        AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
        if (ptrLoc != AsmFragmentGeneratorLocation.ZEROPAGE
                && ptrLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String ptrBinding = extractBinding(ptrName);
        if (ptrBinding == null) return null;

        ValueSlot ptrWord = goalBuilder.qPointerWord(ptrBinding);
        ValueSlot storedValue = goalBuilder.byteValue(rValue);
        if (storedValue == null) return null;
        ResourceSet resources = isRegisterA(rValue)
                ? ResourceSet.of(ResourceNode.A, ResourceNode.Y)
                : ResourceSetFactory.from(targetCpu.getCpu65xx());
        FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0,
                ptrWord,
                new ValueSlot.Const(0),
                RegisterId.Y,
                storedValue,
                resources,
                targetCpu.getCpu65xx());
        return new FragmentSolveCoordinator(targetCpu).solveToTemplate(sigName, goal);
    }

    private static AsmFragmentTemplate tryGenerateMixedNestedQByteStoreCanonical(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefSimple outerStore)) return null;
        if (!(outerStore.getPointer() instanceof AsmFragmentSignatureExpr.DerefIdx outerPtrIdx)) return null;
        if (!(outerPtrIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable outerPtrVar)) return null;
        if (!(outerPtrIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable outerIdxVar)) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.DerefIdx srcOuterIdx)) return null;
        if (!(srcOuterIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable srcOuterPtrVar)) return null;
        if (!(srcOuterIdx.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx srcInnerIdx)) return null;
        if (!(srcInnerIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable srcInnerPtrVar)) return null;
        if (!(srcInnerIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable srcInnerIdxVar)) return null;

        String outerPtrName = outerPtrVar.getName();
        String outerIdxName = outerIdxVar.getName();
        String srcOuterPtrName = srcOuterPtrVar.getName();
        String srcInnerPtrName = srcInnerPtrVar.getName();
        String srcInnerIdxName = srcInnerIdxVar.getName();
        if (!outerPtrName.startsWith("q")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(outerPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(outerIdxName) != AsmFragmentGeneratorLocation.REG_Y) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(srcOuterPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(srcInnerPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(srcInnerIdxName) != AsmFragmentGeneratorLocation.REG_X) return null;

        String outerPtrBinding = extractBinding(outerPtrName);
        String srcOuterPtrBinding = extractBinding(srcOuterPtrName);
        String srcInnerPtrBinding = extractBinding(srcInnerPtrName);
        if (outerPtrBinding == null || srcOuterPtrBinding == null || srcInnerPtrBinding == null) return null;

        String body = "lda {" + outerPtrBinding + "},y\n"
                + "sta $fe\n"
                + "lda {" + outerPtrBinding + "}+1,y\n"
                + "sta $ff\n"
                + "ldy {" + srcInnerPtrBinding + "},x\n"
                + "lda {" + srcOuterPtrBinding + "},y\n"
                + "ldy #0\n"
                + "sta ($fe),y";
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedQDerefIdxByteStoreViaGraph(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        IndexedDerefGoalBuilder goalBuilder = new IndexedDerefGoalBuilder();
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple ptrDeref)) return null;
        if (!(ptrDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;

        String ptrName = ptrVar.getName();
        String idxName = idxVar.getName();
        AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
        AsmFragmentGeneratorLocation idxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
        if (!ptrName.startsWith("qb")) return null;
        if (ptrLoc != AsmFragmentGeneratorLocation.CONSTANT && ptrLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (idxLoc != AsmFragmentGeneratorLocation.REG_Y) return null;

        String ptrBinding = extractBinding(ptrName);
        if (ptrBinding == null) return null;

        if (isRegisterA(rValue) && ptrLoc == AsmFragmentGeneratorLocation.CONSTANT) {
            recordChosenTailEdge(targetCpu,
                    new MicroOp.Load(RegisterId.X, Addr.abs(ptrBinding)),
                    new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.PTR_0)),
                    new MicroOp.Load(RegisterId.X, Addr.absOff(ptrBinding, 1)),
                    new MicroOp.Store(RegisterId.X, new Addr.ZpScratchOff(LegacyScratchSlots.PTR_0, 1)),
                    new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
            String body = "ldx {" + ptrBinding + "}\n"
                    + "stx $fe\n"
                    + "ldx {" + ptrBinding + "}+1\n"
                    + "stx $ff\n"
                    + "sta ($fe),y";
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }

        ValueSlot ptrWord = goalBuilder.qPointerWord(ptrBinding);

        ValueSlot storedValue = goalBuilder.byteValue(rValue);
        if (storedValue == null) return null;
        ResourceSet resources = isRegisterA(rValue)
                ? ResourceSet.of(ResourceNode.A, ResourceNode.Y)
                : ResourceSetFactory.from(targetCpu.getCpu65xx());
        FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0,
                ptrWord,
                new ValueSlot.Binding("yval"),
                RegisterId.Y,
                storedValue,
                resources,
                targetCpu.getCpu65xx());
        return new FragmentSolveCoordinator(targetCpu).solveToTemplate(sigName, goal);
    }

    private static AsmFragmentTemplate tryGenerateNestedQDerefIdxWideStoreViaGraph(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx dstDerefIdx)) return null;
        if (!(dstDerefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable dstPtrVar)) return null;
        if (!(dstDerefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable dstIdxVar)) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.DerefIdx srcDerefIdx)) return null;
        if (!(srcDerefIdx.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple srcPtrDeref)) return null;
        if (!(srcPtrDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable srcPtrVar)) return null;
        if (!(srcDerefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable srcIdxVar)) return null;

        String dstPtrName = dstPtrVar.getName();
        String dstIdxName = dstIdxVar.getName();
        String srcPtrName = srcPtrVar.getName();
        String srcIdxName = srcIdxVar.getName();

        if (AsmFragmentGeneratorLocation.fromSignatureVar(dstPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(dstIdxName) != AsmFragmentGeneratorLocation.REG_Y) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(srcIdxName) != AsmFragmentGeneratorLocation.REG_Y) return null;
        if (!dstPtrName.startsWith("pw")) return null;
        if (!srcPtrName.startsWith("qw")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(srcPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;

        String dstBinding = extractBinding(dstPtrName);
        String srcBinding = extractBinding(srcPtrName);
        if (dstBinding == null || srcBinding == null) return null;

        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                ResourceNode.Y,
                null,
                new ValueSlot.Binding("yval"),
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
        if (prepBody == null) return null;

        MicroOps tailOps = MicroOps.builder()
                .add(new MicroOp.BuildZpPtrFromMem(srcBinding, RegisterId.A, LegacyScratchSlots.PTR_0))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(dstBinding)))
                .add(new MicroOp.IncReg(RegisterId.Y))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(dstBinding)))
                .build();
        recordChosenTailEdge(targetCpu, tailOps.getOps().toArray(new MicroOp[0]));
        String tailBody = CpuTargetRegistry.of(targetCpu)
                .lowerAll(tailOps, dk.camelot64.kickc.fragment.microop.ScratchLayout.fromSolution(
                        tailOps, AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_TOP))
                .toAsmBody();
        String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedQDerefIdxWideStoreCanonical(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple ptrDeref)) return null;
        if (!(ptrDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.Variable srcVar)) return null;

        String ptrName = ptrVar.getName();
        String idxName = idxVar.getName();
        String srcName = srcVar.getName();
        if (!ptrName.startsWith("qw")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(idxName) != AsmFragmentGeneratorLocation.REG_Y) return null;

        Integer srcWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(srcName);
        if (srcWidth == null || srcWidth != 2) return null;
        AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
        if (srcLoc != AsmFragmentGeneratorLocation.CONSTANT
                && srcLoc != AsmFragmentGeneratorLocation.MEMORY
                && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        String ptrBinding = extractBinding(ptrName);
        String srcBinding = extractBinding(srcName);
        if (ptrBinding == null || srcBinding == null) return null;

        String loadLo = switch (srcLoc) {
            case CONSTANT -> "lda " + constByteImm(srcBinding, 0);
            case MEMORY -> "lda {" + srcBinding + "}";
            case ZEROPAGE -> "lda {" + srcBinding + "}";
            default -> null;
        };
        String loadHi = switch (srcLoc) {
            case CONSTANT -> "lda " + constByteImm(srcBinding, 1);
            case MEMORY -> "lda {" + srcBinding + "}+1";
            case ZEROPAGE -> "lda {" + srcBinding + "}+1";
            default -> null;
        };
        if (loadLo == null || loadHi == null) return null;

        String body = "lda {" + ptrBinding + "}\n"
                + "sta $fe\n"
                + "lda {" + ptrBinding + "}+1\n"
                + "sta $ff\n"
                + loadLo + "\n"
                + "sta ($fe),y\n"
                + "iny\n"
                + loadHi + "\n"
                + "sta ($fe),y";
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedQDerefIdxByteRmwCanonical(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx dst)) return null;
        if (!(dst.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple ptrDeref)) return null;
        if (!(ptrDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(dst.getIndex() instanceof AsmFragmentSignatureExpr.Variable dstIdxVar)) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.Binary bin)) return null;
        if (!exprsEqual(bin.getLeft(), lValue)) return null;
        if (!(bin.getRight() instanceof AsmFragmentSignatureExpr.DerefIdx rhsDeref)) return null;
        if (!(rhsDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable rhsPtrVar)) return null;
        if (!(rhsDeref.getIndex() instanceof AsmFragmentSignatureExpr.Variable rhsIdxVar)) return null;

        String ptrName = ptrVar.getName();
        String rhsPtrName = rhsPtrVar.getName();
        if (!ptrName.startsWith("qb")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(rhsPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;

        AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
        if (aluOp == null) return null;

        String ptrBinding = extractBinding(ptrName);
        String rhsPtrBinding = extractBinding(rhsPtrName);
        if (ptrBinding == null || rhsPtrBinding == null) return null;

        AsmFragmentGeneratorLocation dstIdxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstIdxVar.getName());
        AsmFragmentGeneratorLocation rhsIdxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rhsIdxVar.getName());
        String dstIdxBinding = extractBinding(dstIdxVar.getName());
        String rhsIdxBinding = extractBinding(rhsIdxVar.getName());
        String aluAsm = canonicalIndexedAluAsm(aluOp, "{" + rhsPtrBinding + "},x");
        if (aluAsm == null) return null;

        String ptrPrep = "ldy #0\n"
                + "lda ({" + ptrBinding + "}),y\n"
                + "sta $fe\n"
                + "iny\n"
                + "lda ({" + ptrBinding + "}),y\n"
                + "sta $ff";
        if (dstIdxLoc == AsmFragmentGeneratorLocation.MEMORY && rhsIdxLoc == AsmFragmentGeneratorLocation.REG_X && dstIdxBinding != null) {
            String body = ptrPrep + "\n"
                    + "ldy {" + dstIdxBinding + "}\n"
                    + "lda ($fe),y\n"
                    + aluAsm + "\n"
                    + "sta ($fe),y";
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }
        if (dstIdxLoc == AsmFragmentGeneratorLocation.REG_X && rhsIdxLoc == AsmFragmentGeneratorLocation.MEMORY && rhsIdxBinding != null) {
            String body = ptrPrep + "\n"
                    + "txa\n"
                    + "tay\n"
                    + "ldx {" + rhsIdxBinding + "}\n"
                    + "lda ($fe),y\n"
                    + aluAsm + "\n"
                    + "sta ($fe),y";
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }
        if (dstIdxLoc == AsmFragmentGeneratorLocation.REG_X && rhsIdxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            String body = "sty $fd\n"
                    + ptrPrep + "\n"
                    + "txa\n"
                    + "tay\n"
                    + "ldx $fd\n"
                    + "lda ($fe),y\n"
                    + aluAsm + "\n"
                    + "sta ($fe),y";
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }
        return null;
    }

    private static AsmFragmentTemplate tryGenerateNestedIndexedPointerByteStoreCanonical(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefIdx innerPtr)) return null;
        if (!(innerPtr.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(innerPtr.getIndex() instanceof AsmFragmentSignatureExpr.Variable ptrIdxVar)) return null;

        String ptrName = ptrVar.getName();
        String ptrIdxName = ptrIdxVar.getName();
        if (!ptrName.startsWith("qb")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String ptrBinding = extractBinding(ptrName);
        if (ptrBinding == null) return null;

        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrIdxName) == AsmFragmentGeneratorLocation.REG_X
                && outer.getIndex() instanceof AsmFragmentSignatureExpr.Variable outerIdxVar
                && AsmFragmentGeneratorLocation.fromSignatureVar(outerIdxVar.getName()) == AsmFragmentGeneratorLocation.CONSTANT
                && isRegisterA(rValue)) {
            String outerIdxBinding = extractBinding(outerIdxVar.getName());
            if (outerIdxBinding == null) return null;
            String body = "ldy {" + ptrBinding + "},x\n"
                    + "sty $fe\n"
                    + "ldy {" + ptrBinding + "}+1,x\n"
                    + "sty $ff\n"
                    + "ldy #{" + outerIdxBinding + "}\n"
                    + "sta ($fe),y";
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }

        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrIdxName) == AsmFragmentGeneratorLocation.REG_Y
                && outer.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx outerIdxDeref
                && rValue instanceof AsmFragmentSignatureExpr.Variable srcVar
                && AsmFragmentGeneratorLocation.fromSignatureVar(srcVar.getName()) == AsmFragmentGeneratorLocation.ZEROPAGE) {
            String srcBinding = extractBinding(srcVar.getName());
            if (!(outerIdxDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable outerIdxPtrVar)) return null;
            if (!(outerIdxDeref.getIndex() instanceof AsmFragmentSignatureExpr.Variable outerIdxVar)) return null;
            String outerIdxPtrName = outerIdxPtrVar.getName();
            String outerIdxName = outerIdxVar.getName();
            if (AsmFragmentGeneratorLocation.fromSignatureVar(outerIdxPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
            if (AsmFragmentGeneratorLocation.fromSignatureVar(outerIdxName) != AsmFragmentGeneratorLocation.REG_X) return null;
            String outerIdxBinding = extractBinding(outerIdxPtrName);
            if (outerIdxBinding == null || srcBinding == null) return null;
            String body = "lda {" + ptrBinding + "},y\n"
                    + "sta $fe\n"
                    + "lda {" + ptrBinding + "}+1,y\n"
                    + "sta $ff\n"
                    + "ldy {" + outerIdxBinding + "},x\n"
                    + "lda {" + srcBinding + "}\n"
                    + "sta ($fe),y";
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }

        return null;
    }

    private static AsmFragmentTemplate tryGenerateNestedIndexedPointerWideStoreCanonical(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefIdx innerPtr)) return null;
        if (!(innerPtr.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(innerPtr.getIndex() instanceof AsmFragmentSignatureExpr.Variable ptrIdxVar)) return null;
        if (!(outer.getIndex() instanceof AsmFragmentSignatureExpr.Variable outerIdxVar)) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.DerefIdx srcDeref)) return null;

        String ptrName = ptrVar.getName();
        String ptrIdxName = ptrIdxVar.getName();
        String outerIdxName = outerIdxVar.getName();
        if (!ptrName.startsWith("qw")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrIdxName) != AsmFragmentGeneratorLocation.REG_Y) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(outerIdxName) != AsmFragmentGeneratorLocation.CONSTANT) return null;

        ZpConstIndexedLoad srcLoad = matchZpConstIndexedLoad(srcDeref);
        String ptrBinding = extractBinding(ptrName);
        String outerIdxBinding = extractBinding(outerIdxName);
        if (srcLoad == null || ptrBinding == null || outerIdxBinding == null) return null;

        String body = "lda ({" + ptrBinding + "}),y\n"
                + "sta $fe\n"
                + "iny\n"
                + "lda ({" + ptrBinding + "}),y\n"
                + "sta $ff\n"
                + "ldy #{" + outerIdxBinding + "}\n"
                + "lda ({" + srcLoad.pointerBinding + "}),y\n"
                + "sta ($fe),y\n"
                + "iny\n"
                + "lda ({" + srcLoad.pointerBinding + "}),y\n"
                + "sta ($fe),y";
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateComputedIdxStoreViaGraph(
            AsmFragmentSignatureExpr.DerefIdx outerDi,
            AsmFragmentSignatureExpr rhsExpr,
            String sigName,
            TargetCpu targetCpu) {
        if (!(outerDi.getPointer() instanceof AsmFragmentSignatureExpr.Variable outerPtrVar)) return null;
        String outerPtrName = outerPtrVar.getName();
        if (AsmFragmentGeneratorLocation.fromSignatureVar(outerPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;

        String outerPtrBinding = extractBinding(outerPtrName);
        if (outerPtrBinding == null) return null;

        ZpYIndexedLoad dstIdxLoadY = matchZpYIndexedLoad(outerDi.getIndex());
        if (dstIdxLoadY != null && isRegisterA(rhsExpr)) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignValuePair(
                    ResourceNode.A,
                    null,
                    new ValueSlot.Binding("aval"),
                    ResourceNode.Y,
                    null,
                    new ValueSlot.Binding("yval"),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
            if (prepBody != null) {
                MicroOp[] tailOps = new MicroOp[] {
                        new MicroOp.Push(RegisterId.A),
                        new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(dstIdxLoadY.pointerBinding)),
                        new MicroOp.Transfer(RegisterId.A, RegisterId.Y),
                        new MicroOp.Pull(RegisterId.A),
                        new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(outerPtrBinding))
                };
                recordChosenTailEdge(targetCpu, tailOps);
                String tailBody = CpuTargetRegistry.of(targetCpu)
                        .lowerAll(MicroOps.of(targetCpu.getCpu65xx(), tailOps))
                        .toAsmBody();
                String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
                return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
            }
        }

        ZpConstIndexedLoad dstIdxLoad = matchZpConstIndexedLoad(outerDi.getIndex());
        ZpConstIndexedLoad srcLoad = matchZpConstIndexedLoad(rhsExpr);
        if (dstIdxLoad != null && srcLoad != null) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                    ResourceNode.Y,
                    null,
                    new ValueSlot.Binding("yval"),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
            if (prepBody != null) {
                String tailBody = "ldy #{" + srcLoad.indexBinding + "}\n"
                        + "lda ({" + srcLoad.pointerBinding + "}),y\n"
                        + "tax\n"
                        + "ldy #{" + dstIdxLoad.indexBinding + "}\n"
                        + "lda ({" + dstIdxLoad.pointerBinding + "}),y\n"
                        + "tay\n"
                        + "txa\n"
                        + "sta {" + outerPtrBinding + "},y";
                String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
                return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
            }
        }

        // Strategy 1: compute X ← rhs, Y ← index, then emit "txa; sta {ptr},y".
        // Requires that neither the index expression nor the rhs uses Y (Y is reserved for
        // the computed index result), and that the index does not already use X.
        if (!usesRegister(outerDi.getIndex(), AsmFragmentGeneratorLocation.REG_X)
                && !usesRegister(outerDi.getIndex(), AsmFragmentGeneratorLocation.REG_Y)
                && !usesRegister(rhsExpr, AsmFragmentGeneratorLocation.REG_Y)) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignExprPair(
                    ResourceNode.X,
                    null,
                    rhsExpr,
                    ResourceNode.Y,
                    null,
                    outerDi.getIndex(),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
            if (prepBody != null) {
                recordChosenTailEdge(targetCpu,
                        new MicroOp.Transfer(RegisterId.X, RegisterId.A),
                        new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(outerPtrBinding)));
                String body = prepBody.isEmpty()
                        ? "txa\nsta {" + outerPtrBinding + "},y"
                        : prepBody + "\ntxa\nsta {" + outerPtrBinding + "},y";
                return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
            }
        }

        // Strategy 2 (composite): compute A ← rhs, X ← index, then emit "sta {ptr},x".
        // Used when the index expression itself uses Y (e.g. pbuc2_derefidx_vbuyy) making
        // Strategy 1 unavailable.  Requires that neither expression uses X (X holds the index).
        if (!usesRegister(outerDi.getIndex(), AsmFragmentGeneratorLocation.REG_X)
                && !usesRegister(rhsExpr, AsmFragmentGeneratorLocation.REG_X)) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignExprPair(
                    ResourceNode.A,
                    null,
                    rhsExpr,
                    ResourceNode.X,
                    null,
                    outerDi.getIndex(),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
            if (prepBody != null) {
                recordChosenTailEdge(targetCpu,
                        new MicroOp.Store(RegisterId.A, new Addr.AbsIdxX(outerPtrBinding)));
                String body = prepBody.isEmpty()
                        ? "sta {" + outerPtrBinding + "},x"
                        : prepBody + "\nsta {" + outerPtrBinding + "},x";
                return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
            }
        }

        return null;
    }

    private static AsmFragmentTemplate tryGenerateCrossMemMemYViaGraph(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        String dstBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(lValue);
        if (dstBinding == null) return null;

        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            String srcBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(rValue);
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
        } else if (rValue instanceof AsmFragmentSignatureExpr.Binary bin) {
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
            if (aluOp == null) return null;
            String srcBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(bin.getLeft());
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
            if (!(bin.getRight() instanceof AsmFragmentSignatureExpr.Variable rhsVar)) return null;
            String rhsName = rhsVar.getName();
            if (AsmFragmentGeneratorLocation.fromSignatureVar(rhsName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
            String cBinding = extractBinding(rhsName);
            if (cBinding == null) return null;
            dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp = AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp);
            if (graphAluOp == null) return null;
        } else {
            return null;
        }

        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            String srcBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(rValue);
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
            FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                    AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_1,
                    dstBinding,
                    false,
                    RegisterId.Y,
                    rValue,
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            String body = AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, targetCpu);
            return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }
        if (rValue instanceof AsmFragmentSignatureExpr.Binary bin) {
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
            String srcBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(bin.getLeft());
            if (aluOp == null || srcBinding == null || srcBinding.equals(dstBinding)) return null;
            if (!(bin.getRight() instanceof AsmFragmentSignatureExpr.Variable rhsVar)) return null;
            String cBinding = extractBinding(rhsVar.getName());
            if (cBinding == null) return null;
            FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                    AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0,
                    dstBinding,
                    false,
                    RegisterId.Y,
                    rValue,
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            String body = AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, targetCpu);
            return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }
        return null;
    }

    private static AsmFragmentTemplate tryGenerateAtomicIndexedByteStoreViaGraph(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;

        String ptrName = ptrVar.getName();
        String idxName = idxVar.getName();
        String ptrBinding = extractBinding(ptrName);
        if (ptrBinding == null) return null;

        AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
        AsmFragmentGeneratorLocation idxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
        if (ptrLoc == null || idxLoc == null) return null;

        return switch (ptrLoc) {
            case CONSTANT -> tryGenerateConstIndexedByteStoreViaGraph(ptrBinding, idxLoc, derefIdx.getIndex(), lValue, rValue, sigName, targetCpu);
            case ZEROPAGE -> idxLoc == AsmFragmentGeneratorLocation.REG_Y
                    ? tryGenerateDirectIndexedStoreTailViaGraph(
                    ResourceNode.Y,
                    FragmentGoal.valueSlotFromExpr(derefIdx.getIndex()),
                    sigName,
                    targetCpu,
                    rValue,
                    new MicroOp.Store(RegisterId.A, new Addr.ZpIndY(ptrBinding)))
                    : null;
            case MEMORY -> (idxLoc == AsmFragmentGeneratorLocation.REG_Y || idxLoc == AsmFragmentGeneratorLocation.CONSTANT)
                    ? tryGenerateCanonicalMemIndexedByteStoreViaGraph(ptrBinding, idxLoc, lValue, derefIdx.getIndex(), rValue, sigName, targetCpu)
                    : null;
            default -> null;
        };
    }

    private static AsmFragmentTemplate tryGenerateConstIndexedByteStoreViaGraph(
            String ptrBinding,
            AsmFragmentGeneratorLocation idxLoc,
            AsmFragmentSignatureExpr indexExpr,
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        IndexedDerefGoalBuilder goalBuilder = new IndexedDerefGoalBuilder();
        if (idxLoc == AsmFragmentGeneratorLocation.REG_X && rValue instanceof AsmFragmentSignatureExpr.Unary unary) {
            boolean isInc = unary.getOperator() == Operators.INCREMENT;
            boolean isDec = unary.getOperator() == Operators.DECREMENT;
            if ((isInc || isDec) && exprsEqual(unary.getOperand(), lValue)) {
                return tryGenerateSingleRegisterTailViaGraph(
                        ResourceNode.X,
                        goalBuilder.byteValue(indexExpr),
                        sigName,
                        targetCpu,
                        new MicroOp[]{isInc
                                ? new MicroOp.Inc(new Addr.AbsIdxX(ptrBinding))
                                : new MicroOp.Dec(new Addr.AbsIdxX(ptrBinding))});
            }
        }

        return switch (idxLoc) {
            case REG_X -> tryGenerateDirectIndexedStoreTailViaGraph(
                    ResourceNode.X,
                    goalBuilder.byteValue(indexExpr),
                    sigName,
                    targetCpu,
                    rValue,
                    new MicroOp.Store(RegisterId.A, new Addr.AbsIdxX(ptrBinding)));
            case REG_Y -> tryGenerateDirectIndexedStoreTailViaGraph(
                    ResourceNode.Y,
                    goalBuilder.byteValue(indexExpr),
                    sigName,
                    targetCpu,
                    rValue,
                    new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(ptrBinding)));
            case REG_A -> tryGenerateATailViaGraph(
                    goalBuilder.byteValue(rValue),
                    sigName,
                    targetCpu,
                    new MicroOp.Transfer(RegisterId.A, RegisterId.X),
                    new MicroOp.Store(RegisterId.A, new Addr.AbsIdxX(ptrBinding)));
            default -> null;
        };
    }

    private static AsmFragmentTemplate tryGenerateCanonicalMemIndexedByteStoreViaGraph(
            String ptrBinding,
            AsmFragmentGeneratorLocation idxLoc,
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr indexExpr,
            AsmFragmentSignatureExpr valueExpr,
            String sigName,
            TargetCpu targetCpu) {
        IndexedDerefGoalBuilder goalBuilder = new IndexedDerefGoalBuilder();
        if (idxLoc == AsmFragmentGeneratorLocation.REG_Y && isSimpleATargetStoreExpr(valueExpr)) {
            if (isRegisterA(valueExpr)) {
            return tryGenerateARawTailViaGraph(
                    goalBuilder.byteValue(valueExpr),
                    sigName,
                    targetCpu,
                    "sty $fd\nldy {" + ptrBinding + "}\nsty $fe\nldy {" + ptrBinding + "}+1\nsty $ff\nldy $fd\nsta ($fe),y");
            }
            String loadBody = simpleLoadExprToAAsm(valueExpr, targetCpu);
            if (loadBody != null) {
                return tryGenerateSingleRegisterRawTailViaGraph(
                        ResourceNode.Y,
                        new ValueSlot.Binding("yval"),
                        sigName,
                        targetCpu,
                        "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\n" + loadBody + "\nsta ($fe),y");
            }
        }
        if (idxLoc == AsmFragmentGeneratorLocation.CONSTANT && isSimpleATargetStoreExpr(valueExpr)) {
            ValueSlot indexValue = goalBuilder.byteValue(indexExpr);
            if (!(indexValue instanceof ValueSlot.Binding idxBinding)) return null;
            return tryGenerateARawTailViaGraph(
                    goalBuilder.byteValue(valueExpr),
                    sigName,
                    targetCpu,
                    "ldy {" + ptrBinding + "}\nsty $fe\nldy {" + ptrBinding + "}+1\nsty $ff\nldy #{" + idxBinding.name() + "}\nsta ($fe),y");
        }
        if (idxLoc == AsmFragmentGeneratorLocation.CONSTANT && AsmFragmentIndexedDerefOps.matchMemDerefIdxY(valueExpr) != null) {
            ValueSlot indexValue = goalBuilder.byteValue(indexExpr);
            if (!(indexValue instanceof ValueSlot.Binding idxBinding)) return null;
            String srcBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(valueExpr);
            if (!ptrBinding.equals(srcBinding)) return tryGenerateScratchIndirectIndexedStoreViaGraph(ptrBinding, indexExpr, sigName, targetCpu, valueExpr);
            return tryGenerateSingleRegisterRawTailViaGraph(
                    ResourceNode.Y,
                    new ValueSlot.Binding("yval"),
                    sigName,
                    targetCpu,
                    "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\nlda ($fe),y\nldy #{" + idxBinding.name() + "}\nsta ($fe),y");
        }
        if (idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            String rmwAsm = canonicalMemYRmwAsm(ptrBinding, lValue, valueExpr);
            if (rmwAsm != null) {
                return tryGenerateSingleRegisterRawTailViaGraph(
                        ResourceNode.Y,
                        new ValueSlot.Binding("yval"),
                        sigName,
                        targetCpu,
                        rmwAsm);
            }
            return null;
        }
        return tryGenerateScratchIndirectIndexedStoreViaGraph(ptrBinding, indexExpr, sigName, targetCpu, valueExpr);
    }

    private static AsmFragmentTemplate tryGenerateScratchIndirectIndexedStoreViaGraph(
            String ptrBinding,
            AsmFragmentSignatureExpr indexExpr,
            String sigName,
            TargetCpu targetCpu,
            AsmFragmentSignatureExpr valueExpr) {
        IndexedDerefGoalBuilder goalBuilder = new IndexedDerefGoalBuilder();
        ValueSlot storedValue = goalBuilder.byteValue(valueExpr);
        if (storedValue == null) return null;

        ValueSlot pointerValue = goalBuilder.memPointerWord(ptrBinding);
        ValueSlot indexValue = goalBuilder.byteValue(indexExpr);
        if (indexValue == null) return null;

        FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0,
                pointerValue,
                indexValue,
                RegisterId.Y,
                storedValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return AsmFragmentGraphDirectGoals.solveGoalToTemplate(sigName, goal, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateDirectIndexedStoreTailViaGraph(
            ResourceNode indexNode,
            ValueSlot indexValue,
            String sigName,
            TargetCpu targetCpu,
            AsmFragmentSignatureExpr valueExpr,
            MicroOp... tailOps) {
        ValueSlot storedValue = new IndexedDerefGoalBuilder().byteValue(valueExpr);
        if (storedValue == null || indexValue == null) return null;
        return tryGeneratePreparedStoreTailViaGraph(storedValue, indexNode, indexValue, sigName, targetCpu, tailOps);
    }

    private static AsmFragmentTemplate tryGenerateATailViaGraph(
            ValueSlot storedValue,
            String sigName,
            TargetCpu targetCpu,
            MicroOp... tailOps) {
        if (storedValue == null) return null;
        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                storedValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
        if (prepBody == null) return null;
        recordChosenTailEdge(targetCpu, tailOps);
        String tailBody = CpuTargetRegistry.of(targetCpu)
                .lowerAll(MicroOps.of(targetCpu.getCpu65xx(), tailOps))
                .toAsmBody();
        String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateARawTailViaGraph(
            ValueSlot storedValue,
            String sigName,
            TargetCpu targetCpu,
            String tailAsm) {
        if (storedValue == null) return null;
        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                storedValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
        if (prepBody == null) return null;
        String body = prepBody.isEmpty() ? tailAsm : prepBody + "\n" + tailAsm;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateSingleRegisterTailViaGraph(
            ResourceNode goalNode,
            ValueSlot goalValue,
            String sigName,
            TargetCpu targetCpu,
            MicroOp... tailOps) {
        if (goalValue == null) return null;
        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                goalNode,
                null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
        if (prepBody == null) return null;
        recordChosenTailEdge(targetCpu, tailOps);
        String tailBody = CpuTargetRegistry.of(targetCpu)
                .lowerAll(MicroOps.of(targetCpu.getCpu65xx(), tailOps))
                .toAsmBody();
        String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateSingleRegisterRawTailViaGraph(
            ResourceNode goalNode,
            ValueSlot goalValue,
            String sigName,
            TargetCpu targetCpu,
            String tailAsm) {
        if (goalValue == null) return null;
        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                goalNode,
                null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
        if (prepBody == null) return null;
        String body = prepBody.isEmpty() ? tailAsm : prepBody + "\n" + tailAsm;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGeneratePreparedStoreTailViaGraph(
            ValueSlot storedValue,
            ResourceNode indexNode,
            ValueSlot indexValue,
            String sigName,
            TargetCpu targetCpu,
            MicroOp... tailOps) {
        FragmentGoal prepGoal = FragmentGoal.byteAssignValuePair(
                ResourceNode.A,
                null,
                storedValue,
                indexNode,
                null,
                indexValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
        if (prepBody == null) return null;

        recordChosenTailEdge(targetCpu, tailOps);
        String tailBody = CpuTargetRegistry.of(targetCpu)
                .lowerAll(MicroOps.of(targetCpu.getCpu65xx(), tailOps))
                .toAsmBody();
        String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static boolean isSimpleATargetStoreExpr(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            AsmFragmentGeneratorLocation loc = AsmFragmentGeneratorLocation.fromSignatureVar(var.getName());
            return loc == AsmFragmentGeneratorLocation.REG_A
                    || loc == AsmFragmentGeneratorLocation.CONSTANT
                    || loc == AsmFragmentGeneratorLocation.MEMORY
                    || loc == AsmFragmentGeneratorLocation.ZEROPAGE;
        }
        if (expr instanceof AsmFragmentSignatureExpr.Unary unary) {
            return unary.getOperator() == Operators.CAST_BYTE
                    || unary.getOperator() == Operators.CAST_SBYTE
                    || unary.getOperator() == Operators.BYTE0
                    || unary.getOperator() == Operators.POS;
        }
        return false;
    }

    private static String simpleLoadExprToAAsm(AsmFragmentSignatureExpr expr, TargetCpu targetCpu) {
        AsmFragmentSemanticAccess access = resolveSemanticAccess(expr);
        if (access == null) return null;
        if (access.location != AsmFragmentGeneratorLocation.CONSTANT
                && access.location != AsmFragmentGeneratorLocation.MEMORY
                && access.location != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        return generateByteAssignBodyViaGraph(
                AsmFragmentGeneratorLocation.REG_A,
                null,
                access,
                targetCpu,
                CpuTargetRegistry.of(targetCpu));
    }

    private static String canonicalMemYRmwAsm(
            String ptrBinding,
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr valueExpr) {
        if (valueExpr instanceof AsmFragmentSignatureExpr.Unary unary
                && exprsEqual(unary.getOperand(), lValue)
                && unary.getOperator() == Operators.DECREMENT) {
            return "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\nlda ($fe),y\nsec\nsbc #1\nsta ($fe),y";
        }
        if (valueExpr instanceof AsmFragmentSignatureExpr.Unary unary
                && exprsEqual(unary.getOperand(), lValue)
                && unary.getOperator() == Operators.INCREMENT) {
            return "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\nlda ($fe),y\nclc\nadc #1\nsta ($fe),y";
        }
        if (valueExpr instanceof AsmFragmentSignatureExpr.Binary bin
                && exprsEqual(bin.getLeft(), lValue)
                && bin.getRight() instanceof AsmFragmentSignatureExpr.Number number
                && "1".equals(number.getName())) {
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
            if (aluOp == AsmFragmentGeneratorAluOp.PLUS) {
                return "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\nlda ($fe),y\nclc\nadc #1\nsta ($fe),y";
            }
            if (aluOp == AsmFragmentGeneratorAluOp.MINUS) {
                return "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\nlda ($fe),y\nsec\nsbc #1\nsta ($fe),y";
            }
        }
        return null;
    }

    private static String canonicalIndexedAluAsm(AsmFragmentGeneratorAluOp aluOp, String operandAsm) {
        return switch (aluOp) {
            case BAND -> "and " + operandAsm;
            case BOR -> "ora " + operandAsm;
            case BXOR -> "eor " + operandAsm;
            case PLUS -> "clc\nadc " + operandAsm;
            case MINUS -> "sec\nsbc " + operandAsm;
            default -> null;
        };
    }

    private static boolean isRegisterA(AsmFragmentSignatureExpr expr) {
        return expr instanceof AsmFragmentSignatureExpr.Variable var
                && AsmFragmentGeneratorLocation.fromSignatureVar(var.getName()) == AsmFragmentGeneratorLocation.REG_A;
    }

    private static boolean usesRegister(AsmFragmentSignatureExpr expr, AsmFragmentGeneratorLocation registerLoc) {
        if (expr == null || registerLoc == null) return false;
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            return AsmFragmentGeneratorLocation.fromSignatureVar(var.getName()) == registerLoc;
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
            return usesRegister(derefSimple.getPointer(), registerLoc);
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            return usesRegister(derefIdx.getPointer(), registerLoc)
                    || usesRegister(derefIdx.getIndex(), registerLoc);
        }
        if (expr instanceof AsmFragmentSignatureExpr.Unary unary) {
            return usesRegister(unary.getOperand(), registerLoc);
        }
        if (expr instanceof AsmFragmentSignatureExpr.Binary binary) {
            return usesRegister(binary.getLeft(), registerLoc)
                    || usesRegister(binary.getRight(), registerLoc);
        }
        return false;
    }

    private record ZpConstIndexedLoad(String pointerBinding, String indexBinding) {
    }

    private record ZpYIndexedLoad(String pointerBinding) {
    }

    private static ZpConstIndexedLoad matchZpConstIndexedLoad(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrVar.getName()) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(idxVar.getName()) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String ptrBinding = extractBinding(ptrVar.getName());
        String idxBinding = extractBinding(idxVar.getName());
        if (ptrBinding == null || idxBinding == null) return null;
        return new ZpConstIndexedLoad(ptrBinding, idxBinding);
    }

    private static ZpYIndexedLoad matchZpYIndexedLoad(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrVar.getName()) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(idxVar.getName()) != AsmFragmentGeneratorLocation.REG_Y) return null;
        String ptrBinding = extractBinding(ptrVar.getName());
        if (ptrBinding == null) return null;
        return new ZpYIndexedLoad(ptrBinding);
    }

    private static void recordChosenTailEdge(TargetCpu targetCpu, MicroOp... ops) {
        for (MicroOp op : ops) {
            if (op.info(targetCpu.getCpu65xx()) == null) return;
        }
        MicroOps microOps = MicroOps.of(targetCpu.getCpu65xx(), ops);
        FragmentAStarSolver.recordChosenDiagnosticEdge(new FragmentEdge(
                state -> true,
                state -> state,
                microOps));
    }
}
