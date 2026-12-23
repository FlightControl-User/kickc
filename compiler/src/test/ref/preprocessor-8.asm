  // Commodore 64 PRG executable file
.file [name="preprocessor-8.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the preprocessor
// Macro generating inline kickasm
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

    // kickasm() {{ sei  }}
  sei 
  // [1] *SCREEN = 'x' -- _deref_pbuc1=vbuc2 
  lda #'x'
  sta SCREEN
  // kickasm() {{ cli  }}
  cli 
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

