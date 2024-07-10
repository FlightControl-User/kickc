  // Commodore 64 PRG executable file
.file [name="uninitialized.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests uninitialized values of variables.
  // Global constants and variables

    // constants
  .label b = 0
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = b -- _deref_pbuc1=vbuc2 
  lda #b
  sta SCREEN
  // [1] *(SCREEN+2) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN+2
  // [2] *(SCREEN+3) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3
  // [3] *(SCREEN+5) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5
  // [4] *(SCREEN+5) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

