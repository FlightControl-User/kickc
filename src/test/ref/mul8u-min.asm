  // Commodore 64 PRG executable file
.file [name="mul8u-min.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal test of mul8u
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // mul8u
// Perform binary multiplication of two unsigned 8-bit chars into a 16-bit unsigned int
// __zp(2) unsigned int mul8u(__register(X) char a, __register(A) char b)
mul8u: {

    // constants

    // variables

  .label mb = 2
  .label res = 4
  .label return = 4
    // [16] mul8u::mb#0 = (unsigned int)mul8u::b#0 -- vwuz1=_word_vbuaa 
  sta.z mb
  lda #0
  sta.z mb+1
  // [17] phi from mul8u to mul8u::@1 [phi:mul8u->mul8u::@1]
  // [17] phi mul8u::mb#2 = mul8u::mb#0 [phi:mul8u->mul8u::@1#0] -- register_copy 
  // [17] phi mul8u::res#2 = 0 [phi:mul8u->mul8u::@1#1] -- vwuz1=vwuc1 
  sta.z res
  sta.z res+1
  // [17] phi mul8u::a#2 = mul8u::a#1 [phi:mul8u->mul8u::@1#2] -- register_copy 
  // mul8u::@1
__b1:
  // [18] if(mul8u::a#2!=0) goto mul8u::@2 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b2
  // mul8u::@return
  // [19] return 
  rts
  // mul8u::@2
__b2:
  // [20] mul8u::$1 = mul8u::a#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [21] if(mul8u::$1==0) goto mul8u::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b3
  // mul8u::@4
  // [22] mul8u::res#1 = mul8u::res#2 + mul8u::mb#2 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z res
  adc.z mb
  sta.z res
  lda.z res+1
  adc.z mb+1
  sta.z res+1
  // [23] phi from mul8u::@2 mul8u::@4 to mul8u::@3 [phi:mul8u::@2/mul8u::@4->mul8u::@3]
  // [23] phi mul8u::res#6 = mul8u::res#2 [phi:mul8u::@2/mul8u::@4->mul8u::@3#0] -- register_copy 
  // mul8u::@3
__b3:
  // [24] mul8u::a#0 = mul8u::a#2 >> 1 -- vbuxx=vbuxx_ror_1 
  txa
  lsr
  tax
  // [25] mul8u::mb#1 = mul8u::mb#2 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z mb
  rol.z mb+1
  // [17] phi from mul8u::@3 to mul8u::@1 [phi:mul8u::@3->mul8u::@1]
  // [17] phi mul8u::mb#2 = mul8u::mb#1 [phi:mul8u::@3->mul8u::@1#0] -- register_copy 
  // [17] phi mul8u::res#2 = mul8u::res#6 [phi:mul8u::@3->mul8u::@1#1] -- register_copy 
  // [17] phi mul8u::a#2 = mul8u::a#0 [phi:mul8u::@3->mul8u::@1#2] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

  .label a = 6
  .label i = 7
  .label main__0 = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#4 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [1] phi main::a#4 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  sta.z a
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#4 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi main::a#4 = main::a#1 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::i#2 = main::i#4 [phi:main::@1->main::@2#0] -- register_copy 
  // [2] phi main::b#2 = 0 [phi:main::@1->main::@2#1] -- vbuyy=vbuc1 
  ldy #0
  // [2] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [2] phi main::i#2 = main::i#1 [phi:main::@4->main::@2#0] -- register_copy 
  // [2] phi main::b#2 = main::b#1 [phi:main::@4->main::@2#1] -- register_copy 
  // main::@2
__b2:
  // [3] mul8u::a#1 = main::a#4 -- vbuxx=vbuz1 
  ldx.z a
  // [4] mul8u::b#0 = main::b#2 -- vbuaa=vbuyy 
  tya
  // [5] call mul8u
  jsr mul8u
  // [6] mul8u::return#2 = mul8u::res#2
  // main::@4
  // [7] main::$0 = mul8u::return#2
  // [8] main::$3 = main::i#2 << 1 -- vbuxx=vbuz1_rol_1 
  lda.z i
  asl
  tax
  // [9] main::screen[main::$3] = main::$0 -- pwuc1_derefidx_vbuxx=vwuz1 
  lda.z main__0
  sta screen,x
  lda.z main__0+1
  sta screen+1,x
  // [10] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [11] main::b#1 = ++ main::b#2 -- vbuyy=_inc_vbuyy 
  iny
  // [12] if(main::b#1!=6) goto main::@2 -- vbuyy_neq_vbuc1_then_la1 
  cpy #6
  bne __b2
  // main::@3
  // [13] main::a#1 = ++ main::a#4 -- vbuz1=_inc_vbuz1 
  inc.z a
  // [14] if(main::a#1!=6) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #6
  cmp.z a
  bne __b1
  // main::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore

