  // Commodore 64 PRG executable file
.file [name="struct-40.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with Unwound behavior - struct containing struct copying
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const v1_p_x = 2
  .const v1_p_y = 3
  .const v1_q_x = 4
  .const v1_q_y = 5
  .const v3_q_x = 6
  .const v3_q_y = 7
  .const v4_q_x = 8
  .const v4_q_y = 9

    // variables

    // [0] *SCREEN = main::v1_p_x -- _deref_pbuc1=vbuc2 
  lda #v1_p_x
  sta SCREEN
  // [1] *(SCREEN+1) = main::v1_p_y -- _deref_pbuc1=vbuc2 
  lda #v1_p_y
  sta SCREEN+1
  // [2] *(SCREEN+2) = main::v1_q_x -- _deref_pbuc1=vbuc2 
  lda #v1_q_x
  sta SCREEN+2
  // [3] *(SCREEN+3) = main::v1_q_y -- _deref_pbuc1=vbuc2 
  lda #v1_q_y
  sta SCREEN+3
  // [4] *(SCREEN+4) = main::v1_p_x -- _deref_pbuc1=vbuc2 
  lda #v1_p_x
  sta SCREEN+4
  // [5] *(SCREEN+5) = main::v1_p_y -- _deref_pbuc1=vbuc2 
  lda #v1_p_y
  sta SCREEN+5
  // [6] *(SCREEN+6) = main::v1_q_x -- _deref_pbuc1=vbuc2 
  lda #v1_q_x
  sta SCREEN+6
  // [7] *(SCREEN+7) = main::v1_q_y -- _deref_pbuc1=vbuc2 
  lda #v1_q_y
  sta SCREEN+7
  // [8] *(SCREEN+8) = main::v1_p_x -- _deref_pbuc1=vbuc2 
  lda #v1_p_x
  sta SCREEN+8
  // [9] *(SCREEN+9) = main::v1_p_y -- _deref_pbuc1=vbuc2 
  lda #v1_p_y
  sta SCREEN+9
  // [10] *(SCREEN+$a) = main::v3_q_x -- _deref_pbuc1=vbuc2 
  lda #v3_q_x
  sta SCREEN+$a
  // [11] *(SCREEN+$b) = main::v3_q_y -- _deref_pbuc1=vbuc2 
  lda #v3_q_y
  sta SCREEN+$b
  // [12] *(SCREEN+$c) = main::v1_p_x -- _deref_pbuc1=vbuc2 
  lda #v1_p_x
  sta SCREEN+$c
  // [13] *(SCREEN+$d) = main::v1_p_y -- _deref_pbuc1=vbuc2 
  lda #v1_p_y
  sta SCREEN+$d
  // [14] *(SCREEN+$e) = main::v4_q_x -- _deref_pbuc1=vbuc2 
  lda #v4_q_x
  sta SCREEN+$e
  // [15] *(SCREEN+$f) = main::v4_q_y -- _deref_pbuc1=vbuc2 
  lda #v4_q_y
  sta SCREEN+$f
  // main::@return
  // [16] return 
  rts
}

    // File Data Internal or Ignore

