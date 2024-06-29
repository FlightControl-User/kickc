  // Commodore 64 PRG executable file
.file [name="hex2dec.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Testing hex to decimal conversion
  // Global constants and variables

    // constants
  .label control = $d011
  .label raster = $d012
  .label BORDER_COLOR = $d020

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__1 = 7
  .label time_start = 6
    // asm { sei  }
  sei
  // [1] call cls
  // [31] phi from main to cls [phi:main->cls]
  jsr cls
  // main::@1
__b1:
  // [2] main::$1 = *control & $80 -- vbuz1=_deref_pbuc1_band_vbuc2 
  lda #$80
  and control
  sta.z main__1
  // [3] main::$2 = *raster >> 1 -- vbuaa=_deref_pbuc1_ror_1 
  lda raster
  lsr
  // [4] main::rst#0 = main::$1 | main::$2 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z main__1
  // [5] if(main::rst#0!=$30) goto main::@1 -- vbuaa_neq_vbuc1_then_la1 
  cmp #$30
  bne __b1
  // main::@2
  // [6] *BORDER_COLOR = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta BORDER_COLOR
  // [7] main::time_start#0 = *raster -- vbuz1=_deref_pbuc1 
  lda raster
  sta.z time_start
  // [8] utoa16w::dst = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z utoa16w.dst
  lda #>$400
  sta.z utoa16w.dst+1
  // [9] call utoa16w
  // [37] phi from main::@2 to utoa16w [phi:main::@2->utoa16w]
  // [37] phi utoa16w::value#5 = 0 [phi:main::@2->utoa16w#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z utoa16w.value
  sta.z utoa16w.value+1
  jsr utoa16w
  // main::@5
  // [10] *BORDER_COLOR = ++ *BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // [11] utoa16w::dst = (char *) 1024+$28 -- pbuz1=pbuc1 
  lda #<$400+$28
  sta.z utoa16w.dst
  lda #>$400+$28
  sta.z utoa16w.dst+1
  // [12] call utoa16w
  // [37] phi from main::@5 to utoa16w [phi:main::@5->utoa16w]
  // [37] phi utoa16w::value#5 = $4d2 [phi:main::@5->utoa16w#0] -- vwuz1=vwuc1 
  lda #<$4d2
  sta.z utoa16w.value
  lda #>$4d2
  sta.z utoa16w.value+1
  jsr utoa16w
  // main::@6
  // [13] *BORDER_COLOR = ++ *BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // [14] utoa16w::dst = (char *) 1024+$28+$28 -- pbuz1=pbuc1 
  lda #<$400+$28+$28
  sta.z utoa16w.dst
  lda #>$400+$28+$28
  sta.z utoa16w.dst+1
  // [15] call utoa16w
  // [37] phi from main::@6 to utoa16w [phi:main::@6->utoa16w]
  // [37] phi utoa16w::value#5 = $162e [phi:main::@6->utoa16w#0] -- vwuz1=vwuc1 
  lda #<$162e
  sta.z utoa16w.value
  lda #>$162e
  sta.z utoa16w.value+1
  jsr utoa16w
  // main::@7
  // [16] *BORDER_COLOR = ++ *BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // [17] utoa16w::dst = (char *) 1024+$28+$28+$28 -- pbuz1=pbuc1 
  lda #<$400+$28+$28+$28
  sta.z utoa16w.dst
  lda #>$400+$28+$28+$28
  sta.z utoa16w.dst+1
  // [18] call utoa16w
  // [37] phi from main::@7 to utoa16w [phi:main::@7->utoa16w]
  // [37] phi utoa16w::value#5 = $270f [phi:main::@7->utoa16w#0] -- vwuz1=vwuc1 
  lda #<$270f
  sta.z utoa16w.value
  lda #>$270f
  sta.z utoa16w.value+1
  jsr utoa16w
  // main::@8
  // [19] *BORDER_COLOR = ++ *BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // [20] utoa16w::dst = (char *) 1024+$28+$28+$28+$28 -- pbuz1=pbuc1 
  lda #<$400+$28+$28+$28+$28
  sta.z utoa16w.dst
  lda #>$400+$28+$28+$28+$28
  sta.z utoa16w.dst+1
  // [21] call utoa16w
  // [37] phi from main::@8 to utoa16w [phi:main::@8->utoa16w]
  // [37] phi utoa16w::value#5 = $e608 [phi:main::@8->utoa16w#0] -- vwuz1=vwuc1 
  lda #<$e608
  sta.z utoa16w.value
  lda #>$e608
  sta.z utoa16w.value+1
  jsr utoa16w
  // main::@9
  // [22] main::time_end#0 = *raster -- vbuxx=_deref_pbuc1 
  ldx raster
  // [23] *BORDER_COLOR = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta BORDER_COLOR
  // [24] main::time#0 = main::time_end#0 - main::time_start#0 -- vbuaa=vbuxx_minus_vbuz1 
  txa
  sec
  sbc.z time_start
  // [25] utoa10w::value#0 = (unsigned int)main::time#0 -- vwuz1=_word_vbuaa 
  sta.z utoa10w.value
  lda #0
  sta.z utoa10w.value+1
  // [26] call utoa10w
  // [58] phi from main::@9 to utoa10w [phi:main::@9->utoa10w]
  jsr utoa10w
  // [27] phi from main::@9 to main::@3 [phi:main::@9->main::@3]
  // [27] phi main::i#2 = 0 [phi:main::@9->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [28] if(main::msg[main::i#2]!=0) goto main::@4 -- pbuc1_derefidx_vbuxx_neq_0_then_la1 
  lda msg,x
  cmp #0
  bne __b4
  jmp __b1
  // main::@4
__b4:
  // [29] ((char *) 1024+$28+$28+$28+$28+$50+3)[main::i#2] = main::msg[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda msg,x
  sta $400+$28+$28+$28+$28+$50+3,x
  // [30] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [27] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [27] phi main::i#2 = main::i#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
.segment Data
  msg: .text "raster lines"
  .byte 0
}

    // code segment
.segment Code
  // cls
// void cls()
cls: {

    // constants
  .label screen = $400

    // variables

  .label sc = 2
    // [32] phi from cls to cls::@1 [phi:cls->cls::@1]
  // [32] phi cls::sc#2 = cls::screen [phi:cls->cls::@1#0] -- pbuz1=pbuc1 
  lda #<screen
  sta.z sc
  lda #>screen
  sta.z sc+1
  // [32] phi from cls::@1 to cls::@1 [phi:cls::@1->cls::@1]
  // [32] phi cls::sc#2 = cls::sc#1 [phi:cls::@1->cls::@1#0] -- register_copy 
  // cls::@1
__b1:
  // [33] *cls::sc#2 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (sc),y
  // [34] cls::sc#1 = ++ cls::sc#2 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [35] if(cls::sc#1!=cls::screen+$3e7+1) goto cls::@1 -- pbuz1_neq_pbuc1_then_la1 
  lda.z sc+1
  cmp #>screen+$3e7+1
  bne __b1
  lda.z sc
  cmp #<screen+$3e7+1
  bne __b1
  // cls::@return
  // [36] return 
  rts
}

    // code segment
.segment Code
  // utoa10w
// Decimal utoa() without using multiply or divide
// void utoa10w(__zp(5) unsigned int value, __zp(2) char *dst)
utoa10w: {

    // constants

    // variables

  .label bStarted = 6
  .label digit = 7
  .label dst = 8
  .label value = 2
    // [59] phi from utoa10w to utoa10w::@1 [phi:utoa10w->utoa10w::@1]
  // [59] phi utoa10w::dst#11 = (char *) 1024+$28+$28+$28+$28+$50 [phi:utoa10w->utoa10w::@1#0] -- pbuz1=pbuc1 
  lda #<$400+$28+$28+$28+$28+$50
  sta.z dst
  lda #>$400+$28+$28+$28+$28+$50
  sta.z dst+1
  // [59] phi utoa10w::bStarted#2 = 0 [phi:utoa10w->utoa10w::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z bStarted
  // [59] phi utoa10w::digit#3 = 0 [phi:utoa10w->utoa10w::@1#2] -- vbuz1=vbuc1 
  sta.z digit
  // [59] phi utoa10w::value#10 = utoa10w::value#0 [phi:utoa10w->utoa10w::@1#3] -- register_copy 
  // [59] phi utoa10w::i#2 = 0 [phi:utoa10w->utoa10w::@1#4] -- vbuxx=vbuc1 
  tax
  // [59] phi from utoa10w::@6 to utoa10w::@1 [phi:utoa10w::@6->utoa10w::@1]
  // [59] phi utoa10w::dst#11 = utoa10w::dst#4 [phi:utoa10w::@6->utoa10w::@1#0] -- register_copy 
  // [59] phi utoa10w::bStarted#2 = utoa10w::bStarted#2 [phi:utoa10w::@6->utoa10w::@1#1] -- register_copy 
  // [59] phi utoa10w::digit#3 = utoa10w::digit#7 [phi:utoa10w::@6->utoa10w::@1#2] -- register_copy 
  // [59] phi utoa10w::value#10 = utoa10w::value#10 [phi:utoa10w::@6->utoa10w::@1#3] -- register_copy 
  // [59] phi utoa10w::i#2 = utoa10w::i#1 [phi:utoa10w::@6->utoa10w::@1#4] -- register_copy 
  // utoa10w::@1
__b1:
  // [60] utoa10w::$8 = utoa10w::i#2 << 1 -- vbuyy=vbuxx_rol_1 
  txa
  asl
  tay
  // [61] if(utoa10w::value#10>=UTOA10_SUB[utoa10w::$8]) goto utoa10w::@2 -- vwuz1_ge_pwuc1_derefidx_vbuyy_then_la1 
  lda UTOA10_SUB+1,y
  cmp.z value+1
  bne !+
  lda UTOA10_SUB,y
  cmp.z value
  beq __b2
!:
  bcc __b2
  // utoa10w::@3
  // [62] utoa10w::$1 = utoa10w::i#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [63] if(utoa10w::$1==0) goto utoa10w::@6 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b6
  // utoa10w::@4
  // [64] if(utoa10w::bStarted#2==0) goto utoa10w::@7 -- vbuz1_eq_0_then_la1 
  lda.z bStarted
  beq __b7
  // utoa10w::@5
  // [65] *utoa10w::dst#11 = DIGITS[utoa10w::digit#3] -- _deref_pbuz1=pbuc1_derefidx_vbuz2 
  ldy.z digit
  lda DIGITS,y
  ldy #0
  sta (dst),y
  // [66] utoa10w::dst#1 = ++ utoa10w::dst#11 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [67] phi from utoa10w::@4 utoa10w::@5 to utoa10w::@7 [phi:utoa10w::@4/utoa10w::@5->utoa10w::@7]
  // [67] phi utoa10w::dst#8 = utoa10w::dst#11 [phi:utoa10w::@4/utoa10w::@5->utoa10w::@7#0] -- register_copy 
  // utoa10w::@7
__b7:
  // [68] phi from utoa10w::@7 to utoa10w::@6 [phi:utoa10w::@7->utoa10w::@6]
  // [68] phi utoa10w::digit#7 = 0 [phi:utoa10w::@7->utoa10w::@6#0] -- vbuz1=vbuc1 
  lda #0
  sta.z digit
  // [68] phi utoa10w::dst#4 = utoa10w::dst#8 [phi:utoa10w::@7->utoa10w::@6#1] -- register_copy 
  // [68] phi from utoa10w::@3 to utoa10w::@6 [phi:utoa10w::@3->utoa10w::@6]
  // [68] phi utoa10w::digit#7 = utoa10w::digit#3 [phi:utoa10w::@3->utoa10w::@6#0] -- register_copy 
  // [68] phi utoa10w::dst#4 = utoa10w::dst#11 [phi:utoa10w::@3->utoa10w::@6#1] -- register_copy 
  // utoa10w::@6
__b6:
  // [69] utoa10w::i#1 = ++ utoa10w::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [70] if(utoa10w::i#1!=8) goto utoa10w::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b1
  // utoa10w::@8
  // [71] utoa10w::$9 = (char)utoa10w::value#10 -- vbuxx=_byte_vwuz1 
  ldx.z value
  // [72] *utoa10w::dst#4 = DIGITS[utoa10w::$9] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (dst),y
  // [73] utoa10w::dst#2 = ++ utoa10w::dst#4 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [74] *utoa10w::dst#2 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (dst),y
  // utoa10w::@return
  // [75] return 
  rts
  // utoa10w::@2
__b2:
  // [76] utoa10w::digit#1 = utoa10w::digit#3 + UTOA10_VAL[utoa10w::i#2] -- vbuz1=vbuz1_plus_pbuc1_derefidx_vbuxx 
  lda UTOA10_VAL,x
  clc
  adc.z digit
  sta.z digit
  // [77] utoa10w::value#1 = utoa10w::value#10 - UTOA10_SUB[utoa10w::$8] -- vwuz1=vwuz1_minus_pwuc1_derefidx_vbuyy 
  lda.z value
  sec
  sbc UTOA10_SUB,y
  sta.z value
  lda.z value+1
  sbc UTOA10_SUB+1,y
  sta.z value+1
  // [59] phi from utoa10w::@2 to utoa10w::@1 [phi:utoa10w::@2->utoa10w::@1]
  // [59] phi utoa10w::dst#11 = utoa10w::dst#11 [phi:utoa10w::@2->utoa10w::@1#0] -- register_copy 
  // [59] phi utoa10w::bStarted#2 = 1 [phi:utoa10w::@2->utoa10w::@1#1] -- vbuz1=vbuc1 
  lda #1
  sta.z bStarted
  // [59] phi utoa10w::digit#3 = utoa10w::digit#1 [phi:utoa10w::@2->utoa10w::@1#2] -- register_copy 
  // [59] phi utoa10w::value#10 = utoa10w::value#1 [phi:utoa10w::@2->utoa10w::@1#3] -- register_copy 
  // [59] phi utoa10w::i#2 = utoa10w::i#2 [phi:utoa10w::@2->utoa10w::@1#4] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // utoa16w
// Hexadecimal utoa() for an unsigned int (16bits)
// void utoa16w(__zp(5) unsigned int value, __zp(8) char * volatile dst)
utoa16w: {

    // constants

    // variables

  .label dst = 4
  .label value = 2
    // [38] utoa16w::$0 = byte1  utoa16w::value#5 -- vbuaa=_byte1_vwuz1 
  lda.z value+1
  // [39] utoa16n::nybble#0 = utoa16w::$0 >> 4 -- vbuaa=vbuaa_ror_4 
  lsr
  lsr
  lsr
  lsr
  // [40] call utoa16n
  // [78] phi from utoa16w to utoa16n [phi:utoa16w->utoa16n]
  // [78] phi utoa16n::started#7 = 0 [phi:utoa16w->utoa16n#0] -- vbuxx=vbuc1 
  ldx #0
  // [78] phi utoa16n::nybble#4 = utoa16n::nybble#0 [phi:utoa16w->utoa16n#1] -- register_copy 
  jsr utoa16n
  // [41] utoa16n::return#0 = utoa16n::return#4
  // utoa16w::@1
  // [42] utoa16w::started#1 = utoa16n::return#0
  // [43] utoa16w::$3 = byte1  utoa16w::value#5 -- vbuaa=_byte1_vwuz1 
  lda.z value+1
  // [44] utoa16n::nybble#1 = utoa16w::$3 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [45] utoa16n::started#1 = utoa16w::started#1
  // [46] call utoa16n
  // [78] phi from utoa16w::@1 to utoa16n [phi:utoa16w::@1->utoa16n]
  // [78] phi utoa16n::started#7 = utoa16n::started#1 [phi:utoa16w::@1->utoa16n#0] -- register_copy 
  // [78] phi utoa16n::nybble#4 = utoa16n::nybble#1 [phi:utoa16w::@1->utoa16n#1] -- register_copy 
  jsr utoa16n
  // [47] utoa16n::return#1 = utoa16n::return#4
  // utoa16w::@2
  // [48] utoa16w::started#2 = utoa16n::return#1
  // [49] utoa16w::$6 = byte0  utoa16w::value#5 -- vbuaa=_byte0_vwuz1 
  lda.z value
  // [50] utoa16n::nybble#2 = utoa16w::$6 >> 4 -- vbuaa=vbuaa_ror_4 
  lsr
  lsr
  lsr
  lsr
  // [51] utoa16n::started#2 = utoa16w::started#2
  // [52] call utoa16n
  // [78] phi from utoa16w::@2 to utoa16n [phi:utoa16w::@2->utoa16n]
  // [78] phi utoa16n::started#7 = utoa16n::started#2 [phi:utoa16w::@2->utoa16n#0] -- register_copy 
  // [78] phi utoa16n::nybble#4 = utoa16n::nybble#2 [phi:utoa16w::@2->utoa16n#1] -- register_copy 
  jsr utoa16n
  // utoa16w::@3
  // [53] utoa16w::$9 = byte0  utoa16w::value#5 -- vbuaa=_byte0_vwuz1 
  lda.z value
  // [54] utoa16n::nybble#3 = utoa16w::$9 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [55] call utoa16n
  // [78] phi from utoa16w::@3 to utoa16n [phi:utoa16w::@3->utoa16n]
  // [78] phi utoa16n::started#7 = 1 [phi:utoa16w::@3->utoa16n#0] -- vbuxx=vbuc1 
  ldx #1
  // [78] phi utoa16n::nybble#4 = utoa16n::nybble#3 [phi:utoa16w::@3->utoa16n#1] -- register_copy 
  jsr utoa16n
  // utoa16w::@4
  // [56] *utoa16w::dst = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (dst),y
  // utoa16w::@return
  // [57] return 
  rts
}

    // code segment
.segment Code
  // utoa16n
// Hexadecimal utoa() for a single nybble
// __register(X) char utoa16n(__register(A) char nybble, unsigned int **dst, __register(X) char started)
utoa16n: {

    // constants

    // variables

    // [79] if(utoa16n::nybble#4==0) goto utoa16n::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b1
  // [81] phi from utoa16n to utoa16n::@1 [phi:utoa16n->utoa16n::@1]
  // [81] phi utoa16n::return#4 = 1 [phi:utoa16n->utoa16n::@1#0] -- vbuxx=vbuc1 
  ldx #1
  // [80] phi from utoa16n to utoa16n::@3 [phi:utoa16n->utoa16n::@3]
  // utoa16n::@3
  // [81] phi from utoa16n::@3 to utoa16n::@1 [phi:utoa16n::@3->utoa16n::@1]
  // [81] phi utoa16n::return#4 = utoa16n::started#7 [phi:utoa16n::@3->utoa16n::@1#0] -- register_copy 
  // utoa16n::@1
__b1:
  // [82] if(utoa16n::return#4==0) goto utoa16n::@return -- vbuxx_eq_0_then_la1 
  cpx #0
  beq __breturn
  // utoa16n::@2
  // [83] *(*(&utoa16w::dst)) = DIGITS[utoa16n::nybble#4] -- _deref_(_deref_qbuc1)=pbuc2_derefidx_vbuaa 
  tay
  lda DIGITS,y
  ldy.z utoa16w.dst
  sty.z $fe
  ldy.z utoa16w.dst+1
  sty.z $ff
  ldy #0
  sta ($fe),y
  // [84] *(&utoa16w::dst) = ++ *(&utoa16w::dst) -- _deref_qbuc1=_inc__deref_qbuc1 
  inc.z utoa16w.dst
  bne !+
  inc.z utoa16w.dst+1
!:
  // utoa16n::@return
__breturn:
  // [85] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // Digits used for utoa()
  DIGITS: .text "0123456789abcdef"
  .byte 0
.segment Data
  // Subtraction values used for decimal utoa()
  UTOA10_SUB: .word $7530, $2710, $bb8, $3e8, $12c, $64, $1e, $a
.segment Data
  // Digit addition values used for decimal utoa()
  UTOA10_VAL: .byte 3, 1, 3, 1, 3, 1, 3, 1

