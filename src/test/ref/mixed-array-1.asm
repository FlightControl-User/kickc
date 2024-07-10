  // Commodore 64 PRG executable file
.file [name="mixed-array-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test an array with mixed byte/number types
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = *main::msg -- _deref_pbsc1=_deref_pbsc2 
  lda msg
  sta SCREEN
  // [1] *(main::SCREEN+1) = *(main::msg+1) -- _deref_pbsc1=_deref_pbsc2 
  lda msg+1
  sta SCREEN+1
  // [2] *(main::SCREEN+2) = *(main::msg+2) -- _deref_pbsc1=_deref_pbsc2 
  lda msg+2
  sta SCREEN+2
  // main::@return
  // [3] return 
  rts
.segment Data
  msg: .byte -1, 0, 1
}

    // File Data Internal or Ignore

