  // Commodore 64 PRG executable file
.file [name="enum-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test of simple enum - three-value enum with specified integer values and increment
  // Global constants and variables

    // constants
  .label BROKEN = 9

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = BROKEN -- _deref_pbuc1=vbuc2 
  lda #BROKEN
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

