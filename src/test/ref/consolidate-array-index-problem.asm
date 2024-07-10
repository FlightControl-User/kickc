  // Commodore 64 PRG executable file
.file [name="consolidate-array-index-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const BLACK = 0
  .label screen = $400
  .label cols = $d800

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::x#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::x#2 = main::x#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::y#0 = main::x#2 + $c -- vbuxx=vbuyy_plus_vbuc1 
  tya
  tax
  axs #-[$c]
  // [3] main::screen[main::y#0] = 'a' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'a'
  sta screen,x
  // [4] main::cols[main::y#0] = main::BLACK -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #BLACK
  sta cols,x
  // [5] main::x#1 = ++ main::x#2 -- vbuyy=_inc_vbuyy 
  iny
  // [6] if(main::x#1!=$b) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$b
  bne __b1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

