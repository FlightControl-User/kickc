  // Commodore 64 PRG executable file
.file [name="varcall-6.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test __varcall calling convention
// Struct parameter & return value
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_COLS_BG = 1
  .label COLS = $d020

    // variables

    // code segment
.segment Code
  // plus
// struct Cols plus(__zp(7) char a_border, __zp(6) char a_bg, __zp(3) char b_border, __zp(2) char b_bg)
plus: {

    // constants

    // variables

  .label a_bg = 2
  .label a_border = 3
  .label b_bg = 4
  .label b_border = 5
  .label return_bg = 6
  .label return_border = 7
    // [19] plus::$0 = plus::a_border + plus::b_border -- vbuxx=vbuz1_plus_vbuz2 
  lda.z a_border
  clc
  adc.z b_border
  tax
  // [20] plus::$1 = plus::a_bg + plus::b_bg -- vbuaa=vbuz1_plus_vbuz2 
  lda.z a_bg
  clc
  adc.z b_bg
  // [21] plus::return_border = plus::$0 -- vbuz1=vbuxx 
  stx.z return_border
  // [22] plus::return_bg = plus::$1 -- vbuz1=vbuaa 
  sta.z return_bg
  // plus::@return
  // [23] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const a_border = 1
  .const a_bg = 2

    // variables

    // [0] plus::a_border = main::a_border -- vbuz1=vbuc1 
  lda #a_border
  sta.z plus.a_border
  // [1] plus::a_bg = main::a_bg -- vbuz1=vbuc1 
  lda #a_bg
  sta.z plus.a_bg
  // [2] plus::b_border = 2 -- vbuz1=vbuc1 
  lda #2
  sta.z plus.b_border
  // [3] plus::b_bg = 3 -- vbuz1=vbuc1 
  lda #3
  sta.z plus.b_bg
  // [4] callexecute plus  -- call_vprc1 
  jsr plus
  // [5] main::c_border#0 = plus::return_border -- vbuxx=vbuz1 
  ldx.z plus.return_border
  // [6] main::c_bg#0 = plus::return_bg -- vbuaa=vbuz1 
  lda.z plus.return_bg
  // [7] *((char *)COLS) = main::c_border#0 -- _deref_pbuc1=vbuxx 
  stx COLS
  // [8] *((char *)COLS+OFFSET_STRUCT_COLS_BG) = main::c_bg#0 -- _deref_pbuc1=vbuaa 
  sta COLS+OFFSET_STRUCT_COLS_BG
  // [9] plus::a_border = main::c_border#0 -- vbuz1=vbuxx 
  stx.z plus.a_border
  // [10] plus::a_bg = main::c_bg#0 -- vbuz1=vbuaa 
  sta.z plus.a_bg
  // [11] plus::b_border = main::a_border -- vbuz1=vbuc1 
  lda #a_border
  sta.z plus.b_border
  // [12] plus::b_bg = main::a_bg -- vbuz1=vbuc1 
  lda #a_bg
  sta.z plus.b_bg
  // [13] callexecute plus  -- call_vprc1 
  jsr plus
  // [14] main::c_border#1 = plus::return_border -- vbuxx=vbuz1 
  ldx.z plus.return_border
  // [15] main::c_bg#1 = plus::return_bg -- vbuaa=vbuz1 
  lda.z plus.return_bg
  // [16] *((char *)COLS) = main::c_border#1 -- _deref_pbuc1=vbuxx 
  stx COLS
  // [17] *((char *)COLS+OFFSET_STRUCT_COLS_BG) = main::c_bg#1 -- _deref_pbuc1=vbuaa 
  sta COLS+OFFSET_STRUCT_COLS_BG
  // main::@return
  // [18] return 
  rts
}

    // File Data Internal or Ignore

