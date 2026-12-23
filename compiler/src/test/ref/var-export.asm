  // Commodore 64 PRG executable file
.file [name="var-export.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the __export directive usable for ensuring a data variable is always added to the output - even if it is never used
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

    // [0] *SCREEN = 'x' -- _deref_pbuc1=vbuc2 
  lda #'x'
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  MESSAGE: .text "camelot!"
  .byte 0

