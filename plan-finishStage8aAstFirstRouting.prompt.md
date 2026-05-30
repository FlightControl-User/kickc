Plan: Finish Stage 8a AST-first routing
Complete Stage 8a by making the AST visitors choose the semantic problem class and build exact FragmentGoals up front for every active fragment entry shape. Keep later-stage implementation detail in specialized builders/coordinators, but stop letting entry routes fall through to local scripted ASM or ad hoc MicroOps emitters.
Steps
Expand FragmentGoalBuilder in src/main/java/dk/camelot64/kickc/fragment/synthesis/FragmentGoalBuilder.java to cover byte unary, byte shift, compare-bool assignment, indexed/deref load/store, and wide assignment goal shapes.
Replace remaining deferred routes in src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentAssignmentGenerator.java so visitUnary(), deref-LHS, deref-RHS, and wide-shape cases build exact goals instead of handing off to generator-local emitters.
Introduce a jump-side goal builder beside CompareBranchGoalBuilder so src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentConditionalJumpGenerator.java starts from AST-built compare/branch goals instead of a tryGenerate*() ladder.
Shrink src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentByteAssignmentGenerator.java to a temporary fallback shell, moving semantic shape selection out of it and leaving only lower-level implementation helpers still needed by later stages.
Shrink src/main/java/dk/camelot64/kickc/fragment/synthesis/AsmFragmentMultiByteAssignmentGenerator.java, AsmFragmentIndexedDerefLoadGenerator.java, and AsmFragmentIndexedDerefAssignmentGenerator.java so they no longer own top-level routing, only problem-class execution during 8b/8d migration.
Classify AsmFragmentGraphDirectGoals, AsmFragmentSequencePatterns, AsmFragmentIndexedDerefOps, AsmFragmentSemanticAccess, and LegacyScratchSlots as non-entry helper debt only; no Stage 8a caller should depend on them for top-level AST shape selection.
Update manual/optimizations/fragment.md only when all assignment and conditional-jump entry routes are goal-first and no active visitor path ends in scripted template selection.
Exit criteria
AsmFragmentAssignmentGenerator and AsmFragmentConditionalJumpGenerator both select exact goals directly from AST for all active signature families.
No top-level visitor route falls back to local ASM string choreography or local MicroOps compare/store/load planning.
Remaining helper bags are implementation debt for 8b/8c/8d only, not routing logic for 8a.

