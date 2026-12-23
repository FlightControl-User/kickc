  // Commodore 64 PRG executable file
.file [name="inline-pointer-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests creating a literal pointer from two bytes
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = 4*$100+0+0*$100+$28

    // variables

    // [0] *main::screen = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta screen
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

