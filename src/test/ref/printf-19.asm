  // Commodore 64 PRG executable file
.file [name="printf-19.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests sprintf function call rewriting
// Test simple formats
  // Global constants and variables

    // constants
  .label BINARY = 2
  .label OCTAL = 8
  .label DECIMAL = $a
  .label HEXADECIMAL = $10
  .label OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS = 1
  .label STACK_BASE = $103
  .label SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER = $c

    // variables

  .label __snprintf_buffer = 2
  .label screen = 4
    // code segment
.segment Code
  // strlen
// Computes the length of the string str up to but not including the terminating null character.
// __zp(8) unsigned int strlen(__zp($10) char *str)
strlen: {

    // constants

    // variables

  .label str = 8
  .label len = 6
  .label return = 6
    // [208] phi from strlen to strlen::@1 [phi:strlen->strlen::@1]
  // [208] phi strlen::len#2 = 0 [phi:strlen->strlen::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z len
  sta.z len+1
  // [208] phi strlen::str#3 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:strlen->strlen::@1#1] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str+1
  // strlen::@1
__b1:
  // [209] if(0!=*strlen::str#3) goto strlen::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // strlen::@return
  // [210] return 
  rts
  // strlen::@2
__b2:
  // [211] strlen::len#1 = ++ strlen::len#2 -- vwuz1=_inc_vwuz1 
  inc.z len
  bne !+
  inc.z len+1
!:
  // [212] strlen::str#0 = ++ strlen::str#3 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [208] phi from strlen::@2 to strlen::@1 [phi:strlen::@2->strlen::@1]
  // [208] phi strlen::len#2 = strlen::len#1 [phi:strlen::@2->strlen::@1#0] -- register_copy 
  // [208] phi strlen::str#3 = strlen::str#0 [phi:strlen::@2->strlen::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // toupper
// Convert lowercase alphabet to uppercase
// Returns uppercase equivalent to c, if such value exists, else c remains unchanged
// __register(A) char toupper(__register(A) char ch)
toupper: {

    // constants

    // variables

    // [238] if(toupper::ch#0<'a') goto toupper::@return -- vbuaa_lt_vbuc1_then_la1 
  cmp #'a'
  bcc __breturn
  // toupper::@2
  // [239] if(toupper::ch#0<='z') goto toupper::@1 -- vbuaa_le_vbuc1_then_la1 
  cmp #'z'
  bcc __b1
  beq __b1
  // [241] phi from toupper toupper::@1 toupper::@2 to toupper::@return [phi:toupper/toupper::@1/toupper::@2->toupper::@return]
  // [241] phi toupper::return#2 = toupper::ch#0 [phi:toupper/toupper::@1/toupper::@2->toupper::@return#0] -- register_copy 
  rts
  // toupper::@1
__b1:
  // [240] toupper::return#0 = toupper::ch#0 + 'A'-'a' -- vbuaa=vbuaa_plus_vbuc1 
  clc
  adc #'A'-'a'
  // toupper::@return
__breturn:
  // [242] return 
  rts
}

    // code segment
.segment Code
  // strupr
// Converts a string to uppercase.
// char * strupr(char *str)
strupr: {

    // constants
  .label str = printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS

    // variables

  .label src = $f
    // [222] phi from strupr to strupr::@1 [phi:strupr->strupr::@1]
  // [222] phi strupr::src#2 = strupr::str#0 [phi:strupr->strupr::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z src
  lda #>str
  sta.z src+1
  // strupr::@1
__b1:
  // [223] if(0!=*strupr::src#2) goto strupr::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (src),y
  cmp #0
  bne __b2
  // strupr::@return
  // [224] return 
  rts
  // strupr::@2
__b2:
  // [225] toupper::ch#0 = *strupr::src#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (src),y
  // [226] call toupper
  jsr toupper
  // [227] toupper::return#3 = toupper::return#2
  // strupr::@3
  // [228] strupr::$0 = toupper::return#3
  // [229] *strupr::src#2 = strupr::$0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (src),y
  // [230] strupr::src#1 = ++ strupr::src#2 -- pbuz1=_inc_pbuz1 
  inc.z src
  bne !+
  inc.z src+1
!:
  // [222] phi from strupr::@3 to strupr::@1 [phi:strupr::@3->strupr::@1]
  // [222] phi strupr::src#2 = strupr::src#1 [phi:strupr::@3->strupr::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // utoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void utoa(__zp(2) unsigned int value, __zp($10) char *buffer, __register(X) char radix)
utoa: {

    // constants

    // variables

  .label digit_values = $f
  .label digit_value = 6
  .label buffer = 8
  .label value = $a
  .label max_digits = $19
  .label digit = $1a
    // [108] if(utoa::radix#2==DECIMAL) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #DECIMAL
  beq __b2
  // utoa::@2
  // [109] if(utoa::radix#2==HEXADECIMAL) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #HEXADECIMAL
  beq __b3
  // utoa::@3
  // [110] if(utoa::radix#2==OCTAL) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #OCTAL
  beq __b4
  // utoa::@4
  // [111] if(utoa::radix#2==BINARY) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #BINARY
  beq __b5
  // utoa::@5
  // [112] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS) = 'e' -- _deref_pbuc1=vbuc2 
  // Unknown radix
  lda #'e'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  // [113] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1) = 'r' -- _deref_pbuc1=vbuc2 
  lda #'r'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1
  // [114] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2) = 'r' -- _deref_pbuc1=vbuc2 
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2
  // [115] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3
  // utoa::@return
  // [116] return 
  rts
  // [117] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
__b2:
  // [117] phi utoa::digit_values#8 = RADIX_DECIMAL_VALUES [phi:utoa->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_DECIMAL_VALUES
  sta.z digit_values
  lda #>RADIX_DECIMAL_VALUES
  sta.z digit_values+1
  // [117] phi utoa::max_digits#7 = 5 [phi:utoa->utoa::@1#1] -- vbuz1=vbuc1 
  lda #5
  sta.z max_digits
  jmp __b1
  // [117] phi from utoa::@2 to utoa::@1 [phi:utoa::@2->utoa::@1]
__b3:
  // [117] phi utoa::digit_values#8 = RADIX_HEXADECIMAL_VALUES [phi:utoa::@2->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_HEXADECIMAL_VALUES
  sta.z digit_values
  lda #>RADIX_HEXADECIMAL_VALUES
  sta.z digit_values+1
  // [117] phi utoa::max_digits#7 = 4 [phi:utoa::@2->utoa::@1#1] -- vbuz1=vbuc1 
  lda #4
  sta.z max_digits
  jmp __b1
  // [117] phi from utoa::@3 to utoa::@1 [phi:utoa::@3->utoa::@1]
__b4:
  // [117] phi utoa::digit_values#8 = RADIX_OCTAL_VALUES [phi:utoa::@3->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_OCTAL_VALUES
  sta.z digit_values
  lda #>RADIX_OCTAL_VALUES
  sta.z digit_values+1
  // [117] phi utoa::max_digits#7 = 6 [phi:utoa::@3->utoa::@1#1] -- vbuz1=vbuc1 
  lda #6
  sta.z max_digits
  jmp __b1
  // [117] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
__b5:
  // [117] phi utoa::digit_values#8 = RADIX_BINARY_VALUES [phi:utoa::@4->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_BINARY_VALUES
  sta.z digit_values
  lda #>RADIX_BINARY_VALUES
  sta.z digit_values+1
  // [117] phi utoa::max_digits#7 = $10 [phi:utoa::@4->utoa::@1#1] -- vbuz1=vbuc1 
  lda #$10
  sta.z max_digits
  // utoa::@1
__b1:
  // [118] phi from utoa::@1 to utoa::@6 [phi:utoa::@1->utoa::@6]
  // [118] phi utoa::buffer#10 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:utoa::@1->utoa::@6#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [118] phi utoa::started#2 = 0 [phi:utoa::@1->utoa::@6#1] -- vbuxx=vbuc1 
  ldx #0
  // [118] phi utoa::value#3 = utoa::value#10 [phi:utoa::@1->utoa::@6#2] -- register_copy 
  // [118] phi utoa::digit#2 = 0 [phi:utoa::@1->utoa::@6#3] -- vbuz1=vbuc1 
  txa
  sta.z digit
  // utoa::@6
__b6:
  // [119] utoa::$4 = utoa::max_digits#7 - 1 -- vbuaa=vbuz1_minus_1 
  lda.z max_digits
  sec
  sbc #1
  // [120] if(utoa::digit#2<utoa::$4) goto utoa::@7 -- vbuz1_lt_vbuaa_then_la1 
  cmp.z digit
  beq !+
  bcs __b7
!:
  // utoa::@8
  // [121] utoa::$11 = (char)utoa::value#3 -- vbuxx=_byte_vwuz1 
  ldx.z value
  // [122] *utoa::buffer#10 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [123] utoa::buffer#3 = ++ utoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [124] *utoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  rts
  // utoa::@7
__b7:
  // [125] utoa::$10 = utoa::digit#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z digit
  asl
  // [126] utoa::digit_value#0 = utoa::digit_values#8[utoa::$10] -- vwuz1=pwuz2_derefidx_vbuaa 
  tay
  lda (digit_values),y
  sta.z digit_value
  iny
  lda (digit_values),y
  sta.z digit_value+1
  // [127] if(0!=utoa::started#2) goto utoa::@10 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b10
  // utoa::@12
  // [128] if(utoa::value#3>=utoa::digit_value#0) goto utoa::@10 -- vwuz1_ge_vwuz2_then_la1 
  cmp.z value+1
  bne !+
  lda.z digit_value
  cmp.z value
  beq __b10
!:
  bcc __b10
  // [129] phi from utoa::@12 to utoa::@9 [phi:utoa::@12->utoa::@9]
  // [129] phi utoa::buffer#15 = utoa::buffer#10 [phi:utoa::@12->utoa::@9#0] -- register_copy 
  // [129] phi utoa::started#4 = utoa::started#2 [phi:utoa::@12->utoa::@9#1] -- register_copy 
  // [129] phi utoa::value#7 = utoa::value#3 [phi:utoa::@12->utoa::@9#2] -- register_copy 
  // utoa::@9
__b9:
  // [130] utoa::digit#1 = ++ utoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [118] phi from utoa::@9 to utoa::@6 [phi:utoa::@9->utoa::@6]
  // [118] phi utoa::buffer#10 = utoa::buffer#15 [phi:utoa::@9->utoa::@6#0] -- register_copy 
  // [118] phi utoa::started#2 = utoa::started#4 [phi:utoa::@9->utoa::@6#1] -- register_copy 
  // [118] phi utoa::value#3 = utoa::value#7 [phi:utoa::@9->utoa::@6#2] -- register_copy 
  // [118] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@9->utoa::@6#3] -- register_copy 
  jmp __b6
  // utoa::@10
__b10:
  // [131] utoa_append::buffer#0 = utoa::buffer#10
  // [132] utoa_append::value#0 = utoa::value#3
  // [133] utoa_append::sub#0 = utoa::digit_value#0
  // [134] call utoa_append
  // [200] phi from utoa::@10 to utoa_append [phi:utoa::@10->utoa_append]
  jsr utoa_append
  // [135] utoa_append::return#0 = utoa_append::value#2
  // utoa::@11
  // [136] utoa::value#0 = utoa_append::return#0
  // [137] utoa::buffer#4 = ++ utoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [129] phi from utoa::@11 to utoa::@9 [phi:utoa::@11->utoa::@9]
  // [129] phi utoa::buffer#15 = utoa::buffer#4 [phi:utoa::@11->utoa::@9#0] -- register_copy 
  // [129] phi utoa::started#4 = 1 [phi:utoa::@11->utoa::@9#1] -- vbuxx=vbuc1 
  ldx #1
  // [129] phi utoa::value#7 = utoa::value#0 [phi:utoa::@11->utoa::@9#2] -- register_copy 
  jmp __b9
}

    // code segment
.segment Code
  // ultoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void ultoa(__zp(4) unsigned long value, __zp(2) char *buffer, char radix)
ultoa: {

    // constants
  .const max_digits = $a

    // variables

  .label digit_value = $11
  .label buffer = $a
  .label value = $15
  .label digit = $1d
    // [180] phi from ultoa to ultoa::@1 [phi:ultoa->ultoa::@1]
  // [180] phi ultoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:ultoa->ultoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [180] phi ultoa::started#2 = 0 [phi:ultoa->ultoa::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [180] phi ultoa::value#2 = printf_slong::uvalue#0 [phi:ultoa->ultoa::@1#2] -- vduz1=vduc1 
  lda #<printf_slong.uvalue
  sta.z value
  lda #>printf_slong.uvalue
  sta.z value+1
  lda #<printf_slong.uvalue>>$10
  sta.z value+2
  lda #>printf_slong.uvalue>>$10
  sta.z value+3
  // [180] phi ultoa::digit#2 = 0 [phi:ultoa->ultoa::@1#3] -- vbuz1=vbuc1 
  txa
  sta.z digit
  // ultoa::@1
__b1:
  // [181] if(ultoa::digit#2<ultoa::max_digits#1-1) goto ultoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #max_digits-1
  bcc __b2
  // ultoa::@3
  // [182] ultoa::$11 = (char)ultoa::value#2 -- vbuaa=_byte_vduz1 
  lda.z value
  // [183] *ultoa::buffer#11 = DIGITS[ultoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuaa 
  tay
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // [184] ultoa::buffer#3 = ++ ultoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [185] *ultoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // ultoa::@return
  // [186] return 
  rts
  // ultoa::@2
__b2:
  // [187] ultoa::$10 = ultoa::digit#2 << 2 -- vbuaa=vbuz1_rol_2 
  lda.z digit
  asl
  asl
  // [188] ultoa::digit_value#0 = RADIX_DECIMAL_VALUES_LONG[ultoa::$10] -- vduz1=pduc1_derefidx_vbuaa 
  tay
  lda RADIX_DECIMAL_VALUES_LONG,y
  sta.z digit_value
  lda RADIX_DECIMAL_VALUES_LONG+1,y
  sta.z digit_value+1
  lda RADIX_DECIMAL_VALUES_LONG+2,y
  sta.z digit_value+2
  lda RADIX_DECIMAL_VALUES_LONG+3,y
  sta.z digit_value+3
  // [189] if(0!=ultoa::started#2) goto ultoa::@5 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b5
  // ultoa::@7
  // [190] if(ultoa::value#2>=ultoa::digit_value#0) goto ultoa::@5 -- vduz1_ge_vduz2_then_la1 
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
  // [191] phi from ultoa::@7 to ultoa::@4 [phi:ultoa::@7->ultoa::@4]
  // [191] phi ultoa::buffer#14 = ultoa::buffer#11 [phi:ultoa::@7->ultoa::@4#0] -- register_copy 
  // [191] phi ultoa::started#4 = ultoa::started#2 [phi:ultoa::@7->ultoa::@4#1] -- register_copy 
  // [191] phi ultoa::value#6 = ultoa::value#2 [phi:ultoa::@7->ultoa::@4#2] -- register_copy 
  // ultoa::@4
__b4:
  // [192] ultoa::digit#1 = ++ ultoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [180] phi from ultoa::@4 to ultoa::@1 [phi:ultoa::@4->ultoa::@1]
  // [180] phi ultoa::buffer#11 = ultoa::buffer#14 [phi:ultoa::@4->ultoa::@1#0] -- register_copy 
  // [180] phi ultoa::started#2 = ultoa::started#4 [phi:ultoa::@4->ultoa::@1#1] -- register_copy 
  // [180] phi ultoa::value#2 = ultoa::value#6 [phi:ultoa::@4->ultoa::@1#2] -- register_copy 
  // [180] phi ultoa::digit#2 = ultoa::digit#1 [phi:ultoa::@4->ultoa::@1#3] -- register_copy 
  jmp __b1
  // ultoa::@5
__b5:
  // [193] ultoa_append::buffer#0 = ultoa::buffer#11
  // [194] ultoa_append::value#0 = ultoa::value#2
  // [195] ultoa_append::sub#0 = ultoa::digit_value#0
  // [196] call ultoa_append
  // [231] phi from ultoa::@5 to ultoa_append [phi:ultoa::@5->ultoa_append]
  jsr ultoa_append
  // [197] ultoa_append::return#0 = ultoa_append::value#2
  // ultoa::@6
  // [198] ultoa::value#0 = ultoa_append::return#0
  // [199] ultoa::buffer#4 = ++ ultoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [191] phi from ultoa::@6 to ultoa::@4 [phi:ultoa::@6->ultoa::@4]
  // [191] phi ultoa::buffer#14 = ultoa::buffer#4 [phi:ultoa::@6->ultoa::@4#0] -- register_copy 
  // [191] phi ultoa::started#4 = 1 [phi:ultoa::@6->ultoa::@4#1] -- vbuxx=vbuc1 
  ldx #1
  // [191] phi ultoa::value#6 = ultoa::value#0 [phi:ultoa::@6->ultoa::@4#2] -- register_copy 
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
// __zp(2) unsigned int utoa_append(__zp($10) char *buffer, __zp(2) unsigned int value, __zp(8) unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label sub = 6
  .label buffer = 8
  .label value = $a
  .label return = $a
    // [201] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [201] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [201] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [202] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwuz1_ge_vwuz2_then_la1 
  lda.z sub+1
  cmp.z value+1
  bne !+
  lda.z sub
  cmp.z value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [203] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [204] return 
  rts
  // utoa_append::@2
__b2:
  // [205] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [206] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z value
  sec
  sbc.z sub
  sta.z value
  lda.z value+1
  sbc.z sub+1
  sta.z value+1
  // [201] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [201] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [201] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
  jmp __b1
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
// __zp(4) unsigned long ultoa_append(__zp(2) char *buffer, __zp(4) unsigned long value, __zp($a) unsigned long sub)
ultoa_append: {

    // constants

    // variables

  .label sub = $11
  .label buffer = $a
  .label value = $15
  .label return = $15
    // [232] phi from ultoa_append to ultoa_append::@1 [phi:ultoa_append->ultoa_append::@1]
  // [232] phi ultoa_append::digit#2 = 0 [phi:ultoa_append->ultoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [232] phi ultoa_append::value#2 = ultoa_append::value#0 [phi:ultoa_append->ultoa_append::@1#1] -- register_copy 
  // ultoa_append::@1
__b1:
  // [233] if(ultoa_append::value#2>=ultoa_append::sub#0) goto ultoa_append::@2 -- vduz1_ge_vduz2_then_la1 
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
  // [234] *ultoa_append::buffer#0 = DIGITS[ultoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // ultoa_append::@return
  // [235] return 
  rts
  // ultoa_append::@2
__b2:
  // [236] ultoa_append::digit#1 = ++ ultoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [237] ultoa_append::value#1 = ultoa_append::value#2 - ultoa_append::sub#0 -- vduz1=vduz1_minus_vduz2 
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
  // [232] phi from ultoa_append::@2 to ultoa_append::@1 [phi:ultoa_append::@2->ultoa_append::@1]
  // [232] phi ultoa_append::digit#2 = ultoa_append::digit#1 [phi:ultoa_append::@2->ultoa_append::@1#0] -- register_copy 
  // [232] phi ultoa_append::value#2 = ultoa_append::value#1 [phi:ultoa_append::@2->ultoa_append::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(__zp(2) void (*putc)(char), __zp($e) const char *s)
printf_str: {

    // constants

    // variables

  .label putc = $a
  .label s = $f
    // [70] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [70] phi printf_str::s#11 = printf_str::s#12 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [71] printf_str::c#1 = *printf_str::s#11 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [72] printf_str::s#0 = ++ printf_str::s#11 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [73] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [74] return 
  rts
  // printf_str::@2
__b2:
  // [75] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [76] callexecute *printf_str::putc#12  -- call__deref_pprz1 
  jsr icall6
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
icall6:
  jmp (putc)
}

    // code segment
.segment Code
  // printf_padding
// Print a padding char a number of times
// void printf_padding(__zp(2) void (*putc)(char), __zp($16) char pad, __zp($13) char length)
printf_padding: {

    // constants

    // variables

  .label putc = $a
  .label pad = $c
  .label length = $d
  .label i = $e
    // [214] phi from printf_padding to printf_padding::@1 [phi:printf_padding->printf_padding::@1]
  // [214] phi printf_padding::i#2 = 0 [phi:printf_padding->printf_padding::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // printf_padding::@1
__b1:
  // [215] if(printf_padding::i#2<printf_padding::length#6) goto printf_padding::@2 -- vbuz1_lt_vbuz2_then_la1 
  lda.z i
  cmp.z length
  bcc __b2
  // printf_padding::@return
  // [216] return 
  rts
  // printf_padding::@2
__b2:
  // [217] stackpush(char) = printf_padding::pad#7 -- _stackpushbyte_=vbuz1 
  lda.z pad
  pha
  // [218] callexecute *printf_padding::putc#7  -- call__deref_pprz1 
  jsr icall8
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_padding::@3
  // [220] printf_padding::i#1 = ++ printf_padding::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [214] phi from printf_padding::@3 to printf_padding::@1 [phi:printf_padding::@3->printf_padding::@1]
  // [214] phi printf_padding::i#2 = printf_padding::i#1 [phi:printf_padding::@3->printf_padding::@1#0] -- register_copy 
  jmp __b1
icall8:
  jmp (putc)
}

    // code segment
.segment Code
  // printf_slong
// Print a signed long using a specific format
// void printf_slong(void (*putc)(char), long value, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_slong: {

    // constants
  .const value = $153158e
  .const format_min_length = 0
  .const format_justify_left = 0
  .const format_zero_padding = 0
  .const format_upper_case = 0
  .label putc = snputc
  // Format number into buffer
  .label uvalue = value

    // variables

    // [101] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [102] phi from printf_slong to printf_slong::@1 [phi:printf_slong->printf_slong::@1]
  // printf_slong::@1
  // [103] call ultoa
  // [179] phi from printf_slong::@1 to ultoa [phi:printf_slong::@1->ultoa]
  jsr ultoa
  // printf_slong::@2
  // [104] printf_number_buffer::buffer_sign#0 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [105] call printf_number_buffer
// Print using format
  // [138] phi from printf_slong::@2 to printf_number_buffer [phi:printf_slong::@2->printf_number_buffer]
  // [138] phi printf_number_buffer::format_upper_case#10 = printf_slong::format_upper_case#0 [phi:printf_slong::@2->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #format_upper_case
  sta.z printf_number_buffer.format_upper_case
  // [138] phi printf_number_buffer::putc#10 = printf_slong::putc#0 [phi:printf_slong::@2->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_number_buffer.putc
  lda #>putc
  sta.z printf_number_buffer.putc+1
  // [138] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#0 [phi:printf_slong::@2->printf_number_buffer#2] -- register_copy 
  // [138] phi printf_number_buffer::format_zero_padding#10 = printf_slong::format_zero_padding#0 [phi:printf_slong::@2->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #format_zero_padding
  sta.z printf_number_buffer.format_zero_padding
  // [138] phi printf_number_buffer::format_justify_left#10 = printf_slong::format_justify_left#0 [phi:printf_slong::@2->printf_number_buffer#4] -- vbuz1=vbuc1 
  lda #format_justify_left
  sta.z printf_number_buffer.format_justify_left
  // [138] phi printf_number_buffer::format_min_length#3 = printf_slong::format_min_length#0 [phi:printf_slong::@2->printf_number_buffer#5] -- vbuxx=vbuc1 
  ldx #format_min_length
  jsr printf_number_buffer
  // printf_slong::@return
  // [106] return 
  rts
}

    // code segment
.segment Code
  // printf_sint
// // Print a signed integer using a specific format
// void printf_sint(void (*putc)(char), int value, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_sint: {

    // constants
  .const value = 3
  .const format_min_length = 0
  .const format_justify_left = 0
  .const format_zero_padding = 0
  .const format_upper_case = 0
  // Format number into buffer
  .const uvalue = value
  .label putc = snputc

    // variables

    // [89] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [90] phi from printf_sint to printf_sint::@1 [phi:printf_sint->printf_sint::@1]
  // printf_sint::@1
  // [91] call utoa
  // [107] phi from printf_sint::@1 to utoa [phi:printf_sint::@1->utoa]
  // [107] phi utoa::value#10 = printf_sint::uvalue#0 [phi:printf_sint::@1->utoa#0] -- vwuz1=vwuc1 
  lda #<uvalue
  sta.z utoa.value
  lda #>uvalue
  sta.z utoa.value+1
  // [107] phi utoa::radix#2 = DECIMAL [phi:printf_sint::@1->utoa#1] -- vbuxx=vbuc1 
  ldx #DECIMAL
  jsr utoa
  // printf_sint::@2
  // [92] printf_number_buffer::buffer_sign#1 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [93] call printf_number_buffer
// Print using format
  // [138] phi from printf_sint::@2 to printf_number_buffer [phi:printf_sint::@2->printf_number_buffer]
  // [138] phi printf_number_buffer::format_upper_case#10 = printf_sint::format_upper_case#0 [phi:printf_sint::@2->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #format_upper_case
  sta.z printf_number_buffer.format_upper_case
  // [138] phi printf_number_buffer::putc#10 = printf_sint::putc#0 [phi:printf_sint::@2->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_number_buffer.putc
  lda #>putc
  sta.z printf_number_buffer.putc+1
  // [138] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#1 [phi:printf_sint::@2->printf_number_buffer#2] -- register_copy 
  // [138] phi printf_number_buffer::format_zero_padding#10 = printf_sint::format_zero_padding#0 [phi:printf_sint::@2->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #format_zero_padding
  sta.z printf_number_buffer.format_zero_padding
  // [138] phi printf_number_buffer::format_justify_left#10 = printf_sint::format_justify_left#0 [phi:printf_sint::@2->printf_number_buffer#4] -- vbuz1=vbuc1 
  lda #format_justify_left
  sta.z printf_number_buffer.format_justify_left
  // [138] phi printf_number_buffer::format_min_length#3 = printf_sint::format_min_length#0 [phi:printf_sint::@2->printf_number_buffer#5] -- vbuxx=vbuc1 
  ldx #format_min_length
  jsr printf_number_buffer
  // printf_sint::@return
  // [94] return 
  rts
}

    // code segment
.segment Code
  // printf_uint
// Print an unsigned int using a specific format
// void printf_uint(void (*putc)(char), unsigned int uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_uint: {

    // constants
  .const uvalue = $b
  .const format_min_length = 0
  .const format_justify_left = 0
  .const format_zero_padding = 0
  .const format_upper_case = 0
  .label putc = snputc

    // variables

    // printf_uint::@1
  // [96] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // void printf_uint(void (*putc)(char), unsigned int uvalue, struct printf_format_number format) {
  // Handle any sign
  lda #0
  sta printf_buffer
  // [97] call utoa
// Format number into buffer
  // [107] phi from printf_uint::@1 to utoa [phi:printf_uint::@1->utoa]
  // [107] phi utoa::value#10 = printf_uint::uvalue#0 [phi:printf_uint::@1->utoa#0] -- vwuz1=vwuc1 
  lda #<uvalue
  sta.z utoa.value
  lda #>uvalue
  sta.z utoa.value+1
  // [107] phi utoa::radix#2 = HEXADECIMAL [phi:printf_uint::@1->utoa#1] -- vbuxx=vbuc1 
  ldx #HEXADECIMAL
  jsr utoa
  // printf_uint::@2
  // [98] printf_number_buffer::buffer_sign#2 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [99] call printf_number_buffer
// Print using format
  // [138] phi from printf_uint::@2 to printf_number_buffer [phi:printf_uint::@2->printf_number_buffer]
  // [138] phi printf_number_buffer::format_upper_case#10 = printf_uint::format_upper_case#0 [phi:printf_uint::@2->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #format_upper_case
  sta.z printf_number_buffer.format_upper_case
  // [138] phi printf_number_buffer::putc#10 = printf_uint::putc#0 [phi:printf_uint::@2->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_number_buffer.putc
  lda #>putc
  sta.z printf_number_buffer.putc+1
  // [138] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#2 [phi:printf_uint::@2->printf_number_buffer#2] -- register_copy 
  // [138] phi printf_number_buffer::format_zero_padding#10 = printf_uint::format_zero_padding#0 [phi:printf_uint::@2->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #format_zero_padding
  sta.z printf_number_buffer.format_zero_padding
  // [138] phi printf_number_buffer::format_justify_left#10 = printf_uint::format_justify_left#0 [phi:printf_uint::@2->printf_number_buffer#4] -- vbuz1=vbuc1 
  lda #format_justify_left
  sta.z printf_number_buffer.format_justify_left
  // [138] phi printf_number_buffer::format_min_length#3 = printf_uint::format_min_length#0 [phi:printf_uint::@2->printf_number_buffer#5] -- vbuxx=vbuc1 
  ldx #format_min_length
  jsr printf_number_buffer
  // printf_uint::@return
  // [100] return 
  rts
}

    // code segment
.segment Code
  // printf_number_buffer
// Print the contents of the number buffer using a specific format.
// This handles minimum length, zero-filling, and left/right justification from the format
// void printf_number_buffer(__zp(2) void (*putc)(char), __zp($14) char buffer_sign, char *buffer_digits, __register(X) char format_min_length, __zp($1a) char format_justify_left, char format_sign_always, __zp($15) char format_zero_padding, __zp($1b) char format_upper_case, char format_radix)
printf_number_buffer: {

    // constants

    // variables

  .label putc = $a
  .label padding = $1b
  .label printf_number_buffer__19 = 6
  .label format_upper_case = $1c
  .label format_justify_left = $19
  .label format_zero_padding = $1a
  .label buffer_sign = $1d
    // [139] if(0==printf_number_buffer::format_min_length#3) goto printf_number_buffer::@1 -- 0_eq_vbuxx_then_la1 
  cpx #0
  beq __b6
  // [140] phi from printf_number_buffer to printf_number_buffer::@6 [phi:printf_number_buffer->printf_number_buffer::@6]
  // printf_number_buffer::@6
  // [141] call strlen
  // [207] phi from printf_number_buffer::@6 to strlen [phi:printf_number_buffer::@6->strlen]
  jsr strlen
  // [142] strlen::return#2 = strlen::len#2
  // printf_number_buffer::@14
  // [143] printf_number_buffer::$19 = strlen::return#2
  // [144] printf_number_buffer::len#0 = (signed char)printf_number_buffer::$19 -- vbsyy=_sbyte_vwuz1 
  // There is a minimum length - work out the padding
  ldy.z printf_number_buffer__19
  // [145] if(0==printf_number_buffer::buffer_sign#10) goto printf_number_buffer::@13 -- 0_eq_vbuz1_then_la1 
  lda.z buffer_sign
  beq __b13
  // printf_number_buffer::@7
  // [146] printf_number_buffer::len#1 = ++ printf_number_buffer::len#0 -- vbsyy=_inc_vbsyy 
  iny
  // [147] phi from printf_number_buffer::@14 printf_number_buffer::@7 to printf_number_buffer::@13 [phi:printf_number_buffer::@14/printf_number_buffer::@7->printf_number_buffer::@13]
  // [147] phi printf_number_buffer::len#2 = printf_number_buffer::len#0 [phi:printf_number_buffer::@14/printf_number_buffer::@7->printf_number_buffer::@13#0] -- register_copy 
  // printf_number_buffer::@13
__b13:
  // [148] printf_number_buffer::padding#1 = (signed char)printf_number_buffer::format_min_length#3 - printf_number_buffer::len#2 -- vbsz1=vbsxx_minus_vbsyy 
  txa
  sty.z $ff
  sec
  sbc.z $ff
  sta.z padding
  // [149] if(printf_number_buffer::padding#1>=0) goto printf_number_buffer::@21 -- vbsz1_ge_0_then_la1 
  cmp #0
  bpl __b1
  // [151] phi from printf_number_buffer printf_number_buffer::@13 to printf_number_buffer::@1 [phi:printf_number_buffer/printf_number_buffer::@13->printf_number_buffer::@1]
__b6:
  // [151] phi printf_number_buffer::padding#10 = 0 [phi:printf_number_buffer/printf_number_buffer::@13->printf_number_buffer::@1#0] -- vbsz1=vbsc1 
  lda #0
  sta.z padding
  // [150] phi from printf_number_buffer::@13 to printf_number_buffer::@21 [phi:printf_number_buffer::@13->printf_number_buffer::@21]
  // printf_number_buffer::@21
  // [151] phi from printf_number_buffer::@21 to printf_number_buffer::@1 [phi:printf_number_buffer::@21->printf_number_buffer::@1]
  // [151] phi printf_number_buffer::padding#10 = printf_number_buffer::padding#1 [phi:printf_number_buffer::@21->printf_number_buffer::@1#0] -- register_copy 
  // printf_number_buffer::@1
__b1:
  // [152] if(0!=printf_number_buffer::format_justify_left#10) goto printf_number_buffer::@2 -- 0_neq_vbuz1_then_la1 
  lda.z format_justify_left
  bne __b2
  // printf_number_buffer::@17
  // [153] if(0!=printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@2 -- 0_neq_vbuz1_then_la1 
  lda.z format_zero_padding
  bne __b2
  // printf_number_buffer::@16
  // [154] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@8 -- 0_neq_vbsz1_then_la1 
  lda.z padding
  cmp #0
  bne __b8
  jmp __b2
  // printf_number_buffer::@8
__b8:
  // [155] printf_padding::putc#0 = printf_number_buffer::putc#10
  // [156] printf_padding::length#0 = (char)printf_number_buffer::padding#10 -- vbuz1=vbuz2 
  lda.z padding
  sta.z printf_padding.length
  // [157] call printf_padding
  // [213] phi from printf_number_buffer::@8 to printf_padding [phi:printf_number_buffer::@8->printf_padding]
  // [213] phi printf_padding::putc#7 = printf_padding::putc#0 [phi:printf_number_buffer::@8->printf_padding#0] -- register_copy 
  // [213] phi printf_padding::pad#7 = ' ' [phi:printf_number_buffer::@8->printf_padding#1] -- vbuz1=vbuc1 
  lda #' '
  sta.z printf_padding.pad
  // [213] phi printf_padding::length#6 = printf_padding::length#0 [phi:printf_number_buffer::@8->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@2
__b2:
  // [158] if(0==printf_number_buffer::buffer_sign#10) goto printf_number_buffer::@3 -- 0_eq_vbuz1_then_la1 
  lda.z buffer_sign
  beq __b3
  // printf_number_buffer::@9
  // [159] stackpush(char) = printf_number_buffer::buffer_sign#10 -- _stackpushbyte_=vbuz1 
  pha
  // [160] callexecute *printf_number_buffer::putc#10  -- call__deref_pprz1 
  jsr icall7
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_number_buffer::@3
__b3:
  // [162] if(0==printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@4 -- 0_eq_vbuz1_then_la1 
  lda.z format_zero_padding
  beq __b4
  // printf_number_buffer::@18
  // [163] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@10 -- 0_neq_vbsz1_then_la1 
  lda.z padding
  cmp #0
  bne __b10
  jmp __b4
  // printf_number_buffer::@10
__b10:
  // [164] printf_padding::putc#1 = printf_number_buffer::putc#10
  // [165] printf_padding::length#1 = (char)printf_number_buffer::padding#10 -- vbuz1=vbuz2 
  lda.z padding
  sta.z printf_padding.length
  // [166] call printf_padding
  // [213] phi from printf_number_buffer::@10 to printf_padding [phi:printf_number_buffer::@10->printf_padding]
  // [213] phi printf_padding::putc#7 = printf_padding::putc#1 [phi:printf_number_buffer::@10->printf_padding#0] -- register_copy 
  // [213] phi printf_padding::pad#7 = '0' [phi:printf_number_buffer::@10->printf_padding#1] -- vbuz1=vbuc1 
  lda #'0'
  sta.z printf_padding.pad
  // [213] phi printf_padding::length#6 = printf_padding::length#1 [phi:printf_number_buffer::@10->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@4
__b4:
  // [167] if(0==printf_number_buffer::format_upper_case#10) goto printf_number_buffer::@5 -- 0_eq_vbuz1_then_la1 
  lda.z format_upper_case
  beq __b5
  // [168] phi from printf_number_buffer::@4 to printf_number_buffer::@11 [phi:printf_number_buffer::@4->printf_number_buffer::@11]
  // printf_number_buffer::@11
  // [169] call strupr
  // [221] phi from printf_number_buffer::@11 to strupr [phi:printf_number_buffer::@11->strupr]
  jsr strupr
  // printf_number_buffer::@5
__b5:
  // [170] printf_str::putc#0 = printf_number_buffer::putc#10
  // [171] call printf_str
  // [69] phi from printf_number_buffer::@5 to printf_str [phi:printf_number_buffer::@5->printf_str]
  // [69] phi printf_str::putc#12 = printf_str::putc#0 [phi:printf_number_buffer::@5->printf_str#0] -- register_copy 
  // [69] phi printf_str::s#12 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:printf_number_buffer::@5->printf_str#1] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_str.s
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_str.s+1
  jsr printf_str
  // printf_number_buffer::@15
  // [172] if(0==printf_number_buffer::format_justify_left#10) goto printf_number_buffer::@return -- 0_eq_vbuz1_then_la1 
  lda.z format_justify_left
  beq __breturn
  // printf_number_buffer::@20
  // [173] if(0!=printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@return -- 0_neq_vbuz1_then_la1 
  lda.z format_zero_padding
  bne __breturn
  // printf_number_buffer::@19
  // [174] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@12 -- 0_neq_vbsz1_then_la1 
  lda.z padding
  cmp #0
  bne __b12
  rts
  // printf_number_buffer::@12
__b12:
  // [175] printf_padding::putc#2 = printf_number_buffer::putc#10
  // [176] printf_padding::length#2 = (char)printf_number_buffer::padding#10 -- vbuz1=vbuz2 
  lda.z padding
  sta.z printf_padding.length
  // [177] call printf_padding
  // [213] phi from printf_number_buffer::@12 to printf_padding [phi:printf_number_buffer::@12->printf_padding]
  // [213] phi printf_padding::putc#7 = printf_padding::putc#2 [phi:printf_number_buffer::@12->printf_padding#0] -- register_copy 
  // [213] phi printf_padding::pad#7 = ' ' [phi:printf_number_buffer::@12->printf_padding#1] -- vbuz1=vbuc1 
  lda #' '
  sta.z printf_padding.pad
  // [213] phi printf_padding::length#6 = printf_padding::length#2 [phi:printf_number_buffer::@12->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@return
__breturn:
  // [178] return 
  rts
icall7:
  jmp (putc)
}

    // code segment
.segment Code
  // printf_string
// Print a string value using a specific format
// Handles justification and min length 
// void printf_string(void (*putc)(char), char *str, char format_min_length, char format_justify_left)
printf_string: {

    // constants
  .label putc = snputc

    // variables

    // [86] phi from printf_string to printf_string::@1 [phi:printf_string->printf_string::@1]
  // printf_string::@1
  // [87] call printf_str
  // [69] phi from printf_string::@1 to printf_str [phi:printf_string::@1->printf_str]
  // [69] phi printf_str::putc#12 = printf_string::putc#0 [phi:printf_string::@1->printf_str#0] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_str.putc
  lda #>putc
  sta.z printf_str.putc+1
  // [69] phi printf_str::s#12 = main::str [phi:printf_string::@1->printf_str#1] -- pbuz1=pbuc1 
  lda #<main.str
  sta.z printf_str.s
  lda #>main.str
  sta.z printf_str.s+1
  jsr printf_str
  // printf_string::@return
  // [88] return 
  rts
}

    // code segment
.segment Code
  // snprintf_init
/// Initialize the snprintf() state
// void snprintf_init(char *s, unsigned int n)
snprintf_init: {

    // constants

    // variables

    // [65] __snprintf_capacity = $ffff -- vwum1=vwuc1 
  lda #<$ffff
  sta __snprintf_capacity
  lda #>$ffff
  sta __snprintf_capacity+1
  // [66] __snprintf_size = 0 -- vwum1=vbuc1 
  lda #<0
  sta __snprintf_size
  sta __snprintf_size+1
  // [67] __snprintf_buffer = BUF -- pbuz1=pbuc1 
  lda #<BUF
  sta.z __snprintf_buffer
  lda #>BUF
  sta.z __snprintf_buffer+1
  // snprintf_init::@return
  // [68] return 
  rts
}

    // code segment
.segment Code
  // snputc
/// Print a character into snprintf buffer
/// Used by snprintf()
/// @param c The character to print
// void snputc(__register(X) char c)
snputc: {

    // constants
  .const OFFSET_STACK_C = 0

    // variables

    // [5] snputc::c#0 = stackidx(char,snputc::OFFSET_STACK_C) -- vbuxx=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  tax
  // [6] __snprintf_size = ++ __snprintf_size -- vwum1=_inc_vwum1 
  inc __snprintf_size
  bne !+
  inc __snprintf_size+1
!:
  // [7] if(__snprintf_size<=__snprintf_capacity) goto snputc::@1 -- vwum1_le_vwum2_then_la1 
  lda __snprintf_size+1
  cmp __snprintf_capacity+1
  bne !+
  lda __snprintf_size
  cmp __snprintf_capacity
  beq __b1
!:
  bcc __b1
  // snputc::@return
  // [8] return 
  rts
  // snputc::@1
__b1:
  // [9] if(__snprintf_size!=__snprintf_capacity) goto snputc::@3 -- vwum1_neq_vwum2_then_la1 
  lda __snprintf_size+1
  cmp __snprintf_capacity+1
  bne __b2
  lda __snprintf_size
  cmp __snprintf_capacity
  bne __b2
  // [11] phi from snputc::@1 to snputc::@2 [phi:snputc::@1->snputc::@2]
  // [11] phi snputc::c#2 = 0 [phi:snputc::@1->snputc::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [10] phi from snputc::@1 to snputc::@3 [phi:snputc::@1->snputc::@3]
  // snputc::@3
  // [11] phi from snputc::@3 to snputc::@2 [phi:snputc::@3->snputc::@2]
  // [11] phi snputc::c#2 = snputc::c#0 [phi:snputc::@3->snputc::@2#0] -- register_copy 
  // snputc::@2
__b2:
  // [12] *__snprintf_buffer = snputc::c#2 -- _deref_pbuz1=vbuxx 
  // Append char
  txa
  ldy #0
  sta (__snprintf_buffer),y
  // [13] __snprintf_buffer = ++ __snprintf_buffer -- pbuz1=_inc_pbuz1 
  inc.z __snprintf_buffer
  bne !+
  inc.z __snprintf_buffer+1
!:
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(2) char *msg)
print: {

    // constants

    // variables

  .label msg = $a
    // [79] phi from print to print::@1 [phi:print->print::@1]
  // [79] phi screen#1 = screen#25 [phi:print->print::@1#0] -- register_copy 
  // [79] phi print::msg#5 = BUF [phi:print->print::@1#1] -- pbuz1=pbuc1 
  lda #<BUF
  sta.z msg
  lda #>BUF
  sta.z msg+1
  // print::@1
__b1:
  // [80] if(0!=*print::msg#5) goto print::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (msg),y
  cmp #0
  bne __b2
  // print::@return
  // [81] return 
  rts
  // print::@2
__b2:
  // [82] *screen#1 = *print::msg#5 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (msg),y
  sta (screen),y
  // [83] screen#0 = ++ screen#1 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [84] print::msg#0 = ++ print::msg#5 -- pbuz1=_inc_pbuz1 
  inc.z msg
  bne !+
  inc.z msg+1
!:
  // [79] phi from print::@2 to print::@1 [phi:print::@2->print::@1]
  // [79] phi screen#1 = screen#0 [phi:print::@2->print::@1#0] -- register_copy 
  // [79] phi print::msg#5 = print::msg#0 [phi:print::@2->print::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [15] call snprintf_init
  jsr snprintf_init
  // [16] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [17] call printf_str
  // [69] phi from main::@1 to printf_str [phi:main::@1->printf_str]
  // [69] phi printf_str::putc#12 = &snputc [phi:main::@1->printf_str#0] -- pprz1=pprc1 
  lda #<snputc
  sta.z printf_str.putc
  lda #>snputc
  sta.z printf_str.putc+1
  // [69] phi printf_str::s#12 = main::s [phi:main::@1->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // main::@2
  // [18] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [19] callexecute snputc  -- call_vprc1 
  jsr snputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [21] call print
  // [78] phi from main::@2 to print [phi:main::@2->print]
  // [78] phi screen#25 = (char *) 1024 [phi:main::@2->print#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  jsr print
  // [22] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [23] call snprintf_init
  jsr snprintf_init
  // [24] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [25] call printf_str
  // [69] phi from main::@4 to printf_str [phi:main::@4->printf_str]
  // [69] phi printf_str::putc#12 = &snputc [phi:main::@4->printf_str#0] -- pprz1=pprc1 
  lda #<snputc
  sta.z printf_str.putc
  lda #>snputc
  sta.z printf_str.putc+1
  // [69] phi printf_str::s#12 = main::s1 [phi:main::@4->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [26] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [27] call printf_string
  // [85] phi from main::@5 to printf_string [phi:main::@5->printf_string]
  jsr printf_string
  // main::@6
  // [28] stackpush(char) = '!' -- _stackpushbyte_=vbuc1 
  lda #'!'
  pha
  // [29] callexecute snputc  -- call_vprc1 
  jsr snputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [31] call printf_str
  // [69] phi from main::@6 to printf_str [phi:main::@6->printf_str]
  // [69] phi printf_str::putc#12 = &snputc [phi:main::@6->printf_str#0] -- pprz1=pprc1 
  lda #<snputc
  sta.z printf_str.putc
  lda #>snputc
  sta.z printf_str.putc+1
  // [69] phi printf_str::s#12 = main::s2 [phi:main::@6->printf_str#1] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // main::@7
  // [32] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [33] callexecute snputc  -- call_vprc1 
  jsr snputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [35] call print
  // [78] phi from main::@7 to print [phi:main::@7->print]
  // [78] phi screen#25 = screen#1 [phi:main::@7->print#0] -- register_copy 
  jsr print
  // [36] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [37] call snprintf_init
  jsr snprintf_init
  // [38] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [39] call printf_str
  // [69] phi from main::@9 to printf_str [phi:main::@9->printf_str]
  // [69] phi printf_str::putc#12 = &snputc [phi:main::@9->printf_str#0] -- pprz1=pprc1 
  lda #<snputc
  sta.z printf_str.putc
  lda #>snputc
  sta.z printf_str.putc+1
  // [69] phi printf_str::s#12 = main::s1 [phi:main::@9->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [40] phi from main::@9 to main::@10 [phi:main::@9->main::@10]
  // main::@10
  // [41] call printf_sint
  jsr printf_sint
  // [42] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [43] call printf_str
  // [69] phi from main::@11 to printf_str [phi:main::@11->printf_str]
  // [69] phi printf_str::putc#12 = &snputc [phi:main::@11->printf_str#0] -- pprz1=pprc1 
  lda #<snputc
  sta.z printf_str.putc
  lda #>snputc
  sta.z printf_str.putc+1
  // [69] phi printf_str::s#12 = main::s4 [phi:main::@11->printf_str#1] -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_str.s
  lda #>s4
  sta.z printf_str.s+1
  jsr printf_str
  // [44] phi from main::@11 to main::@12 [phi:main::@11->main::@12]
  // main::@12
  // [45] call printf_uint
  // [95] phi from main::@12 to printf_uint [phi:main::@12->printf_uint]
  jsr printf_uint
  // [46] phi from main::@12 to main::@13 [phi:main::@12->main::@13]
  // main::@13
  // [47] call printf_str
  // [69] phi from main::@13 to printf_str [phi:main::@13->printf_str]
  // [69] phi printf_str::putc#12 = &snputc [phi:main::@13->printf_str#0] -- pprz1=pprc1 
  lda #<snputc
  sta.z printf_str.putc
  lda #>snputc
  sta.z printf_str.putc+1
  // [69] phi printf_str::s#12 = main::s5 [phi:main::@13->printf_str#1] -- pbuz1=pbuc1 
  lda #<s5
  sta.z printf_str.s
  lda #>s5
  sta.z printf_str.s+1
  jsr printf_str
  // main::@14
  // [48] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [49] callexecute snputc  -- call_vprc1 
  jsr snputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [51] call print
  // [78] phi from main::@14 to print [phi:main::@14->print]
  // [78] phi screen#25 = screen#1 [phi:main::@14->print#0] -- register_copy 
  jsr print
  // [52] phi from main::@14 to main::@15 [phi:main::@14->main::@15]
  // main::@15
  // [53] call snprintf_init
  jsr snprintf_init
  // [54] phi from main::@15 to main::@16 [phi:main::@15->main::@16]
  // main::@16
  // [55] call printf_str
  // [69] phi from main::@16 to printf_str [phi:main::@16->printf_str]
  // [69] phi printf_str::putc#12 = &snputc [phi:main::@16->printf_str#0] -- pprz1=pprc1 
  lda #<snputc
  sta.z printf_str.putc
  lda #>snputc
  sta.z printf_str.putc+1
  // [69] phi printf_str::s#12 = main::s6 [phi:main::@16->printf_str#1] -- pbuz1=pbuc1 
  lda #<s6
  sta.z printf_str.s
  lda #>s6
  sta.z printf_str.s+1
  jsr printf_str
  // [56] phi from main::@16 to main::@17 [phi:main::@16->main::@17]
  // main::@17
  // [57] call printf_slong
  jsr printf_slong
  // [58] phi from main::@17 to main::@18 [phi:main::@17->main::@18]
  // main::@18
  // [59] call printf_str
  // [69] phi from main::@18 to printf_str [phi:main::@18->printf_str]
  // [69] phi printf_str::putc#12 = &snputc [phi:main::@18->printf_str#0] -- pprz1=pprc1 
  lda #<snputc
  sta.z printf_str.putc
  lda #>snputc
  sta.z printf_str.putc+1
  // [69] phi printf_str::s#12 = main::s5 [phi:main::@18->printf_str#1] -- pbuz1=pbuc1 
  lda #<s5
  sta.z printf_str.s
  lda #>s5
  sta.z printf_str.s+1
  jsr printf_str
  // main::@19
  // [60] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [61] callexecute snputc  -- call_vprc1 
  jsr snputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [63] call print
  // [78] phi from main::@19 to print [phi:main::@19->print]
  // [78] phi screen#25 = screen#1 [phi:main::@19->print#0] -- register_copy 
  jsr print
  // main::@return
  // [64] return 
  rts
.segment Data
  s: .text "hello world! "
  .byte 0
.segment Data
  s1: .text "hello "
  .byte 0
.segment Data
  str: .text "world"
  .byte 0
.segment Data
  s2: .text " "
  .byte 0
.segment Data
  s4: .text "+"
  .byte 0
.segment Data
  s5: .text "! "
  .byte 0
.segment Data
  s6: .text "hi "
  .byte 0
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] __snprintf_buffer = (char *) 0 -- pbuz1=pbuc1 
  lda #<0
  sta.z __snprintf_buffer
  sta.z __snprintf_buffer+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [14] phi from __start::@1 to main [phi:__start::@1->main]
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
  // Values of binary digits
  RADIX_BINARY_VALUES: .word $8000, $4000, $2000, $1000, $800, $400, $200, $100, $80, $40, $20, $10, 8, 4, 2
.segment Data
  // Values of octal digits
  RADIX_OCTAL_VALUES: .word $8000, $1000, $200, $40, 8
.segment Data
  // Values of decimal digits
  RADIX_DECIMAL_VALUES: .word $2710, $3e8, $64, $a
.segment Data
  // Values of hexadecimal digits
  RADIX_HEXADECIMAL_VALUES: .word $1000, $100, $10
.segment Data
  // Values of decimal digits
  RADIX_DECIMAL_VALUES_LONG: .dword $3b9aca00, $5f5e100, $989680, $f4240, $186a0, $2710, $3e8, $64, $a
.segment Data
  BUF: .fill $14, 0
.segment Data
  // Buffer used for stringified number being printed
  printf_buffer: .fill SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER, 0
.segment Data
  /// The capacity of the buffer (n passed to snprintf())
  /// Used to hold state while printing
  __snprintf_capacity: .word 0
.segment Data
  // The number of chars that would have been filled when printing without capacity. Grows even after size>capacity.
  /// Used to hold state while printing
  __snprintf_size: .word 0

