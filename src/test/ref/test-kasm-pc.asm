  // Commodore 64 PRG executable file
.file [name="test-kasm-pc.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test inline KickAssembler code with PC location specification
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label BORDER_COLOR = $d020

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
  // main::@2
__b2:
  // [2] *main::BORDER_COLOR = TABLE[main::i#2] -- _deref_pbuc1=pbuc2_derefidx_vbuxx 
  lda TABLE,x
  sta BORDER_COLOR
  // [3] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b2
}

  // File Data Internal or Ignore
.segment Data
.pc = $2000 "TABLE"
TABLE:
.byte 1, 2, 3


