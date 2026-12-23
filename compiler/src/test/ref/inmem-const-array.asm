  // Commodore 64 PRG executable file
.file [name="inmem-const-array.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label WHITE = 1
  .label RED = 2
  .label GREEN = 5

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400
  .label cols = $d800

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::j#3 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::j#3 = main::j#4 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::screen[main::i#2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta screen,x
  // [3] main::cols[main::i#2] = main::colseq[main::j#3] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  lda colseq,y
  sta cols,x
  // [4] main::j#1 = ++ main::j#3 -- vbuyy=_inc_vbuyy 
  iny
  // [5] if(main::j#1!=3) goto main::@3 -- vbuyy_neq_vbuc1_then_la1 
  cpy #3
  bne __b2
  // [7] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [7] phi main::j#4 = 0 [phi:main::@1->main::@2#0] -- vbuyy=vbuc1 
  ldy #0
  // [6] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // main::@3
  // [7] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [7] phi main::j#4 = main::j#1 [phi:main::@3->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [8] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] if(main::i#1!=$28) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28
  bne __b1
  // main::@return
  // [10] return 
  rts
.segment Data
  colseq: .byte WHITE, RED, GREEN
}

    // File Data Internal or Ignore

