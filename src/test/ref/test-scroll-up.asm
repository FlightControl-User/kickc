  // Commodore 64 PRG executable file
.file [name="test-scroll-up.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests different ways of scrolling up the screen
  // Global constants and variables

    // constants
  .label screen = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call scrollup1
  // [7] phi from main to scrollup1 [phi:main->scrollup1]
  jsr scrollup1
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call scrollup2
  // [19] phi from main::@1 to scrollup2 [phi:main::@1->scrollup2]
  jsr scrollup2
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call scrollup3
  // [30] phi from main::@2 to scrollup3 [phi:main::@2->scrollup3]
  jsr scrollup3
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // scrollup1
// void scrollup1()
scrollup1: {

    // constants

    // variables

  .label line = 2
  .label scrollup1__6 = 4
  .label scrollup1__5 = 6
  .label scrollup1__4 = 4
    // [8] phi from scrollup1 to scrollup1::@1 [phi:scrollup1->scrollup1::@1]
  // [8] phi scrollup1::line#2 = 0 [phi:scrollup1->scrollup1::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z line
  sta.z line+1
  // scrollup1::@1
__b1:
  // [9] if(scrollup1::line#2<(unsigned int)$28*$18) goto scrollup1::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z line+1
  cmp #>$28*$18
  bcc __b4
  bne !+
  lda.z line
  cmp #<$28*$18
  bcc __b4
!:
  // scrollup1::@return
  // [10] return 
  rts
  // [11] phi from scrollup1::@1 to scrollup1::@2 [phi:scrollup1::@1->scrollup1::@2]
__b4:
  // [11] phi scrollup1::c#2 = 0 [phi:scrollup1::@1->scrollup1::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // scrollup1::@2
__b2:
  // [12] if(scrollup1::c#2<$28) goto scrollup1::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcc __b3
  // scrollup1::@4
  // [13] scrollup1::line#1 = scrollup1::line#2 + $28 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line
  sta.z line
  bcc !+
  inc.z line+1
!:
  // [8] phi from scrollup1::@4 to scrollup1::@1 [phi:scrollup1::@4->scrollup1::@1]
  // [8] phi scrollup1::line#2 = scrollup1::line#1 [phi:scrollup1::@4->scrollup1::@1#0] -- register_copy 
  jmp __b1
  // scrollup1::@3
__b3:
  // [14] scrollup1::$4 = scrollup1::line#2 + scrollup1::c#2 -- vwuz1=vwuz2_plus_vbuxx 
  txa
  clc
  adc.z line
  sta.z scrollup1__4
  lda #0
  adc.z line+1
  sta.z scrollup1__4+1
  // [15] scrollup1::$5 = screen+$28 + scrollup1::$4 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z scrollup1__4
  clc
  adc #<screen+$28
  sta.z scrollup1__5
  lda.z scrollup1__4+1
  adc #>screen+$28
  sta.z scrollup1__5+1
  // [16] scrollup1::$6 = screen + scrollup1::$4 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z scrollup1__6
  clc
  adc #<screen
  sta.z scrollup1__6
  lda.z scrollup1__6+1
  adc #>screen
  sta.z scrollup1__6+1
  // [17] *scrollup1::$6 = *scrollup1::$5 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (scrollup1__5),y
  sta (scrollup1__6),y
  // [18] scrollup1::c#1 = ++ scrollup1::c#2 -- vbuxx=_inc_vbuxx 
  inx
  // [11] phi from scrollup1::@3 to scrollup1::@2 [phi:scrollup1::@3->scrollup1::@2]
  // [11] phi scrollup1::c#2 = scrollup1::c#1 [phi:scrollup1::@3->scrollup1::@2#0] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // scrollup2
// void scrollup2()
scrollup2: {

    // constants

    // variables

  .label l = 8
  .label line2 = 2
  .label line1 = 9
    // [20] phi from scrollup2 to scrollup2::@1 [phi:scrollup2->scrollup2::@1]
  // [20] phi scrollup2::l#4 = 0 [phi:scrollup2->scrollup2::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z l
  // [20] phi scrollup2::line1#3 = screen [phi:scrollup2->scrollup2::@1#1] -- pbuz1=pbuc1 
  lda #<screen
  sta.z line1
  lda #>screen
  sta.z line1+1
  // [20] phi scrollup2::line2#3 = screen+$28 [phi:scrollup2->scrollup2::@1#2] -- pbuz1=pbuc1 
  lda #<screen+$28
  sta.z line2
  lda #>screen+$28
  sta.z line2+1
  // [20] phi from scrollup2::@3 to scrollup2::@1 [phi:scrollup2::@3->scrollup2::@1]
  // [20] phi scrollup2::l#4 = scrollup2::l#1 [phi:scrollup2::@3->scrollup2::@1#0] -- register_copy 
  // [20] phi scrollup2::line1#3 = scrollup2::line1#1 [phi:scrollup2::@3->scrollup2::@1#1] -- register_copy 
  // [20] phi scrollup2::line2#3 = scrollup2::line2#1 [phi:scrollup2::@3->scrollup2::@1#2] -- register_copy 
  // scrollup2::@1
__b1:
  // [21] phi from scrollup2::@1 to scrollup2::@2 [phi:scrollup2::@1->scrollup2::@2]
  // [21] phi scrollup2::c#2 = 0 [phi:scrollup2::@1->scrollup2::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [21] phi scrollup2::line1#2 = scrollup2::line1#3 [phi:scrollup2::@1->scrollup2::@2#1] -- register_copy 
  // [21] phi scrollup2::line2#2 = scrollup2::line2#3 [phi:scrollup2::@1->scrollup2::@2#2] -- register_copy 
  // [21] phi from scrollup2::@2 to scrollup2::@2 [phi:scrollup2::@2->scrollup2::@2]
  // [21] phi scrollup2::c#2 = scrollup2::c#1 [phi:scrollup2::@2->scrollup2::@2#0] -- register_copy 
  // [21] phi scrollup2::line1#2 = scrollup2::line1#1 [phi:scrollup2::@2->scrollup2::@2#1] -- register_copy 
  // [21] phi scrollup2::line2#2 = scrollup2::line2#1 [phi:scrollup2::@2->scrollup2::@2#2] -- register_copy 
  // scrollup2::@2
__b2:
  // [22] *scrollup2::line1#2 = *scrollup2::line2#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (line2),y
  sta (line1),y
  // [23] scrollup2::line1#1 = ++ scrollup2::line1#2 -- pbuz1=_inc_pbuz1 
  inc.z line1
  bne !+
  inc.z line1+1
!:
  // [24] scrollup2::line2#1 = ++ scrollup2::line2#2 -- pbuz1=_inc_pbuz1 
  inc.z line2
  bne !+
  inc.z line2+1
!:
  // [25] scrollup2::c#1 = ++ scrollup2::c#2 -- vbuxx=_inc_vbuxx 
  inx
  // [26] if(scrollup2::c#1!=$28) goto scrollup2::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28
  bne __b2
  // scrollup2::@3
  // [27] scrollup2::l#1 = ++ scrollup2::l#4 -- vbuz1=_inc_vbuz1 
  inc.z l
  // [28] if(scrollup2::l#1!=$18) goto scrollup2::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$18
  cmp.z l
  bne __b1
  // scrollup2::@return
  // [29] return 
  rts
}

    // code segment
.segment Code
  // scrollup3
// void scrollup3()
scrollup3: {

    // constants

    // variables

  .label scrollup3__3 = 6
  .label scrollup3__4 = 2
  .label l2 = 4
  .label line = 9
    // [31] phi from scrollup3 to scrollup3::@1 [phi:scrollup3->scrollup3::@1]
  // [31] phi scrollup3::line#2 = 0 [phi:scrollup3->scrollup3::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z line
  sta.z line+1
  // scrollup3::@1
__b1:
  // [32] if(scrollup3::line#2<(unsigned int)$28*$18) goto scrollup3::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z line+1
  cmp #>$28*$18
  bcc __b2
  bne !+
  lda.z line
  cmp #<$28*$18
  bcc __b2
!:
  // scrollup3::@return
  // [33] return 
  rts
  // scrollup3::@2
__b2:
  // [34] scrollup3::l2#4 = scrollup3::line#2 -- vwuz1=vwuz2 
  lda.z line
  sta.z l2
  lda.z line+1
  sta.z l2+1
  // [35] phi from scrollup3::@2 to scrollup3::@3 [phi:scrollup3::@2->scrollup3::@3]
  // [35] phi scrollup3::l2#2 = scrollup3::l2#4 [phi:scrollup3::@2->scrollup3::@3#0] -- register_copy 
  // [35] phi scrollup3::c#2 = 0 [phi:scrollup3::@2->scrollup3::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // scrollup3::@3
__b3:
  // [36] if(scrollup3::c#2<$28) goto scrollup3::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcc __b4
  // scrollup3::@5
  // [37] scrollup3::line#1 = scrollup3::line#2 + $28 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line
  sta.z line
  bcc !+
  inc.z line+1
!:
  // [31] phi from scrollup3::@5 to scrollup3::@1 [phi:scrollup3::@5->scrollup3::@1]
  // [31] phi scrollup3::line#2 = scrollup3::line#1 [phi:scrollup3::@5->scrollup3::@1#0] -- register_copy 
  jmp __b1
  // scrollup3::@4
__b4:
  // [38] scrollup3::$3 = screen+$28 + scrollup3::l2#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z l2
  clc
  adc #<screen+$28
  sta.z scrollup3__3
  lda.z l2+1
  adc #>screen+$28
  sta.z scrollup3__3+1
  // [39] scrollup3::$4 = screen + scrollup3::l2#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z l2
  clc
  adc #<screen
  sta.z scrollup3__4
  lda.z l2+1
  adc #>screen
  sta.z scrollup3__4+1
  // [40] *scrollup3::$4 = *scrollup3::$3 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (scrollup3__3),y
  sta (scrollup3__4),y
  // [41] scrollup3::l2#1 = ++ scrollup3::l2#2 -- vwuz1=_inc_vwuz1 
  inc.z l2
  bne !+
  inc.z l2+1
!:
  // [42] scrollup3::c#1 = ++ scrollup3::c#2 -- vbuxx=_inc_vbuxx 
  inx
  // [35] phi from scrollup3::@4 to scrollup3::@3 [phi:scrollup3::@4->scrollup3::@3]
  // [35] phi scrollup3::l2#2 = scrollup3::l2#1 [phi:scrollup3::@4->scrollup3::@3#0] -- register_copy 
  // [35] phi scrollup3::c#2 = scrollup3::c#1 [phi:scrollup3::@4->scrollup3::@3#1] -- register_copy 
  jmp __b3
}

    // File Data Internal or Ignore

