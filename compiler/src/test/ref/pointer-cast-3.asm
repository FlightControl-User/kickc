  // Commodore 64 PRG executable file
.file [name="pointer-cast-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests casting pointer types to other pointer types
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const sb = $ff
  .label sb_screen = $400

    // variables

    // [0] *main::sb_screen = main::sb -- _deref_pbsc1=vbsc2 
  lda #sb
  sta sb_screen
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

