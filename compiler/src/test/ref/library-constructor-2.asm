  // Commodore 64 PRG executable file
.file [name="library-constructor-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates Library Constructor Functionality
// Constructors are removed if not needed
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

    // [0] *(SCREEN+2) = '*' -- _deref_pbuc1=vbuc2 
  lda #'*'
  sta SCREEN+2
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

