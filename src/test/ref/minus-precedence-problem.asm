  // Commodore 64 PRG executable file
.file [name="minus-precedence-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label matrixSize = 8
  .label matrixSizeMask = $ff-(matrixSize-1)

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *) 1024) = matrixSizeMask -- _deref_pbuc1=vbuc2 
  lda #matrixSizeMask
  sta $400
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

