  // Commodore 64 PRG executable file
.file [name="true-inline-words.prg", type="prg", segments="Program"]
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
  // constant byte array
  .const b = 4
  // constant byte
  .const w = b*$100
  .const w2 = 1*$100+1+w
  // Test the result
  .label pos = $501
  .label BG_COLOR = $d021
  // constant inline words inside expression
  .label sc = w2

    // variables

    // [0] *main::sc#0 = *(main::bs+1) -- _deref_pbuc1=_deref_pbuc2 
  // cast to (byte*)
  lda bs+1
  sta sc
  // [1] if(*main::pos=='m') goto main::@1 -- _deref_pbuc1_eq_vbuc2_then_la1 
  lda #'m'
  cmp pos
  beq __b1
  // main::@2
  // [2] *main::BG_COLOR = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta BG_COLOR
  // main::@return
  // [3] return 
  rts
  // main::@1
__b1:
  // [4] *main::BG_COLOR = 5 -- _deref_pbuc1=vbuc2 
  lda #5
  sta BG_COLOR
  rts
.segment Data
  bs: .byte 'c', 'm'
}

    // File Data Internal or Ignore

