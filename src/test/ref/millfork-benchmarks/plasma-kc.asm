  // Commodore 64 PRG executable file
.file [name="plasma-kc.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
/// @file
/// A lightweight library for printing on the C64.
///
/// Printing with this library is done by calling print_ function for each element
  // Global constants and variables

    // constants
  .label PAGE1 = SCREEN1>>6&$f0|CHARSET>>$a&$e
  .label PAGE2 = SCREEN2>>6&$f0|CHARSET>>$a&$e
  /// $D018 VIC-II base addresses
  /// - Bit#0: not used
  /// - Bit#1-#3: CB Address Bits 11-13 of the Character Set (*2048)
  /// - Bit#4-#7: VM Address Bits 10-13 of the Screen RAM (*1024)
  /// Initial Value: %00010100
  .label VICII_MEMORY = $d018
  /// The CIA#2: Serial bus, RS-232, VIC memory bank
  .label CIA2 = $dd00
  .label SCREEN1 = $e000
  .label SCREEN2 = $e400
  .label CHARSET = $e800
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_line_cursor = 4
  .label Ticks_1 = 6
  .label last_time = 8
  .label Ticks = $a
  .label rand_state = $c
    // code segment
.segment Code
  // print_ln
// Print a newline
// void print_ln()
print_ln: {

    // constants

    // variables

    // [101] phi from print_ln to print_ln::@1 [phi:print_ln->print_ln::@1]
  // [101] phi print_line_cursor#9 = print_screen#0 [phi:print_ln->print_ln::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [101] phi from print_ln::@1 to print_ln::@1 [phi:print_ln::@1->print_ln::@1]
  // [101] phi print_line_cursor#9 = print_line_cursor#0 [phi:print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [102] print_line_cursor#0 = print_line_cursor#9 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [103] if(print_line_cursor#0<print_char_cursor#27) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [104] return 
  rts
}

    // code segment
.segment Code
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp(2) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = $e
    // [95] print_uchar::b#0 = byte1  print_uint::w#0 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [96] call print_uchar
  // [105] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [105] phi print_char_cursor#37 = print_screen#0 [phi:print_uint->print_uchar#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [105] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_uint->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [97] print_uchar::b#1 = byte0  print_uint::w#0 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [98] call print_uchar
  // [105] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [105] phi print_char_cursor#37 = print_char_cursor#27 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  // [105] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [99] return 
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

    // [106] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [107] print_char::ch#0 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [108] call print_char
// Table of hexadecimal digits
  // [113] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [113] phi print_char_cursor#26 = print_char_cursor#37 [phi:print_uchar->print_char#0] -- register_copy 
  // [113] phi print_char::ch#2 = print_char::ch#0 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [109] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [110] print_char::ch#1 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [111] call print_char
  // [113] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [113] phi print_char_cursor#26 = print_char_cursor#27 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [113] phi print_char::ch#2 = print_char::ch#1 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [112] return 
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

    // [114] *print_char_cursor#26 = print_char::ch#2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [115] print_char_cursor#27 = ++ print_char_cursor#26 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [116] return 
  rts
}

    // code segment
.segment Code
  // rand
// Returns a pseudo-random number in the range of 0 to RAND_MAX (65535)
// Uses an xorshift pseudorandom number generator that hits all different values
// Information https://en.wikipedia.org/wiki/Xorshift
// Source http://www.retroprogramming.com/2017/07/xorshift-pseudorandom-numbers-in-z80.html
// __zp(8) unsigned int rand()
rand: {

    // constants

    // variables

  .label rand__0 = $e
  .label rand__2 = $10
  .label rand__1 = $12
  .label return = $14
    // [87] rand::$0 = rand_state << 7 -- vwuz1=vwuz2_rol_7 
  lda.z rand_state+1
  lsr
  lda.z rand_state
  ror
  sta.z rand__0+1
  lda #0
  ror
  sta.z rand__0
  // [88] rand_state = rand_state ^ rand::$0 -- vwuz1=vwuz1_bxor_vwuz2 
  lda.z rand_state
  eor.z rand__0
  sta.z rand_state
  lda.z rand_state+1
  eor.z rand__0+1
  sta.z rand_state+1
  // [89] rand::$1 = rand_state >> 9 -- vwuz1=vwuz2_ror_9 
  lsr
  sta.z rand__1
  lda #0
  sta.z rand__1+1
  // [90] rand_state = rand_state ^ rand::$1 -- vwuz1=vwuz1_bxor_vwuz2 
  lda.z rand_state
  eor.z rand__1
  sta.z rand_state
  lda.z rand_state+1
  eor.z rand__1+1
  sta.z rand_state+1
  // [91] rand::$2 = rand_state << 8 -- vwuz1=vwuz2_rol_8 
  lda.z rand_state
  sta.z rand__2+1
  lda #0
  sta.z rand__2
  // [92] rand_state = rand_state ^ rand::$2 -- vwuz1=vwuz1_bxor_vwuz2 
  lda.z rand_state
  eor.z rand__2
  sta.z rand_state
  lda.z rand_state+1
  eor.z rand__2+1
  sta.z rand_state+1
  // [93] rand::return#0 = rand_state -- vwuz1=vwuz2 
  lda.z rand_state
  sta.z return
  lda.z rand_state+1
  sta.z return+1
  // rand::@return
  // [94] return 
  rts
}

    // code segment
.segment Code
  // start
// void start()
start: {

    // constants
  .label LAST_TIME = last_time

    // variables

    // asm { jsr$FFDE staLAST_TIME stxLAST_TIME+1  }
  jsr $ffde
  sta LAST_TIME
  stx LAST_TIME+1
  // start::@return
  // [52] return 
  rts
}

    // code segment
.segment Code
  // end
// void end()
end: {

    // constants

    // variables

    // [53] Ticks#0 = last_time -- vwuz1=vwuz2 
  lda.z last_time
  sta.z Ticks
  lda.z last_time+1
  sta.z Ticks+1
  // [54] call start
  jsr start
  // end::@1
  // [55] last_time = last_time - Ticks#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z last_time
  sec
  sbc.z Ticks
  sta.z last_time
  lda.z last_time+1
  sbc.z Ticks+1
  sta.z last_time+1
  // [56] Ticks#1 = last_time -- vwuz1=vwuz2 
  lda.z last_time
  sta.z Ticks_1
  lda.z last_time+1
  sta.z Ticks_1+1
  // [57] print_uint::w#0 = Ticks#1
  // [58] call print_uint
  jsr print_uint
  // [59] phi from end::@1 to end::@2 [phi:end::@1->end::@2]
  // end::@2
  // [60] call print_ln
  // [100] phi from end::@2 to print_ln [phi:end::@2->print_ln]
  jsr print_ln
  // end::@return
  // [61] return 
  rts
}

    // code segment
.segment Code
  // doplasma
// void doplasma(__zp($b) char *scrn)
doplasma: {

    // constants
  .const c2A = 0
  .const c2B = 0

    // variables

  .label ii = $1c
  .label c1a = $19
  .label c2b = $1d
  .label c2a = $1e
  .label c1b = $18
  .label i = $1f
  .label scrn = $1a
    // [63] phi from doplasma to doplasma::@1 [phi:doplasma->doplasma::@1]
  // [63] phi doplasma::c1b#3 = 0 [phi:doplasma->doplasma::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c1b
  // [63] phi doplasma::c1a#3 = 0 [phi:doplasma->doplasma::@1#1] -- vbuz1=vbuc1 
  sta.z c1a
  // [63] phi doplasma::ii#3 = 0 [phi:doplasma->doplasma::@1#2] -- vbuz1=vbuc1 
  sta.z ii
  // doplasma::@1
__b1:
  // [64] if(doplasma::ii#3<$19) goto doplasma::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z ii
  cmp #$19
  bcc __b2
  // [65] phi from doplasma::@1 to doplasma::@3 [phi:doplasma::@1->doplasma::@3]
  // [65] phi doplasma::c2b#3 = doplasma::c2B#0 [phi:doplasma::@1->doplasma::@3#0] -- vbuz1=vbuc1 
  lda #c2B
  sta.z c2b
  // [65] phi doplasma::c2a#3 = doplasma::c2A#0 [phi:doplasma::@1->doplasma::@3#1] -- vbuz1=vbuc1 
  lda #c2A
  sta.z c2a
  // [65] phi doplasma::i#3 = 0 [phi:doplasma::@1->doplasma::@3#2] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // doplasma::@3
__b3:
  // [66] if(doplasma::i#3<$28) goto doplasma::@4 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #$28
  bcc __b4
  // [67] phi from doplasma::@3 to doplasma::@5 [phi:doplasma::@3->doplasma::@5]
  // [67] phi doplasma::scrn#6 = doplasma::scrn#13 [phi:doplasma::@3->doplasma::@5#0] -- register_copy 
  // [67] phi doplasma::jj#3 = 0 [phi:doplasma::@3->doplasma::@5#1] -- vbuxx=vbuc1 
  ldx #0
  // doplasma::@5
__b5:
  // [68] if(doplasma::jj#3<$19) goto doplasma::@6 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b8
  // doplasma::@return
  // [69] return 
  rts
  // [70] phi from doplasma::@5 to doplasma::@6 [phi:doplasma::@5->doplasma::@6]
__b8:
  // [70] phi doplasma::j#3 = 0 [phi:doplasma::@5->doplasma::@6#0] -- vbuyy=vbuc1 
  ldy #0
  // doplasma::@6
__b6:
  // [71] if(doplasma::j#3<$28) goto doplasma::@7 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b7
  // doplasma::@8
  // [72] doplasma::scrn#0 = doplasma::scrn#6 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z scrn
  sta.z scrn
  bcc !+
  inc.z scrn+1
!:
  // [73] doplasma::jj#2 = ++ doplasma::jj#3 -- vbuxx=_inc_vbuxx 
  inx
  // [67] phi from doplasma::@8 to doplasma::@5 [phi:doplasma::@8->doplasma::@5]
  // [67] phi doplasma::scrn#6 = doplasma::scrn#0 [phi:doplasma::@8->doplasma::@5#0] -- register_copy 
  // [67] phi doplasma::jj#3 = doplasma::jj#2 [phi:doplasma::@8->doplasma::@5#1] -- register_copy 
  jmp __b5
  // doplasma::@7
__b7:
  // [74] doplasma::$6 = xbuf[doplasma::j#3] + ybuf[doplasma::jj#3] -- vbuaa=pbuc1_derefidx_vbuyy_plus_pbuc2_derefidx_vbuxx 
  lda xbuf,y
  clc
  adc ybuf,x
  // [75] doplasma::scrn#6[doplasma::j#3] = doplasma::$6 -- pbuz1_derefidx_vbuyy=vbuaa 
  sta (scrn),y
  // [76] doplasma::j#2 = ++ doplasma::j#3 -- vbuyy=_inc_vbuyy 
  iny
  // [70] phi from doplasma::@7 to doplasma::@6 [phi:doplasma::@7->doplasma::@6]
  // [70] phi doplasma::j#3 = doplasma::j#2 [phi:doplasma::@7->doplasma::@6#0] -- register_copy 
  jmp __b6
  // doplasma::@4
__b4:
  // [77] doplasma::$3 = sinetable[doplasma::c2a#3] + sinetable[doplasma::c2b#3] -- vbuaa=pbuc1_derefidx_vbuz1_plus_pbuc1_derefidx_vbuz2 
  ldy.z c2a
  lda sinetable,y
  ldy.z c2b
  clc
  adc sinetable,y
  // [78] xbuf[doplasma::i#3] = doplasma::$3 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z i
  sta xbuf,y
  // [79] doplasma::c2a#2 = doplasma::c2a#3 + 3 -- vbuz1=vbuz1_plus_vbuc1 
  lax.z c2a
  axs #-[3]
  stx.z c2a
  // [80] doplasma::c2b#2 = doplasma::c2b#3 + 7 -- vbuz1=vbuz1_plus_vbuc1 
  lax.z c2b
  axs #-[7]
  stx.z c2b
  // [81] doplasma::i#2 = ++ doplasma::i#3 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [65] phi from doplasma::@4 to doplasma::@3 [phi:doplasma::@4->doplasma::@3]
  // [65] phi doplasma::c2b#3 = doplasma::c2b#2 [phi:doplasma::@4->doplasma::@3#0] -- register_copy 
  // [65] phi doplasma::c2a#3 = doplasma::c2a#2 [phi:doplasma::@4->doplasma::@3#1] -- register_copy 
  // [65] phi doplasma::i#3 = doplasma::i#2 [phi:doplasma::@4->doplasma::@3#2] -- register_copy 
  jmp __b3
  // doplasma::@2
__b2:
  // [82] doplasma::$1 = sinetable[doplasma::c1a#3] + sinetable[doplasma::c1b#3] -- vbuaa=pbuc1_derefidx_vbuz1_plus_pbuc1_derefidx_vbuz2 
  ldy.z c1a
  lda sinetable,y
  ldy.z c1b
  clc
  adc sinetable,y
  // [83] ybuf[doplasma::ii#3] = doplasma::$1 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z ii
  sta ybuf,y
  // [84] doplasma::c1a#2 = doplasma::c1a#3 + 4 -- vbuz1=vbuz1_plus_vbuc1 
  lax.z c1a
  axs #-[4]
  stx.z c1a
  // [85] doplasma::c1b#2 = doplasma::c1b#3 + 9 -- vbuz1=vbuz1_plus_vbuc1 
  lax.z c1b
  axs #-[9]
  stx.z c1b
  // [86] doplasma::ii#2 = ++ doplasma::ii#3 -- vbuz1=_inc_vbuz1 
  inc.z ii
  // [63] phi from doplasma::@2 to doplasma::@1 [phi:doplasma::@2->doplasma::@1]
  // [63] phi doplasma::c1b#3 = doplasma::c1b#2 [phi:doplasma::@2->doplasma::@1#0] -- register_copy 
  // [63] phi doplasma::c1a#3 = doplasma::c1a#2 [phi:doplasma::@2->doplasma::@1#1] -- register_copy 
  // [63] phi doplasma::ii#3 = doplasma::ii#2 [phi:doplasma::@2->doplasma::@1#2] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // makechar
// void makechar()
makechar: {

    // constants

    // variables

  .label makechar__7 = $16
  .label makechar__10 = $16
  .label makechar__4 = $18
  .label s = $19
  .label c = $1a
  .label makechar__8 = $16
  .label i = $1c
  .label makechar__3 = $14
    // [27] phi from makechar to makechar::@1 [phi:makechar->makechar::@1]
  // [27] phi makechar::c#3 = 0 [phi:makechar->makechar::@1#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z c
  sta.z c+1
  // makechar::@1
__b1:
  // [28] if(makechar::c#3<$100) goto makechar::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z c+1
  cmp #>$100
  bcc __b2
  bne !+
  lda.z c
  cmp #<$100
  bcc __b2
!:
  // makechar::@return
  // [29] return 
  rts
  // makechar::@2
__b2:
  // [30] makechar::$9 = (char)makechar::c#3 -- vbuxx=_byte_vwuz1 
  ldx.z c
  // [31] makechar::s#1 = sinetable[makechar::$9] -- vbuz1=pbuc1_derefidx_vbuxx 
  lda sinetable,x
  sta.z s
  // [32] phi from makechar::@2 to makechar::@3 [phi:makechar::@2->makechar::@3]
  // [32] phi makechar::i#3 = 0 [phi:makechar::@2->makechar::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // makechar::@3
__b3:
  // [33] if(makechar::i#3<8) goto makechar::@5 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #8
  bcc __b4
  // makechar::@4
  // [34] makechar::c#2 = ++ makechar::c#3 -- vwuz1=_inc_vwuz1 
  inc.z c
  bne !+
  inc.z c+1
!:
  // [27] phi from makechar::@4 to makechar::@1 [phi:makechar::@4->makechar::@1]
  // [27] phi makechar::c#3 = makechar::c#2 [phi:makechar::@4->makechar::@1#0] -- register_copy 
  jmp __b1
  // [35] phi from makechar::@3 to makechar::@5 [phi:makechar::@3->makechar::@5]
__b4:
  // [35] phi makechar::b#3 = 0 [phi:makechar::@3->makechar::@5#0] -- vbuyy=vbuc1 
  ldy #0
  // [35] phi makechar::ii#3 = 0 [phi:makechar::@3->makechar::@5#1] -- vbuxx=vbuc1 
  ldx #0
  // makechar::@5
__b5:
  // [36] if(makechar::ii#3<8) goto makechar::@6 -- vbuxx_lt_vbuc1_then_la1 
  cpx #8
  bcc __b6
  // makechar::@7
  // [37] makechar::$7 = makechar::c#3 << 3 -- vwuz1=vwuz2_rol_3 
  lda.z c
  asl
  sta.z makechar__7
  lda.z c+1
  rol
  sta.z makechar__7+1
  asl.z makechar__7
  rol.z makechar__7+1
  asl.z makechar__7
  rol.z makechar__7+1
  // [38] makechar::$8 = makechar::$7 + makechar::i#3 -- vwuz1=vwuz1_plus_vbuz2 
  lda.z i
  clc
  adc.z makechar__8
  sta.z makechar__8
  bcc !+
  inc.z makechar__8+1
!:
  // [39] makechar::$10 = CHARSET + makechar::$8 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z makechar__10
  clc
  adc #<CHARSET
  sta.z makechar__10
  lda.z makechar__10+1
  adc #>CHARSET
  sta.z makechar__10+1
  // [40] *makechar::$10 = makechar::b#3 -- _deref_pbuz1=vbuyy 
  tya
  ldy #0
  sta (makechar__10),y
  // [41] makechar::i#2 = ++ makechar::i#3 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [32] phi from makechar::@7 to makechar::@3 [phi:makechar::@7->makechar::@3]
  // [32] phi makechar::i#3 = makechar::i#2 [phi:makechar::@7->makechar::@3#0] -- register_copy 
  jmp __b3
  // [42] phi from makechar::@5 to makechar::@6 [phi:makechar::@5->makechar::@6]
  // makechar::@6
__b6:
  // [43] call rand
  jsr rand
  // [44] rand::return#2 = rand::return#0
  // makechar::@10
  // [45] makechar::$3 = rand::return#2
  // [46] makechar::$4 = makechar::$3 & $ff -- vbuz1=vwuz2_band_vbuc1 
  lda #$ff
  and.z makechar__3
  sta.z makechar__4
  // [47] if(makechar::$4<=makechar::s#1) goto makechar::@8 -- vbuz1_le_vbuz2_then_la1 
  lda.z s
  cmp.z makechar__4
  bcs __b8
  // makechar::@9
  // [48] makechar::b#2 = makechar::b#3 | bittab[makechar::ii#3] -- vbuyy=vbuyy_bor_pbuc1_derefidx_vbuxx 
  tya
  ora bittab,x
  tay
  // [49] phi from makechar::@10 makechar::@9 to makechar::@8 [phi:makechar::@10/makechar::@9->makechar::@8]
  // [49] phi makechar::b#7 = makechar::b#3 [phi:makechar::@10/makechar::@9->makechar::@8#0] -- register_copy 
  // makechar::@8
__b8:
  // [50] makechar::ii#2 = ++ makechar::ii#3 -- vbuxx=_inc_vbuxx 
  inx
  // [35] phi from makechar::@8 to makechar::@5 [phi:makechar::@8->makechar::@5]
  // [35] phi makechar::b#3 = makechar::b#7 [phi:makechar::@8->makechar::@5#0] -- register_copy 
  // [35] phi makechar::ii#3 = makechar::ii#2 [phi:makechar::@8->makechar::@5#1] -- register_copy 
  jmp __b5
}

    // code segment
.segment Code
  // main
// int main()
main: {

    // constants

    // variables

  .label v = $20
  .label count = $21
  .label block = $23
    // [7] call makechar
  // [26] phi from main to makechar [phi:main->makechar]
  jsr makechar
  // [8] phi from main to main::@4 [phi:main->main::@4]
  // main::@4
  // [9] call start
  jsr start
  // main::@5
  // [10] main::block#1 = *((char *)CIA2) -- vbuz1=_deref_pbuc1 
  lda CIA2
  sta.z block
  // [11] main::tmp#1 = main::block#1 & $fc -- vbuaa=vbuz1_band_vbuc1 
  lda #$fc
  and.z block
  // [12] *((char *)CIA2) = main::tmp#1 -- _deref_pbuc1=vbuaa 
  sta CIA2
  // [13] main::v#1 = *VICII_MEMORY -- vbuz1=_deref_pbuc1 
  lda VICII_MEMORY
  sta.z v
  // [14] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [14] phi main::count#2 = $1f4 [phi:main::@5->main::@1#0] -- vwuz1=vwuc1 
  lda #<$1f4
  sta.z count
  lda #>$1f4
  sta.z count+1
/* Run the demo until a key was hit */
  // main::@1
__b1:
  // [15] if(0!=main::count#2) goto main::@2 -- 0_neq_vwuz1_then_la1 
  lda.z count
  ora.z count+1
  bne __b2
  // main::@3
  // [16] *VICII_MEMORY = main::v#1 -- _deref_pbuc1=vbuz1 
  lda.z v
  sta VICII_MEMORY
  // [17] *((char *)CIA2) = main::block#1 -- _deref_pbuc1=vbuz1 
  lda.z block
  sta CIA2
  // [18] call end
  /* Reset screen colors */
  jsr end
  // main::@return
  // [19] return 
  rts
  // [20] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
__b2:
  // [21] call doplasma
/* Build page 1, then make it visible */
  // [62] phi from main::@2 to doplasma [phi:main::@2->doplasma]
  // [62] phi doplasma::scrn#13 = SCREEN1 [phi:main::@2->doplasma#0] -- pbuz1=pbuc1 
  lda #<SCREEN1
  sta.z doplasma.scrn
  lda #>SCREEN1
  sta.z doplasma.scrn+1
  jsr doplasma
  // main::@6
  // [22] *VICII_MEMORY = PAGE1 -- _deref_pbuc1=vbuc2 
  lda #PAGE1
  sta VICII_MEMORY
  // [23] call doplasma
/* Build page 2, then make it visible */
  // [62] phi from main::@6 to doplasma [phi:main::@6->doplasma]
  // [62] phi doplasma::scrn#13 = SCREEN2 [phi:main::@6->doplasma#0] -- pbuz1=pbuc1 
  lda #<SCREEN2
  sta.z doplasma.scrn
  lda #>SCREEN2
  sta.z doplasma.scrn+1
  jsr doplasma
  // main::@7
  // [24] *VICII_MEMORY = PAGE2 -- _deref_pbuc1=vbuc2 
  lda #PAGE2
  sta VICII_MEMORY
  // [25] main::count#1 = -- main::count#2 -- vwuz1=_dec_vwuz1 
  lda.z count
  bne !+
  dec.z count+1
!:
  dec.z count
  // [14] phi from main::@7 to main::@1 [phi:main::@7->main::@1]
  // [14] phi main::count#2 = main::count#1 [phi:main::@7->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] rand_state = 1 -- vwuz1=vwuc1 
  lda #<1
  sta.z rand_state
  lda #>1
  sta.z rand_state+1
  // [2] last_time = 0 -- vwuz1=vwuc1 
  sta.z last_time
  sta.z last_time+1
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call main
  // [6] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"
.segment Data
  .align $100
  sinetable: .byte $80, $7d, $7a, $77, $74, $70, $6d, $6a, $67, $64, $61, $5e, $5b, $58, $55, $52, $4f, $4d, $4a, $47, $44, $41, $3f, $3c, $39, $37, $34, $32, $2f, $2d, $2b, $28, $26, $24, $22, $20, $1e, $1c, $1a, $18, $16, $15, $13, $11, $10, $f, $d, $c, $b, $a, 8, 7, 6, 6, 5, 4, 3, 3, 2, 2, 2, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 3, 3, 4, 5, 6, 6, 7, 8, $a, $b, $c, $d, $f, $10, $11, $13, $15, $16, $18, $1a, $1c, $1e, $20, $22, $24, $26, $28, $2b, $2d, $2f, $32, $34, $37, $39, $3c, $3f, $41, $44, $47, $4a, $4d, $4f, $52, $55, $58, $5b, $5e, $61, $64, $67, $6a, $6d, $70, $74, $77, $7a, $7d, $80, $83, $86, $89, $8c, $90, $93, $96, $99, $9c, $9f, $a2, $a5, $a8, $ab, $ae, $b1, $b3, $b6, $b9, $bc, $bf, $c1, $c4, $c7, $c9, $cc, $ce, $d1, $d3, $d5, $d8, $da, $dc, $de, $e0, $e2, $e4, $e6, $e8, $ea, $eb, $ed, $ef, $f0, $f1, $f3, $f4, $f5, $f6, $f8, $f9, $fa, $fa, $fb, $fc, $fd, $fd, $fe, $fe, $fe, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $fe, $fe, $fe, $fd, $fd, $fc, $fb, $fa, $fa, $f9, $f8, $f6, $f5, $f4, $f3, $f1, $f0, $ef, $ed, $eb, $ea, $e8, $e6, $e4, $e2, $e0, $de, $dc, $da, $d8, $d5, $d3, $d1, $ce, $cc, $c9, $c7, $c4, $c1, $bf, $bc, $b9, $b6, $b3, $b1, $ae, $ab, $a8, $a5, $a2, $9f, $9c, $99, $96, $93, $90, $8c, $89, $86, $83
.segment Data
  xbuf: .fill $28, 0
.segment Data
  ybuf: .fill $19, 0
.segment Data
  bittab: .byte 1, 2, 4, 8, $10, $20, $40, $80

