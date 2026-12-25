intro = """
The [minimal while loop](../compiler/src/test/kc/compiler/loops/variants/loop-while-min.c) writes its index into 100 consecutive screen bytes. Follow the four initial SSA versions of the index, the two that survive optimization and the single register they share.

## Source and Pass 0

```c
#pragma target(rt)
char* SCREEN = (char*)0x0400;

void main() {
    char i = 0;
    while(i!=100) {
        SCREEN[i] = i;
        i++;
    }
}
```

[Pass 0](pass0.html) visits declarations, the initializer, loop test, indexed assignment and increment. Its output still has assignments to a mutable variable and jumps between labels. The excerpts below come from a recorded uplifted RT compilation. They show one valid allocation. Statement numbers, temporary names and equivalent instruction choices may change across builds.

## Pass 1 gives each definition a name

```
main: scope:[main]  from __start::@1
  main::i#0 = 0
  to:main::@1
main::@1: scope:[main]  from main main::@2
  main::i#2 = phi( main/main::i#0, main::@2/main::i#1 )
  main::$0 = main::i#2 != $64
  if(main::$0) goto main::@2
  to:main::@return
main::@2: scope:[main]  from main::@1
  main::i#3 = phi( main::@1/main::i#2 )
  SCREEN[main::i#3] = main::i#3
  main::i#1 = ++ main::i#3
  to:main::@1
```

At the loop header, the slash separates the incoming block label from the value on that edge. Entry supplies `i#0`. The back edge supplies `i#1`. The merge defines `i#2`, which feeds the test. The loop body has one predecessor, so its `i#3` is an alias for `i#2`. The store uses that value twice, once as the index and once as the byte to write. [See the SSA construction steps](pass1.html).

## Passes 2 and 3 simplify the graph

The trace records [[Pass2AliasElimination]] removing the single-input alias, [[Pass2ConditionalJumpSimplification]] combining the comparison and jump, and constant identification and inlining replacing the entry value by zero. The empty startup wrapper disappears. [Pass 3](pass3.html) coalesces a lifted edge copy and computes liveness. Here is the resulting graph before register allocation.

```
main: scope:[main]  from
  [0] phi()
  to:main::@1
main::@1: scope:[main]  from main main::@2
  [1] main::i#2 = phi( main/0, main::@2/main::i#1 )
  [2] if(main::i#2!=$64) goto main::@2
  to:main::@return
main::@return: scope:[main]  from main::@1
  [3] return
  to:@return
main::@2: scope:[main]  from main::@1
  [4] SCREEN[main::i#2] = main::i#2
  [5] main::i#1 = ++ main::i#2
  to:main::@1
```

The two surviving versions belong to one live-range equivalence class. The old value is consumed before the new one takes over. The empty `phi()` at entry carries no value. Index `[1]` names the merge, which can generate different work on its two incoming edges.

## Pass 4 follows the chosen locations

The recorded final symbol table places both `i#1` and `i#2` in X. The table maps each ICL operation to the fragment or copy action visible in the assembly comments. [Pass 4](pass4.html) makes this decision in the context of all overlapping live values.

| ICL | Fragment or action | Effect |
| --- | --- | --- |
| [1] entry | `vbuxx=vbuc1` | Load X with zero. |
| [2] comparison | `vbuxx_neq_vbuc1_then_la1` | Compare X with 100 and branch on inequality. |
| [3] exit | Procedure return | Return control to the caller. |
| [4] store | `pbuc1_derefidx_vbuxx=vbuxx` | Copy X to A, then store A at SCREEN plus X. |
| [5] increment | `vbuxx=_inc_vbuxx` | Increment X in place. |
| [1] back edge | `register_copy` | Both locations are X. No transfer instruction is needed. |

## Pass 5 and the emitted body

```asm
.label SCREEN = $400
main: {
    ldx #0
  __b1:
    cpx #$64
    bne __b2
    rts
  __b2:
    txa
    sta.a SCREEN,x
    inx
    jmp __b1
}
```

This is the final assembly excerpt with comments removed. [Pass 5](pass5.html) can simplify generated instructions and labels. The absence of a back-edge copy here follows from the shared register. The `TXA` is still necessary because the store uses A as data and X as the index. `CPX` refreshes the comparison flags before each branch.

## Link and check the execution

The [linker](link.html) takes the startup section and reachable procedure assembly from the object. The RT entry stub calls `main`. For an independent check, start screen memory with a sentinel such as `$aa` and observe these positions after the return.

| Address | Expected byte | Reason |
| --- | --- | --- |
| `$0400` | `$00` | First iteration, X is zero. |
| `$0401` | `$01` | X was incremented once. |
| `$0463` | `$63` | Last iteration, X is 99. |
| `$0464` | `$aa` | The test exits at 100 before the store. |

The full property is `memory[$0400 + i] == i` for every i from 0 through 99, with the guard untouched. To trace a change, compare the [ICL dump](icl.html) first, then the allocation and fragment comments, then the assembled program. This distinguishes a changed computation from a different implementation of the same computation.
"""
chapters = []
