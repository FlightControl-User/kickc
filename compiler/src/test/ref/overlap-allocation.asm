  // Commodore 64 PRG executable file
.file [name="overlap-allocation.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Allocates ZP to j/k-variables even though all of i, j, k could be allocates to x and be more efficient.
// Reason: Pass4RegisterUpliftCombinations.isAllocationOverlapping() believes i/j/k variables overlaps insode plot()
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] plot::x#0 = main::i#2
  // [3] call plot
  // [17] phi from main::@1 to plot [phi:main::@1->plot]
  // [17] phi plot::x#3 = plot::x#0 [phi:main::@1->plot#0] -- register_copy 
  jsr plot
  // main::@4
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=$b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b1
  // [6] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [6] phi main::j#2 = 0 [phi:main::@4->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [6] phi from main::@5 to main::@2 [phi:main::@5->main::@2]
  // [6] phi main::j#2 = main::j#1 [phi:main::@5->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [7] plot::x#1 = main::j#2
  // [8] call plot
  // [17] phi from main::@2 to plot [phi:main::@2->plot]
  // [17] phi plot::x#3 = plot::x#1 [phi:main::@2->plot#0] -- register_copy 
  jsr plot
  // main::@5
  // [9] main::j#1 = ++ main::j#2 -- vbuxx=_inc_vbuxx 
  inx
  // [10] if(main::j#1!=$b) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b2
  // [11] phi from main::@5 to main::@3 [phi:main::@5->main::@3]
  // [11] phi main::k#2 = 0 [phi:main::@5->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // [11] phi from main::@6 to main::@3 [phi:main::@6->main::@3]
  // [11] phi main::k#2 = main::k#1 [phi:main::@6->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [12] plot::x#2 = main::k#2
  // [13] call plot
  // [17] phi from main::@3 to plot [phi:main::@3->plot]
  // [17] phi plot::x#3 = plot::x#2 [phi:main::@3->plot#0] -- register_copy 
  jsr plot
  // main::@6
  // [14] main::k#1 = ++ main::k#2 -- vbuxx=_inc_vbuxx 
  inx
  // [15] if(main::k#1!=$b) goto main::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b3
  // main::@return
  // [16] return 
  rts
}

    // code segment
.segment Code
  // plot
// void plot(__register(X) char x)
plot: {

    // constants

    // variables

    // [18] SCREEN[plot::x#3] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta SCREEN,x
  // plot::@return
  // [19] return 
  rts
}

    // File Data Internal or Ignore

