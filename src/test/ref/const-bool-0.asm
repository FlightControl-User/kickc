  // Commodore 64 PRG executable file
.file [name="const-bool-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests a complex constant binary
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

    // [0] *main::screen = 7&~$10|$20|$40 -- _deref_pbuc1=vbuc2 
  lda #7&(($10|$20|$40)^$ff)
  sta screen
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

