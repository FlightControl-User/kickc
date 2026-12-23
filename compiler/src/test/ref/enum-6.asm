  // Commodore 64 PRG executable file
.file [name="enum-6.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test of simple enum - anonymous enum definition
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const OFF = 0
  .const ON = 1
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = main::ON -- _deref_pbuc1=vbuc2 
  lda #ON
  sta SCREEN
  // [1] *(main::SCREEN+1) = main::OFF -- _deref_pbuc1=vbuc2 
  lda #OFF
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

