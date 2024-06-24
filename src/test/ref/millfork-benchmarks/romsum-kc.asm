  // Commodore 64 PRG executable file
.file [name="romsum-kc.prg", type="prg", segments="Program"]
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
  .label rom = $e000
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_line_cursor = 4
  .label Ticks_1 = 6
  .label last_time = 8
  .label Ticks = $a
    // code segment
.segment Code
  // print_str
// Print a zero-terminated string
// void print_str(__zp(4) char *str)
print_str: {

    // constants

    // variables

  .label str = $c
    // [80] phi from print_str to print_str::@1 [phi:print_str->print_str::@1]
  // [80] phi print_char_cursor#1 = print_char_cursor#54 [phi:print_str->print_str::@1#0] -- register_copy 
  // [80] phi print_str::str#2 = decimal_digits [phi:print_str->print_str::@1#1] -- pbuz1=pbuc1 
  lda #<decimal_digits
  sta.z str
  lda #>decimal_digits
  sta.z str+1
  // print_str::@1
__b1:
  // [81] if(0!=*print_str::str#2) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [82] return 
  rts
  // print_str::@2
__b2:
  // [83] print_char::ch#0 = *print_str::str#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [84] call print_char
  // [101] phi from print_str::@2 to print_char [phi:print_str::@2->print_char]
  // [101] phi print_char_cursor#36 = print_char_cursor#1 [phi:print_str::@2->print_char#0] -- register_copy 
  // [101] phi print_char::ch#3 = print_char::ch#0 [phi:print_str::@2->print_char#1] -- register_copy 
  jsr print_char
  // print_str::@3
  // [85] print_str::str#0 = ++ print_str::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [80] phi from print_str::@3 to print_str::@1 [phi:print_str::@3->print_str::@1]
  // [80] phi print_char_cursor#1 = print_char_cursor#12 [phi:print_str::@3->print_str::@1#0] -- register_copy 
  // [80] phi print_str::str#2 = print_str::str#0 [phi:print_str::@3->print_str::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // print_ln
// Print a newline
// void print_ln()
print_ln: {

    // constants

    // variables

    // [49] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [49] phi print_line_cursor#10 = print_line_cursor#22 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [50] print_line_cursor#0 = print_line_cursor#10 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [51] if(print_line_cursor#0<print_char_cursor#49) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [52] return 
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

  .label w = $10
    // [53] print_uchar::b#0 = byte1  print_uint::w#0 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [54] call print_uchar
  // [86] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [86] phi print_char_cursor#52 = print_char_cursor#54 [phi:print_uint->print_uchar#0] -- register_copy 
  // [86] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_uint->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [55] print_uchar::b#1 = byte0  print_uint::w#0 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [56] call print_uchar
  // [86] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [86] phi print_char_cursor#52 = print_char_cursor#12 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  // [86] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [57] return 
  rts
}

    // code segment
.segment Code
  // print_uint_decimal
// Print a unsigned int as DECIMAL
// void print_uint_decimal(__zp(2) unsigned int w)
print_uint_decimal: {

    // constants

    // variables

  .label w = $10
    // [43] utoa::value#0 = print_uint_decimal::w#0
  // [44] call utoa
  // [58] phi from print_uint_decimal to utoa [phi:print_uint_decimal->utoa]
  jsr utoa
  // [45] phi from print_uint_decimal to print_uint_decimal::@1 [phi:print_uint_decimal->print_uint_decimal::@1]
  // print_uint_decimal::@1
  // [46] call print_str
  // [79] phi from print_uint_decimal::@1 to print_str [phi:print_uint_decimal::@1->print_str]
  jsr print_str
  // print_uint_decimal::@return
  // [47] return 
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

    // [87] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [88] print_char::ch#1 = DIGITS[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda DIGITS,y
  // [89] call print_char
// Table of hexadecimal digits
  // [101] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [101] phi print_char_cursor#36 = print_char_cursor#52 [phi:print_uchar->print_char#0] -- register_copy 
  // [101] phi print_char::ch#3 = print_char::ch#1 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [90] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [91] print_char::ch#2 = DIGITS[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  // [92] call print_char
  // [101] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [101] phi print_char_cursor#36 = print_char_cursor#12 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [101] phi print_char::ch#3 = print_char::ch#2 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [93] return 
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

    // [102] *print_char_cursor#36 = print_char::ch#3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [103] print_char_cursor#12 = ++ print_char_cursor#36 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [104] return 
  rts
}

    // code segment
.segment Code
  // utoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void utoa(__zp(2) unsigned int value, __zp(8) char *buffer, char radix)
utoa: {

    // constants
  .const max_digits = 5

    // variables

  .label digit_value = $c
  .label buffer = $e
  .label value = $10
  .label digit = $12
    // [59] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
  // [59] phi utoa::buffer#11 = decimal_digits [phi:utoa->utoa::@1#0] -- pbuz1=pbuc1 
  lda #<decimal_digits
  sta.z buffer
  lda #>decimal_digits
  sta.z buffer+1
  // [59] phi utoa::started#2 = 0 [phi:utoa->utoa::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [59] phi utoa::value#2 = utoa::value#0 [phi:utoa->utoa::@1#2] -- register_copy 
  // [59] phi utoa::digit#2 = 0 [phi:utoa->utoa::@1#3] -- vbuz1=vbuc1 
  txa
  sta.z digit
  // utoa::@1
__b1:
  // [60] if(utoa::digit#2<utoa::max_digits#1-1) goto utoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #max_digits-1
  bcc __b2
  // utoa::@3
  // [61] utoa::$11 = (char)utoa::value#2 -- vbuxx=_byte_vwuz1 
  ldx.z value
  // [62] *utoa::buffer#11 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [63] utoa::buffer#4 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [64] *utoa::buffer#4 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // utoa::@return
  // [65] return 
  rts
  // utoa::@2
__b2:
  // [66] utoa::$10 = utoa::digit#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z digit
  asl
  // [67] utoa::digit_value#0 = RADIX_DECIMAL_VALUES[utoa::$10] -- vwuz1=pwuc1_derefidx_vbuaa 
  tay
  lda RADIX_DECIMAL_VALUES,y
  sta.z digit_value
  lda RADIX_DECIMAL_VALUES+1,y
  sta.z digit_value+1
  // [68] if(0!=utoa::started#2) goto utoa::@5 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b5
  // utoa::@7
  // [69] if(utoa::value#2>=utoa::digit_value#0) goto utoa::@5 -- vwuz1_ge_vwuz2_then_la1 
  cmp.z value+1
  bne !+
  lda.z digit_value
  cmp.z value
  beq __b5
!:
  bcc __b5
  // [70] phi from utoa::@7 to utoa::@4 [phi:utoa::@7->utoa::@4]
  // [70] phi utoa::buffer#14 = utoa::buffer#11 [phi:utoa::@7->utoa::@4#0] -- register_copy 
  // [70] phi utoa::started#4 = utoa::started#2 [phi:utoa::@7->utoa::@4#1] -- register_copy 
  // [70] phi utoa::value#6 = utoa::value#2 [phi:utoa::@7->utoa::@4#2] -- register_copy 
  // utoa::@4
__b4:
  // [71] utoa::digit#1 = ++ utoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [59] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
  // [59] phi utoa::buffer#11 = utoa::buffer#14 [phi:utoa::@4->utoa::@1#0] -- register_copy 
  // [59] phi utoa::started#2 = utoa::started#4 [phi:utoa::@4->utoa::@1#1] -- register_copy 
  // [59] phi utoa::value#2 = utoa::value#6 [phi:utoa::@4->utoa::@1#2] -- register_copy 
  // [59] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@4->utoa::@1#3] -- register_copy 
  jmp __b1
  // utoa::@5
__b5:
  // [72] utoa_append::buffer#0 = utoa::buffer#11
  // [73] utoa_append::value#0 = utoa::value#2
  // [74] utoa_append::sub#0 = utoa::digit_value#0
  // [75] call utoa_append
  // [94] phi from utoa::@5 to utoa_append [phi:utoa::@5->utoa_append]
  jsr utoa_append
  // [76] utoa_append::return#0 = utoa_append::value#2
  // utoa::@6
  // [77] utoa::value#1 = utoa_append::return#0
  // [78] utoa::buffer#5 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [70] phi from utoa::@6 to utoa::@4 [phi:utoa::@6->utoa::@4]
  // [70] phi utoa::buffer#14 = utoa::buffer#5 [phi:utoa::@6->utoa::@4#0] -- register_copy 
  // [70] phi utoa::started#4 = 1 [phi:utoa::@6->utoa::@4#1] -- vbuxx=vbuc1 
  ldx #1
  // [70] phi utoa::value#6 = utoa::value#1 [phi:utoa::@6->utoa::@4#2] -- register_copy 
  jmp __b4
}

    // code segment
.segment Code
  // utoa_append
// Used to convert a single digit of an unsigned number value to a string representation
// Counts a single digit up from '0' as long as the value is larger than sub.
// Each time the digit is increased sub is subtracted from value.
// - buffer : pointer to the char that receives the digit
// - value : The value where the digit will be derived from
// - sub : the value of a '1' in the digit. Subtracted continually while the digit is increased.
//        (For decimal the subs used are 10000, 1000, 100, 10, 1)
// returns : the value reduced by sub * digit so that it is less than sub.
// __zp(2) unsigned int utoa_append(__zp(8) char *buffer, __zp(2) unsigned int value, __zp(4) unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label sub = $c
  .label buffer = $e
  .label value = $10
  .label return = $10
    // [95] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [95] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [95] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [96] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwuz1_ge_vwuz2_then_la1 
  lda.z sub+1
  cmp.z value+1
  bne !+
  lda.z sub
  cmp.z value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [97] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [98] return 
  rts
  // utoa_append::@2
__b2:
  // [99] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [100] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z value
  sec
  sbc.z sub
  sta.z value
  lda.z value+1
  sbc.z sub+1
  sta.z value+1
  // [95] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [95] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [95] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
  jmp __b1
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
  // [22] return 
  rts
}

    // code segment
.segment Code
  // end
// void end()
end: {

    // constants

    // variables

    // [23] Ticks#0 = last_time -- vwuz1=vwuz2 
  lda.z last_time
  sta.z Ticks
  lda.z last_time+1
  sta.z Ticks+1
  // [24] call start
  jsr start
  // end::@1
  // [25] last_time = last_time - Ticks#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z last_time
  sec
  sbc.z Ticks
  sta.z last_time
  lda.z last_time+1
  sbc.z Ticks+1
  sta.z last_time+1
  // [26] Ticks#1 = last_time -- vwuz1=vwuz2 
  lda.z last_time
  sta.z Ticks_1
  lda.z last_time+1
  sta.z Ticks_1+1
  // [27] print_uint::w#0 = Ticks#1
  // [28] call print_uint
  jsr print_uint
  // [29] phi from end::@1 to end::@2 [phi:end::@1->end::@2]
  // end::@2
  // [30] call print_ln
  // [48] phi from end::@2 to print_ln [phi:end::@2->print_ln]
  // [48] phi print_char_cursor#49 = print_char_cursor#12 [phi:end::@2->print_ln#0] -- register_copy 
  jsr print_ln
  // end::@return
  // [31] return 
  rts
}

    // code segment
.segment Code
  // sum
// __zp(2) unsigned int sum()
sum: {

    // constants

    // variables

  .label p = $e
  .label s = $10
  .label return = $10
    // [33] phi from sum to sum::@1 [phi:sum->sum::@1]
  // [33] phi sum::p#5 = rom [phi:sum->sum::@1#0] -- pbuz1=pbuc1 
  lda #<rom
  sta.z p
  lda #>rom
  sta.z p+1
  // [33] phi sum::s#3 = 0 [phi:sum->sum::@1#1] -- vwuz1=vbuc1 
  lda #<0
  sta.z s
  sta.z s+1
  // [33] phi sum::page#3 = 0 [phi:sum->sum::@1#2] -- vbuxx=vbuc1 
  tax
/* doing it page-by-page is faster than doing just one huge loop */
  // sum::@1
__b1:
  // [34] if(sum::page#3<$20) goto sum::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$20
  bcc __b3
  // sum::@return
  // [35] return 
  rts
  // [36] phi from sum::@1 to sum::@2 [phi:sum::@1->sum::@2]
__b3:
  // [36] phi sum::s#4 = sum::s#3 [phi:sum::@1->sum::@2#0] -- register_copy 
  // [36] phi sum::i#3 = 0 [phi:sum::@1->sum::@2#1] -- vbuyy=vbuc1 
  ldy #0
  // [36] phi from sum::@2 to sum::@2 [phi:sum::@2->sum::@2]
  // [36] phi sum::s#4 = sum::s#2 [phi:sum::@2->sum::@2#0] -- register_copy 
  // [36] phi sum::i#3 = sum::i#2 [phi:sum::@2->sum::@2#1] -- register_copy 
  // sum::@2
__b2:
  // [37] sum::tmp#1 = sum::p#5[sum::i#3] -- vbuaa=pbuz1_derefidx_vbuyy 
  lda (p),y
  // [38] sum::s#2 = sum::s#4 + sum::tmp#1 -- vwuz1=vwuz1_plus_vbuaa 
  clc
  adc.z s
  sta.z s
  bcc !+
  inc.z s+1
!:
  // [39] sum::i#2 = ++ sum::i#3 -- vbuyy=_inc_vbuyy 
  iny
  // [40] if(0!=sum::i#2) goto sum::@2 -- 0_neq_vbuyy_then_la1 
  cpy #0
  bne __b2
  // sum::@3
  // [41] sum::p#2 = sum::p#5 + $100 -- pbuz1=pbuz1_plus_vwuc1 
  lda.z p
  clc
  adc #<$100
  sta.z p
  lda.z p+1
  adc #>$100
  sta.z p+1
  // [42] sum::page#2 = ++ sum::page#3 -- vbuxx=_inc_vbuxx 
  inx
  // [33] phi from sum::@3 to sum::@1 [phi:sum::@3->sum::@1]
  // [33] phi sum::p#5 = sum::p#2 [phi:sum::@3->sum::@1#0] -- register_copy 
  // [33] phi sum::s#3 = sum::s#2 [phi:sum::@3->sum::@1#1] -- register_copy 
  // [33] phi sum::page#3 = sum::page#2 [phi:sum::@3->sum::@1#2] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// int main()
main: {

    // constants

    // variables

  .label i = $13
    // [6] call start
  jsr start
  // [7] phi from main to main::@1 [phi:main->main::@1]
  // [7] phi print_line_cursor#22 = print_screen#0 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [7] phi print_char_cursor#54 = print_screen#0 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [7] phi main::i#3 = 0 [phi:main->main::@1#2] -- vwuz1=vbuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // main::@1
__b1:
  // [8] if(main::i#3<6) goto main::@2 -- vwuz1_lt_vbuc1_then_la1 
  lda.z i+1
  bne !+
  lda.z i
  cmp #6
  bcc __b2
!:
  // [9] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // main::@3
  // [10] call end
  jsr end
  // main::@return
  // [11] return 
  rts
  // [12] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
__b2:
  // [13] call sum
  // [32] phi from main::@2 to sum [phi:main::@2->sum]
  jsr sum
  // [14] sum::return#2 = sum::s#3
  // main::@4
  // [15] print_uint_decimal::w#0 = sum::return#2
  // [16] call print_uint_decimal
  jsr print_uint_decimal
  // [17] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [18] call print_ln
  // [48] phi from main::@5 to print_ln [phi:main::@5->print_ln]
  // [48] phi print_char_cursor#49 = print_char_cursor#1 [phi:main::@5->print_ln#0] -- register_copy 
  jsr print_ln
  // main::@6
  // [19] main::i#2 = ++ main::i#3 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [20] print_char_cursor#73 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [7] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [7] phi print_line_cursor#22 = print_line_cursor#0 [phi:main::@6->main::@1#0] -- register_copy 
  // [7] phi print_char_cursor#54 = print_char_cursor#73 [phi:main::@6->main::@1#1] -- register_copy 
  // [7] phi main::i#3 = main::i#2 [phi:main::@6->main::@1#2] -- register_copy 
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
  // The digits used for numbers
  DIGITS: .text "0123456789abcdef"
.segment Data
  // Values of decimal digits
  RADIX_DECIMAL_VALUES: .word $2710, $3e8, $64, $a
.segment Data
  // Digits used for storing the decimal unsigned int
  decimal_digits: .fill 6, 0

