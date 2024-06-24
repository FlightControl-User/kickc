  // Commodore 64 PRG executable file
.file [name="preprocessor-17.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates a problem where a preprocessor macro with parameters name is used without any call parenthesis.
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

    // [0] *main::SCREEN = $7f -- _deref_pbuc1=vbuc2 
  lda #$7f
  sta SCREEN
  // [1] *(main::SCREEN+1) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

