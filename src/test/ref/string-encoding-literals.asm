  // Commodore 64 PRG executable file
.file [name="string-encoding-literals.prg", type="prg", segments="Program"]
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
  .label D018 = $d018

    // variables

    // [0] *main::D018 = $16 -- _deref_pbuc1=vbuc2 
  lda #$16
  sta D018
  // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::SCREEN[main::i#2] = petscii_mixed[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda petscii_mixed,x
  sta SCREEN,x
  // [3] (main::SCREEN+$28*1)[main::i#2] = petscii_upper[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda petscii_upper,x
  sta SCREEN+$28*1,x
  // [4] (main::SCREEN+$28*2)[main::i#2] = petscii_standard[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda petscii_standard,x
  sta SCREEN+$28*2,x
  // [5] (main::SCREEN+$28*3)[main::i#2] = screencode_mixed[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda screencode_mixed,x
  sta SCREEN+$28*3,x
  // [6] (main::SCREEN+$28*4)[main::i#2] = screencode_upper[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda screencode_upper,x
  sta SCREEN+$28*4,x
  // [7] (main::SCREEN+$28*5)[main::i#2] = screencode_standard[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda screencode_standard,x
  sta SCREEN+$28*5,x
  // [8] (main::SCREEN+$28*6)[main::i#2] = ascii[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda ascii,x
  sta SCREEN+$28*6,x
  // [9] (main::SCREEN+(unsigned int)$28*7)[main::i#2] = atascii[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda atascii,x
  sta SCREEN+$28*7,x
  // [10] (main::SCREEN+(unsigned int)$28*8)[main::i#2] = screencode_atari[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda screencode_atari,x
  sta SCREEN+$28*8,x
  // [11] (main::SCREEN+(unsigned int)$28*9)[main::i#2] = standard[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda standard,x
  sta SCREEN+$28*9,x
  // [12] (main::SCREEN+(unsigned int)$28*$a)[main::i#2] = no_null[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda no_null,x
  sta SCREEN+$28*$a,x
  // [13] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [14] if(main::i#1!=8) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b1
  // main::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  no_null: .text "abcABC1"
.segment Data
.encoding "petscii_mixed"
  petscii_mixed: .text "abcABC1"
  .byte 0
.segment Data
.encoding "petscii_upper"
  petscii_upper: .text "abcABC2"
  .byte 0
.segment Data
.encoding "petscii_mixed"
  petscii_standard: .text "abcABC3"
  .byte 0
.segment Data
.encoding "screencode_mixed"
  screencode_mixed: .text "abcABC4"
  .byte 0
.segment Data
.encoding "screencode_upper"
  screencode_upper: .text "abcABC5"
  .byte 0
.segment Data
.encoding "screencode_mixed"
  screencode_standard: .text "abcABC6"
  .byte 0
.segment Data
.encoding "ascii"
  ascii: .text "abcABC7"
  .byte 0
.segment Data
.encoding "ascii"
  atascii: .text "abcABC8"
  .byte 0
.segment Data
.encoding "ascii"
  screencode_atari: .text @"abc\$21\$22\$23\$19"
  .byte 0
.segment Data
.encoding "screencode_mixed"
  standard: .text "abcABC0"
  .byte 0

