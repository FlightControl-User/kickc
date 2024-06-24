  // Commodore 64 PRG executable file
.file [name="multiply-16bit-const.prg", type="prg", segments="Program"]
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
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_line_cursor = 4
  .label print_char_cursor_1 = 6
  .label print_line_cursor_1 = 8
    // code segment
.segment Code
  // print_str
// Print a zero-terminated string
// void print_str(__zp($a) char *str)
print_str: {

    // constants

    // variables

  .label str = $e
    // [59] print_char_cursor#42 = print_char_cursor#13 -- pbuz1=pbuz2 
  lda.z print_char_cursor_1
  sta.z print_char_cursor
  lda.z print_char_cursor_1+1
  sta.z print_char_cursor+1
  // [60] phi from print_str to print_str::@1 [phi:print_str->print_str::@1]
  // [60] phi print_char_cursor#1 = print_char_cursor#42 [phi:print_str->print_str::@1#0] -- register_copy 
  // [60] phi print_str::str#2 = decimal_digits_long [phi:print_str->print_str::@1#1] -- pbuz1=pbuc1 
  lda #<decimal_digits_long
  sta.z str
  lda #>decimal_digits_long
  sta.z str+1
  // print_str::@1
__b1:
  // [61] if(0!=*print_str::str#2) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [62] return 
  rts
  // print_str::@2
__b2:
  // [63] print_char::ch#0 = *print_str::str#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [64] call print_char
  jsr print_char
  // print_str::@3
  // [65] print_str::str#0 = ++ print_str::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [60] phi from print_str::@3 to print_str::@1 [phi:print_str::@3->print_str::@1]
  // [60] phi print_char_cursor#1 = print_char_cursor#24 [phi:print_str::@3->print_str::@1#0] -- register_copy 
  // [60] phi print_str::str#2 = print_str::str#0 [phi:print_str::@3->print_str::@1#1] -- register_copy 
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

    // [27] phi from print_ln print_ln::@2 to print_ln::@1 [phi:print_ln/print_ln::@2->print_ln::@1]
  // [27] phi print_line_cursor#10 = print_line_cursor#16 [phi:print_ln/print_ln::@2->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [28] print_line_cursor#0 = print_line_cursor#10 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor_1
  sta.z print_line_cursor
  lda #0
  adc.z print_line_cursor_1+1
  sta.z print_line_cursor+1
  // [29] if(print_line_cursor#0<print_char_cursor#1) goto print_ln::@2 -- pbuz1_lt_pbuz2_then_la1 
  cmp.z print_char_cursor+1
  bcc __b2
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b2
!:
  // print_ln::@return
  // [30] return 
  rts
  // print_ln::@2
__b2:
  // [31] print_line_cursor#26 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_line_cursor_1
  lda.z print_line_cursor+1
  sta.z print_line_cursor_1+1
  jmp __b1
}

    // code segment
.segment Code
  // print_ulong_decimal
// Print a unsigned long as DECIMAL
// void print_ulong_decimal(__zp(2) unsigned long w)
print_ulong_decimal: {

    // constants

    // variables

  .label w = $10
    // [21] ultoa::value#0 = print_ulong_decimal::w#0
  // [22] call ultoa
  // [38] phi from print_ulong_decimal to ultoa [phi:print_ulong_decimal->ultoa]
  jsr ultoa
  // [23] phi from print_ulong_decimal to print_ulong_decimal::@1 [phi:print_ulong_decimal->print_ulong_decimal::@1]
  // print_ulong_decimal::@1
  // [24] call print_str
  jsr print_str
  // print_ulong_decimal::@return
  // [25] return 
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

    // [73] *print_char_cursor#1 = print_char::ch#0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [74] print_char_cursor#24 = ++ print_char_cursor#1 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [75] return 
  rts
}

    // code segment
.segment Code
  // print_cls
// Clear the screen. Also resets current line/char cursor.
// void print_cls()
print_cls: {

    // constants

    // variables

    // [19] call memset
  // [32] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [20] return 
  rts
}

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(void *str, char c, unsigned int num)
memset: {

    // constants
  .const c = ' '
  .const num = $3e8
  .label str = print_screen
  .label end = str+num

    // variables

  .label dst = $14
    // [33] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [33] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [34] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [35] return 
  rts
  // memset::@2
__b2:
  // [36] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [37] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [33] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [33] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // ultoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void ultoa(__zp(2) unsigned long value, __zp($a) char *buffer, char radix)
ultoa: {

    // constants
  .const max_digits = $a

    // variables

  .label digit_value = $a
  .label buffer = $e
  .label value = $10
  .label digit = $16
    // [39] phi from ultoa to ultoa::@1 [phi:ultoa->ultoa::@1]
  // [39] phi ultoa::buffer#11 = decimal_digits_long [phi:ultoa->ultoa::@1#0] -- pbuz1=pbuc1 
  lda #<decimal_digits_long
  sta.z buffer
  lda #>decimal_digits_long
  sta.z buffer+1
  // [39] phi ultoa::started#2 = 0 [phi:ultoa->ultoa::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [39] phi ultoa::value#2 = ultoa::value#0 [phi:ultoa->ultoa::@1#2] -- register_copy 
  // [39] phi ultoa::digit#2 = 0 [phi:ultoa->ultoa::@1#3] -- vbuz1=vbuc1 
  txa
  sta.z digit
  // ultoa::@1
__b1:
  // [40] if(ultoa::digit#2<ultoa::max_digits#1-1) goto ultoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #max_digits-1
  bcc __b2
  // ultoa::@3
  // [41] ultoa::$11 = (char)ultoa::value#2 -- vbuaa=_byte_vduz1 
  lda.z value
  // [42] *ultoa::buffer#11 = DIGITS[ultoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuaa 
  tay
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // [43] ultoa::buffer#4 = ++ ultoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [44] *ultoa::buffer#4 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // ultoa::@return
  // [45] return 
  rts
  // ultoa::@2
__b2:
  // [46] ultoa::$10 = ultoa::digit#2 << 2 -- vbuaa=vbuz1_rol_2 
  lda.z digit
  asl
  asl
  // [47] ultoa::digit_value#0 = RADIX_DECIMAL_VALUES_LONG[ultoa::$10] -- vduz1=pduc1_derefidx_vbuaa 
  tay
  lda RADIX_DECIMAL_VALUES_LONG,y
  sta.z digit_value
  lda RADIX_DECIMAL_VALUES_LONG+1,y
  sta.z digit_value+1
  lda RADIX_DECIMAL_VALUES_LONG+2,y
  sta.z digit_value+2
  lda RADIX_DECIMAL_VALUES_LONG+3,y
  sta.z digit_value+3
  // [48] if(0!=ultoa::started#2) goto ultoa::@5 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b5
  // ultoa::@7
  // [49] if(ultoa::value#2>=ultoa::digit_value#0) goto ultoa::@5 -- vduz1_ge_vduz2_then_la1 
  lda.z value+3
  cmp.z digit_value+3
  bcc !+
  bne __b5
  lda.z value+2
  cmp.z digit_value+2
  bcc !+
  bne __b5
  lda.z value+1
  cmp.z digit_value+1
  bcc !+
  bne __b5
  lda.z value
  cmp.z digit_value
  bcs __b5
!:
  // [50] phi from ultoa::@7 to ultoa::@4 [phi:ultoa::@7->ultoa::@4]
  // [50] phi ultoa::buffer#14 = ultoa::buffer#11 [phi:ultoa::@7->ultoa::@4#0] -- register_copy 
  // [50] phi ultoa::started#4 = ultoa::started#2 [phi:ultoa::@7->ultoa::@4#1] -- register_copy 
  // [50] phi ultoa::value#6 = ultoa::value#2 [phi:ultoa::@7->ultoa::@4#2] -- register_copy 
  // ultoa::@4
__b4:
  // [51] ultoa::digit#1 = ++ ultoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [39] phi from ultoa::@4 to ultoa::@1 [phi:ultoa::@4->ultoa::@1]
  // [39] phi ultoa::buffer#11 = ultoa::buffer#14 [phi:ultoa::@4->ultoa::@1#0] -- register_copy 
  // [39] phi ultoa::started#2 = ultoa::started#4 [phi:ultoa::@4->ultoa::@1#1] -- register_copy 
  // [39] phi ultoa::value#2 = ultoa::value#6 [phi:ultoa::@4->ultoa::@1#2] -- register_copy 
  // [39] phi ultoa::digit#2 = ultoa::digit#1 [phi:ultoa::@4->ultoa::@1#3] -- register_copy 
  jmp __b1
  // ultoa::@5
__b5:
  // [52] ultoa_append::buffer#0 = ultoa::buffer#11
  // [53] ultoa_append::value#0 = ultoa::value#2
  // [54] ultoa_append::sub#0 = ultoa::digit_value#0
  // [55] call ultoa_append
  // [66] phi from ultoa::@5 to ultoa_append [phi:ultoa::@5->ultoa_append]
  jsr ultoa_append
  // [56] ultoa_append::return#0 = ultoa_append::value#2
  // ultoa::@6
  // [57] ultoa::value#1 = ultoa_append::return#0
  // [58] ultoa::buffer#5 = ++ ultoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [50] phi from ultoa::@6 to ultoa::@4 [phi:ultoa::@6->ultoa::@4]
  // [50] phi ultoa::buffer#14 = ultoa::buffer#5 [phi:ultoa::@6->ultoa::@4#0] -- register_copy 
  // [50] phi ultoa::started#4 = 1 [phi:ultoa::@6->ultoa::@4#1] -- vbuxx=vbuc1 
  ldx #1
  // [50] phi ultoa::value#6 = ultoa::value#1 [phi:ultoa::@6->ultoa::@4#2] -- register_copy 
  jmp __b4
}

    // code segment
.segment Code
  // ultoa_append
// Used to convert a single digit of an unsigned number value to a string representation
// Counts a single digit up from '0' as long as the value is larger than sub.
// Each time the digit is increased sub is subtracted from value.
// - buffer : pointer to the char that receives the digit
// - value : The value where the digit will be derived from
// - sub : the value of a '1' in the digit. Subtracted continually while the digit is increased.
//        (For decimal the subs used are 10000, 1000, 100, 10, 1)
// returns : the value reduced by sub * digit so that it is less than sub.
// __zp(2) unsigned long ultoa_append(__zp($a) char *buffer, __zp(2) unsigned long value, __zp(6) unsigned long sub)
ultoa_append: {

    // constants

    // variables

  .label sub = $a
  .label buffer = $e
  .label value = $10
  .label return = $10
    // [67] phi from ultoa_append to ultoa_append::@1 [phi:ultoa_append->ultoa_append::@1]
  // [67] phi ultoa_append::digit#2 = 0 [phi:ultoa_append->ultoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [67] phi ultoa_append::value#2 = ultoa_append::value#0 [phi:ultoa_append->ultoa_append::@1#1] -- register_copy 
  // ultoa_append::@1
__b1:
  // [68] if(ultoa_append::value#2>=ultoa_append::sub#0) goto ultoa_append::@2 -- vduz1_ge_vduz2_then_la1 
  lda.z value+3
  cmp.z sub+3
  bcc !+
  bne __b2
  lda.z value+2
  cmp.z sub+2
  bcc !+
  bne __b2
  lda.z value+1
  cmp.z sub+1
  bcc !+
  bne __b2
  lda.z value
  cmp.z sub
  bcs __b2
!:
  // ultoa_append::@3
  // [69] *ultoa_append::buffer#0 = DIGITS[ultoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // ultoa_append::@return
  // [70] return 
  rts
  // ultoa_append::@2
__b2:
  // [71] ultoa_append::digit#1 = ++ ultoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [72] ultoa_append::value#1 = ultoa_append::value#2 - ultoa_append::sub#0 -- vduz1=vduz1_minus_vduz2 
  lda.z value
  sec
  sbc.z sub
  sta.z value
  lda.z value+1
  sbc.z sub+1
  sta.z value+1
  lda.z value+2
  sbc.z sub+2
  sta.z value+2
  lda.z value+3
  sbc.z sub+3
  sta.z value+3
  // [67] phi from ultoa_append::@2 to ultoa_append::@1 [phi:ultoa_append::@2->ultoa_append::@1]
  // [67] phi ultoa_append::digit#2 = ultoa_append::digit#1 [phi:ultoa_append::@2->ultoa_append::@1#0] -- register_copy 
  // [67] phi ultoa_append::value#2 = ultoa_append::value#1 [phi:ultoa_append::@2->ultoa_append::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__5 = $10
  .label main__6 = $10
  .label main__7 = $10
  .label main__8 = $10
  .label main__9 = $10
  .label i = $17
  .label main__10 = $10
  .label main__11 = $10
    // [1] call print_cls
  // [18] phi from main to print_cls [phi:main->print_cls]
  jsr print_cls
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi print_char_cursor#13 = print_screen#0 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor_1
  lda #>print_screen
  sta.z print_char_cursor_1+1
  // [2] phi print_line_cursor#16 = print_screen#0 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor_1
  lda #>print_screen
  sta.z print_line_cursor_1+1
  // [2] phi main::i#2 = 0 [phi:main->main::@1#2] -- vduz1=vduc1 
  lda #<0
  sta.z i
  sta.z i+1
  lda #<0>>$10
  sta.z i+2
  lda #>0>>$10
  sta.z i+3
  // main::@1
__b1:
  // [3] if(main::i#2<$d02) goto main::@2 -- vduz1_lt_vduc1_then_la1 
  lda.z i+3
  cmp #>$d02>>$10
  bcc __b2
  bne !+
  lda.z i+2
  cmp #<$d02>>$10
  bcc __b2
  bne !+
  lda.z i+1
  cmp #>$d02
  bcc __b2
  bne !+
  lda.z i
  cmp #<$d02
  bcc __b2
!:
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] main::$5 = main::i#2 << 4 -- vduz1=vduz2_rol_4 
  lda.z i
  asl
  sta.z main__5
  lda.z i+1
  rol
  sta.z main__5+1
  lda.z i+2
  rol
  sta.z main__5+2
  lda.z i+3
  rol
  sta.z main__5+3
  asl.z main__5
  rol.z main__5+1
  rol.z main__5+2
  rol.z main__5+3
  asl.z main__5
  rol.z main__5+1
  rol.z main__5+2
  rol.z main__5+3
  asl.z main__5
  rol.z main__5+1
  rol.z main__5+2
  rol.z main__5+3
  // [6] main::$6 = main::$5 + main::i#2 -- vduz1=vduz1_plus_vduz2 
  clc
  lda.z main__6
  adc.z i
  sta.z main__6
  lda.z main__6+1
  adc.z i+1
  sta.z main__6+1
  lda.z main__6+2
  adc.z i+2
  sta.z main__6+2
  lda.z main__6+3
  adc.z i+3
  sta.z main__6+3
  // [7] main::$7 = main::$6 << 2 -- vduz1=vduz1_rol_2 
  asl.z main__7
  rol.z main__7+1
  rol.z main__7+2
  rol.z main__7+3
  asl.z main__7
  rol.z main__7+1
  rol.z main__7+2
  rol.z main__7+3
  // [8] main::$8 = main::$7 + main::i#2 -- vduz1=vduz1_plus_vduz2 
  clc
  lda.z main__8
  adc.z i
  sta.z main__8
  lda.z main__8+1
  adc.z i+1
  sta.z main__8+1
  lda.z main__8+2
  adc.z i+2
  sta.z main__8+2
  lda.z main__8+3
  adc.z i+3
  sta.z main__8+3
  // [9] main::$9 = main::$8 << 2 -- vduz1=vduz1_rol_2 
  asl.z main__9
  rol.z main__9+1
  rol.z main__9+2
  rol.z main__9+3
  asl.z main__9
  rol.z main__9+1
  rol.z main__9+2
  rol.z main__9+3
  // [10] main::$10 = main::$9 + main::i#2 -- vduz1=vduz1_plus_vduz2 
  clc
  lda.z main__10
  adc.z i
  sta.z main__10
  lda.z main__10+1
  adc.z i+1
  sta.z main__10+1
  lda.z main__10+2
  adc.z i+2
  sta.z main__10+2
  lda.z main__10+3
  adc.z i+3
  sta.z main__10+3
  // [11] main::$11 = main::$10 << 1 -- vduz1=vduz1_rol_1 
  asl.z main__11
  rol.z main__11+1
  rol.z main__11+2
  rol.z main__11+3
  // [12] print_ulong_decimal::w#0 = main::$11 + main::i#2 -- vduz1=vduz1_plus_vduz2 
  clc
  lda.z print_ulong_decimal.w
  adc.z i
  sta.z print_ulong_decimal.w
  lda.z print_ulong_decimal.w+1
  adc.z i+1
  sta.z print_ulong_decimal.w+1
  lda.z print_ulong_decimal.w+2
  adc.z i+2
  sta.z print_ulong_decimal.w+2
  lda.z print_ulong_decimal.w+3
  adc.z i+3
  sta.z print_ulong_decimal.w+3
  // [13] call print_ulong_decimal
  jsr print_ulong_decimal
  // [14] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [15] call print_ln
  // [26] phi from main::@3 to print_ln [phi:main::@3->print_ln]
  jsr print_ln
  // main::@4
  // [16] main::i#1 = main::i#2 + $14d -- vduz1=vduz1_plus_vwuc1 
  clc
  lda.z i
  adc #<$14d
  sta.z i
  lda.z i+1
  adc #>$14d
  sta.z i+1
  lda.z i+2
  adc #0
  sta.z i+2
  lda.z i+3
  adc #0
  sta.z i+3
  // [17] print_line_cursor#27 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_line_cursor_1
  lda.z print_line_cursor+1
  sta.z print_line_cursor_1+1
  // [2] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [2] phi print_char_cursor#13 = print_line_cursor#0 [phi:main::@4->main::@1#0] -- register_copy 
  // [2] phi print_line_cursor#16 = print_line_cursor#27 [phi:main::@4->main::@1#1] -- register_copy 
  // [2] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#2] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  // The digits used for numbers
  DIGITS: .text "0123456789abcdef"
.segment Data
  // Values of decimal digits
  RADIX_DECIMAL_VALUES_LONG: .dword $3b9aca00, $5f5e100, $989680, $f4240, $186a0, $2710, $3e8, $64, $a
.segment Data
  // Digits used for storing the decimal unsigned int
  decimal_digits_long: .fill $b, 0

