  // Commodore 64 PRG executable file
.file [name="sieve-kc.prg", type="prg", segments="Program"]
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
  .label COUNT = $4000
  .label SQRT_COUNT = $80
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_line_cursor = 4
  .label Ticks_1 = 6
  .label last_time = 8
  .label Ticks = $a
    // code segment
.segment Code
  // print_ln
// Print a newline
// void print_ln()
print_ln: {

    // constants

    // variables

    // [63] phi from print_ln to print_ln::@1 [phi:print_ln->print_ln::@1]
  // [63] phi print_line_cursor#9 = print_screen#0 [phi:print_ln->print_ln::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [63] phi from print_ln::@1 to print_ln::@1 [phi:print_ln::@1->print_ln::@1]
  // [63] phi print_line_cursor#9 = print_line_cursor#0 [phi:print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [64] print_line_cursor#0 = print_line_cursor#9 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [65] if(print_line_cursor#0<print_char_cursor#27) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [66] return 
  rts
}

    // code segment
.segment Code
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp(6) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = $c
    // [57] print_uchar::b#0 = byte1  print_uint::w#0 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [58] call print_uchar
  // [67] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [67] phi print_char_cursor#37 = print_screen#0 [phi:print_uint->print_uchar#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [67] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_uint->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [59] print_uchar::b#1 = byte0  print_uint::w#0 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [60] call print_uchar
  // [67] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [67] phi print_char_cursor#37 = print_char_cursor#27 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  // [67] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [61] return 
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

    // [68] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [69] print_char::ch#0 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [70] call print_char
// Table of hexadecimal digits
  // [75] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [75] phi print_char_cursor#26 = print_char_cursor#37 [phi:print_uchar->print_char#0] -- register_copy 
  // [75] phi print_char::ch#2 = print_char::ch#0 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [71] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [72] print_char::ch#1 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [73] call print_char
  // [75] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [75] phi print_char_cursor#26 = print_char_cursor#27 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [75] phi print_char::ch#2 = print_char::ch#1 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [74] return 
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

    // [76] *print_char_cursor#26 = print_char::ch#2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [77] print_char_cursor#27 = ++ print_char_cursor#26 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [78] return 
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
  // [31] return 
  rts
}

    // code segment
.segment Code
  // end
// void end()
end: {

    // constants

    // variables

    // [48] Ticks#0 = last_time -- vwuz1=vwuz2 
  lda.z last_time
  sta.z Ticks
  lda.z last_time+1
  sta.z Ticks+1
  // [49] call start
  jsr start
  // end::@1
  // [50] last_time = last_time - Ticks#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z last_time
  sec
  sbc.z Ticks
  sta.z last_time
  lda.z last_time+1
  sbc.z Ticks+1
  sta.z last_time+1
  // [51] Ticks#1 = last_time -- vwuz1=vwuz2 
  lda.z last_time
  sta.z Ticks_1
  lda.z last_time+1
  sta.z Ticks_1+1
  // [52] print_uint::w#0 = Ticks#1
  // [53] call print_uint
  jsr print_uint
  // [54] phi from end::@1 to end::@2 [phi:end::@1->end::@2]
  // end::@2
  // [55] call print_ln
  // [62] phi from end::@2 to print_ln [phi:end::@2->print_ln]
  jsr print_ln
  // end::@return
  // [56] return 
  rts
}

    // code segment
.segment Code
  // round
// void round()
round: {

    // constants

    // variables

  .label p = $e
  .label S = $10
    // [33] phi from round to round::@1 [phi:round->round::@1]
  // [33] phi round::p#2 = Sieve [phi:round->round::@1#0] -- pbuz1=pbuc1 
  lda #<Sieve
  sta.z p
  lda #>Sieve
  sta.z p+1
  // round::@1
__b1:
  // [34] if(round::p#2<Sieve+COUNT) goto round::@2 -- pbuz1_lt_pbuc1_then_la1 
  lda.z p+1
  cmp #>Sieve+COUNT
  bcc __b2
  bne !+
  lda.z p
  cmp #<Sieve+COUNT
  bcc __b2
!:
  // [35] phi from round::@1 to round::@3 [phi:round::@1->round::@3]
  // [35] phi round::I#3 = 2 [phi:round::@1->round::@3#0] -- vbuxx=vbuc1 
  ldx #2
  // round::@3
__b3:
  // [36] if(round::I#3<SQRT_COUNT) goto round::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #SQRT_COUNT
  bcc __b4
  // round::@return
  // [37] return 
  rts
  // round::@4
__b4:
  // [38] if(Sieve[round::I#3]!=0) goto round::@5 -- pbuc1_derefidx_vbuxx_neq_0_then_la1 
  lda Sieve,x
  cmp #0
  bne __b5
  // round::@8
  // [39] round::$4 = round::I#3 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [40] round::S#1 = Sieve + round::$4 -- pbuz1=pbuc1_plus_vbuaa 
  clc
  adc #<Sieve
  sta.z S
  lda #>Sieve
  adc #0
  sta.z S+1
  // [41] phi from round::@7 round::@8 to round::@6 [phi:round::@7/round::@8->round::@6]
  // [41] phi round::S#3 = round::S#2 [phi:round::@7/round::@8->round::@6#0] -- register_copy 
  // round::@6
__b6:
  // [42] if(round::S#3<Sieve+COUNT) goto round::@7 -- pbuz1_lt_pbuc1_then_la1 
  lda.z S+1
  cmp #>Sieve+COUNT
  bcc __b7
  bne !+
  lda.z S
  cmp #<Sieve+COUNT
  bcc __b7
!:
  // round::@5
__b5:
  // [43] round::I#2 = ++ round::I#3 -- vbuxx=_inc_vbuxx 
  inx
  // [35] phi from round::@5 to round::@3 [phi:round::@5->round::@3]
  // [35] phi round::I#3 = round::I#2 [phi:round::@5->round::@3#0] -- register_copy 
  jmp __b3
  // round::@7
__b7:
  // [44] *round::S#3 = 1 -- _deref_pbuz1=vbuc1 
  lda #1
  ldy #0
  sta (S),y
  // [45] round::S#2 = round::S#3 + round::I#3 -- pbuz1=pbuz1_plus_vbuxx 
  txa
  clc
  adc.z S
  sta.z S
  bcc !+
  inc.z S+1
!:
  jmp __b6
  // round::@2
__b2:
  // [46] *round::p#2 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (p),y
  // [47] round::p#1 = ++ round::p#2 -- pbuz1=_inc_pbuz1 
  inc.z p
  bne !+
  inc.z p+1
!:
  // [33] phi from round::@2 to round::@1 [phi:round::@2->round::@1]
  // [33] phi round::p#2 = round::p#1 [phi:round::@2->round::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// int main()
main: {

    // constants

    // variables

    // [6] call start
  jsr start
  // [7] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [8] call round
  // [32] phi from main::@1 to round [phi:main::@1->round]
  jsr round
  // [9] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [10] call round
  // [32] phi from main::@2 to round [phi:main::@2->round]
  jsr round
  // [11] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [12] call round
  // [32] phi from main::@3 to round [phi:main::@3->round]
  jsr round
  // [13] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [14] call round
  // [32] phi from main::@4 to round [phi:main::@4->round]
  jsr round
  // [15] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [16] call round
  // [32] phi from main::@5 to round [phi:main::@5->round]
  jsr round
  // [17] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [18] call round
  // [32] phi from main::@6 to round [phi:main::@6->round]
  jsr round
  // [19] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [20] call round
  // [32] phi from main::@7 to round [phi:main::@7->round]
  jsr round
  // [21] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [22] call round
  // [32] phi from main::@8 to round [phi:main::@8->round]
  jsr round
  // [23] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [24] call round
  // [32] phi from main::@9 to round [phi:main::@9->round]
  jsr round
  // [25] phi from main::@9 to main::@10 [phi:main::@9->main::@10]
  // main::@10
  // [26] call round
  // [32] phi from main::@10 to round [phi:main::@10->round]
  jsr round
  // [27] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [28] call end
  jsr end
  // main::@return
  // [29] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] last_time = 0 -- vwuz1=vwuc1 
  lda #<0
  sta.z last_time
  sta.z last_time+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [5] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"
.segment Data
  .align $100
  Sieve: .fill COUNT, 0

