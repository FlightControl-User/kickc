  // Commodore 64 PRG executable file
.file [name="min-fmul-16.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// A lightweight library for printing on the C64.
///
/// Printing with this library is done by calling print_ function for each element
  // Global constants and variables

    // constants
  .label RASTER = $d012
  .label BORDER_COLOR = $d020
  .label SCREEN = $400

    // variables

  .label print_char_cursor = 2
    // code segment
.segment Code
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp(4) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = 4
    // [52] print_uchar::b#0 = byte1  print_uint::w#2 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [53] call print_uchar
  // [57] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [57] phi print_char_cursor#38 = print_char_cursor#36 [phi:print_uint->print_uchar#0] -- register_copy 
  // [57] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_uint->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [54] print_uchar::b#1 = byte0  print_uint::w#2 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [55] call print_uchar
  // [57] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [57] phi print_char_cursor#38 = print_char_cursor#10 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  // [57] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [56] return 
  rts
}

    // code segment
.segment Code
  // print_ulong
// Print a unsigned long as HEX
// void print_ulong(__zp($a) unsigned long dw)
print_ulong: {

    // constants

    // variables

  .label dw = $10
    // [46] print_uint::w#0 = word1  print_ulong::dw#0 -- vwuz1=_word1_vduz2 
  lda.z dw+2
  sta.z print_uint.w
  lda.z dw+3
  sta.z print_uint.w+1
  // [47] call print_uint
  // [51] phi from print_ulong to print_uint [phi:print_ulong->print_uint]
  // [51] phi print_char_cursor#36 = print_char_cursor#15 [phi:print_ulong->print_uint#0] -- register_copy 
  // [51] phi print_uint::w#2 = print_uint::w#0 [phi:print_ulong->print_uint#1] -- register_copy 
  jsr print_uint
  // print_ulong::@1
  // [48] print_uint::w#1 = word0  print_ulong::dw#0 -- vwuz1=_word0_vduz2 
  lda.z dw
  sta.z print_uint.w
  lda.z dw+1
  sta.z print_uint.w+1
  // [49] call print_uint
  // [51] phi from print_ulong::@1 to print_uint [phi:print_ulong::@1->print_uint]
  // [51] phi print_char_cursor#36 = print_char_cursor#10 [phi:print_ulong::@1->print_uint#0] -- register_copy 
  // [51] phi print_uint::w#2 = print_uint::w#1 [phi:print_ulong::@1->print_uint#1] -- register_copy 
  jsr print_uint
  // print_ulong::@return
  // [50] return 
  rts
}

    // code segment
.segment Code
  // print_uchar
// Print a char as HEX
// void print_uchar(__register(X) char b)
print_uchar: {

    // constants

    // variables

    // [58] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [59] print_char::ch#0 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [60] call print_char
// Table of hexadecimal digits
  // [65] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [65] phi print_char_cursor#28 = print_char_cursor#38 [phi:print_uchar->print_char#0] -- register_copy 
  // [65] phi print_char::ch#2 = print_char::ch#0 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [61] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [62] print_char::ch#1 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [63] call print_char
  // [65] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [65] phi print_char_cursor#28 = print_char_cursor#10 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [65] phi print_char::ch#2 = print_char::ch#1 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [64] return 
  rts
}

    // code segment
.segment Code
  // print_char
// Print a single char
// void print_char(__register(A) char ch)
print_char: {

    // constants

    // variables

    // [66] *print_char_cursor#28 = print_char::ch#2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [67] print_char_cursor#10 = ++ print_char_cursor#28 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [68] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label a = $4d2
  .label b = $929

    // variables

  .label r = $10
    // [1] call mulf_init
  // [12] phi from main to mulf_init [phi:main->mulf_init]
  jsr mulf_init
  // main::@4
  // asm { sei  }
  sei
  // [3] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [3] phi print_char_cursor#15 = (char *) 1024 [phi:main::@4->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z print_char_cursor
  lda #>$400
  sta.z print_char_cursor+1
  // main::@1
  // main::@2
__b2:
  // [4] if(*RASTER!=$ff) goto main::@2 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp RASTER
  bne __b2
  // main::@3
  // [5] *BORDER_COLOR = ++ *BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // [6] call mulf16u
  jsr mulf16u
  // [7] mulf16u::return#0 = mulf16u::return#1
  // main::@5
  // [8] main::r#0 = mulf16u::return#0
  // [9] *BORDER_COLOR = -- *BORDER_COLOR -- _deref_pbuc1=_dec__deref_pbuc1 
  dec BORDER_COLOR
  // [10] print_ulong::dw#0 = main::r#0
  // [11] call print_ulong
  jsr print_ulong
  // [3] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [3] phi print_char_cursor#15 = SCREEN [phi:main::@5->main::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z print_char_cursor
  lda #>SCREEN
  sta.z print_char_cursor+1
  jmp __b2
}

    // code segment
.segment Code
  // mulf_init
// Initialize the mulf_sqr multiplication tables with f(x)=int(x*x/4)
// void mulf_init()
mulf_init: {

    // constants

    // variables

  .label c = 6
  .label dir = 7
  .label sqr = 8
  .label sqr1_hi = $a
  .label sqr1_lo = 4
  .label sqr2_hi = $c
  .label sqr2_lo = $e
    // [13] phi from mulf_init to mulf_init::@1 [phi:mulf_init->mulf_init::@1]
  // [13] phi mulf_init::x_2#3 = 0 [phi:mulf_init->mulf_init::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [13] phi mulf_init::sqr1_hi#2 = mulf_sqr1_hi+1 [phi:mulf_init->mulf_init::@1#1] -- pbuz1=pbuc1 
  lda #<mulf_sqr1_hi+1
  sta.z sqr1_hi
  lda #>mulf_sqr1_hi+1
  sta.z sqr1_hi+1
  // [13] phi mulf_init::sqr#4 = 0 [phi:mulf_init->mulf_init::@1#2] -- vwuz1=vwuc1 
  txa
  sta.z sqr
  sta.z sqr+1
  // [13] phi mulf_init::c#2 = 0 [phi:mulf_init->mulf_init::@1#3] -- vbuz1=vbuc1 
  sta.z c
  // [13] phi mulf_init::sqr1_lo#2 = mulf_sqr1_lo+1 [phi:mulf_init->mulf_init::@1#4] -- pbuz1=pbuc1 
  lda #<mulf_sqr1_lo+1
  sta.z sqr1_lo
  lda #>mulf_sqr1_lo+1
  sta.z sqr1_lo+1
  // mulf_init::@1
__b1:
  // [14] if(mulf_init::sqr1_lo#2!=mulf_sqr1_lo+$200) goto mulf_init::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z sqr1_lo+1
  cmp #>mulf_sqr1_lo+$200
  bne __b2
  lda.z sqr1_lo
  cmp #<mulf_sqr1_lo+$200
  bne __b2
  // [15] phi from mulf_init::@1 to mulf_init::@5 [phi:mulf_init::@1->mulf_init::@5]
  // [15] phi mulf_init::dir#2 = $ff [phi:mulf_init::@1->mulf_init::@5#0] -- vbuz1=vbuc1 
  lda #$ff
  sta.z dir
  // [15] phi mulf_init::sqr2_hi#2 = mulf_sqr2_hi [phi:mulf_init::@1->mulf_init::@5#1] -- pbuz1=pbuc1 
  lda #<mulf_sqr2_hi
  sta.z sqr2_hi
  lda #>mulf_sqr2_hi
  sta.z sqr2_hi+1
  // [15] phi mulf_init::x_255#2 = -1 [phi:mulf_init::@1->mulf_init::@5#2] -- vbuxx=vbuc1 
  ldx #-1
  // [15] phi mulf_init::sqr2_lo#2 = mulf_sqr2_lo [phi:mulf_init::@1->mulf_init::@5#3] -- pbuz1=pbuc1 
  lda #<mulf_sqr2_lo
  sta.z sqr2_lo
  lda #>mulf_sqr2_lo
  sta.z sqr2_lo+1
  // mulf_init::@5
__b5:
  // [16] if(mulf_init::sqr2_lo#2!=mulf_sqr2_lo+$1ff) goto mulf_init::@6 -- pbuz1_neq_pbuc1_then_la1 
  lda.z sqr2_lo+1
  cmp #>mulf_sqr2_lo+$1ff
  bne __b6
  lda.z sqr2_lo
  cmp #<mulf_sqr2_lo+$1ff
  bne __b6
  // mulf_init::@7
  // [17] *(mulf_sqr2_lo+$1ff) = *(mulf_sqr1_lo+$100) -- _deref_pbuc1=_deref_pbuc2 
  // Set the very last value g(511) = f(256)
  lda mulf_sqr1_lo+$100
  sta mulf_sqr2_lo+$1ff
  // [18] *(mulf_sqr2_hi+$1ff) = *(mulf_sqr1_hi+$100) -- _deref_pbuc1=_deref_pbuc2 
  lda mulf_sqr1_hi+$100
  sta mulf_sqr2_hi+$1ff
  // mulf_init::@return
  // [19] return 
  rts
  // mulf_init::@6
__b6:
  // [20] *mulf_init::sqr2_lo#2 = mulf_sqr1_lo[mulf_init::x_255#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda mulf_sqr1_lo,x
  ldy #0
  sta (sqr2_lo),y
  // [21] *mulf_init::sqr2_hi#2 = mulf_sqr1_hi[mulf_init::x_255#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda mulf_sqr1_hi,x
  sta (sqr2_hi),y
  // [22] mulf_init::sqr2_hi#1 = ++ mulf_init::sqr2_hi#2 -- pbuz1=_inc_pbuz1 
  inc.z sqr2_hi
  bne !+
  inc.z sqr2_hi+1
!:
  // [23] mulf_init::x_255#1 = mulf_init::x_255#2 + mulf_init::dir#2 -- vbuxx=vbuxx_plus_vbuz1 
  txa
  clc
  adc.z dir
  tax
  // [24] if(mulf_init::x_255#1!=0) goto mulf_init::@9 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b8
  // [26] phi from mulf_init::@6 to mulf_init::@8 [phi:mulf_init::@6->mulf_init::@8]
  // [26] phi mulf_init::dir#4 = 1 [phi:mulf_init::@6->mulf_init::@8#0] -- vbuz1=vbuc1 
  lda #1
  sta.z dir
  // [25] phi from mulf_init::@6 to mulf_init::@9 [phi:mulf_init::@6->mulf_init::@9]
  // mulf_init::@9
  // [26] phi from mulf_init::@9 to mulf_init::@8 [phi:mulf_init::@9->mulf_init::@8]
  // [26] phi mulf_init::dir#4 = mulf_init::dir#2 [phi:mulf_init::@9->mulf_init::@8#0] -- register_copy 
  // mulf_init::@8
__b8:
  // [27] mulf_init::sqr2_lo#1 = ++ mulf_init::sqr2_lo#2 -- pbuz1=_inc_pbuz1 
  inc.z sqr2_lo
  bne !+
  inc.z sqr2_lo+1
!:
  // [15] phi from mulf_init::@8 to mulf_init::@5 [phi:mulf_init::@8->mulf_init::@5]
  // [15] phi mulf_init::dir#2 = mulf_init::dir#4 [phi:mulf_init::@8->mulf_init::@5#0] -- register_copy 
  // [15] phi mulf_init::sqr2_hi#2 = mulf_init::sqr2_hi#1 [phi:mulf_init::@8->mulf_init::@5#1] -- register_copy 
  // [15] phi mulf_init::x_255#2 = mulf_init::x_255#1 [phi:mulf_init::@8->mulf_init::@5#2] -- register_copy 
  // [15] phi mulf_init::sqr2_lo#2 = mulf_init::sqr2_lo#1 [phi:mulf_init::@8->mulf_init::@5#3] -- register_copy 
  jmp __b5
  // mulf_init::@2
__b2:
  // [28] mulf_init::c#1 = ++ mulf_init::c#2 -- vbuz1=_inc_vbuz1 
  inc.z c
  // [29] mulf_init::$1 = mulf_init::c#1 & 1 -- vbuaa=vbuz1_band_vbuc1 
  lda #1
  and.z c
  // [30] if(mulf_init::$1!=0) goto mulf_init::@3 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b3
  // mulf_init::@4
  // [31] mulf_init::x_2#1 = ++ mulf_init::x_2#3 -- vbuxx=_inc_vbuxx 
  inx
  // [32] mulf_init::sqr#2 = ++ mulf_init::sqr#4 -- vwuz1=_inc_vwuz1 
  inc.z sqr
  bne !+
  inc.z sqr+1
!:
  // [33] phi from mulf_init::@2 mulf_init::@4 to mulf_init::@3 [phi:mulf_init::@2/mulf_init::@4->mulf_init::@3]
  // [33] phi mulf_init::x_2#2 = mulf_init::x_2#3 [phi:mulf_init::@2/mulf_init::@4->mulf_init::@3#0] -- register_copy 
  // [33] phi mulf_init::sqr#3 = mulf_init::sqr#4 [phi:mulf_init::@2/mulf_init::@4->mulf_init::@3#1] -- register_copy 
  // mulf_init::@3
__b3:
  // [34] mulf_init::$4 = byte0  mulf_init::sqr#3 -- vbuaa=_byte0_vwuz1 
  lda.z sqr
  // [35] *mulf_init::sqr1_lo#2 = mulf_init::$4 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (sqr1_lo),y
  // [36] mulf_init::$5 = byte1  mulf_init::sqr#3 -- vbuaa=_byte1_vwuz1 
  lda.z sqr+1
  // [37] *mulf_init::sqr1_hi#2 = mulf_init::$5 -- _deref_pbuz1=vbuaa 
  sta (sqr1_hi),y
  // [38] mulf_init::sqr1_hi#1 = ++ mulf_init::sqr1_hi#2 -- pbuz1=_inc_pbuz1 
  inc.z sqr1_hi
  bne !+
  inc.z sqr1_hi+1
!:
  // [39] mulf_init::sqr#1 = mulf_init::sqr#3 + mulf_init::x_2#2 -- vwuz1=vwuz1_plus_vbuxx 
  txa
  clc
  adc.z sqr
  sta.z sqr
  bcc !+
  inc.z sqr+1
!:
  // [40] mulf_init::sqr1_lo#1 = ++ mulf_init::sqr1_lo#2 -- pbuz1=_inc_pbuz1 
  inc.z sqr1_lo
  bne !+
  inc.z sqr1_lo+1
!:
  // [13] phi from mulf_init::@3 to mulf_init::@1 [phi:mulf_init::@3->mulf_init::@1]
  // [13] phi mulf_init::x_2#3 = mulf_init::x_2#2 [phi:mulf_init::@3->mulf_init::@1#0] -- register_copy 
  // [13] phi mulf_init::sqr1_hi#2 = mulf_init::sqr1_hi#1 [phi:mulf_init::@3->mulf_init::@1#1] -- register_copy 
  // [13] phi mulf_init::sqr#4 = mulf_init::sqr#1 [phi:mulf_init::@3->mulf_init::@1#2] -- register_copy 
  // [13] phi mulf_init::c#2 = mulf_init::c#1 [phi:mulf_init::@3->mulf_init::@1#3] -- register_copy 
  // [13] phi mulf_init::sqr1_lo#2 = mulf_init::sqr1_lo#1 [phi:mulf_init::@3->mulf_init::@1#4] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // mulf16u
// Fast multiply two unsigned words to a double word result
// Done in assembler to utilize fast addition A+X
// __zp($a) unsigned long mulf16u(unsigned int a, unsigned int b)
mulf16u: {

    // constants
  .label memA = $f8
  .label memB = $fa
  .label memR = $fc

    // variables

  .label return = $10
    // [41] *mulf16u::memA = main::a -- _deref_pwuc1=vwuc2 
  lda #<main.a
  sta.z memA
  lda #>main.a
  sta.z memA+1
  // [42] *mulf16u::memB = main::b -- _deref_pwuc1=vwuc2 
  lda #<main.b
  sta.z memB
  lda #>main.b
  sta.z memB+1
  // asm { ldamemA stasm1a+1 stasm3a+1 stasm5a+1 stasm7a+1 eor#$ff stasm2a+1 stasm4a+1 stasm6a+1 stasm8a+1 ldamemA+1 stasm1b+1 stasm3b+1 stasm5b+1 stasm7b+1 eor#$ff stasm2b+1 stasm4b+1 stasm6b+1 stasm8b+1 ldxmemB sec sm1a: ldamulf_sqr1_lo,x sm2a: sbcmulf_sqr2_lo,x stamemR+0 sm3a: ldamulf_sqr1_hi,x sm4a: sbcmulf_sqr2_hi,x sta_AA+1 sec sm1b: ldamulf_sqr1_lo,x sm2b: sbcmulf_sqr2_lo,x sta_cc+1 sm3b: ldamulf_sqr1_hi,x sm4b: sbcmulf_sqr2_hi,x sta_CC+1 ldxmemB+1 sec sm5a: ldamulf_sqr1_lo,x sm6a: sbcmulf_sqr2_lo,x sta_bb+1 sm7a: ldamulf_sqr1_hi,x sm8a: sbcmulf_sqr2_hi,x sta_BB+1 sec sm5b: ldamulf_sqr1_lo,x sm6b: sbcmulf_sqr2_lo,x sta_dd+1 sm7b: ldamulf_sqr1_hi,x sm8b: sbcmulf_sqr2_hi,x stamemR+3 clc _AA: lda#0 _bb: adc#0 stamemR+1 _BB: lda#0 _CC: adc#0 stamemR+2 bcc!+ incmemR+3 clc !: _cc: lda#0 adcmemR+1 stamemR+1 _dd: lda#0 adcmemR+2 stamemR+2 bcc!+ incmemR+3 !:  }
  lda memA
  sta sm1a+1
  sta sm3a+1
  sta sm5a+1
  sta sm7a+1
  eor #$ff
  sta sm2a+1
  sta sm4a+1
  sta sm6a+1
  sta sm8a+1
  lda memA+1
  sta sm1b+1
  sta sm3b+1
  sta sm5b+1
  sta sm7b+1
  eor #$ff
  sta sm2b+1
  sta sm4b+1
  sta sm6b+1
  sta sm8b+1
  ldx memB
  sec
sm1a:
  lda mulf_sqr1_lo,x
sm2a:
  sbc mulf_sqr2_lo,x
  sta memR+0
sm3a:
  lda mulf_sqr1_hi,x
sm4a:
  sbc mulf_sqr2_hi,x
  sta _AA+1
  sec
sm1b:
  lda mulf_sqr1_lo,x
sm2b:
  sbc mulf_sqr2_lo,x
  sta _cc+1
sm3b:
  lda mulf_sqr1_hi,x
sm4b:
  sbc mulf_sqr2_hi,x
  sta _CC+1
  ldx memB+1
  sec
sm5a:
  lda mulf_sqr1_lo,x
sm6a:
  sbc mulf_sqr2_lo,x
  sta _bb+1
sm7a:
  lda mulf_sqr1_hi,x
sm8a:
  sbc mulf_sqr2_hi,x
  sta _BB+1
  sec
sm5b:
  lda mulf_sqr1_lo,x
sm6b:
  sbc mulf_sqr2_lo,x
  sta _dd+1
sm7b:
  lda mulf_sqr1_hi,x
sm8b:
  sbc mulf_sqr2_hi,x
  sta memR+3
  clc
_AA:
  lda #0
_bb:
  adc #0
  sta memR+1
_BB:
  lda #0
_CC:
  adc #0
  sta memR+2
  bcc !+
  inc memR+3
  clc
!:
_cc:
  lda #0
  adc memR+1
  sta memR+1
_dd:
  lda #0
  adc memR+2
  sta memR+2
  bcc !+
  inc memR+3
!:
  // [44] mulf16u::return#1 = *mulf16u::memR -- vduz1=_deref_pduc1 
  lda.z memR
  sta.z return
  lda.z memR+1
  sta.z return+1
  lda.z memR+2
  sta.z return+2
  lda.z memR+3
  sta.z return+3
  // mulf16u::@return
  // [45] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"
.segment Data
  // mulf_sqr tables will contain f(x)=int(x*x/4) and g(x) = f(x-255).
  // <f(x) = <(( x * x )/4)
  .align $100
  mulf_sqr1_lo: .fill $200, 0
.segment Data
  // >f(x) = >(( x * x )/4)
  .align $100
  mulf_sqr1_hi: .fill $200, 0
.segment Data
  // <g(x) =  <((( x - 255) * ( x - 255 ))/4)
  .align $100
  mulf_sqr2_lo: .fill $200, 0
.segment Data
  // >g(x) = >((( x - 255) * ( x - 255 ))/4)
  .align $100
  mulf_sqr2_hi: .fill $200, 0

