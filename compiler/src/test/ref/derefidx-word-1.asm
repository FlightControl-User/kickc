  // Commodore 64 PRG executable file
.file [name="derefidx-word-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that array-indexing by a constant word is turned into a constant pointer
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

    // [0] *(main::screen+(unsigned int)$28*$a) = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta screen+$28*$a
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

