  // Commodore 64 PRG executable file
.file [name="varcall-9.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test __varcall calling convention
// Struct of struct parameter value
  // Global constants and variables

    // constants
  .label COLS = $d020

    // variables

    // code segment
.segment Code
  // plus
// __zp(2) char plus(__zp($a) char a_normal_border, __zp(7) char a_normal_bg, __zp(8) char a_error_border, __zp(9) char a_error_bg, __zp(3) char b_normal_border, __zp(4) char b_normal_bg, __zp(5) char b_error_border, __zp(6) char b_error_bg)
plus: {

    // constants

    // variables

  .label a_error_bg = 2
  .label a_error_border = 3
  .label a_normal_bg = 4
  .label a_normal_border = 5
  .label b_error_bg = 6
  .label b_error_border = 7
  .label b_normal_bg = 8
  .label b_normal_border = 9
  .label return = $a
    // [23] plus::$0 = plus::a_normal_border + plus::b_normal_border -- vbuaa=vbuz1_plus_vbuz2 
  lda.z a_normal_border
  clc
  adc.z b_normal_border
  // [24] plus::$1 = plus::$0 + plus::a_normal_bg -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z a_normal_bg
  // [25] plus::$2 = plus::$1 + plus::b_normal_bg -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z b_normal_bg
  // [26] plus::$3 = plus::$2 + plus::a_error_border -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z a_error_border
  // [27] plus::$4 = plus::$3 + plus::b_error_border -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z b_error_border
  // [28] plus::$5 = plus::$4 + plus::a_error_bg -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z a_error_bg
  // [29] plus::$6 = plus::$5 + plus::b_error_bg -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z b_error_bg
  // [30] plus::return = plus::$6 -- vbuz1=vbuaa 
  sta.z return
  // plus::@return
  // [31] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const a_normal_border = 1
  .const a_normal_bg = 2
  .const a_error_border = 3
  .const a_error_bg = 4
  .const b_normal_border = 5
  .const b_normal_bg = 6
  .const b_error_border = 7
  .const b_error_bg = 8
  .const c_normal_border = 9
  .const c_normal_bg = $a
  .const c_error_border = $b
  .const c_error_bg = $c

    // variables

    // [0] plus::a_normal_border = main::a_normal_border -- vbuz1=vbuc1 
  lda #a_normal_border
  sta.z plus.a_normal_border
  // [1] plus::a_normal_bg = main::a_normal_bg -- vbuz1=vbuc1 
  lda #a_normal_bg
  sta.z plus.a_normal_bg
  // [2] plus::a_error_border = main::a_error_border -- vbuz1=vbuc1 
  lda #a_error_border
  sta.z plus.a_error_border
  // [3] plus::a_error_bg = main::a_error_bg -- vbuz1=vbuc1 
  lda #a_error_bg
  sta.z plus.a_error_bg
  // [4] plus::b_normal_border = main::b_normal_border -- vbuz1=vbuc1 
  lda #b_normal_border
  sta.z plus.b_normal_border
  // [5] plus::b_normal_bg = main::b_normal_bg -- vbuz1=vbuc1 
  lda #b_normal_bg
  sta.z plus.b_normal_bg
  // [6] plus::b_error_border = main::b_error_border -- vbuz1=vbuc1 
  lda #b_error_border
  sta.z plus.b_error_border
  // [7] plus::b_error_bg = main::b_error_bg -- vbuz1=vbuc1 
  lda #b_error_bg
  sta.z plus.b_error_bg
  // [8] callexecute plus  -- call_vprc1 
  jsr plus
  // [9] main::$0 = plus::return -- vbuaa=vbuz1 
  lda.z plus.return
  // [10] *COLS = main::$0 -- _deref_pbuc1=vbuaa 
  sta COLS
  // [11] plus::a_normal_border = main::b_normal_border -- vbuz1=vbuc1 
  lda #b_normal_border
  sta.z plus.a_normal_border
  // [12] plus::a_normal_bg = main::b_normal_bg -- vbuz1=vbuc1 
  lda #b_normal_bg
  sta.z plus.a_normal_bg
  // [13] plus::a_error_border = main::b_error_border -- vbuz1=vbuc1 
  lda #b_error_border
  sta.z plus.a_error_border
  // [14] plus::a_error_bg = main::b_error_bg -- vbuz1=vbuc1 
  lda #b_error_bg
  sta.z plus.a_error_bg
  // [15] plus::b_normal_border = main::c_normal_border -- vbuz1=vbuc1 
  lda #c_normal_border
  sta.z plus.b_normal_border
  // [16] plus::b_normal_bg = main::c_normal_bg -- vbuz1=vbuc1 
  lda #c_normal_bg
  sta.z plus.b_normal_bg
  // [17] plus::b_error_border = main::c_error_border -- vbuz1=vbuc1 
  lda #c_error_border
  sta.z plus.b_error_border
  // [18] plus::b_error_bg = main::c_error_bg -- vbuz1=vbuc1 
  lda #c_error_bg
  sta.z plus.b_error_bg
  // [19] callexecute plus  -- call_vprc1 
  jsr plus
  // [20] main::$1 = plus::return -- vbuaa=vbuz1 
  lda.z plus.return
  // [21] *COLS = main::$1 -- _deref_pbuc1=vbuaa 
  sta COLS
  // main::@return
  // [22] return 
  rts
}

    // File Data Internal or Ignore

