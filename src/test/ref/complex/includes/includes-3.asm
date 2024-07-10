  // Commodore 64 PRG executable file
.file [name="includes-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A file using a library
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

    // [0] *SCREEN = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta SCREEN
  // [1] *(SCREEN+1) = 'x' -- _deref_pbuc1=vbuc2 
  lda #'x'
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

