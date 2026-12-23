  // Commodore 64 PRG executable file
.file [name="typedef-9.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// https://gitlab.com/camelot/kickc/-/issues/586
// typedef enum not defining values
  // Global constants and variables

    // constants
  .label A = 0
  .label I = 0
  .label J = 1
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = I -- _deref_pbuc1=vbuc2 
  // <<<--- ERROR here
  lda #I
  sta SCREEN
  // [1] *(SCREEN+1) = J -- _deref_pbuc1=vbuc2 
  lda #J
  sta SCREEN+1
  // [2] *(SCREEN+2) = A -- _deref_pbuc1=vbuc2 
  lda #A
  sta SCREEN+2
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

