  // Commodore 64 PRG executable file
.file [name="primes-1000-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Calculates the 1000 first primes
// From A Comparison of Language Speed, The Transactor, March 1987, Volume 7, Issue 5
// http://csbruce.com/cbm/transactor/pdfs/trans_v7_i05.pdf
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label test_last = 4
  .label test_idx = 5
  .label prime_idx = 6
  .label potential = 8
    // code segment
.segment Code
  // print_str
// Print a zero-terminated string
// void print_str(__zp(9) char *str)
print_str: {

    // constants

    // variables

  .label str = $c
    // [100] phi from print_str to print_str::@1 [phi:print_str->print_str::@1]
  // [100] phi print_char_cursor#1 = print_char_cursor#34 [phi:print_str->print_str::@1#0] -- register_copy 
  // [100] phi print_str::str#2 = decimal_digits [phi:print_str->print_str::@1#1] -- pbuz1=pbuc1 
  lda #<decimal_digits
  sta.z str
  lda #>decimal_digits
  sta.z str+1
  // print_str::@1
__b1:
  // [101] if(0!=*print_str::str#2) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [102] return 
  rts
  // print_str::@2
__b2:
  // [103] print_char::ch#0 = *print_str::str#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [104] call print_char
  // [57] phi from print_str::@2 to print_char [phi:print_str::@2->print_char]
  // [57] phi print_char::ch#2 = print_char::ch#0 [phi:print_str::@2->print_char#0] -- register_copy 
  jsr print_char
  // print_str::@3
  // [105] print_str::str#0 = ++ print_str::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [100] phi from print_str::@3 to print_str::@1 [phi:print_str::@3->print_str::@1]
  // [100] phi print_char_cursor#1 = print_char_cursor#17 [phi:print_str::@3->print_str::@1#0] -- register_copy 
  // [100] phi print_str::str#2 = print_str::str#0 [phi:print_str::@3->print_str::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // print_uint_decimal
// Print a unsigned int as DECIMAL
// void print_uint_decimal(__zp($10) unsigned int w)
print_uint_decimal: {

    // constants

    // variables

  .label w = $16
    // [52] utoa::value#0 = print_uint_decimal::w#0 -- vwuz1=vwuz2 
  lda.z w
  sta.z utoa.value
  lda.z w+1
  sta.z utoa.value+1
  // [53] call utoa
  // [78] phi from print_uint_decimal to utoa [phi:print_uint_decimal->utoa]
  jsr utoa
  // [54] phi from print_uint_decimal to print_uint_decimal::@1 [phi:print_uint_decimal->print_uint_decimal::@1]
  // print_uint_decimal::@1
  // [55] call print_str
  // [99] phi from print_uint_decimal::@1 to print_str [phi:print_uint_decimal::@1->print_str]
  jsr print_str
  // print_uint_decimal::@return
  // [56] return 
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

    // [58] *print_char_cursor#1 = print_char::ch#2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [59] print_char_cursor#17 = ++ print_char_cursor#1 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [60] return 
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
// void utoa(__zp(2) unsigned int value, __zp(9) char *buffer, char radix)
utoa: {

    // constants
  .const max_digits = 5

    // variables

  .label digit_value = $a
  .label buffer = $c
  .label value = $e
  .label digit = $13
    // [79] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
  // [79] phi utoa::buffer#11 = decimal_digits [phi:utoa->utoa::@1#0] -- pbuz1=pbuc1 
  lda #<decimal_digits
  sta.z buffer
  lda #>decimal_digits
  sta.z buffer+1
  // [79] phi utoa::started#2 = 0 [phi:utoa->utoa::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [79] phi utoa::value#2 = utoa::value#0 [phi:utoa->utoa::@1#2] -- register_copy 
  // [79] phi utoa::digit#2 = 0 [phi:utoa->utoa::@1#3] -- vbuz1=vbuc1 
  txa
  sta.z digit
  // utoa::@1
__b1:
  // [80] if(utoa::digit#2<utoa::max_digits#1-1) goto utoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #max_digits-1
  bcc __b2
  // utoa::@3
  // [81] utoa::$11 = (char)utoa::value#2 -- vbuxx=_byte_vwuz1 
  ldx.z value
  // [82] *utoa::buffer#11 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [83] utoa::buffer#4 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [84] *utoa::buffer#4 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // utoa::@return
  // [85] return 
  rts
  // utoa::@2
__b2:
  // [86] utoa::$10 = utoa::digit#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z digit
  asl
  // [87] utoa::digit_value#0 = RADIX_DECIMAL_VALUES[utoa::$10] -- vwuz1=pwuc1_derefidx_vbuaa 
  tay
  lda RADIX_DECIMAL_VALUES,y
  sta.z digit_value
  lda RADIX_DECIMAL_VALUES+1,y
  sta.z digit_value+1
  // [88] if(0!=utoa::started#2) goto utoa::@5 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b5
  // utoa::@7
  // [89] if(utoa::value#2>=utoa::digit_value#0) goto utoa::@5 -- vwuz1_ge_vwuz2_then_la1 
  cmp.z value+1
  bne !+
  lda.z digit_value
  cmp.z value
  beq __b5
!:
  bcc __b5
  // [90] phi from utoa::@7 to utoa::@4 [phi:utoa::@7->utoa::@4]
  // [90] phi utoa::buffer#14 = utoa::buffer#11 [phi:utoa::@7->utoa::@4#0] -- register_copy 
  // [90] phi utoa::started#4 = utoa::started#2 [phi:utoa::@7->utoa::@4#1] -- register_copy 
  // [90] phi utoa::value#6 = utoa::value#2 [phi:utoa::@7->utoa::@4#2] -- register_copy 
  // utoa::@4
__b4:
  // [91] utoa::digit#1 = ++ utoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [79] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
  // [79] phi utoa::buffer#11 = utoa::buffer#14 [phi:utoa::@4->utoa::@1#0] -- register_copy 
  // [79] phi utoa::started#2 = utoa::started#4 [phi:utoa::@4->utoa::@1#1] -- register_copy 
  // [79] phi utoa::value#2 = utoa::value#6 [phi:utoa::@4->utoa::@1#2] -- register_copy 
  // [79] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@4->utoa::@1#3] -- register_copy 
  jmp __b1
  // utoa::@5
__b5:
  // [92] utoa_append::buffer#0 = utoa::buffer#11
  // [93] utoa_append::value#0 = utoa::value#2
  // [94] utoa_append::sub#0 = utoa::digit_value#0
  // [95] call utoa_append
  // [106] phi from utoa::@5 to utoa_append [phi:utoa::@5->utoa_append]
  jsr utoa_append
  // [96] utoa_append::return#0 = utoa_append::value#2
  // utoa::@6
  // [97] utoa::value#1 = utoa_append::return#0
  // [98] utoa::buffer#5 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [90] phi from utoa::@6 to utoa::@4 [phi:utoa::@6->utoa::@4]
  // [90] phi utoa::buffer#14 = utoa::buffer#5 [phi:utoa::@6->utoa::@4#0] -- register_copy 
  // [90] phi utoa::started#4 = 1 [phi:utoa::@6->utoa::@4#1] -- vbuxx=vbuc1 
  ldx #1
  // [90] phi utoa::value#6 = utoa::value#1 [phi:utoa::@6->utoa::@4#2] -- register_copy 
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
// __zp(2) unsigned int utoa_append(__zp(9) char *buffer, __zp(2) unsigned int value, __zp(4) unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label sub = $a
  .label buffer = $c
  .label value = $e
  .label return = $e
    // [107] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [107] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [107] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [108] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwuz1_ge_vwuz2_then_la1 
  lda.z sub+1
  cmp.z value+1
  bne !+
  lda.z sub
  cmp.z value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [109] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [110] return 
  rts
  // utoa_append::@2
__b2:
  // [111] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [112] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z value
  sec
  sbc.z sub
  sta.z value
  lda.z value+1
  sbc.z sub+1
  sta.z value+1
  // [107] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [107] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [107] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // mul8u
// Perform binary multiplication of two unsigned 8-bit chars into a 16-bit unsigned int
// __zp($e) unsigned int mul8u(__register(X) char a, __register(A) char b)
mul8u: {

    // constants

    // variables

  .label res = $14
  .label mb = $e
  .label return = $14
    // [34] mul8u::mb#0 = (unsigned int)mul8u::b#0 -- vwuz1=_word_vbuaa 
  sta.z mb
  lda #0
  sta.z mb+1
  // [35] phi from mul8u to mul8u::@1 [phi:mul8u->mul8u::@1]
  // [35] phi mul8u::mb#2 = mul8u::mb#0 [phi:mul8u->mul8u::@1#0] -- register_copy 
  // [35] phi mul8u::res#2 = 0 [phi:mul8u->mul8u::@1#1] -- vwuz1=vwuc1 
  sta.z res
  sta.z res+1
  // [35] phi mul8u::a#2 = mul8u::a#1 [phi:mul8u->mul8u::@1#2] -- register_copy 
  // mul8u::@1
__b1:
  // [36] if(mul8u::a#2!=0) goto mul8u::@2 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b2
  // mul8u::@return
  // [37] return 
  rts
  // mul8u::@2
__b2:
  // [38] mul8u::$1 = mul8u::a#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [39] if(mul8u::$1==0) goto mul8u::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b3
  // mul8u::@4
  // [40] mul8u::res#1 = mul8u::res#2 + mul8u::mb#2 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z res
  adc.z mb
  sta.z res
  lda.z res+1
  adc.z mb+1
  sta.z res+1
  // [41] phi from mul8u::@2 mul8u::@4 to mul8u::@3 [phi:mul8u::@2/mul8u::@4->mul8u::@3]
  // [41] phi mul8u::res#6 = mul8u::res#2 [phi:mul8u::@2/mul8u::@4->mul8u::@3#0] -- register_copy 
  // mul8u::@3
__b3:
  // [42] mul8u::a#0 = mul8u::a#2 >> 1 -- vbuxx=vbuxx_ror_1 
  txa
  lsr
  tax
  // [43] mul8u::mb#1 = mul8u::mb#2 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z mb
  rol.z mb+1
  // [35] phi from mul8u::@3 to mul8u::@1 [phi:mul8u::@3->mul8u::@1]
  // [35] phi mul8u::mb#2 = mul8u::mb#1 [phi:mul8u::@3->mul8u::@1#0] -- register_copy 
  // [35] phi mul8u::res#2 = mul8u::res#6 [phi:mul8u::@3->mul8u::@1#1] -- register_copy 
  // [35] phi mul8u::a#2 = mul8u::a#0 [phi:mul8u::@3->mul8u::@1#2] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // divr8u
// Performs division on two 8 bit unsigned chars and an initial remainder
// Returns dividend/divisor.
// The final remainder will be set into the global variable rem8u
// Implemented using simple binary division
// __zp(6) char divr8u(__zp(7) char dividend, __zp(8) char divisor, __register(Y) char rem)
divr8u: {

    // constants

    // variables

  .label quotient = $10
  .label divisor = $11
  .label dividend = $12
  .label return = $10
    // [62] phi from divr8u to divr8u::@1 [phi:divr8u->divr8u::@1]
  // [62] phi divr8u::i#2 = 0 [phi:divr8u->divr8u::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [62] phi divr8u::quotient#3 = 0 [phi:divr8u->divr8u::@1#1] -- vbuz1=vbuc1 
  txa
  sta.z quotient
  // [62] phi divr8u::dividend#3 = divr8u::dividend#5 [phi:divr8u->divr8u::@1#2] -- register_copy 
  // [62] phi divr8u::rem#5 = divr8u::rem#10 [phi:divr8u->divr8u::@1#3] -- register_copy 
  // [62] phi from divr8u::@3 to divr8u::@1 [phi:divr8u::@3->divr8u::@1]
  // [62] phi divr8u::i#2 = divr8u::i#1 [phi:divr8u::@3->divr8u::@1#0] -- register_copy 
  // [62] phi divr8u::quotient#3 = divr8u::return#0 [phi:divr8u::@3->divr8u::@1#1] -- register_copy 
  // [62] phi divr8u::dividend#3 = divr8u::dividend#0 [phi:divr8u::@3->divr8u::@1#2] -- register_copy 
  // [62] phi divr8u::rem#5 = divr8u::rem#11 [phi:divr8u::@3->divr8u::@1#3] -- register_copy 
  // divr8u::@1
__b1:
  // [63] divr8u::rem#0 = divr8u::rem#5 << 1 -- vbuyy=vbuyy_rol_1 
  tya
  asl
  tay
  // [64] divr8u::$1 = divr8u::dividend#3 & $80 -- vbuaa=vbuz1_band_vbuc1 
  lda #$80
  and.z dividend
  // [65] if(divr8u::$1==0) goto divr8u::@2 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b2
  // divr8u::@4
  // [66] divr8u::rem#1 = divr8u::rem#0 | 1 -- vbuyy=vbuyy_bor_vbuc1 
  tya
  ora #1
  tay
  // [67] phi from divr8u::@1 divr8u::@4 to divr8u::@2 [phi:divr8u::@1/divr8u::@4->divr8u::@2]
  // [67] phi divr8u::rem#6 = divr8u::rem#0 [phi:divr8u::@1/divr8u::@4->divr8u::@2#0] -- register_copy 
  // divr8u::@2
__b2:
  // [68] divr8u::dividend#0 = divr8u::dividend#3 << 1 -- vbuz1=vbuz1_rol_1 
  asl.z dividend
  // [69] divr8u::quotient#1 = divr8u::quotient#3 << 1 -- vbuz1=vbuz1_rol_1 
  asl.z quotient
  // [70] if(divr8u::rem#6<divr8u::divisor#6) goto divr8u::@3 -- vbuyy_lt_vbuz1_then_la1 
  cpy.z divisor
  bcc __b3
  // divr8u::@5
  // [71] divr8u::quotient#2 = ++ divr8u::quotient#1 -- vbuz1=_inc_vbuz1 
  inc.z quotient
  // [72] divr8u::rem#2 = divr8u::rem#6 - divr8u::divisor#6 -- vbuyy=vbuyy_minus_vbuz1 
  tya
  sec
  sbc.z divisor
  tay
  // [73] phi from divr8u::@2 divr8u::@5 to divr8u::@3 [phi:divr8u::@2/divr8u::@5->divr8u::@3]
  // [73] phi divr8u::return#0 = divr8u::quotient#1 [phi:divr8u::@2/divr8u::@5->divr8u::@3#0] -- register_copy 
  // [73] phi divr8u::rem#11 = divr8u::rem#6 [phi:divr8u::@2/divr8u::@5->divr8u::@3#1] -- register_copy 
  // divr8u::@3
__b3:
  // [74] divr8u::i#1 = ++ divr8u::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [75] if(divr8u::i#1!=8) goto divr8u::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b1
  // divr8u::@6
  // [76] rem8u#0 = divr8u::rem#11
  // divr8u::@return
  // [77] return 
  rts
}

    // code segment
.segment Code
  // div16u8u
// Divide unsigned 16-bit unsigned long dividend with a 8-bit unsigned char divisor
// The 8-bit unsigned char remainder can be found in rem8u after the division
// unsigned int div16u8u(__zp($10) unsigned int dividend, __zp(8) char divisor)
div16u8u: {

    // constants

    // variables

  .label divisor = $11
  .label dividend = $16
    // [44] divr8u::dividend#1 = byte1  div16u8u::dividend#0 -- vbuz1=_byte1_vwuz2 
  lda.z dividend+1
  sta.z divr8u.dividend
  // [45] divr8u::divisor#0 = div16u8u::divisor#0
  // [46] call divr8u
  // [61] phi from div16u8u to divr8u [phi:div16u8u->divr8u]
  // [61] phi divr8u::divisor#6 = divr8u::divisor#0 [phi:div16u8u->divr8u#0] -- register_copy 
  // [61] phi divr8u::dividend#5 = divr8u::dividend#1 [phi:div16u8u->divr8u#1] -- register_copy 
  // [61] phi divr8u::rem#10 = 0 [phi:div16u8u->divr8u#2] -- vbuyy=vbuc1 
  ldy #0
  jsr divr8u
  // div16u8u::@1
  // [47] divr8u::dividend#2 = byte0  div16u8u::dividend#0 -- vbuz1=_byte0_vwuz2 
  lda.z dividend
  sta.z divr8u.dividend
  // [48] divr8u::divisor#1 = div16u8u::divisor#0
  // [49] divr8u::rem#4 = rem8u#0
  // [50] call divr8u
  // [61] phi from div16u8u::@1 to divr8u [phi:div16u8u::@1->divr8u]
  // [61] phi divr8u::divisor#6 = divr8u::divisor#1 [phi:div16u8u::@1->divr8u#0] -- register_copy 
  // [61] phi divr8u::dividend#5 = divr8u::dividend#2 [phi:div16u8u::@1->divr8u#1] -- register_copy 
  // [61] phi divr8u::rem#10 = divr8u::rem#4 [phi:div16u8u::@1->divr8u#2] -- register_copy 
  jsr divr8u
  // div16u8u::@return
  // [51] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__14 = $e
  .label main__15 = $e
  .label main__0 = $14
    // [0] *(PRIMES+1*SIZEOF_UNSIGNED_INT) = 2 -- _deref_pwuc1=vbuc2 
  lda #<2
  sta PRIMES+1*SIZEOF_UNSIGNED_INT
  lda #>2
  sta PRIMES+1*SIZEOF_UNSIGNED_INT+1
  // [1] *(PRIMES+2*SIZEOF_UNSIGNED_INT) = 3 -- _deref_pwuc1=vbuc2 
  lda #<3
  sta PRIMES+2*SIZEOF_UNSIGNED_INT
  lda #>3
  sta PRIMES+2*SIZEOF_UNSIGNED_INT+1
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi print_char_cursor#34 = print_screen#0 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [2] phi prime_idx#17 = 2 [phi:main->main::@1#1] -- vwuz1=vbuc1 
  lda #<2
  sta.z prime_idx
  lda #>2
  sta.z prime_idx+1
  // [2] phi potential#15 = 3 [phi:main->main::@1#2] -- vwuz1=vbuc1 
  lda #<3
  sta.z potential
  lda #>3
  sta.z potential+1
  // [2] phi test_last#13 = 2 [phi:main->main::@1#3] -- vbuz1=vbuc1 
  lda #2
  sta.z test_last
  // [2] phi from main::@11 to main::@1 [phi:main::@11->main::@1]
  // [2] phi print_char_cursor#34 = print_char_cursor#17 [phi:main::@11->main::@1#0] -- register_copy 
  // [2] phi prime_idx#17 = prime_idx#1 [phi:main::@11->main::@1#1] -- register_copy 
  // [2] phi potential#15 = potential#11 [phi:main::@11->main::@1#2] -- register_copy 
  // [2] phi test_last#13 = test_last#19 [phi:main::@11->main::@1#3] -- register_copy 
  // main::@1
__b1:
  // [3] main::$12 = test_last#13 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z test_last
  asl
  // [4] main::p#0 = (char)PRIMES[main::$12] -- vbuaa=_byte_pwuc1_derefidx_vbuaa 
  tay
  lda PRIMES,y
  // [5] mul8u::a#1 = main::p#0 -- vbuxx=vbuaa 
  tax
  // [6] mul8u::b#0 = main::p#0
  // [7] call mul8u
  jsr mul8u
  // [8] mul8u::return#2 = mul8u::res#2
  // main::@8
  // [9] main::$0 = mul8u::return#2
  // [10] if(potential#15<=main::$0) goto main::@2 -- vwuz1_le_vwuz2_then_la1 
  lda.z potential+1
  cmp.z main__0+1
  bne !+
  lda.z potential
  cmp.z main__0
  beq __b2
!:
  bcc __b2
  // main::@7
  // [11] test_last#1 = ++ test_last#13 -- vbuz1=_inc_vbuz1 
  inc.z test_last
  // [12] phi from main::@7 main::@8 to main::@2 [phi:main::@7/main::@8->main::@2]
  // [12] phi test_last#19 = test_last#1 [phi:main::@7/main::@8->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [13] potential#1 = potential#15 + 2 -- vwuz1=vwuz1_plus_vbuc1 
  lda #2
  clc
  adc.z potential
  sta.z potential
  bcc !+
  inc.z potential+1
!:
  // [14] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [14] phi potential#10 = potential#1 [phi:main::@2->main::@3#0] -- register_copy 
  // [14] phi test_idx#7 = 2 [phi:main::@2->main::@3#1] -- vbuz1=vbuc1 
  lda #2
  sta.z test_idx
  // [14] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [14] phi potential#10 = potential#11 [phi:main::@4->main::@3#0] -- register_copy 
  // [14] phi test_idx#7 = test_idx#10 [phi:main::@4->main::@3#1] -- register_copy 
  // main::@3
__b3:
  // [15] main::$13 = test_idx#7 << 1 -- vbuxx=vbuz1_rol_1 
  lda.z test_idx
  asl
  tax
  // [16] div16u8u::dividend#0 = potential#10
  // [17] div16u8u::divisor#0 = (char)PRIMES[main::$13] -- vbuz1=_byte_pwuc1_derefidx_vbuxx 
  lda PRIMES,x
  sta.z div16u8u.divisor
  // [18] call div16u8u
  jsr div16u8u
  // main::@9
  // [19] test_idx#1 = ++ test_idx#7 -- vbuz1=_inc_vbuz1 
  inc.z test_idx
  // [20] if(rem8u#0!=0) goto main::@4 -- vbuyy_neq_0_then_la1 
  cpy #0
  bne __b4
  // main::@5
  // [21] potential#2 = potential#10 + 2 -- vwuz1=vwuz1_plus_vbuc1 
  lda #2
  clc
  adc.z potential
  sta.z potential
  bcc !+
  inc.z potential+1
!:
  // [22] phi from main::@5 to main::@4 [phi:main::@5->main::@4]
  // [22] phi potential#11 = potential#2 [phi:main::@5->main::@4#0] -- register_copy 
  // [22] phi test_idx#10 = 2 [phi:main::@5->main::@4#1] -- vbuz1=vbuc1 
  lda #2
  sta.z test_idx
  // [22] phi from main::@9 to main::@4 [phi:main::@9->main::@4]
  // [22] phi potential#11 = potential#10 [phi:main::@9->main::@4#0] -- register_copy 
  // [22] phi test_idx#10 = test_idx#1 [phi:main::@9->main::@4#1] -- register_copy 
  // main::@4
__b4:
  // [23] if(test_idx#10<=test_last#19) goto main::@3 -- vbuz1_le_vbuz2_then_la1 
  lda.z test_last
  cmp.z test_idx
  bcs __b3
  // main::@6
  // [24] prime_idx#1 = ++ prime_idx#17 -- vwuz1=_inc_vwuz1 
  inc.z prime_idx
  bne !+
  inc.z prime_idx+1
!:
  // [25] main::$14 = prime_idx#1 << 1 -- vwuz1=vwuz2_rol_1 
  lda.z prime_idx
  asl
  sta.z main__14
  lda.z prime_idx+1
  rol
  sta.z main__14+1
  // [26] main::$15 = PRIMES + main::$14 -- pwuz1=pwuc1_plus_vwuz1 
  lda.z main__15
  clc
  adc #<PRIMES
  sta.z main__15
  lda.z main__15+1
  adc #>PRIMES
  sta.z main__15+1
  // [27] *main::$15 = potential#11 -- _deref_pwuz1=vwuz2 
  ldy #0
  lda.z potential
  sta (main__15),y
  iny
  lda.z potential+1
  sta (main__15),y
  // [28] print_uint_decimal::w#0 = potential#11
  // [29] call print_uint_decimal
  jsr print_uint_decimal
  // [30] phi from main::@6 to main::@10 [phi:main::@6->main::@10]
  // main::@10
  // [31] call print_char
  // [57] phi from main::@10 to print_char [phi:main::@10->print_char]
  // [57] phi print_char::ch#2 = ' ' [phi:main::@10->print_char#0] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // main::@11
  // [32] if(prime_idx#1<$3e8) goto main::@1 -- vwuz1_lt_vwuc1_then_la1 
  lda.z prime_idx+1
  cmp #>$3e8
  bcs !__b1+
  jmp __b1
!__b1:
  bne !+
  lda.z prime_idx
  cmp #<$3e8
  bcs !__b1+
  jmp __b1
!__b1:
!:
  // main::@return
  // [33] return 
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
.segment Data
  // Table that is filled with the primes we are finding
  PRIMES: .fill 2*$3e8, 0

