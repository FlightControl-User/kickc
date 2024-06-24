  // Commodore 64 PRG executable file
.file [name="static-init-code-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests static initialization code
// No initialization code should call main() directly removing _start() and _init()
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

    // [0] *SCREEN = 'o' -- _deref_pbuc1=vbuc2 
  lda #'o'
  sta SCREEN
  // [1] *(SCREEN+1) = 'k' -- _deref_pbuc1=vbuc2 
  lda #'k'
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

