  // Commodore 64 PRG executable file
.file [name="loophead-problem-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Program where loop-head optimization produces wrong return value
// Reported by Richard-William Loerakker
  // Global constants and variables

    // constants
  /// $D020 Border Color
  .label BORDER_COLOR = $d020
  /// $D021 Background Color 0
  .label BG_COLOR = $d021

    // variables

    // code segment
.segment Code
  // mul16u
// Perform binary multiplication of two unsigned 16-bit unsigned ints into a 32-bit unsigned long
// __zp(2) unsigned long mul16u(__zp($a) unsigned int a, unsigned int b)
mul16u: {

    // constants
  .const b = $7b

    // variables

  .label a = 2
  .label mb = 4
  .label res = 8
  .label return = 8
    // [11] phi from mul16u to mul16u::@1 [phi:mul16u->mul16u::@1]
  // [11] phi mul16u::mb#2 = (unsigned long)mul16u::b#0 [phi:mul16u->mul16u::@1#0] -- vduz1=vduc1 
  lda #<b
  sta.z mb
  lda #>b
  sta.z mb+1
  lda #<b>>$10
  sta.z mb+2
  lda #>b>>$10
  sta.z mb+3
  // [11] phi mul16u::res#2 = 0 [phi:mul16u->mul16u::@1#1] -- vduz1=vduc1 
  lda #<0
  sta.z res
  sta.z res+1
  lda #<0>>$10
  sta.z res+2
  lda #>0>>$10
  sta.z res+3
  // [11] phi mul16u::a#2 = 4 [phi:mul16u->mul16u::@1#2] -- vwuz1=vbuc1 
  lda #<4
  sta.z a
  lda #>4
  sta.z a+1
  // mul16u::@1
__b1:
  // [12] if(mul16u::a#2!=0) goto mul16u::@2 -- vwuz1_neq_0_then_la1 
  lda.z a
  ora.z a+1
  bne __b2
  // mul16u::@return
  // [13] return 
  rts
  // mul16u::@2
__b2:
  // [14] mul16u::$1 = mul16u::a#2 & 1 -- vbuaa=vwuz1_band_vbuc1 
  lda #1
  and.z a
  // [15] if(mul16u::$1==0) goto mul16u::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b3
  // mul16u::@4
  // [16] mul16u::res#1 = mul16u::res#2 + mul16u::mb#2 -- vduz1=vduz1_plus_vduz2 
  clc
  lda.z res
  adc.z mb
  sta.z res
  lda.z res+1
  adc.z mb+1
  sta.z res+1
  lda.z res+2
  adc.z mb+2
  sta.z res+2
  lda.z res+3
  adc.z mb+3
  sta.z res+3
  // [17] phi from mul16u::@2 mul16u::@4 to mul16u::@3 [phi:mul16u::@2/mul16u::@4->mul16u::@3]
  // [17] phi mul16u::res#6 = mul16u::res#2 [phi:mul16u::@2/mul16u::@4->mul16u::@3#0] -- register_copy 
  // mul16u::@3
__b3:
  // [18] mul16u::a#0 = mul16u::a#2 >> 1 -- vwuz1=vwuz1_ror_1 
  lsr.z a+1
  ror.z a
  // [19] mul16u::mb#1 = mul16u::mb#2 << 1 -- vduz1=vduz1_rol_1 
  asl.z mb
  rol.z mb+1
  rol.z mb+2
  rol.z mb+3
  // [11] phi from mul16u::@3 to mul16u::@1 [phi:mul16u::@3->mul16u::@1]
  // [11] phi mul16u::mb#2 = mul16u::mb#1 [phi:mul16u::@3->mul16u::@1#0] -- register_copy 
  // [11] phi mul16u::res#2 = mul16u::res#6 [phi:mul16u::@3->mul16u::@1#1] -- register_copy 
  // [11] phi mul16u::a#2 = mul16u::a#0 [phi:mul16u::@3->mul16u::@1#2] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label kaputt = 2
  .label result = 8
    // [1] call mul16u
  // [10] phi from main to mul16u [phi:main->mul16u]
  jsr mul16u
  // [2] mul16u::return#2 = mul16u::res#2
  // main::@1
  // [3] main::result#0 = mul16u::return#2
  // [4] main::kaputt#0 = word0  main::result#0 -- vwuz1=_word0_vduz2 
  lda.z result
  sta.z kaputt
  lda.z result+1
  sta.z kaputt+1
  // [5] main::$2 = byte0  main::kaputt#0 -- vbuaa=_byte0_vwuz1 
  lda.z kaputt
  // [6] *BORDER_COLOR = main::$2 -- _deref_pbuc1=vbuaa 
  sta BORDER_COLOR
  // [7] main::$3 = byte1  main::kaputt#0 -- vbuaa=_byte1_vwuz1 
  lda.z kaputt+1
  // [8] *BG_COLOR = main::$3 -- _deref_pbuc1=vbuaa 
  sta BG_COLOR
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore

