  // Commodore 64 PRG executable file
.file [name="static-init-code-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests static initialization code
// No initializer code should be needed (since all values are constant)
  // Global constants and variables

    // constants
  .label c1 = 'o'
  .label c2 = 'k'
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = c1 -- _deref_pbuc1=vbuc2 
  lda #c1
  sta SCREEN
  // [1] *(SCREEN+1) = c2 -- _deref_pbuc1=vbuc2 
  lda #c2
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

