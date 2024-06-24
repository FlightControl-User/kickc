  // Commodore 64 PRG executable file
.file [name="struct-pointer-to-member.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Support for pointer to struct member
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_SCREEN_COLORS_BG0 = 1
  // Commodore 64 processor port
  .label COLORS = $d020
  // The background color
  .label BG_COLOR = COLORS+OFFSET_STRUCT_SCREEN_COLORS_BG0

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *)COLORS) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta COLORS
  // [1] *BG_COLOR = 6 -- _deref_pbuc1=vbuc2 
  lda #6
  sta BG_COLOR
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

