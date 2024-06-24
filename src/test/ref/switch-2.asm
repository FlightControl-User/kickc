  // Commodore 64 PRG executable file
.file [name="switch-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests simple switch()-statement - not inside a loop
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const b = 1
  .label SCREEN = $400

    // variables

    // main::@1
  // [1] *main::SCREEN = main::b#1 -- _deref_pbuc1=vbuc2 
  lda #b
  sta SCREEN
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

