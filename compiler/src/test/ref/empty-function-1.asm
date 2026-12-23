  // Commodore 64 PRG executable file
.file [name="empty-function-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test removal of empty function
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // main::@1
  // [1] *SCREEN = 'x' -- _deref_pbuc1=vbuc2 
  lda #'x'
  sta SCREEN
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

