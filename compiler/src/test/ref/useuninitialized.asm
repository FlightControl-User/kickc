  // Commodore 64 PRG executable file
.file [name="useuninitialized.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Use an uninitialized variable - should use the default value (0)!
  // Global constants and variables

    // constants
  .label b = 3
  .label s = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

    // [0] *main::screen = b#0 -- _deref_pbuc1=vbuc2 
  lda #b
  sta screen
  // [1] *(main::screen+1) = s#0 -- _deref_pbuc1=vbuc2 
  lda #s
  sta screen+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

