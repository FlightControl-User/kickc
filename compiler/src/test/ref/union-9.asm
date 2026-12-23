  // Commodore 64 PRG executable file
.file [name="union-9.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal union with C99 style designator initialization behaviour.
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

    // [0] *SCREEN = *((char *)&data) -- _deref_pbuc1=_deref_pbuc2 
  lda data
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  data: .word $4d2

