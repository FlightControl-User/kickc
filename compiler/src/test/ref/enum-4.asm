  // Commodore 64 PRG executable file
.file [name="enum-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test of simple enum - inline enum definitions
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const ON = 1
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = main::ON -- _deref_pbuc1=vbuc2 
  lda #ON
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

