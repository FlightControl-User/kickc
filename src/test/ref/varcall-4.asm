  // Commodore 64 PRG executable file
.file [name="varcall-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test __varcall calling convention
// Struct parameter
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_COLS_BG = 1
  .label OFFSET_STRUCT_COLS_FG = 2
  .label SIZEOF_STRUCT_COLS = 3
  .label COLS = $d020

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [3] fg_sum::a_border = *((char *)&a) -- vbuz1=_deref_pbuc1 
  lda a
  sta.z fg_sum.a_border
  // [4] fg_sum::a_bg = *((char *)&a+OFFSET_STRUCT_COLS_BG) -- vbuz1=_deref_pbuc1 
  lda a+OFFSET_STRUCT_COLS_BG
  sta.z fg_sum.a_bg
  // [5] fg_sum::a_fg = *((char *)&a+OFFSET_STRUCT_COLS_FG) -- vbuz1=_deref_pbuc1 
  lda a+OFFSET_STRUCT_COLS_FG
  sta.z fg_sum.a_fg
  // [6] fg_sum::b_border = *((char *)&b) -- vbuz1=_deref_pbuc1 
  lda b
  sta.z fg_sum.b_border
  // [7] fg_sum::b_bg = *((char *)&b+OFFSET_STRUCT_COLS_BG) -- vbuz1=_deref_pbuc1 
  lda b+OFFSET_STRUCT_COLS_BG
  sta.z fg_sum.b_bg
  // [8] fg_sum::b_fg = *((char *)&b+OFFSET_STRUCT_COLS_FG) -- vbuz1=_deref_pbuc1 
  lda b+OFFSET_STRUCT_COLS_FG
  sta.z fg_sum.b_fg
  // [9] callexecute fg_sum  -- call_vprc1 
  jsr fg_sum
  // [10] main::sum1#0 = fg_sum::return -- vbuaa=vbuz1 
  lda.z fg_sum.return
  // [11] *COLS = main::sum1#0 -- _deref_pbuc1=vbuaa 
  sta COLS
  // [12] *(&d) = memcpy(*(&b), struct Cols, SIZEOF_STRUCT_COLS) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_COLS
!:
  lda b-1,y
  sta d-1,y
  dey
  bne !-
  // [13] fg_sum::a_border = *((char *)&c) -- vbuz1=_deref_pbuc1 
  lda c
  sta.z fg_sum.a_border
  // [14] fg_sum::a_bg = *((char *)&c+OFFSET_STRUCT_COLS_BG) -- vbuz1=_deref_pbuc1 
  lda c+OFFSET_STRUCT_COLS_BG
  sta.z fg_sum.a_bg
  // [15] fg_sum::a_fg = *((char *)&c+OFFSET_STRUCT_COLS_FG) -- vbuz1=_deref_pbuc1 
  lda c+OFFSET_STRUCT_COLS_FG
  sta.z fg_sum.a_fg
  // [16] fg_sum::b_border = *((char *)&d) -- vbuz1=_deref_pbuc1 
  lda d
  sta.z fg_sum.b_border
  // [17] fg_sum::b_bg = *((char *)&d+OFFSET_STRUCT_COLS_BG) -- vbuz1=_deref_pbuc1 
  lda d+OFFSET_STRUCT_COLS_BG
  sta.z fg_sum.b_bg
  // [18] fg_sum::b_fg = *((char *)&d+OFFSET_STRUCT_COLS_FG) -- vbuz1=_deref_pbuc1 
  lda d+OFFSET_STRUCT_COLS_FG
  sta.z fg_sum.b_fg
  // [19] callexecute fg_sum  -- call_vprc1 
  jsr fg_sum
  // [20] main::sum2#0 = fg_sum::return -- vbuaa=vbuz1 
  lda.z fg_sum.return
  // [21] *COLS = main::sum2#0 -- _deref_pbuc1=vbuaa 
  sta COLS
  // main::@return
  // [22] return 
  rts
}

    // code segment
.segment Code
  // fg_sum
// __zp(7) char fg_sum(__zp(2) char a_border, __zp(3) char a_bg, __zp(8) char a_fg, __zp(4) char b_border, __zp(5) char b_bg, __zp(6) char b_fg)
fg_sum: {

    // constants

    // variables

  .label a_fg = 2
  .label b_fg = 3
  .label a_border = 4
  .label b_border = 5
  .label return = 6
  .label a_bg = 7
  .label b_bg = 8
    // [0] fg_sum::$0 = fg_sum::a_fg + fg_sum::b_fg -- vbuaa=vbuz1_plus_vbuz2 
  lda.z a_fg
  clc
  adc.z b_fg
  // [1] fg_sum::return = fg_sum::$0 -- vbuz1=vbuaa 
  sta.z return
  // fg_sum::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  a: .byte 1, 2, 3
.segment Data
  b: .byte 3, 4, 6
.segment Data
  c: .byte 5, 6, 7
.segment Data
  d: .fill SIZEOF_STRUCT_COLS, 0

