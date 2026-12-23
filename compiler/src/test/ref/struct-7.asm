  // Commodore 64 PRG executable file
.file [name="struct-7.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - nesting structs 3 levels
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const t_c1_radius = 3
  .const t_c2_radius = 6
  .const t_c1_center_x = 1
  .const t_c1_center_y = 2
  .const t_c2_center_x = 4
  .const t_c2_center_y = 5
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = main::t_c1_center_x -- _deref_pbuc1=vbuc2 
  lda #t_c1_center_x
  sta SCREEN
  // [1] *(main::SCREEN+1) = main::t_c1_center_y -- _deref_pbuc1=vbuc2 
  lda #t_c1_center_y
  sta SCREEN+1
  // [2] *(main::SCREEN+2) = main::t_c1_radius -- _deref_pbuc1=vbuc2 
  lda #t_c1_radius
  sta SCREEN+2
  // [3] *(main::SCREEN+3) = main::t_c2_center_x -- _deref_pbuc1=vbuc2 
  lda #t_c2_center_x
  sta SCREEN+3
  // [4] *(main::SCREEN+4) = main::t_c2_center_y -- _deref_pbuc1=vbuc2 
  lda #t_c2_center_y
  sta SCREEN+4
  // [5] *(main::SCREEN+5) = main::t_c2_radius -- _deref_pbuc1=vbuc2 
  lda #t_c2_radius
  sta SCREEN+5
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

