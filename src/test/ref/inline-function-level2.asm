  // Commodore 64 PRG executable file
.file [name="inline-function-level2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Inline functions in two levels
  // Global constants and variables

    // constants

    // variables

  .label cur_line = 2
  .label cur_line_1 = 4
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const line1_xpos = 2
  .const line1_xadd = $40
  .const line1_ysize = $a
  .const line1_ch = '*'
  .const line2_xpos = 4
  .const line2_xadd = $80
  .const line2_ysize = $f
  .const line2_ch = '.'

    // variables

  .label sc = 6
  .label line1_pos = 8
  .label line2_pos = $a
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::sc#2 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z sc
  lda #>$400
  sta.z sc+1
  // main::@1
__b1:
  // [2] if(main::sc#2<$400+$3e8) goto main::@2 -- pbuz1_lt_vwuc1_then_la1 
  lda.z sc+1
  cmp #>$400+$3e8
  bcc __b2
  bne !+
  lda.z sc
  cmp #<$400+$3e8
  bcc __b2
!:
  // [3] phi from main::@1 to main::line1 [phi:main::@1->main::line1]
  // main::line1
  // [4] phi from main::line1 to main::line1_@1 [phi:main::line1->main::line1_@1]
  // [4] phi cur_line#15 = (char *) 1024 [phi:main::line1->main::line1_@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z cur_line
  lda #>$400
  sta.z cur_line+1
  // [4] phi main::line1_pos#2 = main::line1_xpos#0*$100 [phi:main::line1->main::line1_@1#1] -- vwuz1=vwuc1 
  lda #<line1_xpos*$100
  sta.z line1_pos
  lda #>line1_xpos*$100
  sta.z line1_pos+1
  // [4] phi main::line1_i#2 = 0 [phi:main::line1->main::line1_@1#2] -- vbuxx=vbuc1 
  ldx #0
  // main::line1_@1
line1___b1:
  // [5] if(main::line1_i#2<main::line1_ysize#0) goto main::line1_@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #line1_ysize
  bcc line1___b2
  // [6] phi from main::line1_@1 to main::line2 [phi:main::line1_@1->main::line2]
  // main::line2
  // [7] phi from main::line2 to main::line2_@1 [phi:main::line2->main::line2_@1]
  // [7] phi cur_line#10 = (char *) 1024 [phi:main::line2->main::line2_@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z cur_line_1
  lda #>$400
  sta.z cur_line_1+1
  // [7] phi main::line2_pos#2 = main::line2_xpos#0*$100 [phi:main::line2->main::line2_@1#1] -- vwuz1=vwuc1 
  lda #<line2_xpos*$100
  sta.z line2_pos
  lda #>line2_xpos*$100
  sta.z line2_pos+1
  // [7] phi main::line2_i#2 = 0 [phi:main::line2->main::line2_@1#2] -- vbuxx=vbuc1 
  ldx #0
  // main::line2_@1
line2___b1:
  // [8] if(main::line2_i#2<main::line2_ysize#0) goto main::line2_@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #line2_ysize
  bcc line2___b2
  // main::@return
  // [9] return 
  rts
  // main::line2_@2
line2___b2:
  // [10] main::plot2_xpos#0 = byte1  main::line2_pos#2 -- vbuyy=_byte1_vwuz1 
  ldy.z line2_pos+1
  // main::plot2
  // [11] cur_line#10[main::plot2_xpos#0] = main::line2_ch#0 -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #line2_ch
  sta (cur_line_1),y
  // main::@4
  // [12] main::line2_pos#1 = main::line2_pos#2 + main::line2_xadd#0 -- vwuz1=vwuz1_plus_vbuc1 
  lda #line2_xadd
  clc
  adc.z line2_pos
  sta.z line2_pos
  bcc !+
  inc.z line2_pos+1
!:
  // [13] cur_line#3 = cur_line#10 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z cur_line_1
  sta.z cur_line_1
  bcc !+
  inc.z cur_line_1+1
!:
  // [14] main::line2_i#1 = ++ main::line2_i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] phi from main::@4 to main::line2_@1 [phi:main::@4->main::line2_@1]
  // [7] phi cur_line#10 = cur_line#3 [phi:main::@4->main::line2_@1#0] -- register_copy 
  // [7] phi main::line2_pos#2 = main::line2_pos#1 [phi:main::@4->main::line2_@1#1] -- register_copy 
  // [7] phi main::line2_i#2 = main::line2_i#1 [phi:main::@4->main::line2_@1#2] -- register_copy 
  jmp line2___b1
  // main::line1_@2
line1___b2:
  // [15] main::plot1_xpos#0 = byte1  main::line1_pos#2 -- vbuaa=_byte1_vwuz1 
  lda.z line1_pos+1
  // main::plot1
  // [16] cur_line#15[main::plot1_xpos#0] = main::line1_ch#0 -- pbuz1_derefidx_vbuaa=vbuc1 
  tay
  lda #line1_ch
  sta (cur_line),y
  // main::@3
  // [17] main::line1_pos#1 = main::line1_pos#2 + main::line1_xadd#0 -- vwuz1=vwuz1_plus_vbuc1 
  lda #line1_xadd
  clc
  adc.z line1_pos
  sta.z line1_pos
  bcc !+
  inc.z line1_pos+1
!:
  // [18] cur_line#1 = cur_line#15 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z cur_line
  sta.z cur_line
  bcc !+
  inc.z cur_line+1
!:
  // [19] main::line1_i#1 = ++ main::line1_i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] phi from main::@3 to main::line1_@1 [phi:main::@3->main::line1_@1]
  // [4] phi cur_line#15 = cur_line#1 [phi:main::@3->main::line1_@1#0] -- register_copy 
  // [4] phi main::line1_pos#2 = main::line1_pos#1 [phi:main::@3->main::line1_@1#1] -- register_copy 
  // [4] phi main::line1_i#2 = main::line1_i#1 [phi:main::@3->main::line1_@1#2] -- register_copy 
  jmp line1___b1
  // main::@2
__b2:
  // [20] *main::sc#2 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (sc),y
  // [21] main::sc#1 = ++ main::sc#2 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::sc#2 = main::sc#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

