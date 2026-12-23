  // Commodore 64 PRG executable file
.file [name="const-pointer.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
//Test that constant pointers are detected correctly
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

    // main::@1
  // [1] *main::screen = '*' -- _deref_pbuc1=vbuc2 
  lda #'*'
  sta screen
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

