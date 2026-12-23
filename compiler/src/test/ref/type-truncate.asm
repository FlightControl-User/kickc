  // Commodore 64 PRG executable file
.file [name="type-truncate.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Type match  bytes can be assigned from integers without issue
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const w = $1388
  .const b = $ff&w
  .label screen = $400

    // variables

    // [0] *main::screen = main::b#0 -- _deref_pbuc1=vbuc2 
  lda #b
  sta screen
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

