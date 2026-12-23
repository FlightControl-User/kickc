  // Commodore 64 PRG executable file
.file [name="struct-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - initializing using a value list
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const x = 2
  .const y = 3
  .const p_y = y+1
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = main::x -- _deref_pbuc1=vbuc2 
  lda #x
  sta SCREEN
  // [1] *(main::SCREEN+1) = main::p_y#0 -- _deref_pbuc1=vbuc2 
  lda #p_y
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

