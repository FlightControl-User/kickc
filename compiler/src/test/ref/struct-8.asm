  // Commodore 64 PRG executable file
.file [name="struct-8.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - nested struct where a sub-struct is assigned out
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const p_x = $a
  .const p_y = $a
  .const c_radius = 5
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = main::p_x -- _deref_pbuc1=vbuc2 
  lda #p_x
  sta SCREEN
  // [1] *(main::SCREEN+1) = main::p_y -- _deref_pbuc1=vbuc2 
  lda #p_y
  sta SCREEN+1
  // [2] *(main::SCREEN+1) = main::c_radius -- _deref_pbuc1=vbuc2 
  lda #c_radius
  sta SCREEN+1
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

