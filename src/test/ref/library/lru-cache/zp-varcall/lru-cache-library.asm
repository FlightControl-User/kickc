  // Commodore 64 PRG executable file
.file [name="conio-lib.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS = 1
  .label STACK_BASE = $103

    // variables

    // code segment
.segment Code
  // strlen
// Computes the length of the string str up to but not including the terminating null character.
// __mem() unsigned int strlen(__zp(8) char *str)
strlen: {

    // constants

    // variables

  .label str = $10
    // [238] phi from strlen to strlen::@1 [phi:strlen->strlen::@1]
  // [238] phi strlen::len#2 = 0 [phi:strlen->strlen::@1#0] -- vwum1=vwuc1 
  lda #<0
  sta len
  sta len+1
  // [238] phi strlen::str#2 = printf_number_buffer::buffer_digits#0 [phi:strlen->strlen::@1#1] -- pbuz1=pbuc1 
  lda #<printf_number_buffer.buffer_digits
  sta.z str
  lda #>printf_number_buffer.buffer_digits
  sta.z str+1
  // strlen::@1
__b1:
  // [239] if(0!=*strlen::str#2) goto strlen::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // strlen::@return
  // [240] return 
  rts
  // strlen::@2
__b2:
  // [241] strlen::len#1 = ++ strlen::len#2 -- vwum1=_inc_vwum1 
  inc len
  bne !+
  inc len+1
!:
  // [242] strlen::str#0 = ++ strlen::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [238] phi from strlen::@2 to strlen::@1 [phi:strlen::@2->strlen::@1]
  // [238] phi strlen::len#2 = strlen::len#1 [phi:strlen::@2->strlen::@1#0] -- register_copy 
  // [238] phi strlen::str#2 = strlen::str#0 [phi:strlen::@2->strlen::@1#1] -- register_copy 
  jmp __b1
.segment Data
  len: .word 0
.segment Data
  return: .word 0
}

    // code segment
.segment Code
  // utoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void utoa(__mem() unsigned int value, __zp($a) char *buffer, char radix)
utoa: {

    // constants

    // variables

  .label buffer = $16
  .label buffer_1 = $18
    // [187] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
  // [187] phi utoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:utoa->utoa::@1#0] -- pbuz1=pbuc1 
  lda #<lru_cache_lib.printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer_1
  lda #>lru_cache_lib.printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer_1+1
  // [187] phi utoa::started#2 = 0 [phi:utoa->utoa::@1#1] -- vbum1=vbuc1 
  lda #0
  sta started
  // [187] phi utoa::value#2 = utoa::value#1 [phi:utoa->utoa::@1#2] -- register_copy 
  // [187] phi utoa::digit#2 = 0 [phi:utoa->utoa::@1#3] -- vbum1=vbuc1 
  sta digit
  // utoa::@1
__b1:
  // [188] if(utoa::digit#2<4-1) goto utoa::@2 -- vbum1_lt_vbuc1_then_la1 
  lda digit
  cmp #4-1
  bcc __b2
  // utoa::@3
  // [189] utoa::$11 = (char)utoa::value#2 -- vbum1=_byte_vwum2 
  lda value
  sta utoa__11
  // [190] *utoa::buffer#11 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbum2 
  tay
  lda DIGITS,y
  ldy #0
  sta (buffer_1),y
  // [191] utoa::buffer#3 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz2 
  clc
  lda.z buffer_1
  adc #1
  sta.z buffer
  lda.z buffer_1+1
  adc #0
  sta.z buffer+1
  // [192] *utoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  tya
  sta (buffer),y
  // utoa::@return
  // [193] return 
  rts
  // utoa::@2
__b2:
  // [194] utoa::$10 = utoa::digit#2 << 1 -- vbum1=vbum2_rol_1 
  lda digit
  asl
  sta utoa__10
  // [195] utoa::digit_value#0 = RADIX_HEXADECIMAL_VALUES[utoa::$10] -- vwum1=pwuc1_derefidx_vbum2 
  tay
  lda RADIX_HEXADECIMAL_VALUES,y
  sta digit_value
  lda RADIX_HEXADECIMAL_VALUES+1,y
  sta digit_value+1
  // [196] if(0!=utoa::started#2) goto utoa::@5 -- 0_neq_vbum1_then_la1 
  lda started
  bne __b5
  // utoa::@7
  // [197] if(utoa::value#2>=utoa::digit_value#0) goto utoa::@5 -- vwum1_ge_vwum2_then_la1 
  lda digit_value+1
  cmp value+1
  bne !+
  lda digit_value
  cmp value
  beq __b5
!:
  bcc __b5
  // [198] phi from utoa::@7 to utoa::@4 [phi:utoa::@7->utoa::@4]
  // [198] phi utoa::buffer#14 = utoa::buffer#11 [phi:utoa::@7->utoa::@4#0] -- register_copy 
  // [198] phi utoa::started#4 = utoa::started#2 [phi:utoa::@7->utoa::@4#1] -- register_copy 
  // [198] phi utoa::value#6 = utoa::value#2 [phi:utoa::@7->utoa::@4#2] -- register_copy 
  // utoa::@4
__b4:
  // [199] utoa::digit#1 = ++ utoa::digit#2 -- vbum1=_inc_vbum1 
  inc digit
  // [187] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
  // [187] phi utoa::buffer#11 = utoa::buffer#14 [phi:utoa::@4->utoa::@1#0] -- register_copy 
  // [187] phi utoa::started#2 = utoa::started#4 [phi:utoa::@4->utoa::@1#1] -- register_copy 
  // [187] phi utoa::value#2 = utoa::value#6 [phi:utoa::@4->utoa::@1#2] -- register_copy 
  // [187] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@4->utoa::@1#3] -- register_copy 
  jmp __b1
  // utoa::@5
__b5:
  // [200] utoa_append::buffer#0 = utoa::buffer#11 -- pbuz1=pbuz2 
  lda.z buffer_1
  sta.z utoa_append.buffer
  lda.z buffer_1+1
  sta.z utoa_append.buffer+1
  // [201] utoa_append::value#0 = utoa::value#2 -- vwum1=vwum2 
  lda value
  sta utoa_append.value
  lda value+1
  sta utoa_append.value+1
  // [202] utoa_append::sub#0 = utoa::digit_value#0 -- vwum1=vwum2 
  lda digit_value
  sta utoa_append.sub
  lda digit_value+1
  sta utoa_append.sub+1
  // [203] call utoa_append
  // [230] phi from utoa::@5 to utoa_append [phi:utoa::@5->utoa_append]
  jsr utoa_append
  // [204] utoa_append::return#0 = utoa_append::value#2 -- vwum1=vwum2 
  lda utoa_append.value
  sta utoa_append.return
  lda utoa_append.value+1
  sta utoa_append.return+1
  // utoa::@6
  // [205] utoa::value#0 = utoa_append::return#0 -- vwum1=vwum2 
  lda utoa_append.return
  sta value
  lda utoa_append.return+1
  sta value+1
  // [206] utoa::buffer#4 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer_1
  bne !+
  inc.z buffer_1+1
!:
  // [198] phi from utoa::@6 to utoa::@4 [phi:utoa::@6->utoa::@4]
  // [198] phi utoa::buffer#14 = utoa::buffer#4 [phi:utoa::@6->utoa::@4#0] -- register_copy 
  // [198] phi utoa::started#4 = 1 [phi:utoa::@6->utoa::@4#1] -- vbum1=vbuc1 
  lda #1
  sta started
  // [198] phi utoa::value#6 = utoa::value#0 [phi:utoa::@6->utoa::@4#2] -- register_copy 
  jmp __b4
.segment Data
  utoa__10: .byte 0
.segment Data
  utoa__11: .byte 0
.segment Data
  digit_value: .word 0
.segment Data
  digit: .byte 0
.segment Data
  value: .word 0
.segment Data
  started: .byte 0
}

    // code segment
.segment Code
  // rand
// Returns a pseudo-random number in the range of 0 to RAND_MAX (65535)
// Uses an xorshift pseudorandom number generator that hits all different values
// Information https://en.wikipedia.org/wiki/Xorshift
// Source http://www.retroprogramming.com/2017/07/xorshift-pseudorandom-numbers-in-z80.html
// __mem() unsigned int rand()
rand: {

    // constants

    // variables

    // [79] rand::$0 = rand_state << 7 -- vwum1=vwum2_rol_7 
  lda rand_state+1
  lsr
  lda rand_state
  ror
  sta rand__0+1
  lda #0
  ror
  sta rand__0
  // [80] rand_state = rand_state ^ rand::$0 -- vwum1=vwum1_bxor_vwum2 
  lda rand_state
  eor rand__0
  sta rand_state
  lda rand_state+1
  eor rand__0+1
  sta rand_state+1
  // [81] rand::$1 = rand_state >> 9 -- vwum1=vwum2_ror_9 
  lsr
  sta rand__1
  lda #0
  sta rand__1+1
  // [82] rand_state = rand_state ^ rand::$1 -- vwum1=vwum1_bxor_vwum2 
  lda rand_state
  eor rand__1
  sta rand_state
  lda rand_state+1
  eor rand__1+1
  sta rand_state+1
  // [83] rand::$2 = rand_state << 8 -- vwum1=vwum2_rol_8 
  lda rand_state
  sta rand__2+1
  lda #0
  sta rand__2
  // [84] rand_state = rand_state ^ rand::$2 -- vwum1=vwum1_bxor_vwum2 
  lda rand_state
  eor rand__2
  sta rand_state
  lda rand_state+1
  eor rand__2+1
  sta rand_state+1
  // [85] rand::return#0 = rand_state -- vwum1=vwum2 
  lda rand_state
  sta return
  lda rand_state+1
  sta return+1
  // rand::@return
  // [86] return 
  rts
.segment Data
  rand__0: .word 0
.segment Data
  rand__1: .word 0
.segment Data
  rand__2: .word 0
.segment Data
  return: .word 0
.segment Data
  return_1: .word 0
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
// __mem() unsigned int utoa_append(__zp($c) char *buffer, __mem() unsigned int value, __mem() unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label buffer = $e
    // [231] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [231] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbum1=vbuc1 
  lda #0
  sta digit
  // [231] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [232] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwum1_ge_vwum2_then_la1 
  lda sub+1
  cmp value+1
  bne !+
  lda sub
  cmp value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [233] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbum2 
  ldy digit
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [234] return 
  rts
  // utoa_append::@2
__b2:
  // [235] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbum1=_inc_vbum1 
  inc digit
  // [236] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwum1=vwum1_minus_vwum2 
  lda value
  sec
  sbc sub
  sta value
  lda value+1
  sbc sub+1
  sta value+1
  // [231] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [231] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [231] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
  jmp __b1
.segment Data
  value: .word 0
.segment Data
  sub: .word 0
.segment Data
  return: .word 0
.segment Data
  digit: .byte 0
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(__zp(2) void (*putc)(char), __zp(4) const char *s)
printf_str: {

    // constants

    // variables

  .label putc = $12
  .label s = $14
    // [166] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [166] phi printf_str::s#12 = printf_str::s#13 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [167] printf_str::c#1 = *printf_str::s#12 -- vbum1=_deref_pbuz2 
  ldy #0
  lda (s),y
  sta c
  // [168] printf_str::s#0 = ++ printf_str::s#12 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [169] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbum1_then_la1 
  lda c
  bne __b2
  // printf_str::@return
  // [170] return 
  rts
  // printf_str::@2
__b2:
  // [171] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbum1 
  lda c
  pha
  // [172] callexecute *printf_str::putc#13  -- call__deref_pprz1 
  jsr icall1
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
icall1:
  jmp (putc)
.segment Data
  c: .byte 0
}

    // code segment
.segment Code
  // printf_padding
// Print a padding char a number of times
// void printf_padding(void (*putc)(char), char pad, __mem() char length)
printf_padding: {

    // constants

    // variables

    // [244] phi from printf_padding to printf_padding::@1 [phi:printf_padding->printf_padding::@1]
  // [244] phi printf_padding::i#2 = 0 [phi:printf_padding->printf_padding::@1#0] -- vbum1=vbuc1 
  lda #0
  sta i
  // printf_padding::@1
__b1:
  // [245] if(printf_padding::i#2<printf_padding::length#1) goto printf_padding::@2 -- vbum1_lt_vbum2_then_la1 
  lda i
  cmp length
  bcc __b2
  // printf_padding::@return
  // [246] return 
  rts
  // printf_padding::@2
__b2:
  // [247] stackpush(char) = '0' -- _stackpushbyte_=vbuc1 
  lda #'0'
  pha
  // [248] callexecute cputc  -- call_stack_near 
  jsr conio_lib.cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_padding::@3
  // [250] printf_padding::i#1 = ++ printf_padding::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [244] phi from printf_padding::@3 to printf_padding::@1 [phi:printf_padding::@3->printf_padding::@1]
  // [244] phi printf_padding::i#2 = printf_padding::i#1 [phi:printf_padding::@3->printf_padding::@1#0] -- register_copy 
  jmp __b1
.segment Data
  i: .byte 0
.segment Data
  length: .byte 0
}

    // code segment
.segment Code
  // printf_uint
// Print an unsigned int using a specific format
// void printf_uint(void (*putc)(char), __mem() unsigned int uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_uint: {

    // constants

    // variables

    // printf_uint::@1
  // [175] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // void printf_uint(void (*putc)(char), unsigned int uvalue, struct printf_format_number format) {
  // Handle any sign
  lda #0
  sta lru_cache_lib.printf_buffer
  // [176] utoa::value#1 = printf_uint::uvalue#10 -- vwum1=vwum2 
  lda uvalue
  sta utoa.value
  lda uvalue+1
  sta utoa.value+1
  // [177] call utoa
// Format number into buffer
  // [186] phi from printf_uint::@1 to utoa [phi:printf_uint::@1->utoa]
  jsr utoa
  // printf_uint::@2
  // [178] printf_number_buffer::buffer_sign#0 = *((char *)&printf_buffer) -- vbum1=_deref_pbuc1 
  lda lru_cache_lib.printf_buffer
  sta printf_number_buffer.buffer_sign
  // [179] call printf_number_buffer
// Print using format
  // [207] phi from printf_uint::@2 to printf_number_buffer [phi:printf_uint::@2->printf_number_buffer]
  jsr printf_number_buffer
  // printf_uint::@return
  // [180] return 
  rts
.segment Data
  uvalue: .word 0
}

    // code segment
.segment Code
  // printf_number_buffer
// Print the contents of the number buffer using a specific format.
// This handles minimum length, zero-filling, and left/right justification from the format
// void printf_number_buffer(void (*putc)(char), __mem() char buffer_sign, char *buffer_digits, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_number_buffer: {

    // constants
  .const format_min_length = 4
  .label buffer_digits = lru_cache_lib.printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  .label putc = conio_lib.cputc

    // variables

    // [208] phi from printf_number_buffer to printf_number_buffer::@4 [phi:printf_number_buffer->printf_number_buffer::@4]
  // printf_number_buffer::@4
  // [209] call strlen
  // [237] phi from printf_number_buffer::@4 to strlen [phi:printf_number_buffer::@4->strlen]
  jsr strlen
  // [210] strlen::return#2 = strlen::len#2 -- vwum1=vwum2 
  lda strlen.len
  sta strlen.return
  lda strlen.len+1
  sta strlen.return+1
  // printf_number_buffer::@9
  // [211] printf_number_buffer::$19 = strlen::return#2 -- vwum1=vwum2 
  lda strlen.return
  sta printf_number_buffer__19
  lda strlen.return+1
  sta printf_number_buffer__19+1
  // [212] printf_number_buffer::len#0 = (signed char)printf_number_buffer::$19 -- vbsm1=_sbyte_vwum2 
  // There is a minimum length - work out the padding
  lda printf_number_buffer__19
  sta len
  // [213] if(0==printf_number_buffer::buffer_sign#0) goto printf_number_buffer::@8 -- 0_eq_vbum1_then_la1 
  lda buffer_sign
  beq __b8
  // printf_number_buffer::@5
  // [214] printf_number_buffer::len#1 = ++ printf_number_buffer::len#0 -- vbsm1=_inc_vbsm1 
  inc len
  // [215] phi from printf_number_buffer::@5 printf_number_buffer::@9 to printf_number_buffer::@8 [phi:printf_number_buffer::@5/printf_number_buffer::@9->printf_number_buffer::@8]
  // [215] phi printf_number_buffer::len#2 = printf_number_buffer::len#1 [phi:printf_number_buffer::@5/printf_number_buffer::@9->printf_number_buffer::@8#0] -- register_copy 
  // printf_number_buffer::@8
__b8:
  // [216] printf_number_buffer::padding#1 = (signed char)printf_number_buffer::format_min_length#0 - printf_number_buffer::len#2 -- vbsm1=vbsc1_minus_vbsm2 
  lda #format_min_length
  sec
  sbc len
  sta padding
  // [217] if(printf_number_buffer::padding#1>=0) goto printf_number_buffer::@11 -- vbsm1_ge_0_then_la1 
  cmp #0
  bpl __b2
  // [219] phi from printf_number_buffer::@8 to printf_number_buffer::@1 [phi:printf_number_buffer::@8->printf_number_buffer::@1]
  // [219] phi printf_number_buffer::padding#10 = 0 [phi:printf_number_buffer::@8->printf_number_buffer::@1#0] -- vbsm1=vbsc1 
  lda #0
  sta padding
  // [218] phi from printf_number_buffer::@8 to printf_number_buffer::@11 [phi:printf_number_buffer::@8->printf_number_buffer::@11]
  // printf_number_buffer::@11
  // [219] phi from printf_number_buffer::@11 to printf_number_buffer::@1 [phi:printf_number_buffer::@11->printf_number_buffer::@1]
  // [219] phi printf_number_buffer::padding#10 = printf_number_buffer::padding#1 [phi:printf_number_buffer::@11->printf_number_buffer::@1#0] -- register_copy 
  // printf_number_buffer::@1
  // printf_number_buffer::@2
__b2:
  // [220] if(0==printf_number_buffer::buffer_sign#0) goto printf_number_buffer::@10 -- 0_eq_vbum1_then_la1 
  lda buffer_sign
  beq __b10
  // printf_number_buffer::@6
  // [221] stackpush(char) = printf_number_buffer::buffer_sign#0 -- _stackpushbyte_=vbum1 
  pha
  // [222] callexecute cputc  -- call_stack_near 
  jsr conio_lib.cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_number_buffer::@10
__b10:
  // [224] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@7 -- 0_neq_vbsm1_then_la1 
  lda padding
  cmp #0
  bne __b7
  // [227] phi from printf_number_buffer::@10 printf_number_buffer::@7 to printf_number_buffer::@3 [phi:printf_number_buffer::@10/printf_number_buffer::@7->printf_number_buffer::@3]
  jmp __b3
  // printf_number_buffer::@7
__b7:
  // [225] printf_padding::length#1 = (char)printf_number_buffer::padding#10 -- vbum1=vbum2 
  lda padding
  sta printf_padding.length
  // [226] call printf_padding
  // [243] phi from printf_number_buffer::@7 to printf_padding [phi:printf_number_buffer::@7->printf_padding]
  jsr printf_padding
  // printf_number_buffer::@3
__b3:
  // [228] call printf_str
  // [165] phi from printf_number_buffer::@3 to printf_str [phi:printf_number_buffer::@3->printf_str]
  // [165] phi printf_str::putc#13 = printf_number_buffer::putc#0 [phi:printf_number_buffer::@3->printf_str#0] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_str.putc
  lda #>putc
  sta.z printf_str.putc+1
  // [165] phi printf_str::s#13 = printf_number_buffer::buffer_digits#0 [phi:printf_number_buffer::@3->printf_str#1] -- pbuz1=pbuc1 
  lda #<buffer_digits
  sta.z printf_str.s
  lda #>buffer_digits
  sta.z printf_str.s+1
  jsr printf_str
  // printf_number_buffer::@return
  // [229] return 
  rts
.segment Data
  printf_number_buffer__19: .word 0
.segment Data
  buffer_sign: .byte 0
.segment Data
  len: .byte 0
.segment Data
  padding: .byte 0
}

    // code segment
.segment Code
  // display
// void display()
display: {

    // constants

    // variables

    // [181] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [182] stackpush(char) = 2 -- _stackpushbyte_=vbuc1 
  lda #2
  pha
  // [183] callexecute lru_cache_display  -- call_stack_near 
  jsr lru_cache_lib.lru_cache_display
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // display::@return
  // [185] return 
  rts
}

    // code segment
.segment Code
  // get
// __mem() unsigned int get(__mem() unsigned int key)
get: {

    // constants

    // variables

    // [87] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [88] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [89] callexecute gotoxy  -- call_stack_near 
  jsr conio_lib.gotoxy
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [91] call printf_str
  // [165] phi from get to printf_str [phi:get->printf_str]
  // [165] phi printf_str::putc#13 = &cputc [phi:get->printf_str#0] -- pprz1=pprc1 
  lda #<conio_lib.cputc
  sta.z printf_str.putc
  lda #>conio_lib.cputc
  sta.z printf_str.putc+1
  // [165] phi printf_str::s#13 = get::s [phi:get->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // get::@1
  // [92] printf_uint::uvalue#0 = get::key#0 -- vwum1=vwum2 
  lda key
  sta printf_uint.uvalue
  lda key+1
  sta printf_uint.uvalue+1
  // [93] call printf_uint
  // [174] phi from get::@1 to printf_uint [phi:get::@1->printf_uint]
  // [174] phi printf_uint::uvalue#10 = printf_uint::uvalue#0 [phi:get::@1->printf_uint#0] -- register_copy 
  jsr printf_uint
  // [94] phi from get::@1 to get::@2 [phi:get::@1->get::@2]
  // get::@2
  // [95] call printf_str
  // [165] phi from get::@2 to printf_str [phi:get::@2->printf_str]
  // [165] phi printf_str::putc#13 = &cputc [phi:get::@2->printf_str#0] -- pprz1=pprc1 
  lda #<conio_lib.cputc
  sta.z printf_str.putc
  lda #>conio_lib.cputc
  sta.z printf_str.putc+1
  // [165] phi printf_str::s#13 = s1 [phi:get::@2->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // get::@3
  // [96] stackpush(unsigned int) = get::key#0 -- _stackpushword_=vwum1 
  lda key+1
  pha
  lda key
  pha
  // [97] callexecute lru_cache_index  -- call_stack_near 
  jsr lru_cache_lib.lru_cache_index
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [99] get::$2 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta get__2
  // sideeffect stackpushpadding(1) -- _stackpushpadding_1 
  pha
  // [101] stackpush(char) = get::$2 -- _stackpushbyte_=vbum1 
  pha
  // [102] callexecute lru_cache_get  -- call_stack_near 
  jsr lru_cache_lib.lru_cache_get
  // [103] get::data#0 = stackpull(unsigned int) -- vwum1=_stackpullword_ 
  pla
  sta data
  pla
  sta data+1
  // [104] call printf_str
  // [165] phi from get::@3 to printf_str [phi:get::@3->printf_str]
  // [165] phi printf_str::putc#13 = &cputc [phi:get::@3->printf_str#0] -- pprz1=pprc1 
  lda #<conio_lib.cputc
  sta.z printf_str.putc
  lda #>conio_lib.cputc
  sta.z printf_str.putc+1
  // [165] phi printf_str::s#13 = s2 [phi:get::@3->printf_str#1] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // get::@4
  // [105] printf_uint::uvalue#1 = get::data#0 -- vwum1=vwum2 
  lda data
  sta printf_uint.uvalue
  lda data+1
  sta printf_uint.uvalue+1
  // [106] call printf_uint
  // [174] phi from get::@4 to printf_uint [phi:get::@4->printf_uint]
  // [174] phi printf_uint::uvalue#10 = printf_uint::uvalue#1 [phi:get::@4->printf_uint#0] -- register_copy 
  jsr printf_uint
  // [107] phi from get::@4 to get::@5 [phi:get::@4->get::@5]
  // get::@5
  // [108] call display
  jsr display
  // get::@return
  // [109] return 
  rts
.segment Data
  s: .text "get: "
  .byte 0
.segment Data
  get__2: .byte 0
.segment Data
  data: .word 0
.segment Data
  key: .word 0
.segment Data
  return: .word 0
}

    // code segment
.segment Code
  // set
// void set(__mem() unsigned int key, __mem() unsigned int data)
set: {

    // constants

    // variables

    // [144] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [145] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [146] callexecute gotoxy  -- call_stack_near 
  jsr conio_lib.gotoxy
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [148] call printf_str
  // [165] phi from set to printf_str [phi:set->printf_str]
  // [165] phi printf_str::putc#13 = &cputc [phi:set->printf_str#0] -- pprz1=pprc1 
  lda #<conio_lib.cputc
  sta.z printf_str.putc
  lda #>conio_lib.cputc
  sta.z printf_str.putc+1
  // [165] phi printf_str::s#13 = set::s [phi:set->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // set::@1
  // [149] printf_uint::uvalue#2 = set::key#0 -- vwum1=vwum2 
  lda key
  sta printf_uint.uvalue
  lda key+1
  sta printf_uint.uvalue+1
  // [150] call printf_uint
  // [174] phi from set::@1 to printf_uint [phi:set::@1->printf_uint]
  // [174] phi printf_uint::uvalue#10 = printf_uint::uvalue#2 [phi:set::@1->printf_uint#0] -- register_copy 
  jsr printf_uint
  // [151] phi from set::@1 to set::@2 [phi:set::@1->set::@2]
  // set::@2
  // [152] call printf_str
  // [165] phi from set::@2 to printf_str [phi:set::@2->printf_str]
  // [165] phi printf_str::putc#13 = &cputc [phi:set::@2->printf_str#0] -- pprz1=pprc1 
  lda #<conio_lib.cputc
  sta.z printf_str.putc
  lda #>conio_lib.cputc
  sta.z printf_str.putc+1
  // [165] phi printf_str::s#13 = s2 [phi:set::@2->printf_str#1] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // set::@3
  // [153] printf_uint::uvalue#3 = set::data#0 -- vwum1=vwum2 
  lda data
  sta printf_uint.uvalue
  lda data+1
  sta printf_uint.uvalue+1
  // [154] call printf_uint
  // [174] phi from set::@3 to printf_uint [phi:set::@3->printf_uint]
  // [174] phi printf_uint::uvalue#10 = printf_uint::uvalue#3 [phi:set::@3->printf_uint#0] -- register_copy 
  jsr printf_uint
  // set::@4
  // [155] stackpush(unsigned int) = set::key#0 -- _stackpushword_=vwum1 
  lda key+1
  pha
  lda key
  pha
  // [156] callexecute lru_cache_index  -- call_stack_near 
  jsr lru_cache_lib.lru_cache_index
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [158] set::$2 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta set__2
  // [159] stackpush(char) = set::$2 -- _stackpushbyte_=vbum1 
  pha
  // [160] stackpush(unsigned int) = set::data#0 -- _stackpushword_=vwum1 
  lda data+1
  pha
  lda data
  pha
  // [161] callexecute lru_cache_set  -- call_stack_near 
  jsr lru_cache_lib.lru_cache_set
  // sideeffect stackpullpadding(3) -- _stackpullpadding_3 
  tsx
  txa
  axs #-3
  txs
  // [163] call display
  jsr display
  // set::@return
  // [164] return 
  rts
.segment Data
  s: .text "set: "
  .byte 0
.segment Data
  set__2: .byte 0
.segment Data
  key: .word 0
.segment Data
  data: .word 0
}

    // code segment
.segment Code
  // insert
// void insert(__mem() unsigned int key, unsigned int data)
insert: {

    // constants
  .const data = 0

    // variables

    // [110] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [111] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [112] callexecute gotoxy  -- call_stack_near 
  jsr conio_lib.gotoxy
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [114] call printf_str
  // [165] phi from insert to printf_str [phi:insert->printf_str]
  // [165] phi printf_str::putc#13 = &cputc [phi:insert->printf_str#0] -- pprz1=pprc1 
  lda #<conio_lib.cputc
  sta.z printf_str.putc
  lda #>conio_lib.cputc
  sta.z printf_str.putc+1
  // [165] phi printf_str::s#13 = insert::s [phi:insert->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // insert::@1
  // [115] printf_uint::uvalue#4 = insert::key#0 -- vwum1=vwum2 
  lda key
  sta printf_uint.uvalue
  lda key+1
  sta printf_uint.uvalue+1
  // [116] call printf_uint
  // [174] phi from insert::@1 to printf_uint [phi:insert::@1->printf_uint]
  // [174] phi printf_uint::uvalue#10 = printf_uint::uvalue#4 [phi:insert::@1->printf_uint#0] -- register_copy 
  jsr printf_uint
  // [117] phi from insert::@1 to insert::@2 [phi:insert::@1->insert::@2]
  // insert::@2
  // [118] call printf_str
  // [165] phi from insert::@2 to printf_str [phi:insert::@2->printf_str]
  // [165] phi printf_str::putc#13 = &cputc [phi:insert::@2->printf_str#0] -- pprz1=pprc1 
  lda #<conio_lib.cputc
  sta.z printf_str.putc
  lda #>conio_lib.cputc
  sta.z printf_str.putc+1
  // [165] phi printf_str::s#13 = s2 [phi:insert::@2->printf_str#1] -- pbuz1=pbuc1 
  lda #<@s2
  sta.z printf_str.s
  lda #>@s2
  sta.z printf_str.s+1
  jsr printf_str
  // [119] phi from insert::@2 to insert::@3 [phi:insert::@2->insert::@3]
  // insert::@3
  // [120] call printf_uint
  // [174] phi from insert::@3 to printf_uint [phi:insert::@3->printf_uint]
  // [174] phi printf_uint::uvalue#10 = insert::data#0 [phi:insert::@3->printf_uint#0] -- vwum1=vwuc1 
  lda #<data
  sta printf_uint.uvalue
  lda #>data
  sta printf_uint.uvalue+1
  jsr printf_uint
  // [121] phi from insert::@3 to insert::@4 [phi:insert::@3->insert::@4]
  // insert::@4
  // [122] call printf_str
  // [165] phi from insert::@4 to printf_str [phi:insert::@4->printf_str]
  // [165] phi printf_str::putc#13 = &cputc [phi:insert::@4->printf_str#0] -- pprz1=pprc1 
  lda #<conio_lib.cputc
  sta.z printf_str.putc
  lda #>conio_lib.cputc
  sta.z printf_str.putc+1
  // [165] phi printf_str::s#13 = insert::s2 [phi:insert::@4->printf_str#1] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // insert::@5
  // [123] stackpush(unsigned int) = insert::key#0 -- _stackpushword_=vwum1 
  lda key+1
  pha
  lda key
  pha
  // [124] stackpush(unsigned int) = insert::data#0 -- _stackpushword_=vwuc1 
  lda #>data
  pha
  lda #<data
  pha
  // [125] callexecute lru_cache_insert  -- call_stack_near 
  jsr lru_cache_lib.lru_cache_insert
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [127] call display
  jsr display
  // insert::@return
  // [128] return 
  rts
.segment Data
  s: .text "add: "
  .byte 0
.segment Data
  s2: .text "  "
  .byte 0
.segment Data
  key: .word 0
}

    // code segment
.segment Code
  // delete
// void delete(__mem() unsigned int key)
delete: {

    // constants

    // variables

    // [130] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [131] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [132] callexecute gotoxy  -- call_stack_near 
  jsr conio_lib.gotoxy
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [134] call printf_str
  // [165] phi from delete to printf_str [phi:delete->printf_str]
  // [165] phi printf_str::putc#13 = &cputc [phi:delete->printf_str#0] -- pprz1=pprc1 
  lda #<conio_lib.cputc
  sta.z printf_str.putc
  lda #>conio_lib.cputc
  sta.z printf_str.putc+1
  // [165] phi printf_str::s#13 = delete::s [phi:delete->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // delete::@1
  // [135] printf_uint::uvalue#6 = delete::key#2 -- vwum1=vwum2 
  lda key
  sta printf_uint.uvalue
  lda key+1
  sta printf_uint.uvalue+1
  // [136] call printf_uint
  // [174] phi from delete::@1 to printf_uint [phi:delete::@1->printf_uint]
  // [174] phi printf_uint::uvalue#10 = printf_uint::uvalue#6 [phi:delete::@1->printf_uint#0] -- register_copy 
  jsr printf_uint
  // [137] phi from delete::@1 to delete::@2 [phi:delete::@1->delete::@2]
  // delete::@2
  // [138] call printf_str
  // [165] phi from delete::@2 to printf_str [phi:delete::@2->printf_str]
  // [165] phi printf_str::putc#13 = &cputc [phi:delete::@2->printf_str#0] -- pprz1=pprc1 
  lda #<conio_lib.cputc
  sta.z printf_str.putc
  lda #>conio_lib.cputc
  sta.z printf_str.putc+1
  // [165] phi printf_str::s#13 = s1 [phi:delete::@2->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // delete::@3
  // [139] stackpush(unsigned int) = delete::key#2 -- _stackpushword_=vwum1 
  lda key+1
  pha
  lda key
  pha
  // [140] callexecute lru_cache_delete  -- call_stack_near 
  jsr lru_cache_lib.lru_cache_delete
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [142] call display
  jsr display
  // delete::@return
  // [143] return 
  rts
.segment Data
  s: .text "del: "
  .byte 0
.segment Data
  key: .word 0
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // main::SEI1
  // asm { sei  }
  sei
  // [45] phi from main::SEI1 to main::@8 [phi:main::SEI1->main::@8]
  // main::@8
  // [46] callexecute lru_cache_init  -- call_stack_near 
  jsr lru_cache_lib.lru_cache_init
  // [47] callexecute clrscr  -- call_stack_near 
  jsr conio_lib.clrscr
  // [48] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [49] callexecute scroll  -- call_stack_near 
  jsr conio_lib.scroll
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // main::@1
__b1:
  // sideeffect stackpushpadding(1) -- _stackpushpadding_1 
  pha
  // [52] callexecute lru_cache_is_max  -- call_stack_near 
  jsr lru_cache_lib.lru_cache_is_max
  // [53] main::$5 = stackpull(bool) -- vbom1=_stackpullbool_ 
  pla
  sta main__5
  // [54] if(main::$5) goto main::@2 -- vbom1_then_la1 
  cmp #0
  beq !__b2+
  jmp __b2
!__b2:
  // [55] phi from main::@1 to main::@6 [phi:main::@1->main::@6]
  // main::@6
  // [56] call rand
  jsr rand
  // [57] rand::return#2 = rand::return#0 -- vwum1=vwum2 
  lda rand.return
  sta rand.return_1
  lda rand.return+1
  sta rand.return_1+1
  // main::@9
  // [58] main::$6 = rand::return#2 -- vwum1=vwum2 
  lda rand.return_1
  sta main__6
  lda rand.return_1+1
  sta main__6+1
  // [59] main::key#0 = main::$6 & $20-1 -- vwum1=vwum2_band_vbuc1 
  lda #$20-1
  and main__6
  sta key
  lda #0
  sta key+1
  // [60] get::key#0 = main::key#0 -- vwum1=vwum2 
  lda key
  sta get.key
  lda key+1
  sta get.key+1
  // [61] call get
  jsr get
  // [62] get::return#2 = get::data#0 -- vwum1=vwum2 
  lda get.data
  sta get.return
  lda get.data+1
  sta get.return+1
  // main::@10
  // [63] main::data#0 = get::return#2 -- vwum1=vwum2 
  lda get.return
  sta data
  lda get.return+1
  sta data+1
  // [64] if(main::data#0!=$ffff) goto main::@3 -- vwum1_neq_vwuc1_then_la1 
  cmp #>$ffff
  bne __b3
  lda data
  cmp #<$ffff
  bne __b3
  // main::@7
  // [65] insert::key#0 = main::key#0 -- vwum1=vwum2 
  lda key
  sta insert.key
  lda key+1
  sta insert.key+1
  // [66] call insert
  jsr insert
  jmp __b1
  // main::@3
__b3:
  // [67] main::data#1 = main::data#0 + 1 -- vwum1=vwum2_plus_1 
  clc
  lda data
  adc #1
  sta data_1
  lda data+1
  adc #0
  sta data_1+1
  // [68] if(main::data#1<$14) goto main::@4 -- vwum1_lt_vbuc1_then_la1 
  bne !+
  lda data_1
  cmp #$14
  bcc __b4
!:
  // main::@5
  // [69] delete::key#1 = main::key#0 -- vwum1=vwum2 
  lda key
  sta delete.key
  lda key+1
  sta delete.key+1
  // [70] call delete
  // [129] phi from main::@5 to delete [phi:main::@5->delete]
  // [129] phi delete::key#2 = delete::key#1 [phi:main::@5->delete#0] -- register_copy 
  jsr delete
  jmp __b1
  // main::@4
__b4:
  // [71] set::key#0 = main::key#0 -- vwum1=vwum2 
  lda key
  sta set.key
  lda key+1
  sta set.key+1
  // [72] set::data#0 = main::data#1 -- vwum1=vwum2 
  lda data_1
  sta set.data
  lda data_1+1
  sta set.data+1
  // [73] call set
  jsr set
  jmp __b1
  // main::@2
__b2:
  // sideeffect stackpushpadding(2) -- _stackpushpadding_2 
  pha
  pha
  // [75] callexecute lru_cache_find_last  -- call_stack_near 
  jsr lru_cache_lib.lru_cache_find_last
  // [76] main::last#0 = stackpull(unsigned int) -- vwum1=_stackpullword_ 
  pla
  sta last
  pla
  sta last+1
  // [77] delete::key#0 = main::last#0 -- vwum1=vwum2 
  lda last
  sta delete.key
  lda last+1
  sta delete.key+1
  // [78] call delete
  // [129] phi from main::@2 to delete [phi:main::@2->delete]
  // [129] phi delete::key#2 = delete::key#0 [phi:main::@2->delete#0] -- register_copy 
  jsr delete
  jmp __b1
.segment Data
  main__5: .byte 0
.segment Data
  main__6: .word 0
.segment Data
  last: .word 0
.segment Data
  key: .word 0
.segment Data
  data: .word 0
.segment Data
  data_1: .word 0
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // [1] phi from __start to __start::__init1 [phi:__start->__start::__init1]
  // __start::__init1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call __conio_lib_start
  // [41] phi from __start::@1 to __conio_lib_start [phi:__start::@1->__conio_lib_start]
  jsr conio_lib.__conio_lib_start
  // [4] phi from __start::@1 to __start::@2 [phi:__start::@1->__start::@2]
  // __start::@2
  // [5] call main
  // [43] phi from __start::@2 to main [phi:__start::@2->main]
  jsr main
  // __start::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // The digits used for numbers
  DIGITS: .text "0123456789abcdef"
.segment Data
  // Values of hexadecimal digits
  RADIX_HEXADECIMAL_VALUES: .word $1000, $100, $10
.segment Data
  s1: .text "      "
  .byte 0
.segment Data
  s2: .text ":"
  .byte 0
.segment Data
  // The random state variable
  rand_state: .word 1

.namespace conio_lib {
    // File Comments
// Create a library of important conio functions.
  // Global constants and variables

    // constants
  .label LIGHT_BLUE = $e
  .label STACK_BASE = $103
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400

    // variables

  .label conio_line_color = 2
  .label conio_line_text = 4
    // code segment
.segment Code
  // clrscr
// clears the screen and moves the cursor to the upper left-hand corner of the screen.
// void conio_lib.clrscr()
clrscr: {

    // constants

    // variables

  .label line_cols = 6
  .label line_text = $1a
    // [133] phi from clrscr to clrscr::@1 [phi:clrscr->clrscr::@1]
  // [133] phi clrscr::line_cols#5 = COLORRAM [phi:clrscr->clrscr::@1#0] -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z line_cols
  lda #>COLORRAM
  sta.z line_cols+1
  // [133] phi clrscr::line_text#5 = DEFAULT_SCREEN [phi:clrscr->clrscr::@1#1] -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z line_text
  lda #>DEFAULT_SCREEN
  sta.z line_text+1
  // [133] phi clrscr::l#2 = 0 [phi:clrscr->clrscr::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // clrscr::@1
__b1:
  // [134] if(clrscr::l#2<$19) goto clrscr::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b2
  // clrscr::@2
  // [135] conio_cursor_x = 0 -- vbum1=vbuc1 
  lda #0
  sta conio_cursor_x
  // [136] conio_cursor_y = 0 -- vbum1=vbuc1 
  sta conio_cursor_y
  // [137] conio_line_text = DEFAULT_SCREEN -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [138] conio_line_color = COLORRAM -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z conio_line_color
  lda #>COLORRAM
  sta.z conio_line_color+1
  // clrscr::@return
  // [139] return 
  rts
  // [140] phi from clrscr::@1 to clrscr::@3 [phi:clrscr::@1->clrscr::@3]
__b2:
  // [140] phi clrscr::c#2 = 0 [phi:clrscr::@1->clrscr::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // clrscr::@3
__b3:
  // [141] if(clrscr::c#2<$28) goto clrscr::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b4
  // clrscr::@5
  // [142] clrscr::line_text#1 = clrscr::line_text#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_text
  sta.z line_text
  bcc !+
  inc.z line_text+1
!:
  // [143] clrscr::line_cols#1 = clrscr::line_cols#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_cols
  sta.z line_cols
  bcc !+
  inc.z line_cols+1
!:
  // [144] clrscr::l#1 = ++ clrscr::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [133] phi from clrscr::@5 to clrscr::@1 [phi:clrscr::@5->clrscr::@1]
  // [133] phi clrscr::line_cols#5 = clrscr::line_cols#1 [phi:clrscr::@5->clrscr::@1#0] -- register_copy 
  // [133] phi clrscr::line_text#5 = clrscr::line_text#1 [phi:clrscr::@5->clrscr::@1#1] -- register_copy 
  // [133] phi clrscr::l#2 = clrscr::l#1 [phi:clrscr::@5->clrscr::@1#2] -- register_copy 
  jmp __b1
  // clrscr::@4
__b4:
  // [145] clrscr::line_text#5[clrscr::c#2] = ' ' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #' '
  sta (line_text),y
  // [146] clrscr::line_cols#5[clrscr::c#2] = conio_textcolor -- pbuz1_derefidx_vbuyy=vbum2 
  lda conio_textcolor
  sta (line_cols),y
  // [147] clrscr::c#1 = ++ clrscr::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [140] phi from clrscr::@4 to clrscr::@3 [phi:clrscr::@4->clrscr::@3]
  // [140] phi clrscr::c#2 = clrscr::c#1 [phi:clrscr::@4->clrscr::@3#0] -- register_copy 
  jmp __b3
}

    // code segment
.segment Code
  // gotoxy
// Set the cursor to the specified position
// void conio_lib.gotoxy(__register(Y) char x, __register(A) char y)
gotoxy: {

    // constants
  .const OFFSET_STACK_X = 1
  .const OFFSET_STACK_Y = 0

    // variables

  .label gotoxy__5 = 6
  .label gotoxy__6 = 8
    // [113] gotoxy::x#0 = stackidx(char,gotoxy::OFFSET_STACK_X) -- vbuyy=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_X,x
  tay
  // [114] gotoxy::y#0 = stackidx(char,gotoxy::OFFSET_STACK_Y) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_Y,x
  // [115] if(gotoxy::y#0<$19+1) goto gotoxy::@3 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$19+1
  bcc __b1
  // [117] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [117] phi gotoxy::y#2 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuaa=vbuc1 
  lda #0
  // [116] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [117] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [117] phi gotoxy::y#2 = gotoxy::y#0 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
__b1:
  // [118] if(gotoxy::x#0<$28) goto gotoxy::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b2
  // [120] phi from gotoxy::@1 to gotoxy::@2 [phi:gotoxy::@1->gotoxy::@2]
  // [120] phi gotoxy::x#3 = 0 [phi:gotoxy::@1->gotoxy::@2#0] -- vbuyy=vbuc1 
  ldy #0
  // [119] phi from gotoxy::@1 to gotoxy::@4 [phi:gotoxy::@1->gotoxy::@4]
  // gotoxy::@4
  // [120] phi from gotoxy::@4 to gotoxy::@2 [phi:gotoxy::@4->gotoxy::@2]
  // [120] phi gotoxy::x#3 = gotoxy::x#0 [phi:gotoxy::@4->gotoxy::@2#0] -- register_copy 
  // gotoxy::@2
__b2:
  // [121] conio_cursor_x = gotoxy::x#3 -- vbum1=vbuyy 
  sty conio_cursor_x
  // [122] conio_cursor_y = gotoxy::y#2 -- vbum1=vbuaa 
  sta conio_cursor_y
  // [123] gotoxy::$7 = (unsigned int)gotoxy::y#2 -- vwum1=_word_vbuaa 
  sta gotoxy__7
  lda #0
  sta gotoxy__7+1
  // [124] gotoxy::$8 = gotoxy::$7 << 2 -- vwum1=vwum2_rol_2 
  lda gotoxy__7
  asl
  sta gotoxy__8
  lda gotoxy__7+1
  rol
  sta gotoxy__8+1
  asl gotoxy__8
  rol gotoxy__8+1
  // [125] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwum1=vwum2_plus_vwum1 
  clc
  lda gotoxy__9
  adc gotoxy__8
  sta gotoxy__9
  lda gotoxy__9+1
  adc gotoxy__8+1
  sta gotoxy__9+1
  // [126] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwum1=vwum1_rol_3 
  asl line_offset
  rol line_offset+1
  asl line_offset
  rol line_offset+1
  asl line_offset
  rol line_offset+1
  // [127] gotoxy::$5 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwum2 
  lda line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z gotoxy__5
  lda line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z gotoxy__5+1
  // [128] conio_line_text = gotoxy::$5 -- pbuz1=pbuz2 
  lda.z gotoxy__5
  sta.z conio_line_text
  lda.z gotoxy__5+1
  sta.z conio_line_text+1
  // [129] gotoxy::$6 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwum2 
  lda line_offset
  clc
  adc #<COLORRAM
  sta.z gotoxy__6
  lda line_offset+1
  adc #>COLORRAM
  sta.z gotoxy__6+1
  // [130] conio_line_color = gotoxy::$6 -- pbuz1=pbuz2 
  lda.z gotoxy__6
  sta.z conio_line_color
  lda.z gotoxy__6+1
  sta.z conio_line_color+1
  // gotoxy::@return
  // [131] return 
  rts
.segment Data
  gotoxy__7: .word 0
.segment Data
  .label line_offset = gotoxy__7
.segment Data
  gotoxy__8: .word 0
.segment Data
  .label gotoxy__9 = gotoxy__7
}

    // code segment
.segment Code
  // cputc
// Output one character at the current cursor position
// Moves the cursor forward. Scrolls the entire screen if needed
// void conio_lib.cputc(__register(A) char c)
cputc: {

    // constants
  .const OFFSET_STACK_C = 0

    // variables

    // [85] cputc::c#0 = stackidx(char,cputc::OFFSET_STACK_C) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  // [86] if(cputc::c#0==' ') goto cputc::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #'\n'
  beq __b1
  // cputc::@2
  // [87] conio_line_text[conio_cursor_x] = cputc::c#0 -- pbuz1_derefidx_vbum2=vbuaa 
  ldy conio_cursor_x
  sta (conio_line_text),y
  // [88] conio_line_color[conio_cursor_x] = conio_textcolor -- pbuz1_derefidx_vbum2=vbum3 
  lda conio_textcolor
  sta (conio_line_color),y
  // [89] conio_cursor_x = ++ conio_cursor_x -- vbum1=_inc_vbum1 
  inc conio_cursor_x
  // [90] if(conio_cursor_x!=$28) goto cputc::@return -- vbum1_neq_vbuc1_then_la1 
  lda #$28
  cmp conio_cursor_x
  bne __breturn
  // [91] phi from cputc::@2 to cputc::@3 [phi:cputc::@2->cputc::@3]
  // cputc::@3
  // [92] callexecute cputln  -- call_stack_near 
  jsr conio_lib.cputln
  // cputc::@return
__breturn:
  // [93] return 
  rts
  // [94] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
  // cputc::@1
__b1:
  // [95] callexecute cputln  -- call_stack_near 
  jsr conio_lib.cputln
  rts
}

    // code segment
.segment Code
  // cputln
// Print a newline
// void conio_lib.cputln()
cputln: {

    // constants

    // variables

    // [79] conio_line_text = conio_line_text + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [80] conio_line_color = conio_line_color + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [81] conio_cursor_x = 0 -- vbum1=vbuc1 
  lda #0
  sta conio_cursor_x
  // [82] conio_cursor_y = ++ conio_cursor_y -- vbum1=_inc_vbum1 
  inc conio_cursor_y
  // [83] call cscroll
  jsr cscroll
  // cputln::@return
  // [84] return 
  rts
}

    // code segment
.segment Code
  // scroll
// If onoff is 1, scrolling is enabled when outputting past the end of the screen
// If onoff is 0, scrolling is disabled and the cursor instead moves to (0,0)
// The function returns the old scroll setting.
// __register(A) char conio_lib.scroll(__register(X) char onoff)
scroll: {

    // constants
  .const OFFSET_STACK_ONOFF = 0
  .const OFFSET_STACK_RETURN_0 = 0

    // variables

    // [19] scroll::onoff#0 = stackidx(char,scroll::OFFSET_STACK_ONOFF) -- vbuxx=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_ONOFF,x
  tax
  // [20] scroll::return#0 = conio_scroll_enable -- vbuaa=vbum1 
  lda conio_scroll_enable
  // [21] conio_scroll_enable = scroll::onoff#0 -- vbum1=vbuxx 
  stx conio_scroll_enable
  // scroll::@return
  // [22] stackidx(char,scroll::OFFSET_STACK_RETURN_0) = scroll::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  // [23] return 
  rts
}

    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp(2) void *destination, __zp(4) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label destination = $a
  .label dst = $a
  .label source = 6
  .label src = 6
  .label src_end = 8
    // [167] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [168] memcpy::src#4 = (char *)memcpy::source#2
  // [169] memcpy::dst#4 = (char *)memcpy::destination#2
  // [170] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [170] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [170] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [171] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [172] return 
  rts
  // memcpy::@2
__b2:
  // [173] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [174] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [175] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
  inc.z src
  bne !+
  inc.z src+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(__zp(2) void *str, __register(X) char c, unsigned int num)
memset: {

    // constants

    // variables

  .label dst = $a
  .label end = 8
  .label str = $a
    // memset::@1
  // [177] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [178] memset::dst#4 = (char *)memset::str#3
  // [179] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [179] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [180] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [181] return 
  rts
  // memset::@3
__b3:
  // [182] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [183] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // cscroll
// Scroll the entire screen if the cursor is beyond the last line
// void cscroll()
cscroll: {

    // constants

    // variables

    // [148] if(conio_cursor_y!=$19) goto cscroll::@return -- vbum1_neq_vbuc1_then_la1 
  lda #$19
  cmp conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [149] if(0!=conio_scroll_enable) goto cscroll::@3 -- 0_neq_vbum1_then_la1 
  lda conio_scroll_enable
  bne __b3
  // cscroll::@2
  // [150] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [151] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [152] callexecute gotoxy  -- call_stack_near 
  jsr conio_lib.gotoxy
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // cscroll::@return
__breturn:
  // [154] return 
  rts
  // [155] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [156] call memcpy
  // [166] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [166] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [166] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [157] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [158] call memcpy
  // [166] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [166] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [166] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [159] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [160] call memset
  // [176] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [176] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [176] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [161] memset::c#1 = conio_textcolor -- vbuxx=vbum1 
  ldx conio_textcolor
  // [162] call memset
  // [176] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [176] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [176] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [163] conio_line_text = conio_line_text - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [164] conio_line_color = conio_line_color - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [165] conio_cursor_y = -- conio_cursor_y -- vbum1=_dec_vbum1 
  dec conio_cursor_y
  rts
}

    // code segment
.segment Code
  // conio_c64_init
// Set initial cursor position
// void conio_lib.conio_c64_init()
conio_c64_init: {

    // constants
  // Position cursor at current line
  .label BASIC_CURSOR_LINE = $d6

    // variables

    // [10] conio_c64_init::line#0 = *conio_c64_init::BASIC_CURSOR_LINE -- vbuxx=_deref_pbuc1 
  ldx.z BASIC_CURSOR_LINE
  // [11] if(conio_c64_init::line#0<$19) goto conio_c64_init::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b1
  // [13] phi from conio_c64_init to conio_c64_init::@1 [phi:conio_c64_init->conio_c64_init::@1]
  // [13] phi conio_c64_init::line#2 = $19-1 [phi:conio_c64_init->conio_c64_init::@1#0] -- vbuxx=vbuc1 
  ldx #$19-1
  // [12] phi from conio_c64_init to conio_c64_init::@2 [phi:conio_c64_init->conio_c64_init::@2]
  // conio_c64_init::@2
  // [13] phi from conio_c64_init::@2 to conio_c64_init::@1 [phi:conio_c64_init::@2->conio_c64_init::@1]
  // [13] phi conio_c64_init::line#2 = conio_c64_init::line#0 [phi:conio_c64_init::@2->conio_c64_init::@1#0] -- register_copy 
  // conio_c64_init::@1
__b1:
  // [14] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [15] stackpush(char) = conio_c64_init::line#2 -- _stackpushbyte_=vbuxx 
  txa
  pha
  // [16] callexecute gotoxy  -- call_stack_near 
  jsr conio_lib.gotoxy
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // conio_c64_init::@return
  // [18] return 
  rts
}

    // code segment
.segment Code
  // __conio_lib_start
// void conio_lib.__conio_lib_start()
__conio_lib_start: {

    // constants

    // variables

    // __conio_lib_start::__init1
  // [1] conio_cursor_x = 0 -- vbum1=vbuc1 
  lda #0
  sta conio_cursor_x
  // [2] conio_cursor_y = 0 -- vbum1=vbuc1 
  sta conio_cursor_y
  // [3] conio_line_text = DEFAULT_SCREEN -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [4] conio_line_color = COLORRAM -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z conio_line_color
  lda #>COLORRAM
  sta.z conio_line_color+1
  // [5] conio_textcolor = LIGHT_BLUE -- vbum1=vbuc1 
  lda #LIGHT_BLUE
  sta conio_textcolor
  // [6] conio_display_cursor = 0 -- vbum1=vbuc1 
  lda #0
  sta conio_display_cursor
  // [7] conio_scroll_enable = 1 -- vbum1=vbuc1 
  lda #1
  sta conio_scroll_enable
  // [8] call conio_c64_init
  jsr conio_lib.conio_c64_init
  // __conio_lib_start::@return
  // [9] return 
  rts
}

    // Exported Global Data
.segment Data
  // The number of bytes on the screen
  // The current cursor x-position
  conio_cursor_x: .byte 0
.segment Data
  // The current cursor y-position
  conio_cursor_y: .byte 0
.segment Data
  // The current text color
  conio_textcolor: .byte 0
.segment Data
  // Is a cursor whown when waiting for input (0: no, other: yes)
  conio_display_cursor: .byte 0
.segment Data
  // Is scrolling enabled when outputting beyond the end of the screen (1: yes, 0: no).
  // If disabled the cursor just moves back to (0,0) instead
  conio_scroll_enable: .byte 0

} // namespace
.namespace lru_cache_lib {
    // File Comments
/**
 * @file lru-cache-lib-zp-varcall.c
 * @author Sven Van de Velde (sven.van.de.velde@telenet.be)
 * @brief Least Recently Used Cache using a hash table and a double linked list, searchable.
 * To store fast and retrieve fast elements from an array. To search fast the last used element and delete it.
 * @version 1.0
 * @date 2024-06-30
 *
 * @copyright Copyright (c) 2024
 *
 */
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2
  .label SIZEOF_CHAR = 1
  .label OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS = 1
  .label OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA = $40
  .label OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT = $a0
  .label OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV = $80
  .label OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK = $c0
  .label OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST = $e1
  .label OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST = $e2
  .label OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT = $e0
  .label OFFSET_STRUCT_LRU_CACHE_TABLE_S_SIZE = $e3
  .label STACK_BASE = $103
  .label SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER = $c
  .label SIZEOF_STRUCT_LRU_CACHE_TABLE_S = $e4

    // variables

    // code segment
.segment Code
  // lru_cache_init
// void lru_cache_lib.lru_cache_init()
lru_cache_init: {

    // constants
  .const memset_fast1_c = $ff
  .const memset_fast2_c = $ff
  .const memset_fast3_c = $ff
  .const memset_fast4_c = $ff
  .const memset_fast5_c = $ff
  .label memset_fast1_destination = lru_cache
  .label memset_fast2_destination = lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA
  .label memset_fast3_destination = lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT
  .label memset_fast4_destination = lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV
  .label memset_fast5_destination = lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK

    // variables

    // [291] phi from lru_cache_init to lru_cache_init::memset_fast1 [phi:lru_cache_init->lru_cache_init::memset_fast1]
  // lru_cache_init::memset_fast1
  // [292] phi from lru_cache_init::memset_fast1 to lru_cache_init::memset_fast1_@1 [phi:lru_cache_init::memset_fast1->lru_cache_init::memset_fast1_@1]
  // [292] phi lru_cache_init::memset_fast1_num#2 = SIZEOF_UNSIGNED_INT*$20 [phi:lru_cache_init::memset_fast1->lru_cache_init::memset_fast1_@1#0] -- vbuxx=vbuc1 
  ldx #SIZEOF_UNSIGNED_INT*$20
  // [292] phi from lru_cache_init::memset_fast1_@1 to lru_cache_init::memset_fast1_@1 [phi:lru_cache_init::memset_fast1_@1->lru_cache_init::memset_fast1_@1]
  // [292] phi lru_cache_init::memset_fast1_num#2 = lru_cache_init::memset_fast1_num#1 [phi:lru_cache_init::memset_fast1_@1->lru_cache_init::memset_fast1_@1#0] -- register_copy 
  // lru_cache_init::memset_fast1_@1
memset_fast1___b1:
  // [293] lru_cache_init::memset_fast1_destination#0[lru_cache_init::memset_fast1_num#2] = lru_cache_init::memset_fast1_c#0 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #memset_fast1_c
  sta memset_fast1_destination,x
  // [294] lru_cache_init::memset_fast1_num#1 = -- lru_cache_init::memset_fast1_num#2 -- vbuxx=_dec_vbuxx 
  dex
  // [295] if(0!=lru_cache_init::memset_fast1_num#1) goto lru_cache_init::memset_fast1_@1 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne memset_fast1___b1
  // [296] phi from lru_cache_init::memset_fast1_@1 to lru_cache_init::memset_fast2 [phi:lru_cache_init::memset_fast1_@1->lru_cache_init::memset_fast2]
  // lru_cache_init::memset_fast2
  // [297] phi from lru_cache_init::memset_fast2 to lru_cache_init::memset_fast2_@1 [phi:lru_cache_init::memset_fast2->lru_cache_init::memset_fast2_@1]
  // [297] phi lru_cache_init::memset_fast2_num#2 = SIZEOF_UNSIGNED_INT*$20 [phi:lru_cache_init::memset_fast2->lru_cache_init::memset_fast2_@1#0] -- vbuxx=vbuc1 
  ldx #SIZEOF_UNSIGNED_INT*$20
  // [297] phi from lru_cache_init::memset_fast2_@1 to lru_cache_init::memset_fast2_@1 [phi:lru_cache_init::memset_fast2_@1->lru_cache_init::memset_fast2_@1]
  // [297] phi lru_cache_init::memset_fast2_num#2 = lru_cache_init::memset_fast2_num#1 [phi:lru_cache_init::memset_fast2_@1->lru_cache_init::memset_fast2_@1#0] -- register_copy 
  // lru_cache_init::memset_fast2_@1
memset_fast2___b1:
  // [298] lru_cache_init::memset_fast2_destination#0[lru_cache_init::memset_fast2_num#2] = lru_cache_init::memset_fast2_c#0 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #memset_fast2_c
  sta memset_fast2_destination,x
  // [299] lru_cache_init::memset_fast2_num#1 = -- lru_cache_init::memset_fast2_num#2 -- vbuxx=_dec_vbuxx 
  dex
  // [300] if(0!=lru_cache_init::memset_fast2_num#1) goto lru_cache_init::memset_fast2_@1 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne memset_fast2___b1
  // [301] phi from lru_cache_init::memset_fast2_@1 to lru_cache_init::memset_fast3 [phi:lru_cache_init::memset_fast2_@1->lru_cache_init::memset_fast3]
  // lru_cache_init::memset_fast3
  // [302] phi from lru_cache_init::memset_fast3 to lru_cache_init::memset_fast3_@1 [phi:lru_cache_init::memset_fast3->lru_cache_init::memset_fast3_@1]
  // [302] phi lru_cache_init::memset_fast3_num#2 = SIZEOF_CHAR*$20 [phi:lru_cache_init::memset_fast3->lru_cache_init::memset_fast3_@1#0] -- vbuxx=vbuc1 
  ldx #SIZEOF_CHAR*$20
  // [302] phi from lru_cache_init::memset_fast3_@1 to lru_cache_init::memset_fast3_@1 [phi:lru_cache_init::memset_fast3_@1->lru_cache_init::memset_fast3_@1]
  // [302] phi lru_cache_init::memset_fast3_num#2 = lru_cache_init::memset_fast3_num#1 [phi:lru_cache_init::memset_fast3_@1->lru_cache_init::memset_fast3_@1#0] -- register_copy 
  // lru_cache_init::memset_fast3_@1
memset_fast3___b1:
  // [303] lru_cache_init::memset_fast3_destination#0[lru_cache_init::memset_fast3_num#2] = lru_cache_init::memset_fast3_c#0 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #memset_fast3_c
  sta memset_fast3_destination,x
  // [304] lru_cache_init::memset_fast3_num#1 = -- lru_cache_init::memset_fast3_num#2 -- vbuxx=_dec_vbuxx 
  dex
  // [305] if(0!=lru_cache_init::memset_fast3_num#1) goto lru_cache_init::memset_fast3_@1 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne memset_fast3___b1
  // [306] phi from lru_cache_init::memset_fast3_@1 to lru_cache_init::memset_fast4 [phi:lru_cache_init::memset_fast3_@1->lru_cache_init::memset_fast4]
  // lru_cache_init::memset_fast4
  // [307] phi from lru_cache_init::memset_fast4 to lru_cache_init::memset_fast4_@1 [phi:lru_cache_init::memset_fast4->lru_cache_init::memset_fast4_@1]
  // [307] phi lru_cache_init::memset_fast4_num#2 = SIZEOF_CHAR*$20 [phi:lru_cache_init::memset_fast4->lru_cache_init::memset_fast4_@1#0] -- vbuxx=vbuc1 
  ldx #SIZEOF_CHAR*$20
  // [307] phi from lru_cache_init::memset_fast4_@1 to lru_cache_init::memset_fast4_@1 [phi:lru_cache_init::memset_fast4_@1->lru_cache_init::memset_fast4_@1]
  // [307] phi lru_cache_init::memset_fast4_num#2 = lru_cache_init::memset_fast4_num#1 [phi:lru_cache_init::memset_fast4_@1->lru_cache_init::memset_fast4_@1#0] -- register_copy 
  // lru_cache_init::memset_fast4_@1
memset_fast4___b1:
  // [308] lru_cache_init::memset_fast4_destination#0[lru_cache_init::memset_fast4_num#2] = lru_cache_init::memset_fast4_c#0 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #memset_fast4_c
  sta memset_fast4_destination,x
  // [309] lru_cache_init::memset_fast4_num#1 = -- lru_cache_init::memset_fast4_num#2 -- vbuxx=_dec_vbuxx 
  dex
  // [310] if(0!=lru_cache_init::memset_fast4_num#1) goto lru_cache_init::memset_fast4_@1 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne memset_fast4___b1
  // [311] phi from lru_cache_init::memset_fast4_@1 to lru_cache_init::memset_fast5 [phi:lru_cache_init::memset_fast4_@1->lru_cache_init::memset_fast5]
  // lru_cache_init::memset_fast5
  // [312] phi from lru_cache_init::memset_fast5 to lru_cache_init::memset_fast5_@1 [phi:lru_cache_init::memset_fast5->lru_cache_init::memset_fast5_@1]
  // [312] phi lru_cache_init::memset_fast5_num#2 = SIZEOF_CHAR*$20 [phi:lru_cache_init::memset_fast5->lru_cache_init::memset_fast5_@1#0] -- vbuxx=vbuc1 
  ldx #SIZEOF_CHAR*$20
  // [312] phi from lru_cache_init::memset_fast5_@1 to lru_cache_init::memset_fast5_@1 [phi:lru_cache_init::memset_fast5_@1->lru_cache_init::memset_fast5_@1]
  // [312] phi lru_cache_init::memset_fast5_num#2 = lru_cache_init::memset_fast5_num#1 [phi:lru_cache_init::memset_fast5_@1->lru_cache_init::memset_fast5_@1#0] -- register_copy 
  // lru_cache_init::memset_fast5_@1
memset_fast5___b1:
  // [313] lru_cache_init::memset_fast5_destination#0[lru_cache_init::memset_fast5_num#2] = lru_cache_init::memset_fast5_c#0 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #memset_fast5_c
  sta memset_fast5_destination,x
  // [314] lru_cache_init::memset_fast5_num#1 = -- lru_cache_init::memset_fast5_num#2 -- vbuxx=_dec_vbuxx 
  dex
  // [315] if(0!=lru_cache_init::memset_fast5_num#1) goto lru_cache_init::memset_fast5_@1 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne memset_fast5___b1
  // lru_cache_init::@1
  // [316] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) = $ff -- _deref_pbuc1=vbuc2 
  lda #$ff
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  // [317] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) = $ff -- _deref_pbuc1=vbuc2 
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  // [318] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT
  // [319] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_SIZE) = $20 -- _deref_pbuc1=vbuc2 
  lda #$20
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_SIZE
  // lru_cache_init::@return
  // [320] return 
  rts
}

    // code segment
.segment Code
  // lru_cache_hash
// __mem unsigned char lru_cache_seed;
// __register(A) char lru_cache_hash(__mem() unsigned int key)
lru_cache_hash: {

    // constants

    // variables

    // [353] lru_cache_hash::$0 = lru_cache_hash::key#4 & $20-1 -- vwum1=vwum1_band_vbuc1 
  lda #$20-1
  and lru_cache_hash__0
  sta lru_cache_hash__0
  lda #0
  sta lru_cache_hash__0+1
  // [354] lru_cache_hash::return#0 = (char)lru_cache_hash::$0 -- vbuaa=_byte_vwum1 
  lda lru_cache_hash__0
  // lru_cache_hash::@return
  // [355] return 
  rts
.segment Data
  .label lru_cache_hash__0 = key
.segment Data
  key: .word 0
}

    // code segment
.segment Code
  // lru_cache_find_last
// __mem() unsigned int lru_cache_lib.lru_cache_find_last()
lru_cache_find_last: {

    // constants
  .const OFFSET_STACK_RETURN_0 = 0

    // variables

    // [286] lru_cache_find_last::$0 = *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) << 1 -- vbuaa=_deref_pbuc1_rol_1 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  asl
  // [287] lru_cache_find_last::return#0 = ((unsigned int *)&lru_cache)[lru_cache_find_last::$0] -- vwum1=pwuc1_derefidx_vbuaa 
  tay
  lda lru_cache,y
  sta return
  lda lru_cache+1,y
  sta return+1
  // lru_cache_find_last::@return
  // [288] stackidx(unsigned int,lru_cache_find_last::OFFSET_STACK_RETURN_0) = lru_cache_find_last::return#0 -- _stackidxword_vbuc1=vwum1 
  tsx
  lda return
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  lda return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_0+1,x
  // [289] return 
  rts
.segment Data
  return: .word 0
}

    // code segment
.segment Code
  // lru_cache_is_max
// inline lru_cache_index_t lru_cache_hash(lru_cache_key_t key) {
//     lru_cache_seed = key;
//     asm {
//                     lda lru_cache_seed
//                     beq !doEor+
//                     asl
//                     beq !noEor+
//                     bcc !noEor+
//         !doEor:     eor #$2b
//         !noEor:     sta lru_cache_seed
//     }
//     return lru_cache_seed % LRU_CACHE_SIZE;
// }
// __register(A) bool lru_cache_lib.lru_cache_is_max()
lru_cache_is_max: {

    // constants
  .const OFFSET_STACK_RETURN_0 = 0

    // variables

    // [283] lru_cache_is_max::return#0 = *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT) >= $18 -- vboaa=_deref_pbuc1_ge_vbuc2 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT
  cmp #$18
  bcs !+
  lda #0
  jmp !e+
!:
  lda #1
!e:
  // lru_cache_is_max::@return
  // [284] stackidx(bool,lru_cache_is_max::OFFSET_STACK_RETURN_0) = lru_cache_is_max::return#0 -- _stackidxbool_vbuc1=vboaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  // [285] return 
  rts
}

    // code segment
.segment Code
  // lru_cache_index
// __register(X) char lru_cache_lib.lru_cache_index(__mem() unsigned int key)
lru_cache_index: {

    // constants
  .const OFFSET_STACK_KEY = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

    // [270] lru_cache_index::key#0 = stackidx(unsigned int,lru_cache_index::OFFSET_STACK_KEY) -- vwum1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_KEY,x
  sta key_1
  lda STACK_BASE+OFFSET_STACK_KEY+1,x
  sta key_1+1
  // [271] lru_cache_hash::key#0 = lru_cache_index::key#0 -- vwum1=vwum2 
  lda key_1
  sta lru_cache_hash.key
  lda key_1+1
  sta lru_cache_hash.key+1
  // [272] call lru_cache_hash
  // [352] phi from lru_cache_index to lru_cache_hash [phi:lru_cache_index->lru_cache_hash]
  // [352] phi lru_cache_hash::key#4 = lru_cache_hash::key#0 [phi:lru_cache_index->lru_cache_hash#0] -- register_copy 
  jsr lru_cache_hash
  // [273] lru_cache_hash::return#2 = lru_cache_hash::return#0
  // lru_cache_index::@4
  // [274] lru_cache_index::index#0 = lru_cache_hash::return#2 -- vbuxx=vbuaa 
  tax
  // [275] phi from lru_cache_index::@3 lru_cache_index::@4 to lru_cache_index::@1 [phi:lru_cache_index::@3/lru_cache_index::@4->lru_cache_index::@1]
__b1:
  // [275] phi lru_cache_index::index#2 = lru_cache_index::index#1 [phi:lru_cache_index::@3/lru_cache_index::@4->lru_cache_index::@1#0] -- register_copy 
// Search till index == 0xFF, following the links.
  // lru_cache_index::@1
  // [276] if(lru_cache_index::index#2!=$ff) goto lru_cache_index::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$ff
  bne __b2
  // [279] phi from lru_cache_index::@1 to lru_cache_index::@return [phi:lru_cache_index::@1->lru_cache_index::@return]
  // [279] phi lru_cache_index::return#2 = $ff [phi:lru_cache_index::@1->lru_cache_index::@return#0] -- vbuxx=vbuc1 
  ldx #$ff
  jmp __breturn
  // lru_cache_index::@2
__b2:
  // [277] lru_cache_index::$4 = lru_cache_index::index#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [278] if(((unsigned int *)&lru_cache)[lru_cache_index::$4]!=lru_cache_index::key#0) goto lru_cache_index::@3 -- pwuc1_derefidx_vbuaa_neq_vwum1_then_la1 
  tay
  lda key_1+1
  cmp lru_cache+1,y
  bne __b3
  lda key_1
  cmp lru_cache,y
  bne __b3
  // [279] phi from lru_cache_index::@2 to lru_cache_index::@return [phi:lru_cache_index::@2->lru_cache_index::@return]
  // [279] phi lru_cache_index::return#2 = lru_cache_index::index#2 [phi:lru_cache_index::@2->lru_cache_index::@return#0] -- register_copy 
  // lru_cache_index::@return
__breturn:
  // [280] stackidx(char,lru_cache_index::OFFSET_STACK_RETURN_1) = lru_cache_index::return#2 -- _stackidxbyte_vbuc1=vbuxx 
  txa
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [281] return 
  rts
  // lru_cache_index::@3
__b3:
  // [282] lru_cache_index::index#1 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_index::index#2] -- vbuxx=pbuc1_derefidx_vbuxx 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,x
  tax
  jmp __b1
.segment Data
  key_1: .word 0
}

    // code segment
.segment Code
  // lru_cache_get
// __mem() unsigned int lru_cache_lib.lru_cache_get(__register(X) char index)
lru_cache_get: {

    // constants
  .const OFFSET_STACK_INDEX = 0
  .const OFFSET_STACK_RETURN_0 = 0

    // variables

    // [249] lru_cache_get::index#0 = stackidx(char,lru_cache_get::OFFSET_STACK_INDEX) -- vbuxx=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_INDEX,x
  tax
  // [250] if(lru_cache_get::index#0==$ff) goto lru_cache_get::@return -- vbuxx_eq_vbuc1_then_la1 
  cpx #$ff
  beq __b1
  // lru_cache_get::@1
  // [251] lru_cache_get::$6 = lru_cache_get::index#0 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [252] lru_cache_get::data#0 = ((unsigned int *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA)[lru_cache_get::$6] -- vwum1=pwuc1_derefidx_vbuaa 
  tay
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA,y
  sta data
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA+1,y
  sta data+1
  // [253] lru_cache_get::next#0 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_get::index#0] -- vbum1=pbuc1_derefidx_vbuxx 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,x
  sta next
  // [254] lru_cache_get::prev#0 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_get::index#0] -- vbum1=pbuc1_derefidx_vbuxx 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,x
  sta prev
  // [255] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_get::prev#0] = lru_cache_get::next#0 -- pbuc1_derefidx_vbum1=vbum2 
  // Delete the node from the list.
  lda next
  ldy prev
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,y
  // [256] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_get::next#0] = lru_cache_get::prev#0 -- pbuc1_derefidx_vbum1=vbum2 
  //lru_cache.next[next] = prev;
  tya
  ldy next
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,y
  // [257] if(lru_cache_get::index#0!=*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST)) goto lru_cache_get::@3 -- vbuxx_neq__deref_pbuc1_then_la1 
  cpx lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  bne __b3
  // lru_cache_get::@2
  // [258] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) = lru_cache_get::next#0 -- _deref_pbuc1=vbum1 
  tya
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  // lru_cache_get::@3
__b3:
  // [259] if(lru_cache_get::index#0!=*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST)) goto lru_cache_get::@4 -- vbuxx_neq__deref_pbuc1_then_la1 
  cpx lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  bne __b4
  // lru_cache_get::@5
  // [260] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) = lru_cache_get::prev#0 -- _deref_pbuc1=vbum1 
  lda prev
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  // lru_cache_get::@4
__b4:
  // [261] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_get::index#0] = *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) -- pbuc1_derefidx_vbuxx=_deref_pbuc2 
  // Now insert the node as the first node in the list.
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,x
  // [262] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST)] = lru_cache_get::index#0 -- pbuc1_derefidx_(_deref_pbuc2)=vbuxx 
  tay
  txa
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,y
  // [263] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST)] = lru_cache_get::index#0 -- pbuc1_derefidx_(_deref_pbuc2)=vbuxx 
  ldy lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  txa
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,y
  // [264] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_get::index#0] = *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) -- pbuc1_derefidx_vbuxx=_deref_pbuc2 
  tya
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,x
  // [265] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) = lru_cache_get::index#0 -- _deref_pbuc1=vbuxx 
  // Now the first node in the list is the node referenced!
  // All other nodes are moved one position down!
  stx lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  // [266] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_get::index#0] -- _deref_pbuc1=pbuc2_derefidx_vbuxx 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,x
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  // [267] phi from lru_cache_get::@4 to lru_cache_get::@return [phi:lru_cache_get::@4->lru_cache_get::@return]
  // [267] phi lru_cache_get::return#2 = lru_cache_get::data#0 [phi:lru_cache_get::@4->lru_cache_get::@return#0] -- register_copy 
  jmp __breturn
  // [267] phi from lru_cache_get to lru_cache_get::@return [phi:lru_cache_get->lru_cache_get::@return]
__b1:
  // [267] phi lru_cache_get::return#2 = $ffff [phi:lru_cache_get->lru_cache_get::@return#0] -- vwum1=vwuc1 
  lda #<$ffff
  sta return
  lda #>$ffff
  sta return+1
  // lru_cache_get::@return
__breturn:
  // [268] stackidx(unsigned int,lru_cache_get::OFFSET_STACK_RETURN_0) = lru_cache_get::return#2 -- _stackidxword_vbuc1=vwum1 
  tsx
  lda return
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  lda return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_0+1,x
  // [269] return 
  rts
.segment Data
  .label data = return
.segment Data
  next: .byte 0
.segment Data
  prev: .byte 0
.segment Data
  return: .word 0
}

    // code segment
.segment Code
  // lru_cache_set
// __mem() unsigned int lru_cache_lib.lru_cache_set(__register(Y) char index, __mem() unsigned int data)
lru_cache_set: {

    // constants
  .const OFFSET_STACK_INDEX = 2
  .const OFFSET_STACK_DATA = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

    // [237] lru_cache_set::index#0 = stackidx(char,lru_cache_set::OFFSET_STACK_INDEX) -- vbuyy=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_INDEX,x
  tay
  // [238] lru_cache_set::data#0 = stackidx(unsigned int,lru_cache_set::OFFSET_STACK_DATA) -- vwum1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_DATA,x
  sta data_1
  lda STACK_BASE+OFFSET_STACK_DATA+1,x
  sta data_1+1
  // [239] if(lru_cache_set::index#0==$ff) goto lru_cache_set::@return -- vbuyy_eq_vbuc1_then_la1 
  cpy #$ff
  beq __b1
  // lru_cache_set::@1
  // [240] lru_cache_set::$3 = lru_cache_set::index#0 << 1 -- vbuxx=vbuyy_rol_1 
  tya
  asl
  tax
  // [241] ((unsigned int *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA)[lru_cache_set::$3] = lru_cache_set::data#0 -- pwuc1_derefidx_vbuxx=vwum1 
  lda data_1
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA,x
  lda data_1+1
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA+1,x
  // sideeffect stackpushpadding(1) -- _stackpushpadding_1 
  pha
  // [243] stackpush(char) = lru_cache_set::index#0 -- _stackpushbyte_=vbuyy 
  tya
  pha
  // [244] callexecute lru_cache_get  -- call_stack_near 
  jsr lru_cache_lib.lru_cache_get
  // [245] lru_cache_set::return#1 = stackpull(unsigned int) -- vwum1=_stackpullword_ 
  pla
  sta return
  pla
  sta return+1
  // [246] phi from lru_cache_set::@1 to lru_cache_set::@return [phi:lru_cache_set::@1->lru_cache_set::@return]
  // [246] phi lru_cache_set::return#2 = lru_cache_set::return#1 [phi:lru_cache_set::@1->lru_cache_set::@return#0] -- register_copy 
  jmp __breturn
  // [246] phi from lru_cache_set to lru_cache_set::@return [phi:lru_cache_set->lru_cache_set::@return]
__b1:
  // [246] phi lru_cache_set::return#2 = $ffff [phi:lru_cache_set->lru_cache_set::@return#0] -- vwum1=vwuc1 
  lda #<$ffff
  sta return
  lda #>$ffff
  sta return+1
  // lru_cache_set::@return
__breturn:
  // [247] stackidx(unsigned int,lru_cache_set::OFFSET_STACK_RETURN_1) = lru_cache_set::return#2 -- _stackidxword_vbuc1=vwum1 
  tsx
  lda return
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  lda return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_1+1,x
  // [248] return 
  rts
.segment Data
  data_1: .word 0
.segment Data
  return: .word 0
}

    // code segment
.segment Code
  // lru_cache_insert
// char lru_cache_lib.lru_cache_insert(__mem() unsigned int key, __mem() unsigned int data)
lru_cache_insert: {

    // constants
  .const OFFSET_STACK_KEY = 2
  .const OFFSET_STACK_DATA = 0
  .const OFFSET_STACK_RETURN_3 = 3

    // variables

    // [161] lru_cache_insert::key#0 = stackidx(unsigned int,lru_cache_insert::OFFSET_STACK_KEY) -- vwum1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_KEY,x
  sta key_1
  lda STACK_BASE+OFFSET_STACK_KEY+1,x
  sta key_1+1
  // [162] lru_cache_insert::data#0 = stackidx(unsigned int,lru_cache_insert::OFFSET_STACK_DATA) -- vwum1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_DATA,x
  sta data_1
  lda STACK_BASE+OFFSET_STACK_DATA+1,x
  sta data_1+1
  // [163] lru_cache_hash::key#1 = lru_cache_insert::key#0 -- vwum1=vwum2 
  lda key_1
  sta lru_cache_hash.key
  lda key_1+1
  sta lru_cache_hash.key+1
  // [164] call lru_cache_hash
  // [352] phi from lru_cache_insert to lru_cache_hash [phi:lru_cache_insert->lru_cache_hash]
  // [352] phi lru_cache_hash::key#4 = lru_cache_hash::key#1 [phi:lru_cache_insert->lru_cache_hash#0] -- register_copy 
  jsr lru_cache_hash
  // [165] lru_cache_hash::return#3 = lru_cache_hash::return#0
  // lru_cache_insert::@10
  // [166] lru_cache_insert::index#0 = lru_cache_hash::return#3 -- vbuxx=vbuaa 
  tax
  // [167] lru_cache_find_head::index#0 = lru_cache_insert::index#0
  // [168] call lru_cache_find_head
  // Check if there is already a link node in place in the hash table at the index.
  jsr lru_cache_find_head
  // [169] lru_cache_find_head::return#0 = lru_cache_find_head::return#3
  // lru_cache_insert::@11
  // [170] lru_cache_insert::link_head#0 = lru_cache_find_head::return#0 -- vbum1=vbuyy 
  sty link_head
  // [171] lru_cache_find_duplicate::index#0 = lru_cache_insert::link_head#0 -- vbuyy=vbum1 
  // [172] lru_cache_find_duplicate::link#0 = lru_cache_insert::index#0 -- vbum1=vbuxx 
  stx lru_cache_find_duplicate.link
  // [173] call lru_cache_find_duplicate
  // [366] phi from lru_cache_insert::@11 to lru_cache_find_duplicate [phi:lru_cache_insert::@11->lru_cache_find_duplicate]
  // [366] phi lru_cache_find_duplicate::link#3 = lru_cache_find_duplicate::link#0 [phi:lru_cache_insert::@11->lru_cache_find_duplicate#0] -- register_copy 
  // [366] phi lru_cache_find_duplicate::index#6 = lru_cache_find_duplicate::index#0 [phi:lru_cache_insert::@11->lru_cache_find_duplicate#1] -- register_copy 
  jsr lru_cache_find_duplicate
  // [174] lru_cache_find_duplicate::return#0 = lru_cache_find_duplicate::index#3
  // lru_cache_insert::@12
  // [175] lru_cache_insert::link_prev#0 = lru_cache_find_duplicate::return#0 -- vbum1=vbuyy 
  sty link_prev
  // [176] lru_cache_insert::lru_cache_move_link1_$6 = lru_cache_insert::index#0 << 1 -- vbum1=vbuxx_rol_1 
  txa
  asl
  sta lru_cache_move_link1_lru_cache_insert__6
  // [177] if(((unsigned int *)&lru_cache)[lru_cache_insert::lru_cache_move_link1_$6]==$ffff) goto lru_cache_insert::@1 -- pwuc1_derefidx_vbum1_eq_vwuc2_then_la1 
  tay
  lda lru_cache,y
  cmp #<$ffff
  bne !+
  lda lru_cache+1,y
  cmp #>$ffff
  beq __b1
!:
  // lru_cache_insert::@16
  // [178] if(lru_cache_insert::link_head#0!=$ff) goto lru_cache_insert::@5 -- vbum1_neq_vbuc1_then_la1 
  lda #$ff
  cmp link_head
  beq !__b5+
  jmp __b5
!__b5:
  // lru_cache_insert::@1
__b1:
  // [179] lru_cache_find_duplicate::index#1 = lru_cache_insert::index#0 -- vbuyy=vbuxx 
  txa
  tay
  // [180] call lru_cache_find_duplicate
// We just follow the duplicate chain and find the last duplicate.
  // [366] phi from lru_cache_insert::@1 to lru_cache_find_duplicate [phi:lru_cache_insert::@1->lru_cache_find_duplicate]
  // [366] phi lru_cache_find_duplicate::link#3 = $ff [phi:lru_cache_insert::@1->lru_cache_find_duplicate#0] -- vbum1=vbuc1 
  lda #$ff
  sta lru_cache_find_duplicate.link
  // [366] phi lru_cache_find_duplicate::index#6 = lru_cache_find_duplicate::index#1 [phi:lru_cache_insert::@1->lru_cache_find_duplicate#1] -- register_copy 
  jsr lru_cache_find_duplicate
  // [181] lru_cache_find_duplicate::return#1 = lru_cache_find_duplicate::index#3 -- vbuaa=vbuyy 
  tya
  // lru_cache_insert::@13
  // [182] lru_cache_insert::index_prev#0 = lru_cache_find_duplicate::return#1 -- vbuxx=vbuaa 
  tax
  // [183] lru_cache_find_empty::index#0 = lru_cache_insert::index_prev#0 -- vbum1=vbuxx 
  stx lru_cache_find_empty.index
  // [184] call lru_cache_find_empty
  // [372] phi from lru_cache_insert::@13 to lru_cache_find_empty [phi:lru_cache_insert::@13->lru_cache_find_empty]
  // [372] phi lru_cache_find_empty::index#7 = lru_cache_find_empty::index#0 [phi:lru_cache_insert::@13->lru_cache_find_empty#0] -- register_copy 
  jsr lru_cache_find_empty
  // [185] lru_cache_find_empty::return#0 = lru_cache_find_empty::index#4 -- vbuaa=vbum1 
  lda lru_cache_find_empty.index
  // lru_cache_insert::@14
  // [186] lru_cache_insert::index#1 = lru_cache_find_empty::return#0 -- vbum1=vbuaa 
  sta index
  // [187] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_insert::index#1] = $ff -- pbuc1_derefidx_vbum1=vbuc2 
  // We set the link of the free node to INDEX_NULL, 
  // and point the link of the previous node to the empty node.
  // index != index_prev indicates there is a duplicate chain. 
  lda #$ff
  ldy index
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,y
  // [188] if(lru_cache_insert::index_prev#0==lru_cache_insert::index#1) goto lru_cache_insert::@2 -- vbuxx_eq_vbum1_then_la1 
  cpx index
  beq __b2
  // lru_cache_insert::@6
  // [189] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_insert::index_prev#0] = lru_cache_insert::index#1 -- pbuc1_derefidx_vbuxx=vbum1 
  tya
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,x
  // lru_cache_insert::@2
__b2:
  // [190] lru_cache_insert::$20 = lru_cache_insert::index#1 << 1 -- vbuxx=vbum1_rol_1 
  lda index
  asl
  tax
  // [191] ((unsigned int *)&lru_cache)[lru_cache_insert::$20] = lru_cache_insert::key#0 -- pwuc1_derefidx_vbuxx=vwum1 
  // Now assign the key and the data.
  lda key_1
  sta lru_cache,x
  lda key_1+1
  sta lru_cache+1,x
  // [192] ((unsigned int *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA)[lru_cache_insert::$20] = lru_cache_insert::data#0 -- pwuc1_derefidx_vbuxx=vwum1 
  lda data_1
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA,x
  lda data_1+1
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA+1,x
  // [193] if(*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST)!=$ff) goto lru_cache_insert::@3 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  bne __b3
  // lru_cache_insert::@7
  // [194] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) = lru_cache_insert::index#1 -- _deref_pbuc1=vbum1 
  lda index
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  // lru_cache_insert::@3
__b3:
  // [195] if(*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST)!=$ff) goto lru_cache_insert::@4 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  bne __b4
  // lru_cache_insert::@8
  // [196] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) = lru_cache_insert::index#1 -- _deref_pbuc1=vbum1 
  lda index
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  // lru_cache_insert::@4
__b4:
  // [197] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_insert::index#1] = *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) -- pbuc1_derefidx_vbum1=_deref_pbuc2 
  // Now insert the node as the first node in the list.
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  ldy index
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,y
  // [198] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST)] = lru_cache_insert::index#1 -- pbuc1_derefidx_(_deref_pbuc2)=vbum1 
  tya
  ldy lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,y
  // [199] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST)] = lru_cache_insert::index#1 -- pbuc1_derefidx_(_deref_pbuc2)=vbum1 
  ldy lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,y
  // [200] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_insert::index#1] = *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) -- pbuc1_derefidx_vbum1=_deref_pbuc2 
  tya
  ldy index
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,y
  // [201] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) = lru_cache_insert::index#1 -- _deref_pbuc1=vbum1 
  tya
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  // [202] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT) = ++ *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT
  // lru_cache_insert::@return
  // [203] stackidx(char,lru_cache_insert::OFFSET_STACK_RETURN_3) = lru_cache_insert::index#1 -- _stackidxbyte_vbuc1=vbum1 
  tya
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_3,x
  // [204] return 
  rts
  // lru_cache_insert::@5
__b5:
  // [205] lru_cache_find_empty::index#1 = lru_cache_insert::index#0 -- vbum1=vbuxx 
  stx lru_cache_find_empty.index
  // [206] call lru_cache_find_empty
// There is already a link node, so this node is not a head node and needs to be moved.
// Get the head node of this chain, we know this because we can get the head of the key.
// The link of the head_link must be changed once the new place of the link node has been found.
  // [372] phi from lru_cache_insert::@5 to lru_cache_find_empty [phi:lru_cache_insert::@5->lru_cache_find_empty]
  // [372] phi lru_cache_find_empty::index#7 = lru_cache_find_empty::index#1 [phi:lru_cache_insert::@5->lru_cache_find_empty#0] -- register_copy 
  jsr lru_cache_find_empty
  // [207] lru_cache_find_empty::return#1 = lru_cache_find_empty::index#4 -- vbuaa=vbum1 
  lda lru_cache_find_empty.index
  // lru_cache_insert::@15
  // [208] lru_cache_insert::lru_cache_move_link1_link#0 = lru_cache_find_empty::return#1 -- vbum1=vbuaa 
  sta lru_cache_move_link1_link
  // lru_cache_insert::lru_cache_move_link1
  // [209] lru_cache_insert::lru_cache_move_link1_l#0 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_insert::index#0] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,x
  // [210] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_insert::lru_cache_move_link1_link#0] = lru_cache_insert::lru_cache_move_link1_l#0 -- pbuc1_derefidx_vbum1=vbuaa 
  ldy lru_cache_move_link1_link
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,y
  // [211] lru_cache_insert::lru_cache_move_link1_key#0 = ((unsigned int *)&lru_cache)[lru_cache_insert::lru_cache_move_link1_$6] -- vwum1=pwuc1_derefidx_vbum2 
  ldy lru_cache_move_link1_lru_cache_insert__6
  lda lru_cache,y
  sta lru_cache_move_link1_key
  lda lru_cache+1,y
  sta lru_cache_move_link1_key+1
  // [212] lru_cache_insert::lru_cache_move_link1_$7 = lru_cache_insert::lru_cache_move_link1_link#0 << 1 -- vbum1=vbum2_rol_1 
  lda lru_cache_move_link1_link
  asl
  sta lru_cache_move_link1_lru_cache_insert__7
  // [213] ((unsigned int *)&lru_cache)[lru_cache_insert::lru_cache_move_link1_$7] = lru_cache_insert::lru_cache_move_link1_key#0 -- pwuc1_derefidx_vbum1=vwum2 
  tay
  lda lru_cache_move_link1_key
  sta lru_cache,y
  lda lru_cache_move_link1_key+1
  sta lru_cache+1,y
  // [214] lru_cache_insert::lru_cache_move_link1_data#0 = ((unsigned int *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA)[lru_cache_insert::lru_cache_move_link1_$6] -- vwum1=pwuc1_derefidx_vbum2 
  ldy lru_cache_move_link1_lru_cache_insert__6
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA,y
  sta lru_cache_move_link1_data
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA+1,y
  sta lru_cache_move_link1_data+1
  // [215] ((unsigned int *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA)[lru_cache_insert::lru_cache_move_link1_$7] = lru_cache_insert::lru_cache_move_link1_data#0 -- pwuc1_derefidx_vbum1=vwum2 
  ldy lru_cache_move_link1_lru_cache_insert__7
  lda lru_cache_move_link1_data
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA,y
  lda lru_cache_move_link1_data+1
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA+1,y
  // [216] lru_cache_insert::lru_cache_move_link1_next#0 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_insert::index#0] -- vbum1=pbuc1_derefidx_vbuxx 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,x
  sta lru_cache_move_link1_next
  // [217] lru_cache_insert::lru_cache_move_link1_prev#0 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_insert::index#0] -- vbum1=pbuc1_derefidx_vbuxx 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,x
  sta lru_cache_move_link1_prev
  // [218] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_insert::lru_cache_move_link1_link#0] = lru_cache_insert::lru_cache_move_link1_next#0 -- pbuc1_derefidx_vbum1=vbum2 
  lda lru_cache_move_link1_next
  ldy lru_cache_move_link1_link
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,y
  // [219] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_insert::lru_cache_move_link1_link#0] = lru_cache_insert::lru_cache_move_link1_prev#0 -- pbuc1_derefidx_vbum1=vbum2 
  lda lru_cache_move_link1_prev
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,y
  // [220] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_insert::lru_cache_move_link1_prev#0] = lru_cache_insert::lru_cache_move_link1_link#0 -- pbuc1_derefidx_vbum1=vbum2 
  tya
  ldy lru_cache_move_link1_prev
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,y
  // [221] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_insert::lru_cache_move_link1_next#0] = lru_cache_insert::lru_cache_move_link1_link#0 -- pbuc1_derefidx_vbum1=vbum2 
  ldy lru_cache_move_link1_next
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,y
  // [222] if(*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST)!=lru_cache_insert::index#0) goto lru_cache_insert::lru_cache_move_link1_@1 -- _deref_pbuc1_neq_vbuxx_then_la1 
  cpx lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  bne lru_cache_move_link1___b1
  // lru_cache_insert::lru_cache_move_link1_@3
  // [223] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) = lru_cache_insert::lru_cache_move_link1_link#0 -- _deref_pbuc1=vbum1 
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  // lru_cache_insert::lru_cache_move_link1_@1
lru_cache_move_link1___b1:
  // [224] if(*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST)!=lru_cache_insert::index#0) goto lru_cache_insert::lru_cache_move_link1_@2 -- _deref_pbuc1_neq_vbuxx_then_la1 
  cpx lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  bne lru_cache_move_link1___b2
  // lru_cache_insert::lru_cache_move_link1_@4
  // [225] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) = lru_cache_insert::lru_cache_move_link1_link#0 -- _deref_pbuc1=vbum1 
  lda lru_cache_move_link1_link
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  // lru_cache_insert::lru_cache_move_link1_@2
lru_cache_move_link1___b2:
  // [226] ((unsigned int *)&lru_cache)[lru_cache_insert::lru_cache_move_link1_$6] = $ffff -- pwuc1_derefidx_vbum1=vwuc2 
  ldy lru_cache_move_link1_lru_cache_insert__6
  lda #<$ffff
  sta lru_cache,y
  lda #>$ffff
  sta lru_cache+1,y
  // [227] ((unsigned int *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA)[lru_cache_insert::lru_cache_move_link1_$6] = $ffff -- pwuc1_derefidx_vbum1=vwuc2 
  lda #<$ffff
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA,y
  lda #>$ffff
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA+1,y
  // [228] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_insert::index#0] = $ff -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #$ff
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,x
  // [229] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_insert::index#0] = $ff -- pbuc1_derefidx_vbuxx=vbuc2 
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,x
  // [230] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_insert::index#0] = $ff -- pbuc1_derefidx_vbuxx=vbuc2 
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,x
  // lru_cache_insert::@9
  // [231] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_insert::link_prev#0] = lru_cache_insert::lru_cache_move_link1_link#0 -- pbuc1_derefidx_vbum1=vbum2 
  lda lru_cache_move_link1_link
  ldy link_prev
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,y
  jmp __b1
.segment Data
  lru_cache_move_link1_lru_cache_insert__6: .byte 0
.segment Data
  lru_cache_move_link1_lru_cache_insert__7: .byte 0
.segment Data
  key_1: .word 0
.segment Data
  data_1: .word 0
.segment Data
  link_head: .byte 0
.segment Data
  link_prev: .byte 0
.segment Data
  index: .byte 0
.segment Data
  lru_cache_move_link1_link: .byte 0
.segment Data
  lru_cache_move_link1_key: .word 0
.segment Data
  lru_cache_move_link1_data: .word 0
.segment Data
  lru_cache_move_link1_next: .byte 0
.segment Data
  lru_cache_move_link1_prev: .byte 0
}

    // code segment
.segment Code
  // lru_cache_delete
// __mem() unsigned int lru_cache_lib.lru_cache_delete(__mem() unsigned int key)
lru_cache_delete: {

    // constants
  .const OFFSET_STACK_KEY = 0
  .const OFFSET_STACK_RETURN_0 = 0

    // variables

    // [104] lru_cache_delete::key#0 = stackidx(unsigned int,lru_cache_delete::OFFSET_STACK_KEY) -- vwum1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_KEY,x
  sta key_1
  lda STACK_BASE+OFFSET_STACK_KEY+1,x
  sta key_1+1
  // [105] lru_cache_hash::key#2 = lru_cache_delete::key#0 -- vwum1=vwum2 
  lda key_1
  sta lru_cache_hash.key
  lda key_1+1
  sta lru_cache_hash.key+1
  // [106] call lru_cache_hash
  // [352] phi from lru_cache_delete to lru_cache_hash [phi:lru_cache_delete->lru_cache_hash]
  // [352] phi lru_cache_hash::key#4 = lru_cache_hash::key#2 [phi:lru_cache_delete->lru_cache_hash#0] -- register_copy 
  jsr lru_cache_hash
  // [107] lru_cache_hash::return#4 = lru_cache_hash::return#0
  // lru_cache_delete::@14
  // [108] lru_cache_delete::index#0 = lru_cache_hash::return#4 -- vbuxx=vbuaa 
  tax
  // [109] phi from lru_cache_delete::@14 to lru_cache_delete::@1 [phi:lru_cache_delete::@14->lru_cache_delete::@1]
  // [109] phi lru_cache_delete::index_prev#10 = $ff [phi:lru_cache_delete::@14->lru_cache_delete::@1#0] -- vbum1=vbuc1 
  lda #$ff
  sta index_prev
  // [109] phi lru_cache_delete::index#2 = lru_cache_delete::index#0 [phi:lru_cache_delete::@14->lru_cache_delete::@1#1] -- register_copy 
  // lru_cache_delete::@1
__b1:
  // [110] lru_cache_delete::$16 = lru_cache_delete::index#2 << 1 -- vbum1=vbuxx_rol_1 
  txa
  asl
  sta lru_cache_delete__16
  // [111] if(((unsigned int *)&lru_cache)[lru_cache_delete::$16]!=$ffff) goto lru_cache_delete::@2 -- pwuc1_derefidx_vbum1_neq_vwuc2_then_la1 
  tay
  lda lru_cache+1,y
  cmp #>$ffff
  bne __b2
  lda lru_cache,y
  cmp #<$ffff
  bne __b2
  // [112] phi from lru_cache_delete::@1 to lru_cache_delete::@return [phi:lru_cache_delete::@1->lru_cache_delete::@return]
  // [112] phi lru_cache_delete::return#2 = $ffff [phi:lru_cache_delete::@1->lru_cache_delete::@return#0] -- vwum1=vwuc1 
  lda #<$ffff
  sta return
  lda #>$ffff
  sta return+1
  // lru_cache_delete::@return
__breturn:
  // [113] stackidx(unsigned int,lru_cache_delete::OFFSET_STACK_RETURN_0) = lru_cache_delete::return#2 -- _stackidxword_vbuc1=vwum1 
  tsx
  lda return
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  lda return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_0+1,x
  // [114] return 
  rts
  // lru_cache_delete::@2
__b2:
  // [115] if(((unsigned int *)&lru_cache)[lru_cache_delete::$16]!=lru_cache_delete::key#0) goto lru_cache_delete::@3 -- pwuc1_derefidx_vbum1_neq_vwum2_then_la1 
  ldy lru_cache_delete__16
  lda key_1+1
  cmp lru_cache+1,y
  beq !__b3+
  jmp __b3
!__b3:
  lda key_1
  cmp lru_cache,y
  beq !__b3+
  jmp __b3
!__b3:
  // lru_cache_delete::@11
  // [116] lru_cache_delete::data#0 = ((unsigned int *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA)[lru_cache_delete::$16] -- vwum1=pwuc1_derefidx_vbum2 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA,y
  sta data
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA+1,y
  sta data+1
  // [117] ((unsigned int *)&lru_cache)[lru_cache_delete::$16] = $ffff -- pwuc1_derefidx_vbum1=vwuc2 
  // First remove the index node.
  lda #<$ffff
  sta lru_cache,y
  lda #>$ffff
  sta lru_cache+1,y
  // [118] ((unsigned int *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA)[lru_cache_delete::$16] = $ffff -- pwuc1_derefidx_vbum1=vwuc2 
  lda #<$ffff
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA,y
  lda #>$ffff
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA+1,y
  // [119] lru_cache_delete::next#0 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_delete::index#2] -- vbum1=pbuc1_derefidx_vbuxx 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,x
  sta next
  // [120] lru_cache_delete::prev#0 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_delete::index#2] -- vbum1=pbuc1_derefidx_vbuxx 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,x
  sta prev
  // [121] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_delete::index#2] = $ff -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #$ff
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,x
  // [122] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_delete::index#2] = $ff -- pbuc1_derefidx_vbuxx=vbuc2 
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,x
  // [123] if(((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_delete::index#2]==lru_cache_delete::index#2) goto lru_cache_delete::@4 -- pbuc1_derefidx_vbuxx_eq_vbuxx_then_la1 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,x
  tay
  sty.z $ff
  cpx.z $ff
  bne !__b4+
  jmp __b4
!__b4:
  // lru_cache_delete::@12
  // [124] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_delete::prev#0] = lru_cache_delete::next#0 -- pbuc1_derefidx_vbum1=vbum2 
  // Delete the node from the list.
  lda next
  ldy prev
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,y
  // [125] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_delete::next#0] = lru_cache_delete::prev#0 -- pbuc1_derefidx_vbum1=vbum2 
  tya
  ldy next
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,y
  // [126] if(lru_cache_delete::index#2!=*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST)) goto lru_cache_delete::@5 -- vbuxx_neq__deref_pbuc1_then_la1 
  cpx lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  bne __b5
  // lru_cache_delete::@13
  // [127] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) = lru_cache_delete::next#0 -- _deref_pbuc1=vbum1 
  tya
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  // lru_cache_delete::@5
__b5:
  // [128] if(lru_cache_delete::index#2!=*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST)) goto lru_cache_delete::@7 -- vbuxx_neq__deref_pbuc1_then_la1 
  cpx lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  bne __b7
  // lru_cache_delete::@6
  // [129] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) = lru_cache_delete::prev#0 -- _deref_pbuc1=vbum1 
  lda prev
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  // lru_cache_delete::@7
__b7:
  // [130] lru_cache_delete::lru_cache_move_link1_index#0 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_delete::index#2] -- vbum1=pbuc1_derefidx_vbuxx 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,x
  sta lru_cache_move_link1_index
  // [131] if(lru_cache_delete::index_prev#10==$ff) goto lru_cache_delete::@8 -- vbum1_eq_vbuc1_then_la1 
  lda #$ff
  cmp index_prev
  beq __b8
  // lru_cache_delete::@10
  // [132] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_delete::index_prev#10] = lru_cache_delete::lru_cache_move_link1_index#0 -- pbuc1_derefidx_vbum1=vbum2 
  // The node is not the first node but the middle of a list.
  lda lru_cache_move_link1_index
  ldy index_prev
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,y
  // lru_cache_delete::@8
__b8:
  // [133] if(lru_cache_delete::lru_cache_move_link1_index#0==$ff) goto lru_cache_delete::@9 -- vbum1_eq_vbuc1_then_la1 
  lda #$ff
  cmp lru_cache_move_link1_index
  bne !__b9+
  jmp __b9
!__b9:
  // lru_cache_delete::lru_cache_move_link1
  // [134] lru_cache_delete::lru_cache_move_link1_l#0 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_delete::lru_cache_move_link1_index#0] -- vbuaa=pbuc1_derefidx_vbum1 
  ldy lru_cache_move_link1_index
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,y
  // [135] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_delete::index#2] = lru_cache_delete::lru_cache_move_link1_l#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,x
  // [136] lru_cache_delete::lru_cache_move_link1_$9 = lru_cache_delete::lru_cache_move_link1_index#0 << 1 -- vbum1=vbum2_rol_1 
  tya
  asl
  sta lru_cache_move_link1_lru_cache_delete__9
  // [137] lru_cache_delete::lru_cache_move_link1_key#0 = ((unsigned int *)&lru_cache)[lru_cache_delete::lru_cache_move_link1_$9] -- vwum1=pwuc1_derefidx_vbum2 
  tay
  lda lru_cache,y
  sta lru_cache_move_link1_key
  lda lru_cache+1,y
  sta lru_cache_move_link1_key+1
  // [138] ((unsigned int *)&lru_cache)[lru_cache_delete::$16] = lru_cache_delete::lru_cache_move_link1_key#0 -- pwuc1_derefidx_vbum1=vwum2 
  ldy lru_cache_delete__16
  lda lru_cache_move_link1_key
  sta lru_cache,y
  lda lru_cache_move_link1_key+1
  sta lru_cache+1,y
  // [139] lru_cache_delete::lru_cache_move_link1_data#0 = ((unsigned int *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA)[lru_cache_delete::lru_cache_move_link1_$9] -- vwum1=pwuc1_derefidx_vbum2 
  ldy lru_cache_move_link1_lru_cache_delete__9
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA,y
  sta lru_cache_move_link1_data
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA+1,y
  sta lru_cache_move_link1_data+1
  // [140] ((unsigned int *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA)[lru_cache_delete::$16] = lru_cache_delete::lru_cache_move_link1_data#0 -- pwuc1_derefidx_vbum1=vwum2 
  ldy lru_cache_delete__16
  lda lru_cache_move_link1_data
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA,y
  lda lru_cache_move_link1_data+1
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA+1,y
  // [141] lru_cache_delete::lru_cache_move_link1_next#0 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_delete::lru_cache_move_link1_index#0] -- vbum1=pbuc1_derefidx_vbum2 
  ldy lru_cache_move_link1_index
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,y
  sta lru_cache_move_link1_next
  // [142] lru_cache_delete::lru_cache_move_link1_prev#0 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_delete::lru_cache_move_link1_index#0] -- vbum1=pbuc1_derefidx_vbum2 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,y
  sta lru_cache_move_link1_prev
  // [143] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_delete::index#2] = lru_cache_delete::lru_cache_move_link1_next#0 -- pbuc1_derefidx_vbuxx=vbum1 
  lda lru_cache_move_link1_next
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,x
  // [144] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_delete::index#2] = lru_cache_delete::lru_cache_move_link1_prev#0 -- pbuc1_derefidx_vbuxx=vbum1 
  lda lru_cache_move_link1_prev
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,x
  // [145] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_delete::lru_cache_move_link1_prev#0] = lru_cache_delete::index#2 -- pbuc1_derefidx_vbum1=vbuxx 
  tay
  txa
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,y
  // [146] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_delete::lru_cache_move_link1_next#0] = lru_cache_delete::index#2 -- pbuc1_derefidx_vbum1=vbuxx 
  ldy lru_cache_move_link1_next
  txa
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,y
  // [147] if(*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST)!=lru_cache_delete::lru_cache_move_link1_index#0) goto lru_cache_delete::lru_cache_move_link1_@1 -- _deref_pbuc1_neq_vbum1_then_la1 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  cmp lru_cache_move_link1_index
  bne lru_cache_move_link1___b1
  // lru_cache_delete::lru_cache_move_link1_@3
  // [148] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) = lru_cache_delete::index#2 -- _deref_pbuc1=vbuxx 
  stx lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  // lru_cache_delete::lru_cache_move_link1_@1
lru_cache_move_link1___b1:
  // [149] if(*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST)!=lru_cache_delete::lru_cache_move_link1_index#0) goto lru_cache_delete::lru_cache_move_link1_@2 -- _deref_pbuc1_neq_vbum1_then_la1 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  cmp lru_cache_move_link1_index
  bne lru_cache_move_link1___b2
  // lru_cache_delete::lru_cache_move_link1_@4
  // [150] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) = lru_cache_delete::index#2 -- _deref_pbuc1=vbuxx 
  stx lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  // lru_cache_delete::lru_cache_move_link1_@2
lru_cache_move_link1___b2:
  // [151] ((unsigned int *)&lru_cache)[lru_cache_delete::lru_cache_move_link1_$9] = $ffff -- pwuc1_derefidx_vbum1=vwuc2 
  ldy lru_cache_move_link1_lru_cache_delete__9
  lda #<$ffff
  sta lru_cache,y
  lda #>$ffff
  sta lru_cache+1,y
  // [152] ((unsigned int *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA)[lru_cache_delete::lru_cache_move_link1_$9] = $ffff -- pwuc1_derefidx_vbum1=vwuc2 
  lda #<$ffff
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA,y
  lda #>$ffff
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_DATA+1,y
  // [153] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_delete::lru_cache_move_link1_index#0] = $ff -- pbuc1_derefidx_vbum1=vbuc2 
  lda #$ff
  ldy lru_cache_move_link1_index
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,y
  // [154] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_delete::lru_cache_move_link1_index#0] = $ff -- pbuc1_derefidx_vbum1=vbuc2 
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,y
  // [155] ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_delete::lru_cache_move_link1_index#0] = $ff -- pbuc1_derefidx_vbum1=vbuc2 
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,y
  // lru_cache_delete::@9
__b9:
  // [156] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT) = -- *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT) -- _deref_pbuc1=_dec__deref_pbuc1 
  dec lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT
  // [112] phi from lru_cache_delete::@9 to lru_cache_delete::@return [phi:lru_cache_delete::@9->lru_cache_delete::@return]
  // [112] phi lru_cache_delete::return#2 = lru_cache_delete::data#0 [phi:lru_cache_delete::@9->lru_cache_delete::@return#0] -- register_copy 
  jmp __breturn
  // lru_cache_delete::@4
__b4:
  // [157] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) = $ff -- _deref_pbuc1=vbuc2 
  // Reset first and last node.
  lda #$ff
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  // [158] *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) = $ff -- _deref_pbuc1=vbuc2 
  sta lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  jmp __b7
  // lru_cache_delete::@3
__b3:
  // [159] lru_cache_delete::index_prev#1 = lru_cache_delete::index#2 -- vbum1=vbuxx 
  stx index_prev
  // [160] lru_cache_delete::index#1 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_delete::index#2] -- vbuxx=pbuc1_derefidx_vbuxx 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,x
  tax
  // [109] phi from lru_cache_delete::@3 to lru_cache_delete::@1 [phi:lru_cache_delete::@3->lru_cache_delete::@1]
  // [109] phi lru_cache_delete::index_prev#10 = lru_cache_delete::index_prev#1 [phi:lru_cache_delete::@3->lru_cache_delete::@1#0] -- register_copy 
  // [109] phi lru_cache_delete::index#2 = lru_cache_delete::index#1 [phi:lru_cache_delete::@3->lru_cache_delete::@1#1] -- register_copy 
  jmp __b1
.segment Data
  lru_cache_delete__16: .byte 0
.segment Data
  lru_cache_move_link1_lru_cache_delete__9: .byte 0
.segment Data
  key_1: .word 0
.segment Data
  // move in array until an empty
  index_prev: .byte 0
.segment Data
  .label data = return
.segment Data
  next: .byte 0
.segment Data
  prev: .byte 0
.segment Data
  lru_cache_move_link1_index: .byte 0
.segment Data
  lru_cache_move_link1_key: .word 0
.segment Data
  lru_cache_move_link1_data: .word 0
.segment Data
  lru_cache_move_link1_next: .byte 0
.segment Data
  lru_cache_move_link1_prev: .byte 0
.segment Data
  return: .word 0
}

    // code segment
.segment Code
  // lru_cache_display
// Only for debugging
// void lru_cache_lib.lru_cache_display(__mem() char x, __register(X) char y)
lru_cache_display: {

    // constants
  .const OFFSET_STACK_X = 1
  .const OFFSET_STACK_Y = 0

    // variables

    // [0] lru_cache_display::x#0 = stackidx(char,lru_cache_display::OFFSET_STACK_X) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_X,x
  sta x_1
  // [1] lru_cache_display::y#0 = stackidx(char,lru_cache_display::OFFSET_STACK_Y) -- vbuxx=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_Y,x
  tax
  // [2] stackpush(char) = lru_cache_display::x#0 -- _stackpushbyte_=vbum1 
  lda x_1
  pha
  // [3] stackpush(char) = lru_cache_display::y#0 -- _stackpushbyte_=vbuxx 
  txa
  pha
  // [4] callexecute gotoxy  -- call_stack_near 
  jsr conio_lib.gotoxy
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [6] call printf_str
  // [325] phi from lru_cache_display to printf_str [phi:lru_cache_display->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s [phi:lru_cache_display->printf_str#0] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // [7] phi from lru_cache_display to lru_cache_display::@17 [phi:lru_cache_display->lru_cache_display::@17]
  // lru_cache_display::@17
  // [8] call printf_str
  // [325] phi from lru_cache_display::@17 to printf_str [phi:lru_cache_display::@17->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s1 [phi:lru_cache_display::@17->printf_str#0] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [9] phi from lru_cache_display::@17 to lru_cache_display::@18 [phi:lru_cache_display::@17->lru_cache_display::@18]
  // lru_cache_display::@18
  // [10] call printf_uint
  // [334] phi from lru_cache_display::@18 to printf_uint [phi:lru_cache_display::@18->printf_uint]
  // [334] phi printf_uint::format_zero_padding#4 = 1 [phi:lru_cache_display::@18->printf_uint#0] -- vbum1=vbuc1 
  lda #1
  sta printf_uint.format_zero_padding
  // [334] phi printf_uint::format_min_length#4 = 2 [phi:lru_cache_display::@18->printf_uint#1] -- vbum1=vbuc1 
  lda #2
  sta printf_uint.format_min_length
  // [334] phi printf_uint::uvalue#4 = $20 [phi:lru_cache_display::@18->printf_uint#2] -- vwum1=vbuc1 
  lda #<$20
  sta printf_uint.uvalue
  lda #>$20
  sta printf_uint.uvalue+1
  jsr printf_uint
  // [11] phi from lru_cache_display::@18 to lru_cache_display::@19 [phi:lru_cache_display::@18->lru_cache_display::@19]
  // lru_cache_display::@19
  // [12] call printf_str
  // [325] phi from lru_cache_display::@19 to printf_str [phi:lru_cache_display::@19->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s2 [phi:lru_cache_display::@19->printf_str#0] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@20
  // [13] printf_uchar::uvalue#0 = *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) -- vbuyy=_deref_pbuc1 
  ldy lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  // [14] call printf_uchar
  // [343] phi from lru_cache_display::@20 to printf_uchar [phi:lru_cache_display::@20->printf_uchar]
  // [343] phi printf_uchar::format_zero_padding#10 = 1 [phi:lru_cache_display::@20->printf_uchar#0] -- vbum1=vbuc1 
  lda #1
  sta printf_uchar.format_zero_padding
  // [343] phi printf_uchar::format_min_length#10 = 2 [phi:lru_cache_display::@20->printf_uchar#1] -- vbum1=vbuc1 
  lda #2
  sta printf_uchar.format_min_length
  // [343] phi printf_uchar::uvalue#10 = printf_uchar::uvalue#0 [phi:lru_cache_display::@20->printf_uchar#2] -- register_copy 
  jsr printf_uchar
  // [15] phi from lru_cache_display::@20 to lru_cache_display::@21 [phi:lru_cache_display::@20->lru_cache_display::@21]
  // lru_cache_display::@21
  // [16] call printf_str
  // [325] phi from lru_cache_display::@21 to printf_str [phi:lru_cache_display::@21->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s3 [phi:lru_cache_display::@21->printf_str#0] -- pbuz1=pbuc1 
  lda #<s3
  sta.z printf_str.s
  lda #>s3
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@22
  // [17] printf_uchar::uvalue#1 = *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST) -- vbuyy=_deref_pbuc1 
  ldy lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LAST
  // [18] call printf_uchar
  // [343] phi from lru_cache_display::@22 to printf_uchar [phi:lru_cache_display::@22->printf_uchar]
  // [343] phi printf_uchar::format_zero_padding#10 = 1 [phi:lru_cache_display::@22->printf_uchar#0] -- vbum1=vbuc1 
  lda #1
  sta printf_uchar.format_zero_padding
  // [343] phi printf_uchar::format_min_length#10 = 2 [phi:lru_cache_display::@22->printf_uchar#1] -- vbum1=vbuc1 
  lda #2
  sta printf_uchar.format_min_length
  // [343] phi printf_uchar::uvalue#10 = printf_uchar::uvalue#1 [phi:lru_cache_display::@22->printf_uchar#2] -- register_copy 
  jsr printf_uchar
  // [19] phi from lru_cache_display::@22 to lru_cache_display::@23 [phi:lru_cache_display::@22->lru_cache_display::@23]
  // lru_cache_display::@23
  // [20] call printf_str
  // [325] phi from lru_cache_display::@23 to printf_str [phi:lru_cache_display::@23->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s4 [phi:lru_cache_display::@23->printf_str#0] -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_str.s
  lda #>s4
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@24
  // [21] printf_uchar::uvalue#2 = *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT) -- vbuyy=_deref_pbuc1 
  ldy lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT
  // [22] call printf_uchar
  // [343] phi from lru_cache_display::@24 to printf_uchar [phi:lru_cache_display::@24->printf_uchar]
  // [343] phi printf_uchar::format_zero_padding#10 = 0 [phi:lru_cache_display::@24->printf_uchar#0] -- vbum1=vbuc1 
  lda #0
  sta printf_uchar.format_zero_padding
  // [343] phi printf_uchar::format_min_length#10 = 2 [phi:lru_cache_display::@24->printf_uchar#1] -- vbum1=vbuc1 
  lda #2
  sta printf_uchar.format_min_length
  // [343] phi printf_uchar::uvalue#10 = printf_uchar::uvalue#2 [phi:lru_cache_display::@24->printf_uchar#2] -- register_copy 
  jsr printf_uchar
  // [23] phi from lru_cache_display::@24 to lru_cache_display::@25 [phi:lru_cache_display::@24->lru_cache_display::@25]
  // lru_cache_display::@25
  // [24] call printf_str
  // [325] phi from lru_cache_display::@25 to printf_str [phi:lru_cache_display::@25->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s5 [phi:lru_cache_display::@25->printf_str#0] -- pbuz1=pbuc1 
  lda #<s5
  sta.z printf_str.s
  lda #>s5
  sta.z printf_str.s+1
  jsr printf_str
  // [25] phi from lru_cache_display::@25 to lru_cache_display::@26 [phi:lru_cache_display::@25->lru_cache_display::@26]
  // lru_cache_display::@26
  // [26] call printf_str
  // [325] phi from lru_cache_display::@26 to printf_str [phi:lru_cache_display::@26->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s6 [phi:lru_cache_display::@26->printf_str#0] -- pbuz1=pbuc1 
  lda #<s6
  sta.z printf_str.s
  lda #>s6
  sta.z printf_str.s+1
  jsr printf_str
  // [27] phi from lru_cache_display::@26 to lru_cache_display::@1 [phi:lru_cache_display::@26->lru_cache_display::@1]
  // [27] phi lru_cache_display::col#10 = 0 [phi:lru_cache_display::@26->lru_cache_display::@1#0] -- vbum1=vbuc1 
  lda #0
  sta col
  // [27] phi from lru_cache_display::@31 to lru_cache_display::@1 [phi:lru_cache_display::@31->lru_cache_display::@1]
  // [27] phi lru_cache_display::col#10 = lru_cache_display::col#1 [phi:lru_cache_display::@31->lru_cache_display::@1#0] -- register_copy 
  // lru_cache_display::@1
__b1:
  // [28] printf_uint::uvalue#1 = lru_cache_display::col#10 + 8 -- vwum1=vbum2_plus_vbuc1 
  lda #8
  clc
  adc col
  sta printf_uint.uvalue
  lda #0
  adc #0
  sta printf_uint.uvalue+1
  // [29] call printf_str
  // [325] phi from lru_cache_display::@1 to printf_str [phi:lru_cache_display::@1->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s6 [phi:lru_cache_display::@1->printf_str#0] -- pbuz1=pbuc1 
  lda #<s6
  sta.z printf_str.s
  lda #>s6
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@27
  // [30] printf_uchar::uvalue#3 = lru_cache_display::col#10 -- vbuyy=vbum1 
  ldy col
  // [31] call printf_uchar
  // [343] phi from lru_cache_display::@27 to printf_uchar [phi:lru_cache_display::@27->printf_uchar]
  // [343] phi printf_uchar::format_zero_padding#10 = 0 [phi:lru_cache_display::@27->printf_uchar#0] -- vbum1=vbuc1 
  lda #0
  sta printf_uchar.format_zero_padding
  // [343] phi printf_uchar::format_min_length#10 = 1 [phi:lru_cache_display::@27->printf_uchar#1] -- vbum1=vbuc1 
  lda #1
  sta printf_uchar.format_min_length
  // [343] phi printf_uchar::uvalue#10 = printf_uchar::uvalue#3 [phi:lru_cache_display::@27->printf_uchar#2] -- register_copy 
  jsr printf_uchar
  // [32] phi from lru_cache_display::@27 to lru_cache_display::@28 [phi:lru_cache_display::@27->lru_cache_display::@28]
  // lru_cache_display::@28
  // [33] call printf_str
  // [325] phi from lru_cache_display::@28 to printf_str [phi:lru_cache_display::@28->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s8 [phi:lru_cache_display::@28->printf_str#0] -- pbuz1=pbuc1 
  lda #<s8
  sta.z printf_str.s
  lda #>s8
  sta.z printf_str.s+1
  jsr printf_str
  // [34] phi from lru_cache_display::@28 to lru_cache_display::@29 [phi:lru_cache_display::@28->lru_cache_display::@29]
  // lru_cache_display::@29
  // [35] call printf_uint
  // [334] phi from lru_cache_display::@29 to printf_uint [phi:lru_cache_display::@29->printf_uint]
  // [334] phi printf_uint::format_zero_padding#4 = 0 [phi:lru_cache_display::@29->printf_uint#0] -- vbum1=vbuc1 
  lda #0
  sta printf_uint.format_zero_padding
  // [334] phi printf_uint::format_min_length#4 = 1 [phi:lru_cache_display::@29->printf_uint#1] -- vbum1=vbuc1 
  lda #1
  sta printf_uint.format_min_length
  // [334] phi printf_uint::uvalue#4 = printf_uint::uvalue#1 [phi:lru_cache_display::@29->printf_uint#2] -- register_copy 
  jsr printf_uint
  // [36] phi from lru_cache_display::@29 to lru_cache_display::@30 [phi:lru_cache_display::@29->lru_cache_display::@30]
  // lru_cache_display::@30
  // [37] call printf_str
  // [325] phi from lru_cache_display::@30 to printf_str [phi:lru_cache_display::@30->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s9 [phi:lru_cache_display::@30->printf_str#0] -- pbuz1=pbuc1 
  lda #<s9
  sta.z printf_str.s
  lda #>s9
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@31
  // [38] lru_cache_display::col#1 = ++ lru_cache_display::col#10 -- vbum1=_inc_vbum1 
  inc col
  // [39] if(lru_cache_display::col#1<4) goto lru_cache_display::@1 -- vbum1_lt_vbuc1_then_la1 
  lda col
  cmp #4
  bcc __b1
  // [40] phi from lru_cache_display::@31 to lru_cache_display::@2 [phi:lru_cache_display::@31->lru_cache_display::@2]
  // lru_cache_display::@2
  // [41] call printf_str
  // [325] phi from lru_cache_display::@2 to printf_str [phi:lru_cache_display::@2->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s10 [phi:lru_cache_display::@2->printf_str#0] -- pbuz1=pbuc1 
  lda #<s10
  sta.z printf_str.s
  lda #>s10
  sta.z printf_str.s+1
  jsr printf_str
  // [42] phi from lru_cache_display::@2 to lru_cache_display::@3 [phi:lru_cache_display::@2->lru_cache_display::@3]
  // [42] phi lru_cache_display::index1#0 = 0 [phi:lru_cache_display::@2->lru_cache_display::@3#0] -- vbum1=vbuc1 
  lda #0
  sta index1
  // [42] phi from lru_cache_display::@44 to lru_cache_display::@3 [phi:lru_cache_display::@44->lru_cache_display::@3]
  // [42] phi lru_cache_display::index1#0 = lru_cache_display::index_row#1 [phi:lru_cache_display::@44->lru_cache_display::@3#0] -- register_copy 
  // lru_cache_display::@3
__b3:
  // [43] printf_uchar::uvalue#4 = lru_cache_display::index1#0 -- vbuyy=vbum1 
  ldy index1
  // [44] call printf_uchar
  // [343] phi from lru_cache_display::@3 to printf_uchar [phi:lru_cache_display::@3->printf_uchar]
  // [343] phi printf_uchar::format_zero_padding#10 = 1 [phi:lru_cache_display::@3->printf_uchar#0] -- vbum1=vbuc1 
  lda #1
  sta printf_uchar.format_zero_padding
  // [343] phi printf_uchar::format_min_length#10 = 2 [phi:lru_cache_display::@3->printf_uchar#1] -- vbum1=vbuc1 
  lda #2
  sta printf_uchar.format_min_length
  // [343] phi printf_uchar::uvalue#10 = printf_uchar::uvalue#4 [phi:lru_cache_display::@3->printf_uchar#2] -- register_copy 
  jsr printf_uchar
  // [45] phi from lru_cache_display::@3 to lru_cache_display::@32 [phi:lru_cache_display::@3->lru_cache_display::@32]
  // lru_cache_display::@32
  // [46] call printf_str
  // [325] phi from lru_cache_display::@32 to printf_str [phi:lru_cache_display::@32->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s11 [phi:lru_cache_display::@32->printf_str#0] -- pbuz1=pbuc1 
  lda #<s11
  sta.z printf_str.s
  lda #>s11
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@33
  // [47] lru_cache_display::index1#23 = lru_cache_display::index1#0 -- vbum1=vbum2 
  lda index1
  sta index1_1
  // [48] phi from lru_cache_display::@33 lru_cache_display::@6 to lru_cache_display::@4 [phi:lru_cache_display::@33/lru_cache_display::@6->lru_cache_display::@4]
  // [48] phi lru_cache_display::index1#12 = lru_cache_display::index1#23 [phi:lru_cache_display::@33/lru_cache_display::@6->lru_cache_display::@4#0] -- register_copy 
  // lru_cache_display::@4
__b4:
  // [49] lru_cache_display::$30 = lru_cache_display::index1#12 << 1 -- vbum1=vbum2_rol_1 
  lda index1_1
  asl
  sta lru_cache_display__30
  // [50] if(((unsigned int *)&lru_cache)[lru_cache_display::$30]!=$ffff) goto lru_cache_display::@5 -- pwuc1_derefidx_vbum1_neq_vwuc2_then_la1 
  tay
  lda lru_cache+1,y
  cmp #>$ffff
  beq !__b5+
  jmp __b5
!__b5:
  lda lru_cache,y
  cmp #<$ffff
  beq !__b5+
  jmp __b5
!__b5:
  // [51] phi from lru_cache_display::@4 to lru_cache_display::@7 [phi:lru_cache_display::@4->lru_cache_display::@7]
  // lru_cache_display::@7
  // [52] call printf_str
  // [325] phi from lru_cache_display::@7 to printf_str [phi:lru_cache_display::@7->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s14 [phi:lru_cache_display::@7->printf_str#0] -- pbuz1=pbuc1 
  lda #<s14
  sta.z printf_str.s
  lda #>s14
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@6
__b6:
  // [53] lru_cache_display::index1#1 = ++ lru_cache_display::index1#12 -- vbum1=_inc_vbum1 
  inc index1_1
  // [54] lru_cache_display::$15 = lru_cache_display::index1#0 + 4 -- vbuxx=vbum1_plus_vbuc1 
  lax index1
  axs #-[4]
  // [55] if(lru_cache_display::index1#1<lru_cache_display::$15) goto lru_cache_display::@4 -- vbum1_lt_vbuxx_then_la1 
  cpx index1_1
  beq !+
  bcs __b4
!:
  // [56] phi from lru_cache_display::@6 to lru_cache_display::@8 [phi:lru_cache_display::@6->lru_cache_display::@8]
  // lru_cache_display::@8
  // [57] call printf_str
  // [325] phi from lru_cache_display::@8 to printf_str [phi:lru_cache_display::@8->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s10 [phi:lru_cache_display::@8->printf_str#0] -- pbuz1=pbuc1 
  lda #<s10
  sta.z printf_str.s
  lda #>s10
  sta.z printf_str.s+1
  jsr printf_str
  // [58] phi from lru_cache_display::@8 to lru_cache_display::@37 [phi:lru_cache_display::@8->lru_cache_display::@37]
  // lru_cache_display::@37
  // [59] call printf_str
  // [325] phi from lru_cache_display::@37 to printf_str [phi:lru_cache_display::@37->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s16 [phi:lru_cache_display::@37->printf_str#0] -- pbuz1=pbuc1 
  lda #<s16
  sta.z printf_str.s
  lda #>s16
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@38
  // [60] lru_cache_display::index1#25 = lru_cache_display::index1#0 -- vbum1=vbum2 
  lda index1
  sta index1_2
  // [61] phi from lru_cache_display::@38 lru_cache_display::@43 to lru_cache_display::@9 [phi:lru_cache_display::@38/lru_cache_display::@43->lru_cache_display::@9]
  // [61] phi lru_cache_display::index1#10 = lru_cache_display::index1#25 [phi:lru_cache_display::@38/lru_cache_display::@43->lru_cache_display::@9#0] -- register_copy 
  // lru_cache_display::@9
__b9:
  // [62] call printf_str
  // [325] phi from lru_cache_display::@9 to printf_str [phi:lru_cache_display::@9->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s12 [phi:lru_cache_display::@9->printf_str#0] -- pbuz1=pbuc1 
  lda #<s12
  sta.z printf_str.s
  lda #>s12
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@39
  // [63] printf_uchar::uvalue#6 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_display::index1#10] -- vbuyy=pbuc1_derefidx_vbum1 
  ldx index1_2
  ldy lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,x
  // [64] call printf_uchar
  // [343] phi from lru_cache_display::@39 to printf_uchar [phi:lru_cache_display::@39->printf_uchar]
  // [343] phi printf_uchar::format_zero_padding#10 = 1 [phi:lru_cache_display::@39->printf_uchar#0] -- vbum1=vbuc1 
  lda #1
  sta printf_uchar.format_zero_padding
  // [343] phi printf_uchar::format_min_length#10 = 2 [phi:lru_cache_display::@39->printf_uchar#1] -- vbum1=vbuc1 
  lda #2
  sta printf_uchar.format_min_length
  // [343] phi printf_uchar::uvalue#10 = printf_uchar::uvalue#6 [phi:lru_cache_display::@39->printf_uchar#2] -- register_copy 
  jsr printf_uchar
  // [65] phi from lru_cache_display::@39 to lru_cache_display::@40 [phi:lru_cache_display::@39->lru_cache_display::@40]
  // lru_cache_display::@40
  // [66] call printf_str
  // [325] phi from lru_cache_display::@40 to printf_str [phi:lru_cache_display::@40->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s11 [phi:lru_cache_display::@40->printf_str#0] -- pbuz1=pbuc1 
  lda #<s11
  sta.z printf_str.s
  lda #>s11
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@41
  // [67] printf_uchar::uvalue#7 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV)[lru_cache_display::index1#10] -- vbuyy=pbuc1_derefidx_vbum1 
  ldx index1_2
  ldy lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_PREV,x
  // [68] call printf_uchar
  // [343] phi from lru_cache_display::@41 to printf_uchar [phi:lru_cache_display::@41->printf_uchar]
  // [343] phi printf_uchar::format_zero_padding#10 = 1 [phi:lru_cache_display::@41->printf_uchar#0] -- vbum1=vbuc1 
  lda #1
  sta printf_uchar.format_zero_padding
  // [343] phi printf_uchar::format_min_length#10 = 2 [phi:lru_cache_display::@41->printf_uchar#1] -- vbum1=vbuc1 
  lda #2
  sta printf_uchar.format_min_length
  // [343] phi printf_uchar::uvalue#10 = printf_uchar::uvalue#7 [phi:lru_cache_display::@41->printf_uchar#2] -- register_copy 
  jsr printf_uchar
  // [69] phi from lru_cache_display::@41 to lru_cache_display::@42 [phi:lru_cache_display::@41->lru_cache_display::@42]
  // lru_cache_display::@42
  // [70] call printf_str
  // [325] phi from lru_cache_display::@42 to printf_str [phi:lru_cache_display::@42->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s9 [phi:lru_cache_display::@42->printf_str#0] -- pbuz1=pbuc1 
  lda #<s9
  sta.z printf_str.s
  lda #>s9
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@43
  // [71] lru_cache_display::index1#3 = ++ lru_cache_display::index1#10 -- vbum1=_inc_vbum1 
  inc index1_2
  // [72] lru_cache_display::$21 = lru_cache_display::index1#0 + 4 -- vbuxx=vbum1_plus_vbuc1 
  lax index1
  axs #-[4]
  // [73] if(lru_cache_display::index1#3<lru_cache_display::$21) goto lru_cache_display::@9 -- vbum1_lt_vbuxx_then_la1 
  cpx index1_2
  beq !+
  bcs __b9
!:
  // [74] phi from lru_cache_display::@43 to lru_cache_display::@10 [phi:lru_cache_display::@43->lru_cache_display::@10]
  // lru_cache_display::@10
  // [75] call printf_str
  // [325] phi from lru_cache_display::@10 to printf_str [phi:lru_cache_display::@10->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s10 [phi:lru_cache_display::@10->printf_str#0] -- pbuz1=pbuc1 
  lda #<s10
  sta.z printf_str.s
  lda #>s10
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@44
  // [76] lru_cache_display::index_row#1 = lru_cache_display::index1#0 + 4 -- vbum1=vbum1_plus_vbuc1 
  lax index_row
  axs #-[4]
  stx index_row
  // [77] if(lru_cache_display::index_row#1<4*4*2) goto lru_cache_display::@3 -- vbum1_lt_vbuc1_then_la1 
  txa
  cmp #4*4*2
  bcs !__b3+
  jmp __b3
!__b3:
  // [78] phi from lru_cache_display::@44 to lru_cache_display::@11 [phi:lru_cache_display::@44->lru_cache_display::@11]
  // lru_cache_display::@11
  // [79] call printf_str
  // [325] phi from lru_cache_display::@11 to printf_str [phi:lru_cache_display::@11->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s10 [phi:lru_cache_display::@11->printf_str#0] -- pbuz1=pbuc1 
  lda #<s10
  sta.z printf_str.s
  lda #>s10
  sta.z printf_str.s+1
  jsr printf_str
  // [80] phi from lru_cache_display::@11 to lru_cache_display::@45 [phi:lru_cache_display::@11->lru_cache_display::@45]
  // lru_cache_display::@45
  // [81] call printf_str
  // [325] phi from lru_cache_display::@45 to printf_str [phi:lru_cache_display::@45->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s22 [phi:lru_cache_display::@45->printf_str#0] -- pbuz1=pbuc1 
  lda #<s22
  sta.z printf_str.s
  lda #>s22
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@46
  // [82] lru_cache_display::index#0 = *((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST) -- vbum1=_deref_pbuc1 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_FIRST
  sta index
  // [83] phi from lru_cache_display::@46 to lru_cache_display::@12 [phi:lru_cache_display::@46->lru_cache_display::@12]
  // [83] phi lru_cache_display::index#2 = lru_cache_display::index#0 [phi:lru_cache_display::@46->lru_cache_display::@12#0] -- register_copy 
  // [83] phi lru_cache_display::count#2 = 0 [phi:lru_cache_display::@46->lru_cache_display::@12#1] -- vbum1=vbuc1 
  lda #0
  sta count
  // lru_cache_display::@12
__b12:
  // [84] if(lru_cache_display::count#2<6) goto lru_cache_display::@13 -- vbum1_lt_vbuc1_then_la1 
  lda count
  cmp #6
  bcc __b13
  // lru_cache_display::@return
  // [85] return 
  rts
  // lru_cache_display::@13
__b13:
  // [86] if(lru_cache_display::count#2<*((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT)) goto lru_cache_display::@14 -- vbum1_lt__deref_pbuc1_then_la1 
  lda count
  cmp lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_COUNT
  bcc __b14
  // [87] phi from lru_cache_display::@13 to lru_cache_display::@16 [phi:lru_cache_display::@13->lru_cache_display::@16]
  // lru_cache_display::@16
  // [88] call printf_str
  // [325] phi from lru_cache_display::@16 to printf_str [phi:lru_cache_display::@16->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s24 [phi:lru_cache_display::@16->printf_str#0] -- pbuz1=pbuc1 
  lda #<s24
  sta.z printf_str.s
  lda #>s24
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@15
__b15:
  // [89] lru_cache_display::index#1 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT)[lru_cache_display::index#2] -- vbum1=pbuc1_derefidx_vbum1 
  //printf(" %4x %3uN %3uP ", lru_cache.key[cache_index], lru_cache.next[cache_index], lru_cache.prev[cache_index]);
  ldy index
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_NEXT,y
  sta index
  // [90] lru_cache_display::count#1 = ++ lru_cache_display::count#2 -- vbum1=_inc_vbum1 
  inc count
  // [83] phi from lru_cache_display::@15 to lru_cache_display::@12 [phi:lru_cache_display::@15->lru_cache_display::@12]
  // [83] phi lru_cache_display::index#2 = lru_cache_display::index#1 [phi:lru_cache_display::@15->lru_cache_display::@12#0] -- register_copy 
  // [83] phi lru_cache_display::count#2 = lru_cache_display::count#1 [phi:lru_cache_display::@15->lru_cache_display::@12#1] -- register_copy 
  jmp __b12
  // [91] phi from lru_cache_display::@13 to lru_cache_display::@14 [phi:lru_cache_display::@13->lru_cache_display::@14]
  // lru_cache_display::@14
__b14:
  // [92] call printf_str
  // [325] phi from lru_cache_display::@14 to printf_str [phi:lru_cache_display::@14->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s12 [phi:lru_cache_display::@14->printf_str#0] -- pbuz1=pbuc1 
  lda #<s12
  sta.z printf_str.s
  lda #>s12
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@47
  // [93] lru_cache_display::$31 = lru_cache_display::index#2 << 1 -- vbuaa=vbum1_rol_1 
  lda index
  asl
  // [94] printf_uint::uvalue#3 = ((unsigned int *)&lru_cache)[lru_cache_display::$31] -- vwum1=pwuc1_derefidx_vbuaa 
  tay
  lda lru_cache,y
  sta printf_uint.uvalue
  lda lru_cache+1,y
  sta printf_uint.uvalue+1
  // [95] call printf_uint
  // [334] phi from lru_cache_display::@47 to printf_uint [phi:lru_cache_display::@47->printf_uint]
  // [334] phi printf_uint::format_zero_padding#4 = 0 [phi:lru_cache_display::@47->printf_uint#0] -- vbum1=vbuc1 
  lda #0
  sta printf_uint.format_zero_padding
  // [334] phi printf_uint::format_min_length#4 = 4 [phi:lru_cache_display::@47->printf_uint#1] -- vbum1=vbuc1 
  lda #4
  sta printf_uint.format_min_length
  // [334] phi printf_uint::uvalue#4 = printf_uint::uvalue#3 [phi:lru_cache_display::@47->printf_uint#2] -- register_copy 
  jsr printf_uint
  jmp __b15
  // [96] phi from lru_cache_display::@4 to lru_cache_display::@5 [phi:lru_cache_display::@4->lru_cache_display::@5]
  // lru_cache_display::@5
__b5:
  // [97] call printf_str
  // [325] phi from lru_cache_display::@5 to printf_str [phi:lru_cache_display::@5->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s12 [phi:lru_cache_display::@5->printf_str#0] -- pbuz1=pbuc1 
  lda #<s12
  sta.z printf_str.s
  lda #>s12
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@34
  // [98] printf_uint::uvalue#2 = ((unsigned int *)&lru_cache)[lru_cache_display::$30] -- vwum1=pwuc1_derefidx_vbum2 
  ldy lru_cache_display__30
  lda lru_cache,y
  sta printf_uint.uvalue
  lda lru_cache+1,y
  sta printf_uint.uvalue+1
  // [99] call printf_uint
  // [334] phi from lru_cache_display::@34 to printf_uint [phi:lru_cache_display::@34->printf_uint]
  // [334] phi printf_uint::format_zero_padding#4 = 1 [phi:lru_cache_display::@34->printf_uint#0] -- vbum1=vbuc1 
  lda #1
  sta printf_uint.format_zero_padding
  // [334] phi printf_uint::format_min_length#4 = 4 [phi:lru_cache_display::@34->printf_uint#1] -- vbum1=vbuc1 
  lda #4
  sta printf_uint.format_min_length
  // [334] phi printf_uint::uvalue#4 = printf_uint::uvalue#2 [phi:lru_cache_display::@34->printf_uint#2] -- register_copy 
  jsr printf_uint
  // [100] phi from lru_cache_display::@34 to lru_cache_display::@35 [phi:lru_cache_display::@34->lru_cache_display::@35]
  // lru_cache_display::@35
  // [101] call printf_str
  // [325] phi from lru_cache_display::@35 to printf_str [phi:lru_cache_display::@35->printf_str]
  // [325] phi printf_str::s#28 = lru_cache_display::s11 [phi:lru_cache_display::@35->printf_str#0] -- pbuz1=pbuc1 
  lda #<s11
  sta.z printf_str.s
  lda #>s11
  sta.z printf_str.s+1
  jsr printf_str
  // lru_cache_display::@36
  // [102] printf_uchar::uvalue#5 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_display::index1#12] -- vbuyy=pbuc1_derefidx_vbum1 
  ldx index1_1
  ldy lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,x
  // [103] call printf_uchar
  // [343] phi from lru_cache_display::@36 to printf_uchar [phi:lru_cache_display::@36->printf_uchar]
  // [343] phi printf_uchar::format_zero_padding#10 = 1 [phi:lru_cache_display::@36->printf_uchar#0] -- vbum1=vbuc1 
  lda #1
  sta printf_uchar.format_zero_padding
  // [343] phi printf_uchar::format_min_length#10 = 2 [phi:lru_cache_display::@36->printf_uchar#1] -- vbum1=vbuc1 
  lda #2
  sta printf_uchar.format_min_length
  // [343] phi printf_uchar::uvalue#10 = printf_uchar::uvalue#5 [phi:lru_cache_display::@36->printf_uchar#2] -- register_copy 
  jsr printf_uchar
  jmp __b6
.segment Data
  s: .text @"least recently used cache statistics\n"
  .byte 0
.segment Data
  s1: .text "size:"
  .byte 0
.segment Data
  s2: .text ", first:"
  .byte 0
.segment Data
  s3: .text ", last:"
  .byte 0
.segment Data
  s4: .text ", cnt:"
  .byte 0
.segment Data
  s5: .text @"\n\n"
  .byte 0
.segment Data
  s6: .text "   "
  .byte 0
.segment Data
  s8: .text "/"
  .byte 0
.segment Data
  s9: .text "  "
  .byte 0
.segment Data
  s10: .text @"\n"
  .byte 0
.segment Data
  s11: .text ":"
  .byte 0
.segment Data
  s12: .text " "
  .byte 0
.segment Data
  s14: .text " ----:--"
  .byte 0
.segment Data
  s16: .text "  :"
  .byte 0
.segment Data
  s22: .text @"least recently used sequence\n"
  .byte 0
.segment Data
  s24: .text "    "
  .byte 0
.segment Data
  lru_cache_display__30: .byte 0
.segment Data
  x_1: .byte 0
.segment Data
  col: .byte 0
.segment Data
  index1: .byte 0
.segment Data
  index1_1: .byte 0
.segment Data
  index1_2: .byte 0
.segment Data
  .label index_row = index1
.segment Data
  index: .byte 0
.segment Data
  count: .byte 0
}

    // code segment
.segment Code
  // strlen
// Computes the length of the string str up to but not including the terminating null character.
// __mem() unsigned int strlen(__zp(2) char *str)
strlen: {

    // constants

    // variables

  .label str = $c
    // [456] phi from strlen to strlen::@1 [phi:strlen->strlen::@1]
  // [456] phi strlen::len#2 = 0 [phi:strlen->strlen::@1#0] -- vwum1=vwuc1 
  lda #<0
  sta len
  sta len+1
  // [456] phi strlen::str#2 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:strlen->strlen::@1#1] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str+1
  // strlen::@1
__b1:
  // [457] if(0!=*strlen::str#2) goto strlen::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // strlen::@return
  // [458] return 
  rts
  // strlen::@2
__b2:
  // [459] strlen::len#1 = ++ strlen::len#2 -- vwum1=_inc_vwum1 
  inc len
  bne !+
  inc len+1
!:
  // [460] strlen::str#0 = ++ strlen::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [456] phi from strlen::@2 to strlen::@1 [phi:strlen::@2->strlen::@1]
  // [456] phi strlen::len#2 = strlen::len#1 [phi:strlen::@2->strlen::@1#0] -- register_copy 
  // [456] phi strlen::str#2 = strlen::str#0 [phi:strlen::@2->strlen::@1#1] -- register_copy 
  jmp __b1
.segment Data
  len: .word 0
.segment Data
  .label return = len
}

    // code segment
.segment Code
  // utoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void utoa(__mem() unsigned int value, __zp(2) char *buffer, char radix)
utoa: {

    // constants

    // variables

  .label buffer = $c
    // [380] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
  // [380] phi utoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:utoa->utoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [380] phi utoa::started#2 = 0 [phi:utoa->utoa::@1#1] -- vbum1=vbuc1 
  lda #0
  sta started
  // [380] phi utoa::value#2 = utoa::value#1 [phi:utoa->utoa::@1#2] -- register_copy 
  // [380] phi utoa::digit#2 = 0 [phi:utoa->utoa::@1#3] -- vbuxx=vbuc1 
  tax
  // utoa::@1
__b1:
  // [381] if(utoa::digit#2<4-1) goto utoa::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #4-1
  bcc __b2
  // utoa::@3
  // [382] utoa::$11 = (char)utoa::value#2 -- vbuxx=_byte_vwum1 
  ldx value
  // [383] *utoa::buffer#11 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [384] utoa::buffer#3 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [385] *utoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // utoa::@return
  // [386] return 
  rts
  // utoa::@2
__b2:
  // [387] utoa::$10 = utoa::digit#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [388] utoa::digit_value#0 = RADIX_HEXADECIMAL_VALUES[utoa::$10] -- vwum1=pwuc1_derefidx_vbuaa 
  tay
  lda RADIX_HEXADECIMAL_VALUES,y
  sta digit_value
  lda RADIX_HEXADECIMAL_VALUES+1,y
  sta digit_value+1
  // [389] if(0!=utoa::started#2) goto utoa::@5 -- 0_neq_vbum1_then_la1 
  lda started
  bne __b5
  // utoa::@7
  // [390] if(utoa::value#2>=utoa::digit_value#0) goto utoa::@5 -- vwum1_ge_vwum2_then_la1 
  lda digit_value+1
  cmp value+1
  bne !+
  lda digit_value
  cmp value
  beq __b5
!:
  bcc __b5
  // [391] phi from utoa::@7 to utoa::@4 [phi:utoa::@7->utoa::@4]
  // [391] phi utoa::buffer#14 = utoa::buffer#11 [phi:utoa::@7->utoa::@4#0] -- register_copy 
  // [391] phi utoa::started#4 = utoa::started#2 [phi:utoa::@7->utoa::@4#1] -- register_copy 
  // [391] phi utoa::value#6 = utoa::value#2 [phi:utoa::@7->utoa::@4#2] -- register_copy 
  // utoa::@4
__b4:
  // [392] utoa::digit#1 = ++ utoa::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [380] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
  // [380] phi utoa::buffer#11 = utoa::buffer#14 [phi:utoa::@4->utoa::@1#0] -- register_copy 
  // [380] phi utoa::started#2 = utoa::started#4 [phi:utoa::@4->utoa::@1#1] -- register_copy 
  // [380] phi utoa::value#2 = utoa::value#6 [phi:utoa::@4->utoa::@1#2] -- register_copy 
  // [380] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@4->utoa::@1#3] -- register_copy 
  jmp __b1
  // utoa::@5
__b5:
  // [393] utoa_append::buffer#0 = utoa::buffer#11
  // [394] utoa_append::value#0 = utoa::value#2
  // [395] utoa_append::sub#0 = utoa::digit_value#0
  // [396] call utoa_append
  // [448] phi from utoa::@5 to utoa_append [phi:utoa::@5->utoa_append]
  jsr utoa_append
  // [397] utoa_append::return#0 = utoa_append::value#2
  // utoa::@6
  // [398] utoa::value#0 = utoa_append::return#0
  // [399] utoa::buffer#4 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [391] phi from utoa::@6 to utoa::@4 [phi:utoa::@6->utoa::@4]
  // [391] phi utoa::buffer#14 = utoa::buffer#4 [phi:utoa::@6->utoa::@4#0] -- register_copy 
  // [391] phi utoa::started#4 = 1 [phi:utoa::@6->utoa::@4#1] -- vbum1=vbuc1 
  lda #1
  sta started
  // [391] phi utoa::value#6 = utoa::value#0 [phi:utoa::@6->utoa::@4#2] -- register_copy 
  jmp __b4
.segment Data
  digit_value: .word 0
.segment Data
  .label value = printf_uint.uvalue
.segment Data
  started: .byte 0
}

    // code segment
.segment Code
  // uctoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void uctoa(__register(Y) char value, __zp(2) char *buffer, char radix)
uctoa: {

    // constants

    // variables

  .label buffer = $c
    // [430] phi from uctoa to uctoa::@1 [phi:uctoa->uctoa::@1]
  // [430] phi uctoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:uctoa->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [430] phi uctoa::started#2 = 0 [phi:uctoa->uctoa::@1#1] -- vbum1=vbuc1 
  lda #0
  sta started
  // [430] phi uctoa::value#2 = uctoa::value#1 [phi:uctoa->uctoa::@1#2] -- register_copy 
  // [430] phi uctoa::digit#2 = 0 [phi:uctoa->uctoa::@1#3] -- vbuxx=vbuc1 
  tax
  // uctoa::@1
__b1:
  // [431] if(uctoa::digit#2<2-1) goto uctoa::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #2-1
  bcc __b2
  // uctoa::@3
  // [432] *uctoa::buffer#11 = DIGITS[uctoa::value#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // [433] uctoa::buffer#3 = ++ uctoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [434] *uctoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // uctoa::@return
  // [435] return 
  rts
  // uctoa::@2
__b2:
  // [436] uctoa::digit_value#0 = RADIX_HEXADECIMAL_VALUES_CHAR[uctoa::digit#2] -- vbum1=pbuc1_derefidx_vbuxx 
  lda RADIX_HEXADECIMAL_VALUES_CHAR,x
  sta digit_value
  // [437] if(0!=uctoa::started#2) goto uctoa::@5 -- 0_neq_vbum1_then_la1 
  lda started
  bne __b5
  // uctoa::@7
  // [438] if(uctoa::value#2>=uctoa::digit_value#0) goto uctoa::@5 -- vbuyy_ge_vbum1_then_la1 
  cpy digit_value
  bcs __b5
  // [439] phi from uctoa::@7 to uctoa::@4 [phi:uctoa::@7->uctoa::@4]
  // [439] phi uctoa::buffer#14 = uctoa::buffer#11 [phi:uctoa::@7->uctoa::@4#0] -- register_copy 
  // [439] phi uctoa::started#4 = uctoa::started#2 [phi:uctoa::@7->uctoa::@4#1] -- register_copy 
  // [439] phi uctoa::value#6 = uctoa::value#2 [phi:uctoa::@7->uctoa::@4#2] -- register_copy 
  // uctoa::@4
__b4:
  // [440] uctoa::digit#1 = ++ uctoa::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [430] phi from uctoa::@4 to uctoa::@1 [phi:uctoa::@4->uctoa::@1]
  // [430] phi uctoa::buffer#11 = uctoa::buffer#14 [phi:uctoa::@4->uctoa::@1#0] -- register_copy 
  // [430] phi uctoa::started#2 = uctoa::started#4 [phi:uctoa::@4->uctoa::@1#1] -- register_copy 
  // [430] phi uctoa::value#2 = uctoa::value#6 [phi:uctoa::@4->uctoa::@1#2] -- register_copy 
  // [430] phi uctoa::digit#2 = uctoa::digit#1 [phi:uctoa::@4->uctoa::@1#3] -- register_copy 
  jmp __b1
  // uctoa::@5
__b5:
  // [441] uctoa_append::buffer#0 = uctoa::buffer#11
  // [442] uctoa_append::value#0 = uctoa::value#2 -- vbum1=vbuyy 
  sty uctoa_append.value
  // [443] uctoa_append::sub#0 = uctoa::digit_value#0
  // [444] call uctoa_append
  // [469] phi from uctoa::@5 to uctoa_append [phi:uctoa::@5->uctoa_append]
  jsr uctoa_append
  // [445] uctoa_append::return#0 = uctoa_append::value#2 -- vbuyy=vbum1 
  ldy uctoa_append.value
  // uctoa::@6
  // [446] uctoa::value#0 = uctoa_append::return#0
  // [447] uctoa::buffer#4 = ++ uctoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [439] phi from uctoa::@6 to uctoa::@4 [phi:uctoa::@6->uctoa::@4]
  // [439] phi uctoa::buffer#14 = uctoa::buffer#4 [phi:uctoa::@6->uctoa::@4#0] -- register_copy 
  // [439] phi uctoa::started#4 = 1 [phi:uctoa::@6->uctoa::@4#1] -- vbum1=vbuc1 
  lda #1
  sta started
  // [439] phi uctoa::value#6 = uctoa::value#0 [phi:uctoa::@6->uctoa::@4#2] -- register_copy 
  jmp __b4
.segment Data
  digit_value: .byte 0
.segment Data
  started: .byte 0
}

    // code segment
.segment Code
  // uctoa_append
// Used to convert a single digit of an unsigned number value to a string representation
// Counts a single digit up from '0' as long as the value is larger than sub.
// Each time the digit is increased sub is subtracted from value.
// - buffer : pointer to the char that receives the digit
// - value : The value where the digit will be derived from
// - sub : the value of a '1' in the digit. Subtracted continually while the digit is increased.
//        (For decimal the subs used are 10000, 1000, 100, 10, 1)
// returns : the value reduced by sub * digit so that it is less than sub.
// __register(Y) char uctoa_append(__zp(2) char *buffer, __mem() char value, __mem() char sub)
uctoa_append: {

    // constants

    // variables

  .label buffer = $c
    // [470] phi from uctoa_append to uctoa_append::@1 [phi:uctoa_append->uctoa_append::@1]
  // [470] phi uctoa_append::digit#2 = 0 [phi:uctoa_append->uctoa_append::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [470] phi uctoa_append::value#2 = uctoa_append::value#0 [phi:uctoa_append->uctoa_append::@1#1] -- register_copy 
  // uctoa_append::@1
__b1:
  // [471] if(uctoa_append::value#2>=uctoa_append::sub#0) goto uctoa_append::@2 -- vbum1_ge_vbum2_then_la1 
  lda value
  cmp sub
  bcs __b2
  // uctoa_append::@3
  // [472] *uctoa_append::buffer#0 = DIGITS[uctoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // uctoa_append::@return
  // [473] return 
  rts
  // uctoa_append::@2
__b2:
  // [474] uctoa_append::digit#1 = ++ uctoa_append::digit#2 -- vbuyy=_inc_vbuyy 
  iny
  // [475] uctoa_append::value#1 = uctoa_append::value#2 - uctoa_append::sub#0 -- vbum1=vbum1_minus_vbum2 
  lda value
  sec
  sbc sub
  sta value
  // [470] phi from uctoa_append::@2 to uctoa_append::@1 [phi:uctoa_append::@2->uctoa_append::@1]
  // [470] phi uctoa_append::digit#2 = uctoa_append::digit#1 [phi:uctoa_append::@2->uctoa_append::@1#0] -- register_copy 
  // [470] phi uctoa_append::value#2 = uctoa_append::value#1 [phi:uctoa_append::@2->uctoa_append::@1#1] -- register_copy 
  jmp __b1
.segment Data
  value: .byte 0
.segment Data
  .label sub = uctoa.digit_value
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
// __mem() unsigned int utoa_append(__zp(2) char *buffer, __mem() unsigned int value, __mem() unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label buffer = $c
    // [449] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [449] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [449] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [450] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwum1_ge_vwum2_then_la1 
  lda sub+1
  cmp value+1
  bne !+
  lda sub
  cmp value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [451] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [452] return 
  rts
  // utoa_append::@2
__b2:
  // [453] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbuyy=_inc_vbuyy 
  iny
  // [454] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwum1=vwum1_minus_vwum2 
  lda value
  sec
  sbc sub
  sta value
  lda value+1
  sbc sub+1
  sta value+1
  // [449] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [449] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [449] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
  jmp __b1
.segment Data
  .label value = printf_uint.uvalue
.segment Data
  .label sub = utoa.digit_value
.segment Data
  .label return = printf_uint.uvalue
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(void (*putc)(char), __zp(2) const char *s)
printf_str: {

    // constants

    // variables

  .label s = $c
    // [326] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [326] phi printf_str::s#27 = printf_str::s#28 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [327] printf_str::c#1 = *printf_str::s#27 -- vbuxx=_deref_pbuz1 
  ldy #0
  lda (s),y
  tax
  // [328] printf_str::s#25 = ++ printf_str::s#27 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [329] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b2
  // printf_str::@return
  // [330] return 
  rts
  // printf_str::@2
__b2:
  // [331] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuxx 
  txa
  pha
  // [332] callexecute cputc  -- call_stack_near 
  jsr conio_lib.cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
}

    // code segment
.segment Code
  // printf_padding
// Print a padding char a number of times
// void printf_padding(void (*putc)(char), __mem() char pad, __mem() char length)
printf_padding: {

    // constants

    // variables

    // [462] phi from printf_padding to printf_padding::@1 [phi:printf_padding->printf_padding::@1]
  // [462] phi printf_padding::i#2 = 0 [phi:printf_padding->printf_padding::@1#0] -- vbum1=vbuc1 
  lda #0
  sta i
  // printf_padding::@1
__b1:
  // [463] if(printf_padding::i#2<printf_padding::length#4) goto printf_padding::@2 -- vbum1_lt_vbum2_then_la1 
  lda i
  cmp length
  bcc __b2
  // printf_padding::@return
  // [464] return 
  rts
  // printf_padding::@2
__b2:
  // [465] stackpush(char) = printf_padding::pad#5 -- _stackpushbyte_=vbum1 
  lda pad
  pha
  // [466] callexecute cputc  -- call_stack_near 
  jsr conio_lib.cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_padding::@3
  // [468] printf_padding::i#1 = ++ printf_padding::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [462] phi from printf_padding::@3 to printf_padding::@1 [phi:printf_padding::@3->printf_padding::@1]
  // [462] phi printf_padding::i#2 = printf_padding::i#1 [phi:printf_padding::@3->printf_padding::@1#0] -- register_copy 
  jmp __b1
.segment Data
  i: .byte 0
.segment Data
  length: .byte 0
.segment Data
  pad: .byte 0
}

    // code segment
.segment Code
  // printf_uint
// Print an unsigned int using a specific format
// void printf_uint(void (*putc)(char), __mem() unsigned int uvalue, __mem() char format_min_length, char format_justify_left, char format_sign_always, __mem() char format_zero_padding, char format_upper_case, char format_radix)
printf_uint: {

    // constants

    // variables

    // printf_uint::@1
  // [335] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // void printf_uint(void (*putc)(char), unsigned int uvalue, struct printf_format_number format) {
  // Handle any sign
  lda #0
  sta printf_buffer
  // [336] utoa::value#1 = printf_uint::uvalue#4
  // [337] call utoa
// Format number into buffer
  // [379] phi from printf_uint::@1 to utoa [phi:printf_uint::@1->utoa]
  jsr utoa
  // printf_uint::@2
  // [338] printf_number_buffer::buffer_sign#0 = *((char *)&printf_buffer) -- vbum1=_deref_pbuc1 
  lda printf_buffer
  sta printf_number_buffer.buffer_sign
  // [339] printf_number_buffer::format_min_length#0 = printf_uint::format_min_length#4 -- vbuxx=vbum1 
  ldx format_min_length
  // [340] printf_number_buffer::format_zero_padding#0 = printf_uint::format_zero_padding#4
  // [341] call printf_number_buffer
// Print using format
  // [400] phi from printf_uint::@2 to printf_number_buffer [phi:printf_uint::@2->printf_number_buffer]
  // [400] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#0 [phi:printf_uint::@2->printf_number_buffer#0] -- register_copy 
  // [400] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#0 [phi:printf_uint::@2->printf_number_buffer#1] -- register_copy 
  // [400] phi printf_number_buffer::format_min_length#2 = printf_number_buffer::format_min_length#0 [phi:printf_uint::@2->printf_number_buffer#2] -- register_copy 
  jsr printf_number_buffer
  // printf_uint::@return
  // [342] return 
  rts
.segment Data
  uvalue: .word 0
.segment Data
  format_min_length: .byte 0
.segment Data
  format_zero_padding: .byte 0
}

    // code segment
.segment Code
  // printf_uchar
// Print an unsigned char using a specific format
// void printf_uchar(void (*putc)(char), __register(Y) char uvalue, __mem() char format_min_length, char format_justify_left, char format_sign_always, __mem() char format_zero_padding, char format_upper_case, char format_radix)
printf_uchar: {

    // constants

    // variables

    // printf_uchar::@1
  // [344] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [345] uctoa::value#1 = printf_uchar::uvalue#10
  // [346] call uctoa
// Format number into buffer
  // [429] phi from printf_uchar::@1 to uctoa [phi:printf_uchar::@1->uctoa]
  jsr uctoa
  // printf_uchar::@2
  // [347] printf_number_buffer::buffer_sign#1 = *((char *)&printf_buffer) -- vbum1=_deref_pbuc1 
  lda printf_buffer
  sta printf_number_buffer.buffer_sign
  // [348] printf_number_buffer::format_min_length#1 = printf_uchar::format_min_length#10 -- vbuxx=vbum1 
  ldx format_min_length
  // [349] printf_number_buffer::format_zero_padding#1 = printf_uchar::format_zero_padding#10
  // [350] call printf_number_buffer
// Print using format
  // [400] phi from printf_uchar::@2 to printf_number_buffer [phi:printf_uchar::@2->printf_number_buffer]
  // [400] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#1 [phi:printf_uchar::@2->printf_number_buffer#0] -- register_copy 
  // [400] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#1 [phi:printf_uchar::@2->printf_number_buffer#1] -- register_copy 
  // [400] phi printf_number_buffer::format_min_length#2 = printf_number_buffer::format_min_length#1 [phi:printf_uchar::@2->printf_number_buffer#2] -- register_copy 
  jsr printf_number_buffer
  // printf_uchar::@return
  // [351] return 
  rts
.segment Data
  format_min_length: .byte 0
.segment Data
  .label format_zero_padding = printf_uint.format_zero_padding
}

    // code segment
.segment Code
  // printf_number_buffer
// Print the contents of the number buffer using a specific format.
// This handles minimum length, zero-filling, and left/right justification from the format
// void printf_number_buffer(void (*putc)(char), __mem() char buffer_sign, char *buffer_digits, __register(X) char format_min_length, char format_justify_left, char format_sign_always, __mem() char format_zero_padding, char format_upper_case, char format_radix)
printf_number_buffer: {

    // constants

    // variables

    // [401] if(0==printf_number_buffer::format_min_length#2) goto printf_number_buffer::@1 -- 0_eq_vbuxx_then_la1 
  cpx #0
  beq __b5
  // [402] phi from printf_number_buffer to printf_number_buffer::@5 [phi:printf_number_buffer->printf_number_buffer::@5]
  // printf_number_buffer::@5
  // [403] call strlen
  // [455] phi from printf_number_buffer::@5 to strlen [phi:printf_number_buffer::@5->strlen]
  jsr strlen
  // [404] strlen::return#2 = strlen::len#2
  // printf_number_buffer::@11
  // [405] printf_number_buffer::$19 = strlen::return#2
  // [406] printf_number_buffer::len#0 = (signed char)printf_number_buffer::$19 -- vbsyy=_sbyte_vwum1 
  // There is a minimum length - work out the padding
  ldy printf_number_buffer__19
  // [407] if(0==printf_number_buffer::buffer_sign#10) goto printf_number_buffer::@10 -- 0_eq_vbum1_then_la1 
  lda buffer_sign
  beq __b10
  // printf_number_buffer::@6
  // [408] printf_number_buffer::len#1 = ++ printf_number_buffer::len#0 -- vbsyy=_inc_vbsyy 
  iny
  // [409] phi from printf_number_buffer::@11 printf_number_buffer::@6 to printf_number_buffer::@10 [phi:printf_number_buffer::@11/printf_number_buffer::@6->printf_number_buffer::@10]
  // [409] phi printf_number_buffer::len#2 = printf_number_buffer::len#0 [phi:printf_number_buffer::@11/printf_number_buffer::@6->printf_number_buffer::@10#0] -- register_copy 
  // printf_number_buffer::@10
__b10:
  // [410] printf_number_buffer::padding#1 = (signed char)printf_number_buffer::format_min_length#2 - printf_number_buffer::len#2 -- vbsm1=vbsxx_minus_vbsyy 
  txa
  sty.z $ff
  sec
  sbc.z $ff
  sta padding
  // [411] if(printf_number_buffer::padding#1>=0) goto printf_number_buffer::@15 -- vbsm1_ge_0_then_la1 
  cmp #0
  bpl __b1
  // [413] phi from printf_number_buffer printf_number_buffer::@10 to printf_number_buffer::@1 [phi:printf_number_buffer/printf_number_buffer::@10->printf_number_buffer::@1]
__b5:
  // [413] phi printf_number_buffer::padding#10 = 0 [phi:printf_number_buffer/printf_number_buffer::@10->printf_number_buffer::@1#0] -- vbsm1=vbsc1 
  lda #0
  sta padding
  // [412] phi from printf_number_buffer::@10 to printf_number_buffer::@15 [phi:printf_number_buffer::@10->printf_number_buffer::@15]
  // printf_number_buffer::@15
  // [413] phi from printf_number_buffer::@15 to printf_number_buffer::@1 [phi:printf_number_buffer::@15->printf_number_buffer::@1]
  // [413] phi printf_number_buffer::padding#10 = printf_number_buffer::padding#1 [phi:printf_number_buffer::@15->printf_number_buffer::@1#0] -- register_copy 
  // printf_number_buffer::@1
__b1:
  // printf_number_buffer::@13
  // [414] if(0!=printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@2 -- 0_neq_vbum1_then_la1 
  lda format_zero_padding
  bne __b2
  // printf_number_buffer::@12
  // [415] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@7 -- 0_neq_vbsm1_then_la1 
  lda padding
  cmp #0
  bne __b7
  jmp __b2
  // printf_number_buffer::@7
__b7:
  // [416] printf_padding::length#0 = (char)printf_number_buffer::padding#10 -- vbum1=vbum2 
  lda padding
  sta printf_padding.length
  // [417] call printf_padding
  // [461] phi from printf_number_buffer::@7 to printf_padding [phi:printf_number_buffer::@7->printf_padding]
  // [461] phi printf_padding::pad#5 = ' ' [phi:printf_number_buffer::@7->printf_padding#0] -- vbum1=vbuc1 
  lda #' '
  sta printf_padding.pad
  // [461] phi printf_padding::length#4 = printf_padding::length#0 [phi:printf_number_buffer::@7->printf_padding#1] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@2
__b2:
  // [418] if(0==printf_number_buffer::buffer_sign#10) goto printf_number_buffer::@3 -- 0_eq_vbum1_then_la1 
  lda buffer_sign
  beq __b3
  // printf_number_buffer::@8
  // [419] stackpush(char) = printf_number_buffer::buffer_sign#10 -- _stackpushbyte_=vbum1 
  pha
  // [420] callexecute cputc  -- call_stack_near 
  jsr conio_lib.cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_number_buffer::@3
__b3:
  // [422] if(0==printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@4 -- 0_eq_vbum1_then_la1 
  lda format_zero_padding
  beq __b4
  // printf_number_buffer::@14
  // [423] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@9 -- 0_neq_vbsm1_then_la1 
  lda padding
  cmp #0
  bne __b9
  // [426] phi from printf_number_buffer::@14 printf_number_buffer::@3 printf_number_buffer::@9 to printf_number_buffer::@4 [phi:printf_number_buffer::@14/printf_number_buffer::@3/printf_number_buffer::@9->printf_number_buffer::@4]
  jmp __b4
  // printf_number_buffer::@9
__b9:
  // [424] printf_padding::length#1 = (char)printf_number_buffer::padding#10 -- vbum1=vbum2 
  lda padding
  sta printf_padding.length
  // [425] call printf_padding
  // [461] phi from printf_number_buffer::@9 to printf_padding [phi:printf_number_buffer::@9->printf_padding]
  // [461] phi printf_padding::pad#5 = '0' [phi:printf_number_buffer::@9->printf_padding#0] -- vbum1=vbuc1 
  lda #'0'
  sta printf_padding.pad
  // [461] phi printf_padding::length#4 = printf_padding::length#1 [phi:printf_number_buffer::@9->printf_padding#1] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@4
__b4:
  // [427] call printf_str
  // [325] phi from printf_number_buffer::@4 to printf_str [phi:printf_number_buffer::@4->printf_str]
  // [325] phi printf_str::s#28 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:printf_number_buffer::@4->printf_str#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_str.s
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_str.s+1
  jsr printf_str
  // printf_number_buffer::@return
  // [428] return 
  rts
.segment Data
  .label printf_number_buffer__19 = strlen.len
.segment Data
  buffer_sign: .byte 0
.segment Data
  .label format_zero_padding = printf_uint.format_zero_padding
.segment Data
  padding: .byte 0
}

    // code segment
.segment Code
  // lru_cache_find_empty
// __register(A) char lru_cache_find_empty(__mem() char index)
lru_cache_find_empty: {

    // constants

    // variables

    // [373] phi from lru_cache_find_empty lru_cache_find_empty::@2 to lru_cache_find_empty::@1 [phi:lru_cache_find_empty/lru_cache_find_empty::@2->lru_cache_find_empty::@1]
  // [373] phi lru_cache_find_empty::index#4 = lru_cache_find_empty::index#7 [phi:lru_cache_find_empty/lru_cache_find_empty::@2->lru_cache_find_empty::@1#0] -- register_copy 
  // lru_cache_find_empty::@1
__b1:
  // [374] lru_cache_find_empty::$1 = lru_cache_find_empty::index#4 << 1 -- vbuaa=vbum1_rol_1 
  lda index
  asl
  // [375] if(((unsigned int *)&lru_cache)[lru_cache_find_empty::$1]!=$ffff) goto lru_cache_find_empty::@2 -- pwuc1_derefidx_vbuaa_neq_vwuc2_then_la1 
  tay
  lda lru_cache+1,y
  cmp #>$ffff
  bne __b2
  lda lru_cache,y
  cmp #<$ffff
  bne __b2
  // lru_cache_find_empty::@return
  // [376] return 
  rts
  // lru_cache_find_empty::@2
__b2:
  // [377] lru_cache_find_empty::index#2 = ++ lru_cache_find_empty::index#4 -- vbuaa=_inc_vbum1 
  lda index
  clc
  adc #1
  // [378] lru_cache_find_empty::index#3 = lru_cache_find_empty::index#2 & $20-1 -- vbum1=vbuaa_band_vbuc1 
  and #$20-1
  sta index
  jmp __b1
.segment Data
  index: .byte 0
}

    // code segment
.segment Code
  // lru_cache_find_duplicate
// __register(A) char lru_cache_find_duplicate(__register(Y) char index, __mem() char link)
lru_cache_find_duplicate: {

    // constants

    // variables

    // [367] phi from lru_cache_find_duplicate lru_cache_find_duplicate::@2 to lru_cache_find_duplicate::@1 [phi:lru_cache_find_duplicate/lru_cache_find_duplicate::@2->lru_cache_find_duplicate::@1]
__b1:
  // [367] phi lru_cache_find_duplicate::index#3 = lru_cache_find_duplicate::index#6 [phi:lru_cache_find_duplicate/lru_cache_find_duplicate::@2->lru_cache_find_duplicate::@1#0] -- register_copy 
// First find the last duplicate node.
  // lru_cache_find_duplicate::@1
  // [368] if(((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_find_duplicate::index#3]==lru_cache_find_duplicate::link#3) goto lru_cache_find_duplicate::@return -- pbuc1_derefidx_vbuyy_eq_vbum1_then_la1 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,y
  cmp link
  beq __breturn
  // lru_cache_find_duplicate::@3
  // [369] if(((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_find_duplicate::index#3]!=$ff) goto lru_cache_find_duplicate::@2 -- pbuc1_derefidx_vbuyy_neq_vbuc2_then_la1 
  lda #$ff
  cmp lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,y
  bne __b2
  // lru_cache_find_duplicate::@return
__breturn:
  // [370] return 
  rts
  // lru_cache_find_duplicate::@2
__b2:
  // [371] lru_cache_find_duplicate::index#2 = ((char *)&lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK)[lru_cache_find_duplicate::index#3] -- vbuyy=pbuc1_derefidx_vbuyy 
  lda lru_cache+OFFSET_STRUCT_LRU_CACHE_TABLE_S_LINK,y
  tay
  jmp __b1
.segment Data
  link: .byte 0
}

    // code segment
.segment Code
  // lru_cache_find_head
// __register(Y) char lru_cache_find_head(__register(X) char index)
lru_cache_find_head: {

    // constants

    // variables

    // [356] lru_cache_find_head::$2 = lru_cache_find_head::index#0 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [357] lru_cache_find_head::key_link#0 = ((unsigned int *)&lru_cache)[lru_cache_find_head::$2] -- vwum1=pwuc1_derefidx_vbuaa 
  tay
  lda lru_cache,y
  sta key_link
  lda lru_cache+1,y
  sta key_link+1
  // [358] lru_cache_hash::key#3 = lru_cache_find_head::key_link#0
  // [359] call lru_cache_hash
  // [352] phi from lru_cache_find_head to lru_cache_hash [phi:lru_cache_find_head->lru_cache_hash]
  // [352] phi lru_cache_hash::key#4 = lru_cache_hash::key#3 [phi:lru_cache_find_head->lru_cache_hash#0] -- register_copy 
  jsr lru_cache_hash
  // [360] lru_cache_hash::return#10 = lru_cache_hash::return#0
  // lru_cache_find_head::@2
  // [361] lru_cache_find_head::head_link#0 = lru_cache_hash::return#10 -- vbuyy=vbuaa 
  tay
  // [362] if(lru_cache_find_head::head_link#0!=lru_cache_find_head::index#0) goto lru_cache_find_head::@1 -- vbuyy_neq_vbuxx_then_la1 
  stx.z $ff
  cpy.z $ff
  bne __b1
  // [364] phi from lru_cache_find_head::@2 to lru_cache_find_head::@return [phi:lru_cache_find_head::@2->lru_cache_find_head::@return]
  // [364] phi lru_cache_find_head::return#3 = $ff [phi:lru_cache_find_head::@2->lru_cache_find_head::@return#0] -- vbuyy=vbuc1 
  ldy #$ff
  rts
  // [363] phi from lru_cache_find_head::@2 to lru_cache_find_head::@1 [phi:lru_cache_find_head::@2->lru_cache_find_head::@1]
  // lru_cache_find_head::@1
__b1:
  // [364] phi from lru_cache_find_head::@1 to lru_cache_find_head::@return [phi:lru_cache_find_head::@1->lru_cache_find_head::@return]
  // [364] phi lru_cache_find_head::return#3 = lru_cache_find_head::head_link#0 [phi:lru_cache_find_head::@1->lru_cache_find_head::@return#0] -- register_copy 
  // lru_cache_find_head::@return
  // [365] return 
  rts
.segment Data
  .label key_link = lru_cache_hash.key
}

    // Exported Global Data
.segment Data
  // The digits used for numbers
  DIGITS: .text "0123456789abcdef"
.segment Data
  // Values of hexadecimal digits
  RADIX_HEXADECIMAL_VALUES_CHAR: .byte $10
.segment Data
  // Values of hexadecimal digits
  RADIX_HEXADECIMAL_VALUES: .word $1000, $100, $10
.segment Data
  // Buffer used for stringified number being printed
  printf_buffer: .fill SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER, 0
.segment Data
  lru_cache: .fill SIZEOF_STRUCT_LRU_CACHE_TABLE_S, 0

} // namespace
