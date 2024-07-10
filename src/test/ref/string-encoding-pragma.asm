  // Commodore 64 PRG executable file
.file [name="string-encoding-pragma.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test string encoding via literals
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
  // [2] (main::SCREEN+$28*2)[main::i#2] = screencode_mixed1[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda screencode_mixed1,x
  sta SCREEN+$28*2,x
  // [3] main::SCREEN[main::i#2] = petscii_mixed1[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda petscii_mixed1,x
  sta SCREEN,x
  // [4] (main::SCREEN+$28*1)[main::i#2] = petscii_mixed2[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda petscii_mixed2,x
  sta SCREEN+$28*1,x
  // [5] (main::SCREEN+$28*2)[main::i#2] = screencode_mixed2[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda screencode_mixed2,x
  sta SCREEN+$28*2,x
  // [6] (main::SCREEN+$28*4)[main::i#2] = screencode_upper[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda screencode_upper,x
  sta SCREEN+$28*4,x
  // [7] (main::SCREEN+$28*3)[main::i#2] = screencode_mixed3[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda screencode_mixed3,x
  sta SCREEN+$28*3,x
  // [8] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] if(main::i#1!=6) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #6
  bne __b1
  // main::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // Default encoding (screencode_mixed)
  screencode_mixed1: .text "abcABC1"
  .byte 0
.segment Data
.encoding "petscii_mixed"
  petscii_mixed1: .text "abcABC2"
  .byte 0
.segment Data
  petscii_mixed2: .text "abcABC3"
  .byte 0
.segment Data
.encoding "screencode_mixed"
  screencode_mixed2: .text "abcABC4"
  .byte 0
.segment Data
  // Override default encoding using suffix
.encoding "screencode_upper"
  screencode_upper: .text "abcABC5"
  .byte 0
.segment Data
.encoding "screencode_mixed"
  screencode_mixed3: .text "abcABC6"
  .byte 0

