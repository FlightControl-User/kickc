  // Commodore 64 PRG executable file
.file [name="string-escapes-7.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test using some simple supported string escape
// Test escaping of quotes in chars and strings
  // Global constants and variables

    // constants
  .label Q1 = '"'
  .label Q2 = '\''
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *(SCREEN+$28) = Q1 -- _deref_pbuc1=vbuc2 
  lda #Q1
  sta SCREEN+$28
  // [1] *(SCREEN+$29) = Q2 -- _deref_pbuc1=vbuc2 
  lda #Q2
  sta SCREEN+$29
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [3] if(0!=S[main::i#2]) goto main::@2 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda S,x
  cmp #0
  bne __b2
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] SCREEN[main::i#2] = S[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda S,x
  sta SCREEN,x
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [2] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [2] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  S: .text @"\"'"
  .byte 0

