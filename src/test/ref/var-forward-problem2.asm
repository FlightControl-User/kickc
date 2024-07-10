  // Commodore 64 PRG executable file
.file [name="var-forward-problem2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates the problem with variable forward references not working
  // Global constants and variables

    // constants
  .label b = 'a'
  .label screen = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *screen#0 = b#0 -- _deref_pbuc1=vbuc2 
  lda #b
  sta screen
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

