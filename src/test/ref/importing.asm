  // Commodore 64 PRG executable file
.file [name="importing.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label RED = 2
  .label BG_COLOR = $d021

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

    // [0] *main::screen = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta screen
  // [1] *BG_COLOR = RED -- _deref_pbuc1=vbuc2 
  lda #RED
  sta BG_COLOR
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

