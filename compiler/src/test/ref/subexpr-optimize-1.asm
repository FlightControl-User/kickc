  // Commodore 64 PRG executable file
.file [name="subexpr-optimize-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A sub-expression that should not be optimized (+1 to a pointer)
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::SCREEN[main::i#2] = (main::SCREEN+1)[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+1,x
  sta SCREEN,x
  // [3] (main::SCREEN+$28)[main::i#2] = (main::SCREEN+$28+1)[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+$28+1,x
  sta SCREEN+$28,x
  // [4] (main::SCREEN+$50)[main::i#2] = (main::SCREEN+$50+1)[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+$50+1,x
  sta SCREEN+$50,x
  // [5] (main::SCREEN+$78)[main::i#2] = (main::SCREEN+$78+1)[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+$78+1,x
  sta SCREEN+$78,x
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] if(main::i#1!=$27) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$27
  bne __b1
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

