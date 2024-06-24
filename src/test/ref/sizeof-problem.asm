  // Commodore 64 PRG executable file
.file [name="sizeof-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label SIZEOF_CHAR = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const i = $130*SIZEOF_CHAR
  .const j = 3*SIZEOF_CHAR

    // variables

    // [0] *(ARR1+main::i#0-1) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta ARR1+i-1
  // [1] *(ARR2+main::j#0-1) = 0 -- _deref_pbuc1=vbuc2 
  sta ARR2+j-1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  ARR1: .fill $130, 0
.segment Data
  ARR2: .byte 1, 2, 3

