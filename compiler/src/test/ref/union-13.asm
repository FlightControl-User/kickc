  // Commodore 64 PRG executable file
.file [name="union-13.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// More extensive union with C99 style designator initialization behaviour using const expressions.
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

    // [0] *SCREEN = *((char *)&b1) -- _deref_pbuc1=_deref_pbuc2 
  lda b1
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  b1: .byte 1
  .fill 1, 0
  .fill 2, 0

