  // Commodore 64 PRG executable file
.file [name="enum-8.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test of simple enum - struct with inline anonymous enum
  // Global constants and variables

    // constants
  .label RED = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const button_size = $18
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = RED -- _deref_pbuc1=vbuc2 
  lda #RED
  sta SCREEN
  // [1] *(main::SCREEN+1) = main::button_size -- _deref_pbuc1=vbuc2 
  lda #button_size
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

