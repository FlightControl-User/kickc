  // Commodore 64 PRG executable file
.file [name="bgblack.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label BLACK = 0
  .label BG_COLOR = $d021

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *BG_COLOR = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta BG_COLOR
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

