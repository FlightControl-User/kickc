  // Commodore 64 PRG executable file
.file [name="test-word-size-arrays.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

  .label line = 2
  .label main__4 = 4
  .label main__6 = 6
  .label main__7 = 8
  .label main__8 = 4
  .label main__9 = 6
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::line#10 = 0 [phi:main->main::@1#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z line
  sta.z line+1
  // main::@1
__b1:
  // [2] if(main::line#10<(unsigned int)$28*$18) goto main::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z line+1
  cmp #>$28*$18
  bcc __b4
  bne !+
  lda.z line
  cmp #<$28*$18
  bcc __b4
!:
  // [3] phi from main::@1 to main::@5 [phi:main::@1->main::@5]
  // [3] phi main::c1#2 = 0 [phi:main::@1->main::@5#0] -- vbuxx=vbuc1 
  ldx #0
// Cleare the bottom line
  // main::@5
__b5:
  // [4] if(main::c1#2<$28) goto main::@6 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcc __b6
  // main::@return
  // [5] return 
  rts
  // main::@6
__b6:
  // [6] main::$6 = main::line#10 + main::c1#2 -- vwuz1=vwuz2_plus_vbuxx 
  txa
  clc
  adc.z line
  sta.z main__6
  lda #0
  adc.z line+1
  sta.z main__6+1
  // [7] main::$9 = main::screen + main::$6 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z main__9
  clc
  adc #<screen
  sta.z main__9
  lda.z main__9+1
  adc #>screen
  sta.z main__9+1
  // [8] *main::$9 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (main__9),y
  // [9] main::c1#1 = ++ main::c1#2 -- vbuxx=_inc_vbuxx 
  inx
  // [3] phi from main::@6 to main::@5 [phi:main::@6->main::@5]
  // [3] phi main::c1#2 = main::c1#1 [phi:main::@6->main::@5#0] -- register_copy 
  jmp __b5
  // [10] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
__b4:
  // [10] phi main::c#2 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@2
__b2:
  // [11] if(main::c#2<$28) goto main::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcc __b3
  // main::@4
  // [12] main::line#2 = main::line#10 + $28 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line
  sta.z line
  bcc !+
  inc.z line+1
!:
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::line#10 = main::line#2 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b1
  // main::@3
__b3:
  // [13] main::$4 = main::line#10 + main::c#2 -- vwuz1=vwuz2_plus_vbuxx 
  txa
  clc
  adc.z line
  sta.z main__4
  lda #0
  adc.z line+1
  sta.z main__4+1
  // [14] main::$7 = main::screen+$28 + main::$4 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z main__4
  clc
  adc #<screen+$28
  sta.z main__7
  lda.z main__4+1
  adc #>screen+$28
  sta.z main__7+1
  // [15] main::$8 = main::screen + main::$4 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z main__8
  clc
  adc #<screen
  sta.z main__8
  lda.z main__8+1
  adc #>screen
  sta.z main__8+1
  // [16] *main::$8 = *main::$7 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (main__7),y
  sta (main__8),y
  // [17] main::c#1 = ++ main::c#2 -- vbuxx=_inc_vbuxx 
  inx
  // [10] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [10] phi main::c#2 = main::c#1 [phi:main::@3->main::@2#0] -- register_copy 
  jmp __b2
}

    // File Data Internal or Ignore

