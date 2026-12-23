  // Commodore 64 PRG executable file
.file [name="inlinearrayproblem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Arrays / strings allocated inline destroy functions (because they are allocated where the call enters.
// The following places the text at the start of the main-function - and JSR's straight into the text - not the code.
  // Global constants and variables

    // constants
  .label SCREEN = $400
  .label SCREEN2 = $400+$28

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
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] SCREEN[main::i#2] = main::txt[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda txt,x
  sta SCREEN,x
  // [3] SCREEN2[main::i#2] = main::data[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda data,x
  sta SCREEN2,x
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=4) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #4
  bne __b1
  // main::@return
  // [6] return 
  rts
.segment Data
  txt: .text "qwe"
.segment Data
  data: .byte 1, 2, 3
}

    // File Data Internal or Ignore

