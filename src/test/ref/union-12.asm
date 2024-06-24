  // Commodore 64 PRG executable file
.file [name="union-12.prg", type="prg", segments="Program"]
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

    // [0] *SCREEN = *((char *)(struct Move *)&data) -- _deref_pbuc1=_deref_pbuc2 
  lda data
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  move: .byte 1, 2, 3
.segment Data
  data: .fill 1, 0

