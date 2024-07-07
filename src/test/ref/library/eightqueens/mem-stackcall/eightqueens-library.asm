  // Commodore 64 PRG executable file
.file [name="conio_lib.prg", type="prg", segments="Program"]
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
  .label SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER = $c

    // variables

    // code segment
.segment Code
  // utoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void utoa(__mem() unsigned int value, __zp($17) char *buffer, char radix)
utoa: {

    // constants

    // variables

  .label buffer = $21
    // [73] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
  // [73] phi utoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:utoa->utoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [73] phi utoa::started#2 = 0 [phi:utoa->utoa::@1#1] -- vbum1=vbuc1 
  lda #0
  sta started
  // [73] phi utoa::value#2 = utoa::value#1 [phi:utoa->utoa::@1#2] -- register_copy 
  // [73] phi utoa::digit#2 = 0 [phi:utoa->utoa::@1#3] -- vbuxx=vbuc1 
  tax
  // utoa::@1
__b1:
  // [74] if(utoa::digit#2<5-1) goto utoa::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #5-1
  bcc __b2
  // utoa::@3
  // [75] utoa::$11 = (char)utoa::value#2 -- vbuxx=_byte_vwum1 
  ldx value
  // [76] *utoa::buffer#11 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [77] utoa::buffer#3 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [78] *utoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // utoa::@return
  // [79] return 
  rts
  // utoa::@2
__b2:
  // [80] utoa::$10 = utoa::digit#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [81] utoa::digit_value#0 = RADIX_DECIMAL_VALUES[utoa::$10] -- vwum1=pwuc1_derefidx_vbuaa 
  tay
  lda RADIX_DECIMAL_VALUES,y
  sta digit_value
  lda RADIX_DECIMAL_VALUES+1,y
  sta digit_value+1
  // [82] if(0!=utoa::started#2) goto utoa::@5 -- 0_neq_vbum1_then_la1 
  lda started
  bne __b5
  // utoa::@7
  // [83] if(utoa::value#2>=utoa::digit_value#0) goto utoa::@5 -- vwum1_ge_vwum2_then_la1 
  lda digit_value+1
  cmp value+1
  bne !+
  lda digit_value
  cmp value
  beq __b5
!:
  bcc __b5
  // [84] phi from utoa::@7 to utoa::@4 [phi:utoa::@7->utoa::@4]
  // [84] phi utoa::buffer#14 = utoa::buffer#11 [phi:utoa::@7->utoa::@4#0] -- register_copy 
  // [84] phi utoa::started#4 = utoa::started#2 [phi:utoa::@7->utoa::@4#1] -- register_copy 
  // [84] phi utoa::value#6 = utoa::value#2 [phi:utoa::@7->utoa::@4#2] -- register_copy 
  // utoa::@4
__b4:
  // [85] utoa::digit#1 = ++ utoa::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [73] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
  // [73] phi utoa::buffer#11 = utoa::buffer#14 [phi:utoa::@4->utoa::@1#0] -- register_copy 
  // [73] phi utoa::started#2 = utoa::started#4 [phi:utoa::@4->utoa::@1#1] -- register_copy 
  // [73] phi utoa::value#2 = utoa::value#6 [phi:utoa::@4->utoa::@1#2] -- register_copy 
  // [73] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@4->utoa::@1#3] -- register_copy 
  jmp __b1
  // utoa::@5
__b5:
  // [86] utoa_append::buffer#0 = utoa::buffer#11
  // [87] utoa_append::value#0 = utoa::value#2
  // [88] utoa_append::sub#0 = utoa::digit_value#0
  // [89] call utoa_append
  // [149] phi from utoa::@5 to utoa_append [phi:utoa::@5->utoa_append]
  jsr utoa_append
  // [90] utoa_append::return#0 = utoa_append::value#2
  // utoa::@6
  // [91] utoa::value#0 = utoa_append::return#0
  // [92] utoa::buffer#4 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [84] phi from utoa::@6 to utoa::@4 [phi:utoa::@6->utoa::@4]
  // [84] phi utoa::buffer#14 = utoa::buffer#4 [phi:utoa::@6->utoa::@4#0] -- register_copy 
  // [84] phi utoa::started#4 = 1 [phi:utoa::@6->utoa::@4#1] -- vbum1=vbuc1 
  lda #1
  sta started
  // [84] phi utoa::value#6 = utoa::value#0 [phi:utoa::@6->utoa::@4#2] -- register_copy 
  jmp __b4
.segment Data
  digit_value: .word 0
.segment Data
  value: .word 0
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
// void uctoa(__register(Y) char value, __zp($17) char *buffer, char radix)
uctoa: {

    // constants

    // variables

  .label buffer = $21
    // [164] phi from uctoa to uctoa::@1 [phi:uctoa->uctoa::@1]
  // [164] phi uctoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:uctoa->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [164] phi uctoa::started#2 = 0 [phi:uctoa->uctoa::@1#1] -- vbum1=vbuc1 
  lda #0
  sta started
  // [164] phi uctoa::value#2 = uctoa::value#1 [phi:uctoa->uctoa::@1#2] -- register_copy 
  // [164] phi uctoa::digit#2 = 0 [phi:uctoa->uctoa::@1#3] -- vbuxx=vbuc1 
  tax
  // uctoa::@1
__b1:
  // [165] if(uctoa::digit#2<2-1) goto uctoa::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #2-1
  bcc __b2
  // uctoa::@3
  // [166] *uctoa::buffer#11 = DIGITS[uctoa::value#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // [167] uctoa::buffer#3 = ++ uctoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [168] *uctoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // uctoa::@return
  // [169] return 
  rts
  // uctoa::@2
__b2:
  // [170] uctoa::digit_value#0 = RADIX_HEXADECIMAL_VALUES_CHAR[uctoa::digit#2] -- vbum1=pbuc1_derefidx_vbuxx 
  lda RADIX_HEXADECIMAL_VALUES_CHAR,x
  sta digit_value
  // [171] if(0!=uctoa::started#2) goto uctoa::@5 -- 0_neq_vbum1_then_la1 
  lda started
  bne __b5
  // uctoa::@7
  // [172] if(uctoa::value#2>=uctoa::digit_value#0) goto uctoa::@5 -- vbuyy_ge_vbum1_then_la1 
  cpy digit_value
  bcs __b5
  // [173] phi from uctoa::@7 to uctoa::@4 [phi:uctoa::@7->uctoa::@4]
  // [173] phi uctoa::buffer#14 = uctoa::buffer#11 [phi:uctoa::@7->uctoa::@4#0] -- register_copy 
  // [173] phi uctoa::started#4 = uctoa::started#2 [phi:uctoa::@7->uctoa::@4#1] -- register_copy 
  // [173] phi uctoa::value#6 = uctoa::value#2 [phi:uctoa::@7->uctoa::@4#2] -- register_copy 
  // uctoa::@4
__b4:
  // [174] uctoa::digit#1 = ++ uctoa::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [164] phi from uctoa::@4 to uctoa::@1 [phi:uctoa::@4->uctoa::@1]
  // [164] phi uctoa::buffer#11 = uctoa::buffer#14 [phi:uctoa::@4->uctoa::@1#0] -- register_copy 
  // [164] phi uctoa::started#2 = uctoa::started#4 [phi:uctoa::@4->uctoa::@1#1] -- register_copy 
  // [164] phi uctoa::value#2 = uctoa::value#6 [phi:uctoa::@4->uctoa::@1#2] -- register_copy 
  // [164] phi uctoa::digit#2 = uctoa::digit#1 [phi:uctoa::@4->uctoa::@1#3] -- register_copy 
  jmp __b1
  // uctoa::@5
__b5:
  // [175] uctoa_append::buffer#0 = uctoa::buffer#11
  // [176] uctoa_append::value#0 = uctoa::value#2 -- vbum1=vbuyy 
  sty uctoa_append.value
  // [177] uctoa_append::sub#0 = uctoa::digit_value#0
  // [178] call uctoa_append
  // [182] phi from uctoa::@5 to uctoa_append [phi:uctoa::@5->uctoa_append]
  jsr uctoa_append
  // [179] uctoa_append::return#0 = uctoa_append::value#2 -- vbuyy=vbum1 
  ldy uctoa_append.value
  // uctoa::@6
  // [180] uctoa::value#0 = uctoa_append::return#0
  // [181] uctoa::buffer#4 = ++ uctoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [173] phi from uctoa::@6 to uctoa::@4 [phi:uctoa::@6->uctoa::@4]
  // [173] phi uctoa::buffer#14 = uctoa::buffer#4 [phi:uctoa::@6->uctoa::@4#0] -- register_copy 
  // [173] phi uctoa::started#4 = 1 [phi:uctoa::@6->uctoa::@4#1] -- vbum1=vbuc1 
  lda #1
  sta started
  // [173] phi uctoa::value#6 = uctoa::value#0 [phi:uctoa::@6->uctoa::@4#2] -- register_copy 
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
// __register(Y) char uctoa_append(__zp($17) char *buffer, __mem() char value, __mem() char sub)
uctoa_append: {

    // constants

    // variables

  .label buffer = $21
    // [183] phi from uctoa_append to uctoa_append::@1 [phi:uctoa_append->uctoa_append::@1]
  // [183] phi uctoa_append::digit#2 = 0 [phi:uctoa_append->uctoa_append::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [183] phi uctoa_append::value#2 = uctoa_append::value#0 [phi:uctoa_append->uctoa_append::@1#1] -- register_copy 
  // uctoa_append::@1
__b1:
  // [184] if(uctoa_append::value#2>=uctoa_append::sub#0) goto uctoa_append::@2 -- vbum1_ge_vbum2_then_la1 
  lda value
  cmp sub
  bcs __b2
  // uctoa_append::@3
  // [185] *uctoa_append::buffer#0 = DIGITS[uctoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // uctoa_append::@return
  // [186] return 
  rts
  // uctoa_append::@2
__b2:
  // [187] uctoa_append::digit#1 = ++ uctoa_append::digit#2 -- vbuyy=_inc_vbuyy 
  iny
  // [188] uctoa_append::value#1 = uctoa_append::value#2 - uctoa_append::sub#0 -- vbum1=vbum1_minus_vbum2 
  lda value
  sec
  sbc sub
  sta value
  // [183] phi from uctoa_append::@2 to uctoa_append::@1 [phi:uctoa_append::@2->uctoa_append::@1]
  // [183] phi uctoa_append::digit#2 = uctoa_append::digit#1 [phi:uctoa_append::@2->uctoa_append::@1#0] -- register_copy 
  // [183] phi uctoa_append::value#2 = uctoa_append::value#1 [phi:uctoa_append::@2->uctoa_append::@1#1] -- register_copy 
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
// __mem() unsigned int utoa_append(__zp($17) char *buffer, __mem() unsigned int value, __mem() unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label buffer = $21
    // [150] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [150] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [150] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [151] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwum1_ge_vwum2_then_la1 
  lda sub+1
  cmp value+1
  bne !+
  lda sub
  cmp value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [152] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [153] return 
  rts
  // utoa_append::@2
__b2:
  // [154] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbuyy=_inc_vbuyy 
  iny
  // [155] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwum1=vwum1_minus_vwum2 
  lda value
  sec
  sbc sub
  sta value
  lda value+1
  sbc sub+1
  sta value+1
  // [150] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [150] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [150] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
  jmp __b1
.segment Data
  .label value = utoa.value
.segment Data
  .label sub = utoa.digit_value
.segment Data
  .label return = utoa.value
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(void (*putc)(char), __zp($17) const char *s)
printf_str: {

    // constants

    // variables

  .label s = $21
    // [39] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [39] phi printf_str::s#11 = printf_str::s#12 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [40] printf_str::c#1 = *printf_str::s#11 -- vbuxx=_deref_pbuz1 
  ldy #0
  lda (s),y
  tax
  // [41] printf_str::s#0 = ++ printf_str::s#11 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [42] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b2
  // printf_str::@return
  // [43] return 
  rts
  // printf_str::@2
__b2:
  // [44] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuxx 
  txa
  pha
  // [45] callexecute cputc  -- call_stack_near 
  jsr conio_lib.cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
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
  // [48] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // void printf_uint(void (*putc)(char), unsigned int uvalue, struct printf_format_number format) {
  // Handle any sign
  lda #0
  sta printf_buffer
  // [49] utoa::value#1 = printf_uint::uvalue#3 -- vwum1=vwum2 
  lda uvalue
  sta utoa.value
  lda uvalue+1
  sta utoa.value+1
  // [50] call utoa
// Format number into buffer
  // [72] phi from printf_uint::@1 to utoa [phi:printf_uint::@1->utoa]
  jsr utoa
  // printf_uint::@2
  // [51] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [52] call printf_number_buffer
// Print using format
  // [93] phi from printf_uint::@2 to printf_number_buffer [phi:printf_uint::@2->printf_number_buffer]
  jsr printf_number_buffer
  // printf_uint::@return
  // [53] return 
  rts
.segment Data
  uvalue: .word 0
}

    // code segment
.segment Code
  // printf_uchar
// Print an unsigned char using a specific format
// void printf_uchar(void (*putc)(char), __register(Y) char uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_uchar: {

    // constants

    // variables

    // printf_uchar::@1
  // [157] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [158] uctoa::value#1 = printf_uchar::uvalue#2
  // [159] call uctoa
// Format number into buffer
  // [163] phi from printf_uchar::@1 to uctoa [phi:printf_uchar::@1->uctoa]
  jsr uctoa
  // printf_uchar::@2
  // [160] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [161] call printf_number_buffer
// Print using format
  // [93] phi from printf_uchar::@2 to printf_number_buffer [phi:printf_uchar::@2->printf_number_buffer]
  jsr printf_number_buffer
  // printf_uchar::@return
  // [162] return 
  rts
}

    // code segment
.segment Code
  // printf_number_buffer
// Print the contents of the number buffer using a specific format.
// This handles minimum length, zero-filling, and left/right justification from the format
// void printf_number_buffer(void (*putc)(char), __mem() struct printf_buffer_number buffer, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_number_buffer: {

    // constants

    // variables

    // printf_number_buffer::@1
  // [94] if(0==*((char *)&printf_number_buffer::buffer)) goto printf_number_buffer::@2 -- 0_eq__deref_pbuc1_then_la1 
  lda buffer
  beq __b2
  // printf_number_buffer::@3
  // [95] stackpush(char) = *((char *)&printf_number_buffer::buffer) -- _stackpushbyte_=_deref_pbuc1 
  pha
  // [96] callexecute cputc  -- call_stack_near 
  jsr conio_lib.cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [98] phi from printf_number_buffer::@1 printf_number_buffer::@3 to printf_number_buffer::@2 [phi:printf_number_buffer::@1/printf_number_buffer::@3->printf_number_buffer::@2]
  // printf_number_buffer::@2
__b2:
  // [99] call printf_str
  // [38] phi from printf_number_buffer::@2 to printf_str [phi:printf_number_buffer::@2->printf_str]
  // [38] phi printf_str::s#12 = (char *)&printf_number_buffer::buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:printf_number_buffer::@2->printf_str#0] -- pbuz1=pbuc1 
  lda #<buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_str.s
  lda #>buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_str.s+1
  jsr printf_str
  // printf_number_buffer::@return
  // [100] return 
  rts
.segment Data
  buffer: .fill SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER, 0
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [19] callexecute clrscr  -- call_stack_near 
  jsr conio_lib.clrscr
  // [20] call printf_str
  // [38] phi from main to printf_str [phi:main->printf_str]
  // [38] phi printf_str::s#12 = main::s [phi:main->printf_str#0] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // [21] phi from main to main::@2 [phi:main->main::@2]
  // main::@2
  // [22] call printf_str
  // [38] phi from main::@2 to printf_str [phi:main::@2->printf_str]
  // [38] phi printf_str::s#12 = main::s1 [phi:main::@2->printf_str#0] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [23] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [24] call printf_uint
  // [47] phi from main::@3 to printf_uint [phi:main::@3->printf_uint]
  // [47] phi printf_uint::uvalue#3 = 8 [phi:main::@3->printf_uint#0] -- vwum1=vbuc1 
  lda #<8
  sta printf_uint.uvalue
  lda #>8
  sta printf_uint.uvalue+1
  jsr printf_uint
  // [25] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [26] call queens
  // [54] phi from main::@4 to queens [phi:main::@4->queens]
  jsr queens
  // [27] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [28] call printf_str
  // [38] phi from main::@5 to printf_str [phi:main::@5->printf_str]
  // [38] phi printf_str::s#12 = main::s2 [phi:main::@5->printf_str#0] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // main::@6
  // [29] printf_uint::uvalue#1 = count#10
  // [30] call printf_uint
  // [47] phi from main::@6 to printf_uint [phi:main::@6->printf_uint]
  // [47] phi printf_uint::uvalue#3 = printf_uint::uvalue#1 [phi:main::@6->printf_uint#0] -- register_copy 
  jsr printf_uint
  // [31] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [32] call printf_str
  // [38] phi from main::@7 to printf_str [phi:main::@7->printf_str]
  // [38] phi printf_str::s#12 = s3 [phi:main::@7->printf_str#0] -- pbuz1=pbuc1 
  lda #<s3
  sta.z printf_str.s
  lda #>s3
  sta.z printf_str.s+1
  jsr printf_str
  // main::@1
__b1:
  // sideeffect stackpushpadding(1) -- _stackpushpadding_1 
  pha
  // [34] callexecute kbhit  -- call_stack_near 
  jsr conio_lib.kbhit
  // [35] main::$5 = stackpull(char) -- vbuaa=_stackpullbyte_ 
  pla
  // [36] if(0==main::$5) goto main::@1 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b1
  // main::@return
  // [37] return 
  rts
.segment Data
  s: .text " - n queens problem using backtracking -"
  .byte 0
.segment Data
  s1: .text @"\nnumber of queens:"
  .byte 0
.segment Data
  s2: .text @"\n\nsolutions: "
  .byte 0
}

    // code segment
.segment Code
  // queens
// Generates all valid placements of queens on a NxN board without recursion
// Works exactly like the recursive solution by generating all legal placements af a queen for a specific row taking into consideration the queens already placed on the rows below 
// and then moving on to generating all legal placements on the rows above.
// In practice this works like a depth first tree search where the level in the tree is the row on the board and each branch in the tree is the legal placement of a queen on that row. 
// The solution uses the board itself as a "cursor" moving through all possibilities
// When all columns on a row is exhausted move back down to the lower level and move forward one position until we are done with the last position on the first row
// void queens()
queens: {

    // constants

    // variables

    // [55] phi from queens to queens::@1 [phi:queens->queens::@1]
  // [55] phi count#10 = 0 [phi:queens->queens::@1#0] -- vwum1=vwuc1 
  lda #<0
  sta count
  sta count+1
  // [55] phi queens::row#10 = 1 [phi:queens->queens::@1#1] -- vbum1=vbuc1 
  lda #1
  sta row
  // [55] phi from queens::@4 queens::@7 queens::@8 queens::@9 to queens::@1 [phi:queens::@4/queens::@7/queens::@8/queens::@9->queens::@1]
  // [55] phi count#10 = count#2 [phi:queens::@4/queens::@7/queens::@8/queens::@9->queens::@1#0] -- register_copy 
  // [55] phi queens::row#10 = queens::row#10 [phi:queens::@4/queens::@7/queens::@8/queens::@9->queens::@1#1] -- register_copy 
  // queens::@1
  // queens::@2
__b2:
  // [56] board[queens::row#10] = ++ board[queens::row#10] -- pbuc1_derefidx_vbum1=_inc_pbuc1_derefidx_vbum1 
  ldx row
  inc board,x
  // [57] if(board[queens::row#10]==8+1) goto queens::@3 -- pbuc1_derefidx_vbum1_eq_vbuc2_then_la1 
  ldy row
  lda board,y
  cmp #8+1
  beq __b3
  // queens::@5
  // [58] legal::row#0 = queens::row#10
  // [59] legal::column#0 = board[queens::row#10] -- vbum1=pbuc1_derefidx_vbum2 
  lda board,y
  sta legal.column
  // [60] call legal
  // [101] phi from queens::@5 to legal [phi:queens::@5->legal]
  jsr legal
  // [61] legal::return#0 = legal::return#4
  // queens::@9
  // [62] queens::$2 = legal::return#0
  // [63] if(0==queens::$2) goto queens::@1 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b2
  // queens::@6
  // [64] if(queens::row#10==8) goto queens::@4 -- vbum1_eq_vbuc1_then_la1 
  // position is legal - move up to the next row
  lda #8
  cmp row
  beq __b4
  // queens::@7
  // [65] queens::row#1 = ++ queens::row#10 -- vbum1=_inc_vbum1 
  inc row
  jmp __b2
  // queens::@4
__b4:
  // [66] count#2 = ++ count#10 -- vwum1=_inc_vwum1 
  inc count
  bne !+
  inc count+1
!:
  // [67] call print
  jsr print
  jmp __b2
  // queens::@3
__b3:
  // [68] board[queens::row#10] = 0 -- pbuc1_derefidx_vbum1=vbuc2 
  // We moved past the end of the row - reset position and go down to the lower row
  lda #0
  ldy row
  sta board,y
  // [69] if(queens::row#10==1) goto queens::@return -- vbum1_eq_vbuc1_then_la1 
  lda #1
  cmp row
  beq __breturn
  // queens::@8
  // [70] queens::row#2 = -- queens::row#10 -- vbum1=_dec_vbum1 
  dec row
  jmp __b2
  // queens::@return
__breturn:
  // [71] return 
  rts
.segment Data
  // The current row where the queen is moving
  row: .byte 0
}

    // code segment
.segment Code
  // legal
// Checks is a placement of the queen on the board is legal.
// Checks the passed (row, column) against all queens placed on the board on lower rows.
// If no conflict for desired position returns 1 otherwise returns 0
// __register(A) char legal(__mem() char row, __mem() char column)
legal: {

    // constants

    // variables

    // [102] phi from legal to legal::@1 [phi:legal->legal::@1]
  // [102] phi legal::i#10 = 1 [phi:legal->legal::@1#0] -- vbuyy=vbuc1 
  ldy #1
  // legal::@1
__b1:
  // [103] legal::$0 = legal::row#0 - 1 -- vbuxx=vbum1_minus_1 
  ldx row
  dex
  // [104] if(legal::i#10<=legal::$0) goto legal::@2 -- vbuyy_le_vbuxx_then_la1 
  sty.z $ff
  cpx.z $ff
  bcs __b2
  // [105] phi from legal::@1 to legal::@return [phi:legal::@1->legal::@return]
  // [105] phi legal::return#4 = 1 [phi:legal::@1->legal::@return#0] -- vbuaa=vbuc1 
  lda #1
  rts
  // [105] phi from legal::@2 legal::@5 to legal::@return [phi:legal::@2/legal::@5->legal::@return]
__b4:
  // [105] phi legal::return#4 = 0 [phi:legal::@2/legal::@5->legal::@return#0] -- vbuaa=vbuc1 
  lda #0
  // legal::@return
  // [106] return 
  rts
  // legal::@2
__b2:
  // [107] if(board[legal::i#10]==legal::column#0) goto legal::@return -- pbuc1_derefidx_vbuyy_eq_vbum1_then_la1 
  lda board,y
  cmp column
  beq __b4
  // legal::@4
  // [108] legal::diff1_a#0 = board[legal::i#10] -- vbuaa=pbuc1_derefidx_vbuyy 
  lda board,y
  // legal::diff1
  // [109] if(legal::diff1_a#0<legal::column#0) goto legal::diff1_@1 -- vbuaa_lt_vbum1_then_la1 
  cmp column
  bcc diff1___b1
  // legal::diff1_@3
  // [110] legal::diff1_return#1 = legal::diff1_a#0 - legal::column#0 -- vbum1=vbuaa_minus_vbum2 
  sec
  sbc column
  sta diff1_return
  // [111] phi from legal::diff1_@1 legal::diff1_@3 to legal::diff1_@return [phi:legal::diff1_@1/legal::diff1_@3->legal::diff1_@return]
  // [111] phi legal::diff1_return#2 = legal::diff1_return#0 [phi:legal::diff1_@1/legal::diff1_@3->legal::diff1_@return#0] -- register_copy 
  // legal::diff1_@return
  // legal::diff2
diff2:
  // [112] if(legal::i#10<legal::row#0) goto legal::diff2_@1 -- vbuyy_lt_vbum1_then_la1 
  cpy row
  bcc diff2___b1
  // legal::diff2_@3
  // [113] legal::diff2_return#1 = legal::i#10 - legal::row#0 -- vbuaa=vbuyy_minus_vbum1 
  tya
  sec
  sbc row
  // [114] phi from legal::diff2_@1 legal::diff2_@3 to legal::diff2_@return [phi:legal::diff2_@1/legal::diff2_@3->legal::diff2_@return]
  // [114] phi legal::diff2_return#2 = legal::diff2_return#0 [phi:legal::diff2_@1/legal::diff2_@3->legal::diff2_@return#0] -- register_copy 
  // legal::diff2_@return
  // legal::@5
__b5:
  // [115] if(legal::diff1_return#2!=legal::diff2_return#2) goto legal::@3 -- vbum1_neq_vbuaa_then_la1 
  cmp diff1_return
  bne __b3
  jmp __b4
  // legal::@3
__b3:
  // [116] legal::i#1 = ++ legal::i#10 -- vbuyy=_inc_vbuyy 
  iny
  // [102] phi from legal::@3 to legal::@1 [phi:legal::@3->legal::@1]
  // [102] phi legal::i#10 = legal::i#1 [phi:legal::@3->legal::@1#0] -- register_copy 
  jmp __b1
  // legal::diff2_@1
diff2___b1:
  // [117] legal::diff2_return#0 = legal::row#0 - legal::i#10 -- vbuaa=vbum1_minus_vbuyy 
  tya
  eor #$ff
  sec
  adc row
  jmp __b5
  // legal::diff1_@1
diff1___b1:
  // [118] legal::diff1_return#0 = legal::column#0 - legal::diff1_a#0 -- vbum1=vbum2_minus_vbuaa 
  eor #$ff
  sec
  adc column
  sta diff1_return
  jmp diff2
.segment Data
  .label row = queens.row
.segment Data
  column: .byte 0
.segment Data
  diff1_return: .byte 0
}

    // code segment
.segment Code
  // print
// Print the board with a legal placement.
// void print()
print: {

    // constants

    // variables

    // [119] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [120] stackpush(char) = 5 -- _stackpushbyte_=vbuc1 
  lda #5
  pha
  // [121] callexecute gotoxy  -- call_stack_near 
  jsr conio_lib.gotoxy
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [123] call printf_str
  // [38] phi from print to printf_str [phi:print->printf_str]
  // [38] phi printf_str::s#12 = print::s [phi:print->printf_str#0] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // print::@11
  // [124] printf_uint::uvalue#2 = count#2
  // [125] call printf_uint
  // [47] phi from print::@11 to printf_uint [phi:print::@11->printf_uint]
  // [47] phi printf_uint::uvalue#3 = printf_uint::uvalue#2 [phi:print::@11->printf_uint#0] -- register_copy 
  jsr printf_uint
  // [126] phi from print::@11 to print::@12 [phi:print::@11->print::@12]
  // print::@12
  // [127] call printf_str
  // [38] phi from print::@12 to printf_str [phi:print::@12->printf_str]
  // [38] phi printf_str::s#12 = print::s1 [phi:print::@12->printf_str#0] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [128] phi from print::@12 to print::@1 [phi:print::@12->print::@1]
  // [128] phi print::i#2 = 1 [phi:print::@12->print::@1#0] -- vbum1=vbuc1 
  lda #1
  sta i
  // print::@1
__b1:
  // [129] if(print::i#2<8+1) goto print::@2 -- vbum1_lt_vbuc1_then_la1 
  lda i
  cmp #8+1
  bcc __b2
  // [130] phi from print::@1 to print::@3 [phi:print::@1->print::@3]
  // [130] phi print::i1#2 = 1 [phi:print::@1->print::@3#0] -- vbum1=vbuc1 
  lda #1
  sta i1
  // print::@3
__b3:
  // [131] if(print::i1#2<8+1) goto print::@4 -- vbum1_lt_vbuc1_then_la1 
  lda i1
  cmp #8+1
  bcc __b4
  // print::@return
  // [132] return 
  rts
  // [133] phi from print::@3 to print::@4 [phi:print::@3->print::@4]
  // print::@4
__b4:
  // [134] call printf_str
  // [38] phi from print::@4 to printf_str [phi:print::@4->printf_str]
  // [38] phi printf_str::s#12 = s3 [phi:print::@4->printf_str#0] -- pbuz1=pbuc1 
  lda #<@s3
  sta.z printf_str.s
  lda #>@s3
  sta.z printf_str.s+1
  jsr printf_str
  // print::@14
  // [135] printf_uchar::uvalue#1 = print::i1#2 -- vbuyy=vbum1 
  ldy i1
  // [136] call printf_uchar
  // [156] phi from print::@14 to printf_uchar [phi:print::@14->printf_uchar]
  // [156] phi printf_uchar::uvalue#2 = printf_uchar::uvalue#1 [phi:print::@14->printf_uchar#0] -- register_copy 
  jsr printf_uchar
  // [137] phi from print::@14 to print::@5 [phi:print::@14->print::@5]
  // [137] phi print::j#2 = 1 [phi:print::@14->print::@5#0] -- vbum1=vbuc1 
  lda #1
  sta j
  // print::@5
__b5:
  // [138] if(print::j#2<8+1) goto print::@6 -- vbum1_lt_vbuc1_then_la1 
  lda j
  cmp #8+1
  bcc __b6
  // print::@7
  // [139] print::i1#1 = ++ print::i1#2 -- vbum1=_inc_vbum1 
  inc i1
  // [130] phi from print::@7 to print::@3 [phi:print::@7->print::@3]
  // [130] phi print::i1#2 = print::i1#1 [phi:print::@7->print::@3#0] -- register_copy 
  jmp __b3
  // print::@6
__b6:
  // [140] if(board[print::i1#2]==print::j#2) goto print::@8 -- pbuc1_derefidx_vbum1_eq_vbum2_then_la1 
  ldy i1
  lda board,y
  cmp j
  beq __b8
  // [141] phi from print::@6 to print::@10 [phi:print::@6->print::@10]
  // print::@10
  // [142] call printf_str
  // [38] phi from print::@10 to printf_str [phi:print::@10->printf_str]
  // [38] phi printf_str::s#12 = print::s4 [phi:print::@10->printf_str#0] -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_str.s
  lda #>s4
  sta.z printf_str.s+1
  jsr printf_str
  // print::@9
__b9:
  // [143] print::j#1 = ++ print::j#2 -- vbum1=_inc_vbum1 
  inc j
  // [137] phi from print::@9 to print::@5 [phi:print::@9->print::@5]
  // [137] phi print::j#2 = print::j#1 [phi:print::@9->print::@5#0] -- register_copy 
  jmp __b5
  // [144] phi from print::@6 to print::@8 [phi:print::@6->print::@8]
  // print::@8
__b8:
  // [145] call printf_str
  // [38] phi from print::@8 to printf_str [phi:print::@8->printf_str]
  // [38] phi printf_str::s#12 = print::s3 [phi:print::@8->printf_str#0] -- pbuz1=pbuc1 
  lda #<s3
  sta.z printf_str.s
  lda #>s3
  sta.z printf_str.s+1
  jsr printf_str
  jmp __b9
  // print::@2
__b2:
  // [146] printf_uchar::uvalue#0 = print::i#2 -- vbuyy=vbum1 
  ldy i
  // [147] call printf_uchar
  // [156] phi from print::@2 to printf_uchar [phi:print::@2->printf_uchar]
  // [156] phi printf_uchar::uvalue#2 = printf_uchar::uvalue#0 [phi:print::@2->printf_uchar#0] -- register_copy 
  jsr printf_uchar
  // print::@13
  // [148] print::i#1 = ++ print::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [128] phi from print::@13 to print::@1 [phi:print::@13->print::@1]
  // [128] phi print::i#2 = print::i#1 [phi:print::@13->print::@1#0] -- register_copy 
  jmp __b1
.segment Data
  s: .text @"\n#"
  .byte 0
.segment Data
  s1: .text @":\n "
  .byte 0
.segment Data
  s3: .text "Q"
  .byte 0
.segment Data
  s4: .text "-"
  .byte 0
.segment Data
  i: .byte 0
.segment Data
  i1: .byte 0
.segment Data
  j: .byte 0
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
  // [16] phi from __start::@1 to __conio_lib_start [phi:__start::@1->__conio_lib_start]
  jsr conio_lib.__conio_lib_start
  // [4] phi from __start::@1 to __start::@2 [phi:__start::@1->__start::@2]
  // __start::@2
  // [5] call main
  // [18] phi from __start::@2 to main [phi:__start::@2->main]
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
  RADIX_HEXADECIMAL_VALUES_CHAR: .byte $10
.segment Data
  // Values of decimal digits
  RADIX_DECIMAL_VALUES: .word $2710, $3e8, $64, $a
.segment Data
  // The board. board[i] holds the column position of the queen on row i. 
  board: .fill $50, 0
.segment Data
  s3: .text @"\n"
  .byte 0
.segment Data
  // Buffer used for stringified number being printed
  printf_buffer: .fill SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER, 0
.segment Data
  // The number of found solutions
  .label count = printf_uint.uvalue

.namespace conio_lib {
    // File Comments
// Create a library of imporant conio functions.
// Export to conio_var.asm
  // Global constants and variables

    // constants
  .label LIGHT_BLUE = $e
  .label STACK_BASE = $103
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400

    // variables

  .label conio_line_color = $17
  .label conio_line_text = $19
    // code segment
.segment Code
  // clrscr
// clears the screen and moves the cursor to the upper left-hand corner of the screen.
// void conio_lib.clrscr()
clrscr: {

    // constants

    // variables

  .label line_cols = $1b
  .label line_text = $23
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

  .label gotoxy__5 = $1b
  .label gotoxy__6 = $1d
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
  // kbhit
// Return true if there's a key waiting, return false if not
// __register(A) char conio_lib.kbhit()
kbhit: {

    // constants
  .const OFFSET_STACK_RETURN_0 = 0
  // CIA#1 Port A: keyboard matrix columns and joystick #2
  .label CIA1_PORT_A = $dc00
  // CIA#1 Port B: keyboard matrix rows and joystick #1.
  .label CIA1_PORT_B = $dc01

    // variables

    // [29] *kbhit::CIA1_PORT_A = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta CIA1_PORT_A
  // [30] kbhit::return#0 = ~ *kbhit::CIA1_PORT_B -- vbuaa=_bnot__deref_pbuc1 
  lda CIA1_PORT_B
  eor #$ff
  // kbhit::@return
  // [31] stackidx(char,kbhit::OFFSET_STACK_RETURN_0) = kbhit::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  // [32] return 
  rts
}

    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp($17) void *destination, __zp($19) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label destination = $1f
  .label dst = $1f
  .label source = $1b
  .label src = $1b
  .label src_end = $1d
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
// void * memset(__zp($17) void *str, __register(X) char c, unsigned int num)
memset: {

    // constants

    // variables

  .label dst = $1f
  .label end = $1d
  .label str = $1f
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
  // [8] callexecute conio_c64_init  -- call_stack_near 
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
