  // Commodore 64 PRG executable file
.file [name="robozzle64-label-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// Simple binary multiplication implementation
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2

    // variables

    // code segment
.segment Code
  // mul8u
// Perform binary multiplication of two unsigned 8-bit chars into a 16-bit unsigned int
// __zp(2) unsigned int mul8u(__register(X) char a, char b)
mul8u: {

    // constants

    // variables

  .label res = 2
  .label mb = 4
  .label return = 2
    // [17] phi from mul8u to mul8u::@1 [phi:mul8u->mul8u::@1]
  // [17] phi mul8u::mb#2 = $28 [phi:mul8u->mul8u::@1#0] -- vwuz1=vwuc1 
  lda #<$28
  sta.z mb
  lda #>$28
  sta.z mb+1
  // [17] phi mul8u::res#2 = 0 [phi:mul8u->mul8u::@1#1] -- vwuz1=vwuc1 
  lda #<0
  sta.z res
  sta.z res+1
  // [17] phi mul8u::a#3 = mul8u::a#6 [phi:mul8u->mul8u::@1#2] -- register_copy 
  // mul8u::@1
__b1:
  // [18] if(mul8u::a#3!=0) goto mul8u::@2 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b2
  // mul8u::@return
  // [19] return 
  rts
  // mul8u::@2
__b2:
  // [20] mul8u::$1 = mul8u::a#3 & 1 -- vbuaa=vbuxx_band_vbuc1 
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
  // [24] mul8u::a#0 = mul8u::a#3 >> 1 -- vbuxx=vbuxx_ror_1 
  txa
  lsr
  tax
  // [25] mul8u::mb#1 = mul8u::mb#2 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z mb
  rol.z mb+1
  // [17] phi from mul8u::@3 to mul8u::@1 [phi:mul8u::@3->mul8u::@1]
  // [17] phi mul8u::mb#2 = mul8u::mb#1 [phi:mul8u::@3->mul8u::@1#0] -- register_copy 
  // [17] phi mul8u::res#2 = mul8u::res#6 [phi:mul8u::@3->mul8u::@1#1] -- register_copy 
  // [17] phi mul8u::a#3 = mul8u::a#0 [phi:mul8u::@3->mul8u::@1#2] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label z1 = 2
  .label z2 = 2
  .label screen = 6
  .label y = 8
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::screen#1 = (char *) 1024 [phi:main->main::@1#0] -- pwuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi main::y#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::screen#1 = main::screen#2 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi main::y#2 = main::y#1 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] mul8u::a#1 = main::y#2 -- vbuxx=vbuz1 
  ldx.z y
  // [3] call mul8u
  // [16] phi from main::@1 to mul8u [phi:main::@1->mul8u]
  // [16] phi mul8u::a#6 = mul8u::a#1 [phi:main::@1->mul8u#0] -- register_copy 
  jsr mul8u
  // [4] mul8u::return#2 = mul8u::res#2
  // main::@2
  // [5] main::z1#0 = mul8u::return#2
  // [6] *main::screen#1 = main::z1#0 -- _deref_pwuz1=vwuz2 
  ldy #0
  lda.z z1
  sta (screen),y
  iny
  lda.z z1+1
  sta (screen),y
  // [7] mul8u::a#2 = main::y#2 -- vbuxx=vbuz1 
  ldx.z y
  // [8] call mul8u
  // [16] phi from main::@2 to mul8u [phi:main::@2->mul8u]
  // [16] phi mul8u::a#6 = mul8u::a#2 [phi:main::@2->mul8u#0] -- register_copy 
  jsr mul8u
  // [9] mul8u::return#3 = mul8u::res#2
  // main::@3
  // [10] main::z2#0 = mul8u::return#3
  // [11] main::screen#1[SIZEOF_UNSIGNED_INT] = main::z2#0 -- pwuz1_derefidx_vbuc1=vwuz2 
  ldy #SIZEOF_UNSIGNED_INT
  lda.z z2
  sta (screen),y
  iny
  lda.z z2+1
  sta (screen),y
  // [12] main::screen#2 = main::screen#1 + SIZEOF_UNSIGNED_INT+SIZEOF_UNSIGNED_INT -- pwuz1=pwuz1_plus_vbuc1 
  lda #SIZEOF_UNSIGNED_INT+SIZEOF_UNSIGNED_INT
  clc
  adc.z screen
  sta.z screen
  bcc !+
  inc.z screen+1
!:
  // [13] main::y#1 = ++ main::y#2 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [14] if(main::y#1!=6) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #6
  cmp.z y
  bne __b1
  // main::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore

