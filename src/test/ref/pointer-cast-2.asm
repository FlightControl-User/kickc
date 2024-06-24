  // Commodore 64 PRG executable file
.file [name="pointer-cast-2.prg", type="prg", segments="Program"]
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
  .label ub_screen = $400
  .label sb_screen = $428
  .label sb_ptr = ub
  .label ub_ptr = sb

    // variables

  .label ub = 2
  .label sb = 3
    // [0] main::ub = $ff -- vbuz1=vbuc1 
  lda #$ff
  sta.z ub
  // [1] *main::sb_ptr = 1 -- _deref_pbsc1=vbsc2 
  lda #1
  sta.z sb_ptr
  // [2] *main::ub_screen = main::ub -- _deref_pbuc1=vbuz1 
  lda.z ub
  sta ub_screen
  // [3] main::sb = $7f -- vbsz1=vbsc1 
  lda #$7f
  sta.z sb
  // [4] *main::ub_ptr = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta.z ub_ptr
  // [5] *main::sb_screen = main::sb -- _deref_pbsc1=vbsz1 
  lda.z sb
  sta sb_screen
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

