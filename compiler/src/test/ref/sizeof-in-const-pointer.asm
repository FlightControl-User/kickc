  // Commodore 64 PRG executable file
.file [name="sizeof-in-const-pointer.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Support for sizeof() in const pointer definition
  // Global constants and variables

    // constants
  .label SIZEOF_CHAR = 1
  // Commodore 64 processor port
  .label SCREEN = $400+SIZEOF_CHAR*$64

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
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

