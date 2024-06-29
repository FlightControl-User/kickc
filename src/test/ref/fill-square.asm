  // Commodore 64 PRG executable file
.file [name="fill-square.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Fill a square on the screen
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

    // variables

  .label line = 2
  .label main__0 = 2
  .label main__5 = 2
  .label main__6 = 4
  .label main__7 = 2
  .label y = 6
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::y#2 = 5 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #5
  sta.z y
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::y#2 = main::y#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$5 = (unsigned int)main::y#2 -- vwuz1=_word_vbuz2 
  lda.z y
  sta.z main__5
  lda #0
  sta.z main__5+1
  // [3] main::$6 = main::$5 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z main__5
  asl
  sta.z main__6
  lda.z main__5+1
  rol
  sta.z main__6+1
  asl.z main__6
  rol.z main__6+1
  // [4] main::$7 = main::$6 + main::$5 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z main__7
  adc.z main__6
  sta.z main__7
  lda.z main__7+1
  adc.z main__6+1
  sta.z main__7+1
  // [5] main::$0 = main::$7 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z main__0
  rol.z main__0+1
  asl.z main__0
  rol.z main__0+1
  asl.z main__0
  rol.z main__0+1
  // [6] main::line#0 = SCREEN + main::$0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z line
  clc
  adc #<SCREEN
  sta.z line
  lda.z line+1
  adc #>SCREEN
  sta.z line+1
  // [7] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [7] phi main::x#2 = 5 [phi:main::@1->main::@2#0] -- vbuyy=vbuc1 
  ldy #5
  // [7] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [7] phi main::x#2 = main::x#1 [phi:main::@2->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [8] main::$2 = main::x#2 + main::y#2 -- vbuaa=vbuyy_plus_vbuz1 
  tya
  clc
  adc.z y
  // [9] main::line#0[main::x#2] = main::$2 -- pbuz1_derefidx_vbuyy=vbuaa 
  sta (line),y
  // [10] main::x#1 = ++ main::x#2 -- vbuyy=_inc_vbuyy 
  iny
  // [11] if(main::x#1!=$10) goto main::@2 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$10
  bne __b2
  // main::@3
  // [12] main::y#1 = ++ main::y#2 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [13] if(main::y#1!=$10) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$10
  cmp.z y
  bne __b1
  // main::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore

