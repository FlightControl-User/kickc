  // Commodore 64 PRG executable file
.file [name="printf-12.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests printf function call rewriting
// Print a bunch of different stuff using printf
  // Global constants and variables

    // constants
  .label BINARY = 2
  .label OCTAL = 8
  .label DECIMAL = $a
  .label HEXADECIMAL = $10
  .label LIGHT_BLUE = $e
  .label OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS = 1
  .label STACK_BASE = $103
  .label SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER = $c
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400

    // variables

  .label conio_cursor_y = 2
  .label conio_cursor_x = 3
  .label conio_scroll_enable = 4
  .label conio_textcolor = 5
  .label conio_line_text = 6
  .label conio_line_color = 8
    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp($11) void *destination, __zp(8) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label src_end = $10
  .label dst = $12
  .label src = $14
  .label destination = $12
  .label source = $14
    // [301] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [302] memcpy::src#4 = (char *)memcpy::source#2
  // [303] memcpy::dst#4 = (char *)memcpy::destination#2
  // [304] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [304] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [304] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [305] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [306] return 
  rts
  // memcpy::@2
__b2:
  // [307] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [308] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [309] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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
// void * memset(__zp(8) void *str, __register(X) char c, unsigned int num)
memset: {

    // constants

    // variables

  .label str = $14
  .label dst = $14
  .label end = $12
    // memset::@1
  // [311] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [312] memset::dst#4 = (char *)memset::str#3
  // [313] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [313] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [314] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [315] return 
  rts
  // memset::@3
__b3:
  // [316] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [317] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // strlen
// Computes the length of the string str up to but not including the terminating null character.
// __zp($a) unsigned int strlen(__zp($15) char *str)
strlen: {

    // constants

    // variables

  .label str = $18
  .label len = $16
  .label return = $16
    // [326] phi from strlen to strlen::@1 [phi:strlen->strlen::@1]
  // [326] phi strlen::len#2 = 0 [phi:strlen->strlen::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z len
  sta.z len+1
  // [326] phi strlen::str#2 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:strlen->strlen::@1#1] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str+1
  // strlen::@1
__b1:
  // [327] if(0!=*strlen::str#2) goto strlen::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // strlen::@return
  // [328] return 
  rts
  // strlen::@2
__b2:
  // [329] strlen::len#1 = ++ strlen::len#2 -- vwuz1=_inc_vwuz1 
  inc.z len
  bne !+
  inc.z len+1
!:
  // [330] strlen::str#0 = ++ strlen::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [326] phi from strlen::@2 to strlen::@1 [phi:strlen::@2->strlen::@1]
  // [326] phi strlen::len#2 = strlen::len#1 [phi:strlen::@2->strlen::@1#0] -- register_copy 
  // [326] phi strlen::str#2 = strlen::str#0 [phi:strlen::@2->strlen::@1#1] -- register_copy 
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

    // [363] if(toupper::ch#0<'a') goto toupper::@return -- vbuaa_lt_vbuc1_then_la1 
  cmp #'a'
  bcc __breturn
  // toupper::@2
  // [364] if(toupper::ch#0<='z') goto toupper::@1 -- vbuaa_le_vbuc1_then_la1 
  cmp #'z'
  bcc __b1
  beq __b1
  // [366] phi from toupper toupper::@1 toupper::@2 to toupper::@return [phi:toupper/toupper::@1/toupper::@2->toupper::@return]
  // [366] phi toupper::return#2 = toupper::ch#0 [phi:toupper/toupper::@1/toupper::@2->toupper::@return#0] -- register_copy 
  rts
  // toupper::@1
__b1:
  // [365] toupper::return#0 = toupper::ch#0 + 'A'-'a' -- vbuaa=vbuaa_plus_vbuc1 
  clc
  adc #'A'-'a'
  // toupper::@return
__breturn:
  // [367] return 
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

  .label src = $18
    // [340] phi from strupr to strupr::@1 [phi:strupr->strupr::@1]
  // [340] phi strupr::src#2 = strupr::str#0 [phi:strupr->strupr::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z src
  lda #>str
  sta.z src+1
  // strupr::@1
__b1:
  // [341] if(0!=*strupr::src#2) goto strupr::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (src),y
  cmp #0
  bne __b2
  // strupr::@return
  // [342] return 
  rts
  // strupr::@2
__b2:
  // [343] toupper::ch#0 = *strupr::src#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (src),y
  // [344] call toupper
  jsr toupper
  // [345] toupper::return#3 = toupper::return#2
  // strupr::@3
  // [346] strupr::$0 = toupper::return#3
  // [347] *strupr::src#2 = strupr::$0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (src),y
  // [348] strupr::src#1 = ++ strupr::src#2 -- pbuz1=_inc_pbuz1 
  inc.z src
  bne !+
  inc.z src+1
!:
  // [340] phi from strupr::@3 to strupr::@1 [phi:strupr::@3->strupr::@1]
  // [340] phi strupr::src#2 = strupr::src#1 [phi:strupr::@3->strupr::@1#0] -- register_copy 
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
// void utoa(__zp(2) unsigned int value, __zp($15) char *buffer, __register(X) char radix)
utoa: {

    // constants

    // variables

  .label digit_values = $1f
  .label digit_value = $16
  .label buffer = $18
  .label value = $1a
  .label max_digits = $29
  .label digit = $2a
    // [189] if(utoa::radix#2==DECIMAL) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #DECIMAL
  beq __b2
  // utoa::@2
  // [190] if(utoa::radix#2==HEXADECIMAL) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #HEXADECIMAL
  beq __b3
  // utoa::@3
  // [191] if(utoa::radix#2==OCTAL) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #OCTAL
  beq __b4
  // utoa::@4
  // [192] if(utoa::radix#2==BINARY) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #BINARY
  beq __b5
  // utoa::@5
  // [193] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS) = 'e' -- _deref_pbuc1=vbuc2 
  // Unknown radix
  lda #'e'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  // [194] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1) = 'r' -- _deref_pbuc1=vbuc2 
  lda #'r'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1
  // [195] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2) = 'r' -- _deref_pbuc1=vbuc2 
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2
  // [196] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3
  // utoa::@return
  // [197] return 
  rts
  // [198] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
__b2:
  // [198] phi utoa::digit_values#8 = RADIX_DECIMAL_VALUES [phi:utoa->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_DECIMAL_VALUES
  sta.z digit_values
  lda #>RADIX_DECIMAL_VALUES
  sta.z digit_values+1
  // [198] phi utoa::max_digits#7 = 5 [phi:utoa->utoa::@1#1] -- vbuz1=vbuc1 
  lda #5
  sta.z max_digits
  jmp __b1
  // [198] phi from utoa::@2 to utoa::@1 [phi:utoa::@2->utoa::@1]
__b3:
  // [198] phi utoa::digit_values#8 = RADIX_HEXADECIMAL_VALUES [phi:utoa::@2->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_HEXADECIMAL_VALUES
  sta.z digit_values
  lda #>RADIX_HEXADECIMAL_VALUES
  sta.z digit_values+1
  // [198] phi utoa::max_digits#7 = 4 [phi:utoa::@2->utoa::@1#1] -- vbuz1=vbuc1 
  lda #4
  sta.z max_digits
  jmp __b1
  // [198] phi from utoa::@3 to utoa::@1 [phi:utoa::@3->utoa::@1]
__b4:
  // [198] phi utoa::digit_values#8 = RADIX_OCTAL_VALUES [phi:utoa::@3->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_OCTAL_VALUES
  sta.z digit_values
  lda #>RADIX_OCTAL_VALUES
  sta.z digit_values+1
  // [198] phi utoa::max_digits#7 = 6 [phi:utoa::@3->utoa::@1#1] -- vbuz1=vbuc1 
  lda #6
  sta.z max_digits
  jmp __b1
  // [198] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
__b5:
  // [198] phi utoa::digit_values#8 = RADIX_BINARY_VALUES [phi:utoa::@4->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_BINARY_VALUES
  sta.z digit_values
  lda #>RADIX_BINARY_VALUES
  sta.z digit_values+1
  // [198] phi utoa::max_digits#7 = $10 [phi:utoa::@4->utoa::@1#1] -- vbuz1=vbuc1 
  lda #$10
  sta.z max_digits
  // utoa::@1
__b1:
  // [199] phi from utoa::@1 to utoa::@6 [phi:utoa::@1->utoa::@6]
  // [199] phi utoa::buffer#10 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:utoa::@1->utoa::@6#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [199] phi utoa::started#2 = 0 [phi:utoa::@1->utoa::@6#1] -- vbuxx=vbuc1 
  ldx #0
  // [199] phi utoa::value#3 = utoa::value#10 [phi:utoa::@1->utoa::@6#2] -- register_copy 
  // [199] phi utoa::digit#2 = 0 [phi:utoa::@1->utoa::@6#3] -- vbuz1=vbuc1 
  txa
  sta.z digit
  // utoa::@6
__b6:
  // [200] utoa::$4 = utoa::max_digits#7 - 1 -- vbuaa=vbuz1_minus_1 
  lda.z max_digits
  sec
  sbc #1
  // [201] if(utoa::digit#2<utoa::$4) goto utoa::@7 -- vbuz1_lt_vbuaa_then_la1 
  cmp.z digit
  beq !+
  bcs __b7
!:
  // utoa::@8
  // [202] utoa::$11 = (char)utoa::value#3 -- vbuxx=_byte_vwuz1 
  ldx.z value
  // [203] *utoa::buffer#10 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [204] utoa::buffer#3 = ++ utoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [205] *utoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  rts
  // utoa::@7
__b7:
  // [206] utoa::$10 = utoa::digit#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z digit
  asl
  // [207] utoa::digit_value#0 = utoa::digit_values#8[utoa::$10] -- vwuz1=pwuz2_derefidx_vbuaa 
  tay
  lda (digit_values),y
  sta.z digit_value
  iny
  lda (digit_values),y
  sta.z digit_value+1
  // [208] if(0!=utoa::started#2) goto utoa::@10 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b10
  // utoa::@12
  // [209] if(utoa::value#3>=utoa::digit_value#0) goto utoa::@10 -- vwuz1_ge_vwuz2_then_la1 
  cmp.z value+1
  bne !+
  lda.z digit_value
  cmp.z value
  beq __b10
!:
  bcc __b10
  // [210] phi from utoa::@12 to utoa::@9 [phi:utoa::@12->utoa::@9]
  // [210] phi utoa::buffer#15 = utoa::buffer#10 [phi:utoa::@12->utoa::@9#0] -- register_copy 
  // [210] phi utoa::started#4 = utoa::started#2 [phi:utoa::@12->utoa::@9#1] -- register_copy 
  // [210] phi utoa::value#7 = utoa::value#3 [phi:utoa::@12->utoa::@9#2] -- register_copy 
  // utoa::@9
__b9:
  // [211] utoa::digit#1 = ++ utoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [199] phi from utoa::@9 to utoa::@6 [phi:utoa::@9->utoa::@6]
  // [199] phi utoa::buffer#10 = utoa::buffer#15 [phi:utoa::@9->utoa::@6#0] -- register_copy 
  // [199] phi utoa::started#2 = utoa::started#4 [phi:utoa::@9->utoa::@6#1] -- register_copy 
  // [199] phi utoa::value#3 = utoa::value#7 [phi:utoa::@9->utoa::@6#2] -- register_copy 
  // [199] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@9->utoa::@6#3] -- register_copy 
  jmp __b6
  // utoa::@10
__b10:
  // [212] utoa_append::buffer#0 = utoa::buffer#10
  // [213] utoa_append::value#0 = utoa::value#3
  // [214] utoa_append::sub#0 = utoa::digit_value#0
  // [215] call utoa_append
  // [318] phi from utoa::@10 to utoa_append [phi:utoa::@10->utoa_append]
  jsr utoa_append
  // [216] utoa_append::return#0 = utoa_append::value#2
  // utoa::@11
  // [217] utoa::value#0 = utoa_append::return#0
  // [218] utoa::buffer#4 = ++ utoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [210] phi from utoa::@11 to utoa::@9 [phi:utoa::@11->utoa::@9]
  // [210] phi utoa::buffer#15 = utoa::buffer#4 [phi:utoa::@11->utoa::@9#0] -- register_copy 
  // [210] phi utoa::started#4 = 1 [phi:utoa::@11->utoa::@9#1] -- vbuxx=vbuc1 
  ldx #1
  // [210] phi utoa::value#7 = utoa::value#0 [phi:utoa::@11->utoa::@9#2] -- register_copy 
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
// void ultoa(__zp(4) unsigned long value, __zp($17) char *buffer, char radix)
ultoa: {

    // constants

    // variables

  .label digit_value = $21
  .label buffer = $1f
  .label value = $25
  .label digit = $2b
    // [280] phi from ultoa to ultoa::@1 [phi:ultoa->ultoa::@1]
  // [280] phi ultoa::buffer#10 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:ultoa->ultoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [280] phi ultoa::started#2 = 0 [phi:ultoa->ultoa::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [280] phi ultoa::value#3 = ultoa::value#10 [phi:ultoa->ultoa::@1#2] -- register_copy 
  // [280] phi ultoa::digit#2 = 0 [phi:ultoa->ultoa::@1#3] -- vbuz1=vbuc1 
  txa
  sta.z digit
  // ultoa::@1
__b1:
  // [281] if(ultoa::digit#2<$a-1) goto ultoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #$a-1
  bcc __b2
  // ultoa::@3
  // [282] ultoa::$11 = (char)ultoa::value#3 -- vbuaa=_byte_vduz1 
  lda.z value
  // [283] *ultoa::buffer#10 = DIGITS[ultoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuaa 
  tay
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // [284] ultoa::buffer#3 = ++ ultoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [285] *ultoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // ultoa::@return
  // [286] return 
  rts
  // ultoa::@2
__b2:
  // [287] ultoa::$10 = ultoa::digit#2 << 2 -- vbuaa=vbuz1_rol_2 
  lda.z digit
  asl
  asl
  // [288] ultoa::digit_value#0 = RADIX_DECIMAL_VALUES_LONG[ultoa::$10] -- vduz1=pduc1_derefidx_vbuaa 
  tay
  lda RADIX_DECIMAL_VALUES_LONG,y
  sta.z digit_value
  lda RADIX_DECIMAL_VALUES_LONG+1,y
  sta.z digit_value+1
  lda RADIX_DECIMAL_VALUES_LONG+2,y
  sta.z digit_value+2
  lda RADIX_DECIMAL_VALUES_LONG+3,y
  sta.z digit_value+3
  // [289] if(0!=ultoa::started#2) goto ultoa::@5 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b5
  // ultoa::@7
  // [290] if(ultoa::value#3>=ultoa::digit_value#0) goto ultoa::@5 -- vduz1_ge_vduz2_then_la1 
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
  // [291] phi from ultoa::@7 to ultoa::@4 [phi:ultoa::@7->ultoa::@4]
  // [291] phi ultoa::buffer#15 = ultoa::buffer#10 [phi:ultoa::@7->ultoa::@4#0] -- register_copy 
  // [291] phi ultoa::started#4 = ultoa::started#2 [phi:ultoa::@7->ultoa::@4#1] -- register_copy 
  // [291] phi ultoa::value#7 = ultoa::value#3 [phi:ultoa::@7->ultoa::@4#2] -- register_copy 
  // ultoa::@4
__b4:
  // [292] ultoa::digit#1 = ++ ultoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [280] phi from ultoa::@4 to ultoa::@1 [phi:ultoa::@4->ultoa::@1]
  // [280] phi ultoa::buffer#10 = ultoa::buffer#15 [phi:ultoa::@4->ultoa::@1#0] -- register_copy 
  // [280] phi ultoa::started#2 = ultoa::started#4 [phi:ultoa::@4->ultoa::@1#1] -- register_copy 
  // [280] phi ultoa::value#3 = ultoa::value#7 [phi:ultoa::@4->ultoa::@1#2] -- register_copy 
  // [280] phi ultoa::digit#2 = ultoa::digit#1 [phi:ultoa::@4->ultoa::@1#3] -- register_copy 
  jmp __b1
  // ultoa::@5
__b5:
  // [293] ultoa_append::buffer#0 = ultoa::buffer#10
  // [294] ultoa_append::value#0 = ultoa::value#3
  // [295] ultoa_append::sub#0 = ultoa::digit_value#0
  // [296] call ultoa_append
  // [356] phi from ultoa::@5 to ultoa_append [phi:ultoa::@5->ultoa_append]
  jsr ultoa_append
  // [297] ultoa_append::return#0 = ultoa_append::value#2
  // ultoa::@6
  // [298] ultoa::value#0 = ultoa_append::return#0
  // [299] ultoa::buffer#4 = ++ ultoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [291] phi from ultoa::@6 to ultoa::@4 [phi:ultoa::@6->ultoa::@4]
  // [291] phi ultoa::buffer#15 = ultoa::buffer#4 [phi:ultoa::@6->ultoa::@4#0] -- register_copy 
  // [291] phi ultoa::started#4 = 1 [phi:ultoa::@6->ultoa::@4#1] -- vbuxx=vbuc1 
  ldx #1
  // [291] phi ultoa::value#7 = ultoa::value#0 [phi:ultoa::@6->ultoa::@4#2] -- register_copy 
  jmp __b4
}

    // code segment
.segment Code
  // uctoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void uctoa(__register(X) char value, __zp(2) char *buffer, char radix)
uctoa: {

    // constants

    // variables

  .label digit_value = $1d
  .label started = $2c
  .label buffer = $1a
  .label digit = $2d
    // [261] phi from uctoa to uctoa::@1 [phi:uctoa->uctoa::@1]
  // [261] phi uctoa::buffer#10 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:uctoa->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [261] phi uctoa::started#2 = 0 [phi:uctoa->uctoa::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z started
  // [261] phi uctoa::value#3 = uctoa::value#10 [phi:uctoa->uctoa::@1#2] -- register_copy 
  // [261] phi uctoa::digit#2 = 0 [phi:uctoa->uctoa::@1#3] -- vbuz1=vbuc1 
  sta.z digit
  // uctoa::@1
__b1:
  // [262] if(uctoa::digit#2<3-1) goto uctoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #3-1
  bcc __b2
  // uctoa::@3
  // [263] *uctoa::buffer#10 = DIGITS[uctoa::value#3] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [264] uctoa::buffer#3 = ++ uctoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [265] *uctoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // uctoa::@return
  // [266] return 
  rts
  // uctoa::@2
__b2:
  // [267] uctoa::digit_value#0 = RADIX_DECIMAL_VALUES_CHAR[uctoa::digit#2] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z digit
  lda RADIX_DECIMAL_VALUES_CHAR,y
  sta.z digit_value
  // [268] if(0!=uctoa::started#2) goto uctoa::@5 -- 0_neq_vbuz1_then_la1 
  lda.z started
  bne __b5
  // uctoa::@7
  // [269] if(uctoa::value#3>=uctoa::digit_value#0) goto uctoa::@5 -- vbuxx_ge_vbuz1_then_la1 
  cpx.z digit_value
  bcs __b5
  // [270] phi from uctoa::@7 to uctoa::@4 [phi:uctoa::@7->uctoa::@4]
  // [270] phi uctoa::buffer#15 = uctoa::buffer#10 [phi:uctoa::@7->uctoa::@4#0] -- register_copy 
  // [270] phi uctoa::started#4 = uctoa::started#2 [phi:uctoa::@7->uctoa::@4#1] -- register_copy 
  // [270] phi uctoa::value#7 = uctoa::value#3 [phi:uctoa::@7->uctoa::@4#2] -- register_copy 
  // uctoa::@4
__b4:
  // [271] uctoa::digit#1 = ++ uctoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [261] phi from uctoa::@4 to uctoa::@1 [phi:uctoa::@4->uctoa::@1]
  // [261] phi uctoa::buffer#10 = uctoa::buffer#15 [phi:uctoa::@4->uctoa::@1#0] -- register_copy 
  // [261] phi uctoa::started#2 = uctoa::started#4 [phi:uctoa::@4->uctoa::@1#1] -- register_copy 
  // [261] phi uctoa::value#3 = uctoa::value#7 [phi:uctoa::@4->uctoa::@1#2] -- register_copy 
  // [261] phi uctoa::digit#2 = uctoa::digit#1 [phi:uctoa::@4->uctoa::@1#3] -- register_copy 
  jmp __b1
  // uctoa::@5
__b5:
  // [272] uctoa_append::buffer#0 = uctoa::buffer#10
  // [273] uctoa_append::value#0 = uctoa::value#3
  // [274] uctoa_append::sub#0 = uctoa::digit_value#0
  // [275] call uctoa_append
  // [349] phi from uctoa::@5 to uctoa_append [phi:uctoa::@5->uctoa_append]
  jsr uctoa_append
  // [276] uctoa_append::return#0 = uctoa_append::value#2
  // uctoa::@6
  // [277] uctoa::value#0 = uctoa_append::return#0
  // [278] uctoa::buffer#4 = ++ uctoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [270] phi from uctoa::@6 to uctoa::@4 [phi:uctoa::@6->uctoa::@4]
  // [270] phi uctoa::buffer#15 = uctoa::buffer#4 [phi:uctoa::@6->uctoa::@4#0] -- register_copy 
  // [270] phi uctoa::started#4 = 1 [phi:uctoa::@6->uctoa::@4#1] -- vbuz1=vbuc1 
  lda #1
  sta.z started
  // [270] phi uctoa::value#7 = uctoa::value#0 [phi:uctoa::@6->uctoa::@4#2] -- register_copy 
  jmp __b4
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
// __register(X) char uctoa_append(__zp(2) char *buffer, __register(X) char value, __zp($c) char sub)
uctoa_append: {

    // constants

    // variables

  .label sub = $1d
  .label buffer = $1a
    // [350] phi from uctoa_append to uctoa_append::@1 [phi:uctoa_append->uctoa_append::@1]
  // [350] phi uctoa_append::digit#2 = 0 [phi:uctoa_append->uctoa_append::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [350] phi uctoa_append::value#2 = uctoa_append::value#0 [phi:uctoa_append->uctoa_append::@1#1] -- register_copy 
  // uctoa_append::@1
__b1:
  // [351] if(uctoa_append::value#2>=uctoa_append::sub#0) goto uctoa_append::@2 -- vbuxx_ge_vbuz1_then_la1 
  cpx.z sub
  bcs __b2
  // uctoa_append::@3
  // [352] *uctoa_append::buffer#0 = DIGITS[uctoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // uctoa_append::@return
  // [353] return 
  rts
  // uctoa_append::@2
__b2:
  // [354] uctoa_append::digit#1 = ++ uctoa_append::digit#2 -- vbuyy=_inc_vbuyy 
  iny
  // [355] uctoa_append::value#1 = uctoa_append::value#2 - uctoa_append::sub#0 -- vbuxx=vbuxx_minus_vbuz1 
  txa
  sec
  sbc.z sub
  tax
  // [350] phi from uctoa_append::@2 to uctoa_append::@1 [phi:uctoa_append::@2->uctoa_append::@1]
  // [350] phi uctoa_append::digit#2 = uctoa_append::digit#1 [phi:uctoa_append::@2->uctoa_append::@1#0] -- register_copy 
  // [350] phi uctoa_append::value#2 = uctoa_append::value#1 [phi:uctoa_append::@2->uctoa_append::@1#1] -- register_copy 
  jmp __b1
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
// __zp(2) unsigned int utoa_append(__zp($15) char *buffer, __zp(2) unsigned int value, __zp($a) unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label sub = $16
  .label buffer = $18
  .label value = $1a
  .label return = $1a
    // [319] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [319] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [319] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [320] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwuz1_ge_vwuz2_then_la1 
  lda.z sub+1
  cmp.z value+1
  bne !+
  lda.z sub
  cmp.z value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [321] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [322] return 
  rts
  // utoa_append::@2
__b2:
  // [323] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [324] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z value
  sec
  sbc.z sub
  sta.z value
  lda.z value+1
  sbc.z sub+1
  sta.z value+1
  // [319] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [319] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [319] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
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
// __zp(4) unsigned long ultoa_append(__zp($17) char *buffer, __zp(4) unsigned long value, __zp($d) unsigned long sub)
ultoa_append: {

    // constants

    // variables

  .label sub = $21
  .label buffer = $1f
  .label value = $25
  .label return = $25
    // [357] phi from ultoa_append to ultoa_append::@1 [phi:ultoa_append->ultoa_append::@1]
  // [357] phi ultoa_append::digit#2 = 0 [phi:ultoa_append->ultoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [357] phi ultoa_append::value#2 = ultoa_append::value#0 [phi:ultoa_append->ultoa_append::@1#1] -- register_copy 
  // ultoa_append::@1
__b1:
  // [358] if(ultoa_append::value#2>=ultoa_append::sub#0) goto ultoa_append::@2 -- vduz1_ge_vduz2_then_la1 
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
  // [359] *ultoa_append::buffer#0 = DIGITS[ultoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // ultoa_append::@return
  // [360] return 
  rts
  // ultoa_append::@2
__b2:
  // [361] ultoa_append::digit#1 = ++ ultoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [362] ultoa_append::value#1 = ultoa_append::value#2 - ultoa_append::sub#0 -- vduz1=vduz1_minus_vduz2 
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
  // [357] phi from ultoa_append::@2 to ultoa_append::@1 [phi:ultoa_append::@2->ultoa_append::@1]
  // [357] phi ultoa_append::digit#2 = ultoa_append::digit#1 [phi:ultoa_append::@2->ultoa_append::@1#0] -- register_copy 
  // [357] phi ultoa_append::value#2 = ultoa_append::value#1 [phi:ultoa_append::@2->ultoa_append::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // clrscr
// clears the screen and moves the cursor to the upper left-hand corner of the screen.
// void clrscr()
clrscr: {

    // constants

    // variables

  .label line_cols = $1f
  .label line_text = $1a
    // [107] phi from clrscr to clrscr::@1 [phi:clrscr->clrscr::@1]
  // [107] phi clrscr::line_cols#5 = COLORRAM [phi:clrscr->clrscr::@1#0] -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z line_cols
  lda #>COLORRAM
  sta.z line_cols+1
  // [107] phi clrscr::line_text#5 = DEFAULT_SCREEN [phi:clrscr->clrscr::@1#1] -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z line_text
  lda #>DEFAULT_SCREEN
  sta.z line_text+1
  // [107] phi clrscr::l#2 = 0 [phi:clrscr->clrscr::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // clrscr::@1
__b1:
  // [108] if(clrscr::l#2<$19) goto clrscr::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b2
  // clrscr::@2
  // [109] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [110] conio_cursor_y = 0 -- vbuz1=vbuc1 
  sta.z conio_cursor_y
  // [111] conio_line_text = DEFAULT_SCREEN -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [112] conio_line_color = COLORRAM -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z conio_line_color
  lda #>COLORRAM
  sta.z conio_line_color+1
  // clrscr::@return
  // [113] return 
  rts
  // [114] phi from clrscr::@1 to clrscr::@3 [phi:clrscr::@1->clrscr::@3]
__b2:
  // [114] phi clrscr::c#2 = 0 [phi:clrscr::@1->clrscr::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // clrscr::@3
__b3:
  // [115] if(clrscr::c#2<$28) goto clrscr::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b4
  // clrscr::@5
  // [116] clrscr::line_text#1 = clrscr::line_text#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_text
  sta.z line_text
  bcc !+
  inc.z line_text+1
!:
  // [117] clrscr::line_cols#1 = clrscr::line_cols#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_cols
  sta.z line_cols
  bcc !+
  inc.z line_cols+1
!:
  // [118] clrscr::l#1 = ++ clrscr::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [107] phi from clrscr::@5 to clrscr::@1 [phi:clrscr::@5->clrscr::@1]
  // [107] phi clrscr::line_cols#5 = clrscr::line_cols#1 [phi:clrscr::@5->clrscr::@1#0] -- register_copy 
  // [107] phi clrscr::line_text#5 = clrscr::line_text#1 [phi:clrscr::@5->clrscr::@1#1] -- register_copy 
  // [107] phi clrscr::l#2 = clrscr::l#1 [phi:clrscr::@5->clrscr::@1#2] -- register_copy 
  jmp __b1
  // clrscr::@4
__b4:
  // [119] clrscr::line_text#5[clrscr::c#2] = ' ' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #' '
  sta (line_text),y
  // [120] clrscr::line_cols#5[clrscr::c#2] = LIGHT_BLUE -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #LIGHT_BLUE
  sta (line_cols),y
  // [121] clrscr::c#1 = ++ clrscr::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [114] phi from clrscr::@4 to clrscr::@3 [phi:clrscr::@4->clrscr::@3]
  // [114] phi clrscr::c#2 = clrscr::c#1 [phi:clrscr::@4->clrscr::@3#0] -- register_copy 
  jmp __b3
}

    // code segment
.segment Code
  // gotoxy
// Set the cursor to the specified position
// void gotoxy(char x, __register(X) char y)
gotoxy: {

    // constants

    // variables

  .label gotoxy__7 = $a
  .label gotoxy__6 = $a
  .label gotoxy__5 = $c
  .label line_offset = $a
  .label gotoxy__9 = $a
  .label gotoxy__8 = $e
    // [86] if(gotoxy::y#3<$19+1) goto gotoxy::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19+1
  bcc __b2
  // [88] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [88] phi gotoxy::y#4 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [87] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [88] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [88] phi gotoxy::y#4 = gotoxy::y#3 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
  // gotoxy::@2
__b2:
  // [89] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [90] conio_cursor_y = gotoxy::y#4 -- vbuz1=vbuxx 
  stx.z conio_cursor_y
  // [91] gotoxy::$7 = (unsigned int)gotoxy::y#4 -- vwuz1=_word_vbuxx 
  txa
  sta.z gotoxy__7
  lda #0
  sta.z gotoxy__7+1
  // [92] gotoxy::$8 = gotoxy::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z gotoxy__7
  asl
  sta.z gotoxy__8
  lda.z gotoxy__7+1
  rol
  sta.z gotoxy__8+1
  asl.z gotoxy__8
  rol.z gotoxy__8+1
  // [93] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z gotoxy__9
  adc.z gotoxy__8
  sta.z gotoxy__9
  lda.z gotoxy__9+1
  adc.z gotoxy__8+1
  sta.z gotoxy__9+1
  // [94] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  // [95] gotoxy::$5 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z gotoxy__5
  lda.z line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z gotoxy__5+1
  // [96] conio_line_text = gotoxy::$5 -- pbuz1=pbuz2 
  lda.z gotoxy__5
  sta.z conio_line_text
  lda.z gotoxy__5+1
  sta.z conio_line_text+1
  // [97] gotoxy::$6 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z gotoxy__6
  clc
  adc #<COLORRAM
  sta.z gotoxy__6
  lda.z gotoxy__6+1
  adc #>COLORRAM
  sta.z gotoxy__6+1
  // [98] conio_line_color = gotoxy::$6 -- pbuz1=pbuz2 
  lda.z gotoxy__6
  sta.z conio_line_color
  lda.z gotoxy__6+1
  sta.z conio_line_color+1
  // gotoxy::@return
  // [99] return 
  rts
}

    // code segment
.segment Code
  // cputc
// Output one character at the current cursor position
// Moves the cursor forward. Scrolls the entire screen if needed
// void cputc(__register(A) char c)
cputc: {

    // constants
  .const OFFSET_STACK_C = 0

    // variables

    // [17] cputc::c#0 = stackidx(char,cputc::OFFSET_STACK_C) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  // [18] if(cputc::c#0==' ') goto cputc::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #'\n'
  beq __b1
  // cputc::@2
  // [19] conio_line_text[conio_cursor_x] = cputc::c#0 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldy.z conio_cursor_x
  sta (conio_line_text),y
  // [20] conio_line_color[conio_cursor_x] = conio_textcolor#22 -- pbuz1_derefidx_vbuz2=vbuz3 
  lda.z conio_textcolor
  sta (conio_line_color),y
  // [21] conio_cursor_x = ++ conio_cursor_x -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_x
  // [22] if(conio_cursor_x!=$28) goto cputc::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$28
  cmp.z conio_cursor_x
  bne __breturn
  // [23] phi from cputc::@2 to cputc::@3 [phi:cputc::@2->cputc::@3]
  // cputc::@3
  // [24] call cputln
  jsr cputln
  // cputc::@return
__breturn:
  // [25] return 
  rts
  // [26] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
  // cputc::@1
__b1:
  // [27] call cputln
  jsr cputln
  rts
}

    // code segment
.segment Code
  // cputln
// Print a newline
// void cputln()
cputln: {

    // constants

    // variables

    // [100] conio_line_text = conio_line_text + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [101] conio_line_color = conio_line_color + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [102] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [103] conio_cursor_y = ++ conio_cursor_y -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_y
  // [104] call cscroll
  jsr cscroll
  // cputln::@return
  // [105] return 
  rts
}

    // code segment
.segment Code
  // cscroll
// Scroll the entire screen if the cursor is beyond the last line
// void cscroll()
cscroll: {

    // constants

    // variables

    // [172] if(conio_cursor_y!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [173] if(0!=conio_scroll_enable#11) goto cscroll::@3 -- 0_neq_vbuz1_then_la1 
  lda.z conio_scroll_enable
  bne __b3
  // [174] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [175] call gotoxy
  // [85] phi from cscroll::@2 to gotoxy [phi:cscroll::@2->gotoxy]
  // [85] phi gotoxy::y#3 = 0 [phi:cscroll::@2->gotoxy#0] -- vbuxx=vbuc1 
  ldx #0
  jsr gotoxy
  // cscroll::@return
__breturn:
  // [176] return 
  rts
  // [177] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [178] call memcpy
  // [300] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [300] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [300] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [179] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [180] call memcpy
  // [300] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [300] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [300] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [181] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [182] call memset
  // [310] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [310] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [310] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [183] memset::c#1 = conio_textcolor#22 -- vbuxx=vbuz1 
  ldx.z conio_textcolor
  // [184] call memset
  // [310] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [310] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [310] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [185] conio_line_text = conio_line_text - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [186] conio_line_color = conio_line_color - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [187] conio_cursor_y = -- conio_cursor_y -- vbuz1=_dec_vbuz1 
  dec.z conio_cursor_y
  rts
}

    // code segment
.segment Code
  // conio_c64_init
// Set initial cursor position
// void conio_c64_init()
conio_c64_init: {

    // constants
  // Position cursor at current line
  .label BASIC_CURSOR_LINE = $d6

    // variables

    // [9] conio_c64_init::line#0 = *conio_c64_init::BASIC_CURSOR_LINE -- vbuxx=_deref_pbuc1 
  ldx.z BASIC_CURSOR_LINE
  // [10] if(conio_c64_init::line#0<$19) goto conio_c64_init::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b1
  // [12] phi from conio_c64_init to conio_c64_init::@1 [phi:conio_c64_init->conio_c64_init::@1]
  // [12] phi conio_c64_init::line#2 = $19-1 [phi:conio_c64_init->conio_c64_init::@1#0] -- vbuxx=vbuc1 
  ldx #$19-1
  // [11] phi from conio_c64_init to conio_c64_init::@2 [phi:conio_c64_init->conio_c64_init::@2]
  // conio_c64_init::@2
  // [12] phi from conio_c64_init::@2 to conio_c64_init::@1 [phi:conio_c64_init::@2->conio_c64_init::@1]
  // [12] phi conio_c64_init::line#2 = conio_c64_init::line#0 [phi:conio_c64_init::@2->conio_c64_init::@1#0] -- register_copy 
  // conio_c64_init::@1
__b1:
  // [13] gotoxy::y#2 = conio_c64_init::line#2
  // [14] call gotoxy
  // [85] phi from conio_c64_init::@1 to gotoxy [phi:conio_c64_init::@1->gotoxy]
  // [85] phi gotoxy::y#3 = gotoxy::y#2 [phi:conio_c64_init::@1->gotoxy#0] -- register_copy 
  jsr gotoxy
  // conio_c64_init::@return
  // [15] return 
  rts
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(__zp(2) void (*putc)(char), __zp($17) const char *s)
printf_str: {

    // constants

    // variables

  .label putc = $1a
  .label s = $1f
    // [123] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [123] phi printf_str::s#20 = printf_str::s#21 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [124] printf_str::c#1 = *printf_str::s#20 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [125] printf_str::s#0 = ++ printf_str::s#20 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [126] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [127] return 
  rts
  // printf_str::@2
__b2:
  // [128] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [129] callexecute *printf_str::putc#21  -- call__deref_pprz1 
  jsr icall3
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
icall3:
  jmp (putc)
}

    // code segment
.segment Code
  // printf_padding
// Print a padding char a number of times
// void printf_padding(__zp(2) void (*putc)(char), __zp($23) char pad, __zp($c) char length)
printf_padding: {

    // constants

    // variables

  .label putc = $1a
  .label pad = $1c
  .label length = $1d
  .label i = $1e
    // [332] phi from printf_padding to printf_padding::@1 [phi:printf_padding->printf_padding::@1]
  // [332] phi printf_padding::i#2 = 0 [phi:printf_padding->printf_padding::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // printf_padding::@1
__b1:
  // [333] if(printf_padding::i#2<printf_padding::length#4) goto printf_padding::@2 -- vbuz1_lt_vbuz2_then_la1 
  lda.z i
  cmp.z length
  bcc __b2
  // printf_padding::@return
  // [334] return 
  rts
  // printf_padding::@2
__b2:
  // [335] stackpush(char) = printf_padding::pad#5 -- _stackpushbyte_=vbuz1 
  lda.z pad
  pha
  // [336] callexecute *printf_padding::putc#5  -- call__deref_pprz1 
  jsr icall5
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_padding::@3
  // [338] printf_padding::i#1 = ++ printf_padding::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [332] phi from printf_padding::@3 to printf_padding::@1 [phi:printf_padding::@3->printf_padding::@1]
  // [332] phi printf_padding::i#2 = printf_padding::i#1 [phi:printf_padding::@3->printf_padding::@1#0] -- register_copy 
  jmp __b1
icall5:
  jmp (putc)
}

    // code segment
.segment Code
  // printf_slong
// Print a signed long using a specific format
// void printf_slong(void (*putc)(char), long value, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_slong: {

    // constants
  .const format_min_length = 0
  .const format_justify_left = 0
  .const format_zero_padding = 0
  .const format_upper_case = 0
  .const value = -main.sl
  // Format number into buffer
  .const uvalue = value
  .label putc = cputc

    // variables

    // [159] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // printf_slong::@1
  // [160] *((char *)&printf_buffer) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta printf_buffer
  // [161] phi from printf_slong::@1 to printf_slong::@2 [phi:printf_slong::@1->printf_slong::@2]
  // printf_slong::@2
  // [162] call ultoa
  // [279] phi from printf_slong::@2 to ultoa [phi:printf_slong::@2->ultoa]
  // [279] phi ultoa::value#10 = printf_slong::uvalue#0 [phi:printf_slong::@2->ultoa#0] -- vduz1=vduc1 
  lda #<uvalue
  sta.z ultoa.value
  lda #>uvalue
  sta.z ultoa.value+1
  lda #<uvalue>>$10
  sta.z ultoa.value+2
  lda #>uvalue>>$10
  sta.z ultoa.value+3
  jsr ultoa
  // printf_slong::@3
  // [163] printf_number_buffer::buffer_sign#0 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [164] call printf_number_buffer
// Print using format
  // [219] phi from printf_slong::@3 to printf_number_buffer [phi:printf_slong::@3->printf_number_buffer]
  // [219] phi printf_number_buffer::format_upper_case#10 = printf_slong::format_upper_case#0 [phi:printf_slong::@3->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #format_upper_case
  sta.z printf_number_buffer.format_upper_case
  // [219] phi printf_number_buffer::putc#10 = printf_slong::putc#0 [phi:printf_slong::@3->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_number_buffer.putc
  lda #>putc
  sta.z printf_number_buffer.putc+1
  // [219] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#0 [phi:printf_slong::@3->printf_number_buffer#2] -- register_copy 
  // [219] phi printf_number_buffer::format_zero_padding#10 = printf_slong::format_zero_padding#0 [phi:printf_slong::@3->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #format_zero_padding
  sta.z printf_number_buffer.format_zero_padding
  // [219] phi printf_number_buffer::format_justify_left#10 = printf_slong::format_justify_left#0 [phi:printf_slong::@3->printf_number_buffer#4] -- vbuz1=vbuc1 
  lda #format_justify_left
  sta.z printf_number_buffer.format_justify_left
  // [219] phi printf_number_buffer::format_min_length#10 = printf_slong::format_min_length#0 [phi:printf_slong::@3->printf_number_buffer#5] -- vbuxx=vbuc1 
  ldx #format_min_length
  jsr printf_number_buffer
  // printf_slong::@return
  // [165] return 
  rts
}

    // code segment
.segment Code
  // printf_ulong
// Print an unsigned int using a specific format
// void printf_ulong(void (*putc)(char), unsigned long uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_ulong: {

    // constants
  .const format_min_length = 0
  .const format_justify_left = 0
  .const format_zero_padding = 0
  .const format_upper_case = 0
  .label putc = cputc

    // variables

    // printf_ulong::@1
  // [167] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [168] call ultoa
// Format number into buffer
  // [279] phi from printf_ulong::@1 to ultoa [phi:printf_ulong::@1->ultoa]
  // [279] phi ultoa::value#10 = main::ul [phi:printf_ulong::@1->ultoa#0] -- vduz1=vduc1 
  lda #<main.ul
  sta.z ultoa.value
  lda #>main.ul
  sta.z ultoa.value+1
  lda #<main.ul>>$10
  sta.z ultoa.value+2
  lda #>main.ul>>$10
  sta.z ultoa.value+3
  jsr ultoa
  // printf_ulong::@2
  // [169] printf_number_buffer::buffer_sign#1 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [170] call printf_number_buffer
// Print using format
  // [219] phi from printf_ulong::@2 to printf_number_buffer [phi:printf_ulong::@2->printf_number_buffer]
  // [219] phi printf_number_buffer::format_upper_case#10 = printf_ulong::format_upper_case#0 [phi:printf_ulong::@2->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #format_upper_case
  sta.z printf_number_buffer.format_upper_case
  // [219] phi printf_number_buffer::putc#10 = printf_ulong::putc#0 [phi:printf_ulong::@2->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_number_buffer.putc
  lda #>putc
  sta.z printf_number_buffer.putc+1
  // [219] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#1 [phi:printf_ulong::@2->printf_number_buffer#2] -- register_copy 
  // [219] phi printf_number_buffer::format_zero_padding#10 = printf_ulong::format_zero_padding#0 [phi:printf_ulong::@2->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #format_zero_padding
  sta.z printf_number_buffer.format_zero_padding
  // [219] phi printf_number_buffer::format_justify_left#10 = printf_ulong::format_justify_left#0 [phi:printf_ulong::@2->printf_number_buffer#4] -- vbuz1=vbuc1 
  lda #format_justify_left
  sta.z printf_number_buffer.format_justify_left
  // [219] phi printf_number_buffer::format_min_length#10 = printf_ulong::format_min_length#0 [phi:printf_ulong::@2->printf_number_buffer#5] -- vbuxx=vbuc1 
  ldx #format_min_length
  jsr printf_number_buffer
  // printf_ulong::@return
  // [171] return 
  rts
}

    // code segment
.segment Code
  // printf_sint
// // Print a signed integer using a specific format
// void printf_sint(void (*putc)(char), int value, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_sint: {

    // constants
  .const format_min_length = 0
  .const format_justify_left = 0
  .const format_zero_padding = 0
  .const format_upper_case = 0
  .const value = -main.si
  // Format number into buffer
  .const uvalue = value
  .label putc = cputc

    // variables

    // [152] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // printf_sint::@1
  // [153] *((char *)&printf_buffer) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta printf_buffer
  // [154] phi from printf_sint::@1 to printf_sint::@2 [phi:printf_sint::@1->printf_sint::@2]
  // printf_sint::@2
  // [155] call utoa
  // [188] phi from printf_sint::@2 to utoa [phi:printf_sint::@2->utoa]
  // [188] phi utoa::value#10 = printf_sint::uvalue#0 [phi:printf_sint::@2->utoa#0] -- vwuz1=vwuc1 
  lda #<uvalue
  sta.z utoa.value
  lda #>uvalue
  sta.z utoa.value+1
  // [188] phi utoa::radix#2 = DECIMAL [phi:printf_sint::@2->utoa#1] -- vbuxx=vbuc1 
  ldx #DECIMAL
  jsr utoa
  // printf_sint::@3
  // [156] printf_number_buffer::buffer_sign#2 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [157] call printf_number_buffer
// Print using format
  // [219] phi from printf_sint::@3 to printf_number_buffer [phi:printf_sint::@3->printf_number_buffer]
  // [219] phi printf_number_buffer::format_upper_case#10 = printf_sint::format_upper_case#0 [phi:printf_sint::@3->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #format_upper_case
  sta.z printf_number_buffer.format_upper_case
  // [219] phi printf_number_buffer::putc#10 = printf_sint::putc#0 [phi:printf_sint::@3->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_number_buffer.putc
  lda #>putc
  sta.z printf_number_buffer.putc+1
  // [219] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#2 [phi:printf_sint::@3->printf_number_buffer#2] -- register_copy 
  // [219] phi printf_number_buffer::format_zero_padding#10 = printf_sint::format_zero_padding#0 [phi:printf_sint::@3->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #format_zero_padding
  sta.z printf_number_buffer.format_zero_padding
  // [219] phi printf_number_buffer::format_justify_left#10 = printf_sint::format_justify_left#0 [phi:printf_sint::@3->printf_number_buffer#4] -- vbuz1=vbuc1 
  lda #format_justify_left
  sta.z printf_number_buffer.format_justify_left
  // [219] phi printf_number_buffer::format_min_length#10 = printf_sint::format_min_length#0 [phi:printf_sint::@3->printf_number_buffer#5] -- vbuxx=vbuc1 
  ldx #format_min_length
  jsr printf_number_buffer
  // printf_sint::@return
  // [158] return 
  rts
}

    // code segment
.segment Code
  // printf_uint
// Print an unsigned int using a specific format
// void printf_uint(void (*putc)(char), __zp(2) unsigned int uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, __register(X) char format_radix)
printf_uint: {

    // constants

    // variables

  .label uvalue = $1a
    // printf_uint::@1
  // [132] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // void printf_uint(void (*putc)(char), unsigned int uvalue, struct printf_format_number format) {
  // Handle any sign
  lda #0
  sta printf_buffer
  // [133] utoa::value#2 = printf_uint::uvalue#2
  // [134] utoa::radix#1 = printf_uint::format_radix#2
  // [135] call utoa
// Format number into buffer
  // [188] phi from printf_uint::@1 to utoa [phi:printf_uint::@1->utoa]
  // [188] phi utoa::value#10 = utoa::value#2 [phi:printf_uint::@1->utoa#0] -- register_copy 
  // [188] phi utoa::radix#2 = utoa::radix#1 [phi:printf_uint::@1->utoa#1] -- register_copy 
  jsr utoa
  // printf_uint::@2
  // [136] printf_number_buffer::buffer_sign#3 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [137] call printf_number_buffer
// Print using format
  // [219] phi from printf_uint::@2 to printf_number_buffer [phi:printf_uint::@2->printf_number_buffer]
  // [219] phi printf_number_buffer::format_upper_case#10 = 0 [phi:printf_uint::@2->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #0
  sta.z printf_number_buffer.format_upper_case
  // [219] phi printf_number_buffer::putc#10 = &cputc [phi:printf_uint::@2->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_number_buffer.putc
  lda #>cputc
  sta.z printf_number_buffer.putc+1
  // [219] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#3 [phi:printf_uint::@2->printf_number_buffer#2] -- register_copy 
  // [219] phi printf_number_buffer::format_zero_padding#10 = 0 [phi:printf_uint::@2->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #0
  sta.z printf_number_buffer.format_zero_padding
  // [219] phi printf_number_buffer::format_justify_left#10 = 0 [phi:printf_uint::@2->printf_number_buffer#4] -- vbuz1=vbuc1 
  sta.z printf_number_buffer.format_justify_left
  // [219] phi printf_number_buffer::format_min_length#10 = 0 [phi:printf_uint::@2->printf_number_buffer#5] -- vbuxx=vbuc1 
  tax
  jsr printf_number_buffer
  // printf_uint::@return
  // [138] return 
  rts
}

    // code segment
.segment Code
  // printf_schar
// Print a signed char using a specific format
// void printf_schar(void (*putc)(char), signed char value, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_schar: {

    // constants
  .const format_min_length = 0
  .const format_justify_left = 0
  .const format_zero_padding = 0
  .const format_upper_case = 0
  .const value = -main.sc
  // Format number into buffer
  .const uvalue = value
  .label putc = cputc

    // variables

    // [139] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // printf_schar::@1
  // [140] *((char *)&printf_buffer) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta printf_buffer
  // [141] phi from printf_schar::@1 to printf_schar::@2 [phi:printf_schar::@1->printf_schar::@2]
  // printf_schar::@2
  // [142] call uctoa
  // [260] phi from printf_schar::@2 to uctoa [phi:printf_schar::@2->uctoa]
  // [260] phi uctoa::value#10 = printf_schar::uvalue#0 [phi:printf_schar::@2->uctoa#0] -- vbuxx=vbuc1 
  ldx #uvalue
  jsr uctoa
  // printf_schar::@3
  // [143] printf_number_buffer::buffer_sign#4 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [144] call printf_number_buffer
// Print using format
  // [219] phi from printf_schar::@3 to printf_number_buffer [phi:printf_schar::@3->printf_number_buffer]
  // [219] phi printf_number_buffer::format_upper_case#10 = printf_schar::format_upper_case#0 [phi:printf_schar::@3->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #format_upper_case
  sta.z printf_number_buffer.format_upper_case
  // [219] phi printf_number_buffer::putc#10 = printf_schar::putc#0 [phi:printf_schar::@3->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_number_buffer.putc
  lda #>putc
  sta.z printf_number_buffer.putc+1
  // [219] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#4 [phi:printf_schar::@3->printf_number_buffer#2] -- register_copy 
  // [219] phi printf_number_buffer::format_zero_padding#10 = printf_schar::format_zero_padding#0 [phi:printf_schar::@3->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #format_zero_padding
  sta.z printf_number_buffer.format_zero_padding
  // [219] phi printf_number_buffer::format_justify_left#10 = printf_schar::format_justify_left#0 [phi:printf_schar::@3->printf_number_buffer#4] -- vbuz1=vbuc1 
  lda #format_justify_left
  sta.z printf_number_buffer.format_justify_left
  // [219] phi printf_number_buffer::format_min_length#10 = printf_schar::format_min_length#0 [phi:printf_schar::@3->printf_number_buffer#5] -- vbuxx=vbuc1 
  ldx #format_min_length
  jsr printf_number_buffer
  // printf_schar::@return
  // [145] return 
  rts
}

    // code segment
.segment Code
  // printf_uchar
// Print an unsigned char using a specific format
// void printf_uchar(void (*putc)(char), char uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_uchar: {

    // constants
  .const format_min_length = 0
  .const format_justify_left = 0
  .const format_zero_padding = 0
  .const format_upper_case = 0
  .label putc = cputc

    // variables

    // printf_uchar::@1
  // [147] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [148] call uctoa
// Format number into buffer
  // [260] phi from printf_uchar::@1 to uctoa [phi:printf_uchar::@1->uctoa]
  // [260] phi uctoa::value#10 = main::uc [phi:printf_uchar::@1->uctoa#0] -- vbuxx=vbuc1 
  ldx #main.uc
  jsr uctoa
  // printf_uchar::@2
  // [149] printf_number_buffer::buffer_sign#5 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [150] call printf_number_buffer
// Print using format
  // [219] phi from printf_uchar::@2 to printf_number_buffer [phi:printf_uchar::@2->printf_number_buffer]
  // [219] phi printf_number_buffer::format_upper_case#10 = printf_uchar::format_upper_case#0 [phi:printf_uchar::@2->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #format_upper_case
  sta.z printf_number_buffer.format_upper_case
  // [219] phi printf_number_buffer::putc#10 = printf_uchar::putc#0 [phi:printf_uchar::@2->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_number_buffer.putc
  lda #>putc
  sta.z printf_number_buffer.putc+1
  // [219] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#5 [phi:printf_uchar::@2->printf_number_buffer#2] -- register_copy 
  // [219] phi printf_number_buffer::format_zero_padding#10 = printf_uchar::format_zero_padding#0 [phi:printf_uchar::@2->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #format_zero_padding
  sta.z printf_number_buffer.format_zero_padding
  // [219] phi printf_number_buffer::format_justify_left#10 = printf_uchar::format_justify_left#0 [phi:printf_uchar::@2->printf_number_buffer#4] -- vbuz1=vbuc1 
  lda #format_justify_left
  sta.z printf_number_buffer.format_justify_left
  // [219] phi printf_number_buffer::format_min_length#10 = printf_uchar::format_min_length#0 [phi:printf_uchar::@2->printf_number_buffer#5] -- vbuxx=vbuc1 
  ldx #format_min_length
  jsr printf_number_buffer
  // printf_uchar::@return
  // [151] return 
  rts
}

    // code segment
.segment Code
  // printf_number_buffer
// Print the contents of the number buffer using a specific format.
// This handles minimum length, zero-filling, and left/right justification from the format
// void printf_number_buffer(__zp(2) void (*putc)(char), __zp($20) char buffer_sign, char *buffer_digits, __register(X) char format_min_length, __zp($2c) char format_justify_left, char format_sign_always, __zp($22) char format_zero_padding, __zp($24) char format_upper_case, char format_radix)
printf_number_buffer: {

    // constants

    // variables

  .label putc = $1a
  .label padding = $2b
  .label printf_number_buffer__19 = $16
  .label format_upper_case = $2c
  .label format_justify_left = $29
  .label format_zero_padding = $2a
  .label buffer_sign = $2d
    // [220] if(0==printf_number_buffer::format_min_length#10) goto printf_number_buffer::@1 -- 0_eq_vbuxx_then_la1 
  cpx #0
  beq __b6
  // [221] phi from printf_number_buffer to printf_number_buffer::@6 [phi:printf_number_buffer->printf_number_buffer::@6]
  // printf_number_buffer::@6
  // [222] call strlen
  // [325] phi from printf_number_buffer::@6 to strlen [phi:printf_number_buffer::@6->strlen]
  jsr strlen
  // [223] strlen::return#2 = strlen::len#2
  // printf_number_buffer::@14
  // [224] printf_number_buffer::$19 = strlen::return#2
  // [225] printf_number_buffer::len#0 = (signed char)printf_number_buffer::$19 -- vbsyy=_sbyte_vwuz1 
  // There is a minimum length - work out the padding
  ldy.z printf_number_buffer__19
  // [226] if(0==printf_number_buffer::buffer_sign#10) goto printf_number_buffer::@13 -- 0_eq_vbuz1_then_la1 
  lda.z buffer_sign
  beq __b13
  // printf_number_buffer::@7
  // [227] printf_number_buffer::len#1 = ++ printf_number_buffer::len#0 -- vbsyy=_inc_vbsyy 
  iny
  // [228] phi from printf_number_buffer::@14 printf_number_buffer::@7 to printf_number_buffer::@13 [phi:printf_number_buffer::@14/printf_number_buffer::@7->printf_number_buffer::@13]
  // [228] phi printf_number_buffer::len#2 = printf_number_buffer::len#0 [phi:printf_number_buffer::@14/printf_number_buffer::@7->printf_number_buffer::@13#0] -- register_copy 
  // printf_number_buffer::@13
__b13:
  // [229] printf_number_buffer::padding#1 = (signed char)printf_number_buffer::format_min_length#10 - printf_number_buffer::len#2 -- vbsz1=vbsxx_minus_vbsyy 
  txa
  sty.z $ff
  sec
  sbc.z $ff
  sta.z padding
  // [230] if(printf_number_buffer::padding#1>=0) goto printf_number_buffer::@21 -- vbsz1_ge_0_then_la1 
  cmp #0
  bpl __b1
  // [232] phi from printf_number_buffer printf_number_buffer::@13 to printf_number_buffer::@1 [phi:printf_number_buffer/printf_number_buffer::@13->printf_number_buffer::@1]
__b6:
  // [232] phi printf_number_buffer::padding#10 = 0 [phi:printf_number_buffer/printf_number_buffer::@13->printf_number_buffer::@1#0] -- vbsz1=vbsc1 
  lda #0
  sta.z padding
  // [231] phi from printf_number_buffer::@13 to printf_number_buffer::@21 [phi:printf_number_buffer::@13->printf_number_buffer::@21]
  // printf_number_buffer::@21
  // [232] phi from printf_number_buffer::@21 to printf_number_buffer::@1 [phi:printf_number_buffer::@21->printf_number_buffer::@1]
  // [232] phi printf_number_buffer::padding#10 = printf_number_buffer::padding#1 [phi:printf_number_buffer::@21->printf_number_buffer::@1#0] -- register_copy 
  // printf_number_buffer::@1
__b1:
  // [233] if(0!=printf_number_buffer::format_justify_left#10) goto printf_number_buffer::@2 -- 0_neq_vbuz1_then_la1 
  lda.z format_justify_left
  bne __b2
  // printf_number_buffer::@17
  // [234] if(0!=printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@2 -- 0_neq_vbuz1_then_la1 
  lda.z format_zero_padding
  bne __b2
  // printf_number_buffer::@16
  // [235] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@8 -- 0_neq_vbsz1_then_la1 
  lda.z padding
  cmp #0
  bne __b8
  jmp __b2
  // printf_number_buffer::@8
__b8:
  // [236] printf_padding::putc#0 = printf_number_buffer::putc#10
  // [237] printf_padding::length#0 = (char)printf_number_buffer::padding#10 -- vbuz1=vbuz2 
  lda.z padding
  sta.z printf_padding.length
  // [238] call printf_padding
  // [331] phi from printf_number_buffer::@8 to printf_padding [phi:printf_number_buffer::@8->printf_padding]
  // [331] phi printf_padding::putc#5 = printf_padding::putc#0 [phi:printf_number_buffer::@8->printf_padding#0] -- register_copy 
  // [331] phi printf_padding::pad#5 = ' ' [phi:printf_number_buffer::@8->printf_padding#1] -- vbuz1=vbuc1 
  lda #' '
  sta.z printf_padding.pad
  // [331] phi printf_padding::length#4 = printf_padding::length#0 [phi:printf_number_buffer::@8->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@2
__b2:
  // [239] if(0==printf_number_buffer::buffer_sign#10) goto printf_number_buffer::@3 -- 0_eq_vbuz1_then_la1 
  lda.z buffer_sign
  beq __b3
  // printf_number_buffer::@9
  // [240] stackpush(char) = printf_number_buffer::buffer_sign#10 -- _stackpushbyte_=vbuz1 
  pha
  // [241] callexecute *printf_number_buffer::putc#10  -- call__deref_pprz1 
  jsr icall4
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_number_buffer::@3
__b3:
  // [243] if(0==printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@4 -- 0_eq_vbuz1_then_la1 
  lda.z format_zero_padding
  beq __b4
  // printf_number_buffer::@18
  // [244] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@10 -- 0_neq_vbsz1_then_la1 
  lda.z padding
  cmp #0
  bne __b10
  jmp __b4
  // printf_number_buffer::@10
__b10:
  // [245] printf_padding::putc#1 = printf_number_buffer::putc#10
  // [246] printf_padding::length#1 = (char)printf_number_buffer::padding#10 -- vbuz1=vbuz2 
  lda.z padding
  sta.z printf_padding.length
  // [247] call printf_padding
  // [331] phi from printf_number_buffer::@10 to printf_padding [phi:printf_number_buffer::@10->printf_padding]
  // [331] phi printf_padding::putc#5 = printf_padding::putc#1 [phi:printf_number_buffer::@10->printf_padding#0] -- register_copy 
  // [331] phi printf_padding::pad#5 = '0' [phi:printf_number_buffer::@10->printf_padding#1] -- vbuz1=vbuc1 
  lda #'0'
  sta.z printf_padding.pad
  // [331] phi printf_padding::length#4 = printf_padding::length#1 [phi:printf_number_buffer::@10->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@4
__b4:
  // [248] if(0==printf_number_buffer::format_upper_case#10) goto printf_number_buffer::@5 -- 0_eq_vbuz1_then_la1 
  lda.z format_upper_case
  beq __b5
  // [249] phi from printf_number_buffer::@4 to printf_number_buffer::@11 [phi:printf_number_buffer::@4->printf_number_buffer::@11]
  // printf_number_buffer::@11
  // [250] call strupr
  // [339] phi from printf_number_buffer::@11 to strupr [phi:printf_number_buffer::@11->strupr]
  jsr strupr
  // printf_number_buffer::@5
__b5:
  // [251] printf_str::putc#0 = printf_number_buffer::putc#10
  // [252] call printf_str
  // [122] phi from printf_number_buffer::@5 to printf_str [phi:printf_number_buffer::@5->printf_str]
  // [122] phi printf_str::putc#21 = printf_str::putc#0 [phi:printf_number_buffer::@5->printf_str#0] -- register_copy 
  // [122] phi printf_str::s#21 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:printf_number_buffer::@5->printf_str#1] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_str.s
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_str.s+1
  jsr printf_str
  // printf_number_buffer::@15
  // [253] if(0==printf_number_buffer::format_justify_left#10) goto printf_number_buffer::@return -- 0_eq_vbuz1_then_la1 
  lda.z format_justify_left
  beq __breturn
  // printf_number_buffer::@20
  // [254] if(0!=printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@return -- 0_neq_vbuz1_then_la1 
  lda.z format_zero_padding
  bne __breturn
  // printf_number_buffer::@19
  // [255] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@12 -- 0_neq_vbsz1_then_la1 
  lda.z padding
  cmp #0
  bne __b12
  rts
  // printf_number_buffer::@12
__b12:
  // [256] printf_padding::putc#2 = printf_number_buffer::putc#10
  // [257] printf_padding::length#2 = (char)printf_number_buffer::padding#10 -- vbuz1=vbuz2 
  lda.z padding
  sta.z printf_padding.length
  // [258] call printf_padding
  // [331] phi from printf_number_buffer::@12 to printf_padding [phi:printf_number_buffer::@12->printf_padding]
  // [331] phi printf_padding::putc#5 = printf_padding::putc#2 [phi:printf_number_buffer::@12->printf_padding#0] -- register_copy 
  // [331] phi printf_padding::pad#5 = ' ' [phi:printf_number_buffer::@12->printf_padding#1] -- vbuz1=vbuc1 
  lda #' '
  sta.z printf_padding.pad
  // [331] phi printf_padding::length#4 = printf_padding::length#2 [phi:printf_number_buffer::@12->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@return
__breturn:
  // [259] return 
  rts
icall4:
  jmp (putc)
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const ui = $162e
  .label sc = -$c
  .label uc = $22
  .label si = -$4d2
  .label sl = -$1e240
  .label ul = $8aa52

    // variables

  .label c = $2e
    // [29] call clrscr
  // [106] phi from main to clrscr [phi:main->clrscr]
  jsr clrscr
  // main::@1
  // [30] main::c = 'x' -- vbuz1=vbuc1 
  lda #'x'
  sta.z c
  // [31] call printf_str
  // [122] phi from main::@1 to printf_str [phi:main::@1->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@1->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s [phi:main::@1->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // main::@2
  // [32] stackpush(char) = main::c -- _stackpushbyte_=vbuz1 
  lda.z c
  pha
  // [33] callexecute cputc  -- call_vprc1 
  jsr cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [35] call printf_str
  // [122] phi from main::@2 to printf_str [phi:main::@2->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@2->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s1 [phi:main::@2->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [36] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [37] call printf_str
  // [122] phi from main::@3 to printf_str [phi:main::@3->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@3->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s2 [phi:main::@3->printf_str#1] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // [38] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [39] call printf_uint
  // [131] phi from main::@4 to printf_uint [phi:main::@4->printf_uint]
  // [131] phi printf_uint::format_radix#2 = HEXADECIMAL [phi:main::@4->printf_uint#0] -- vbuxx=vbuc1 
  ldx #HEXADECIMAL
  // [131] phi printf_uint::uvalue#2 = (unsigned int)&main::c [phi:main::@4->printf_uint#1] -- vwuz1=vwuc1 
  lda #<c
  sta.z printf_uint.uvalue
  lda #>c
  sta.z printf_uint.uvalue+1
  jsr printf_uint
  // [40] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [41] call printf_str
  // [122] phi from main::@5 to printf_str [phi:main::@5->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@5->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s1 [phi:main::@5->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [42] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [43] call printf_str
  // [122] phi from main::@6 to printf_str [phi:main::@6->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@6->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s4 [phi:main::@6->printf_str#1] -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_str.s
  lda #>s4
  sta.z printf_str.s+1
  jsr printf_str
  // main::@7
  // [44] stackpush(char) = '%' -- _stackpushbyte_=vbuc1 
  lda #'%'
  pha
  // [45] callexecute cputc  -- call_vprc1 
  jsr cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [47] call printf_str
  // [122] phi from main::@7 to printf_str [phi:main::@7->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@7->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s1 [phi:main::@7->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [48] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [49] call printf_str
  // [122] phi from main::@8 to printf_str [phi:main::@8->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@8->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s6 [phi:main::@8->printf_str#1] -- pbuz1=pbuc1 
  lda #<s6
  sta.z printf_str.s
  lda #>s6
  sta.z printf_str.s+1
  jsr printf_str
  // [50] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [51] call printf_schar
  jsr printf_schar
  // [52] phi from main::@9 to main::@10 [phi:main::@9->main::@10]
  // main::@10
  // [53] call printf_str
  // [122] phi from main::@10 to printf_str [phi:main::@10->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@10->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s1 [phi:main::@10->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [54] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [55] call printf_str
  // [122] phi from main::@11 to printf_str [phi:main::@11->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@11->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s8 [phi:main::@11->printf_str#1] -- pbuz1=pbuc1 
  lda #<s8
  sta.z printf_str.s
  lda #>s8
  sta.z printf_str.s+1
  jsr printf_str
  // [56] phi from main::@11 to main::@12 [phi:main::@11->main::@12]
  // main::@12
  // [57] call printf_uchar
  // [146] phi from main::@12 to printf_uchar [phi:main::@12->printf_uchar]
  jsr printf_uchar
  // [58] phi from main::@12 to main::@13 [phi:main::@12->main::@13]
  // main::@13
  // [59] call printf_str
  // [122] phi from main::@13 to printf_str [phi:main::@13->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@13->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s1 [phi:main::@13->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [60] phi from main::@13 to main::@14 [phi:main::@13->main::@14]
  // main::@14
  // [61] call printf_str
  // [122] phi from main::@14 to printf_str [phi:main::@14->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@14->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s10 [phi:main::@14->printf_str#1] -- pbuz1=pbuc1 
  lda #<s10
  sta.z printf_str.s
  lda #>s10
  sta.z printf_str.s+1
  jsr printf_str
  // [62] phi from main::@14 to main::@15 [phi:main::@14->main::@15]
  // main::@15
  // [63] call printf_sint
  jsr printf_sint
  // [64] phi from main::@15 to main::@16 [phi:main::@15->main::@16]
  // main::@16
  // [65] call printf_str
  // [122] phi from main::@16 to printf_str [phi:main::@16->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@16->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s1 [phi:main::@16->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [66] phi from main::@16 to main::@17 [phi:main::@16->main::@17]
  // main::@17
  // [67] call printf_str
  // [122] phi from main::@17 to printf_str [phi:main::@17->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@17->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s12 [phi:main::@17->printf_str#1] -- pbuz1=pbuc1 
  lda #<s12
  sta.z printf_str.s
  lda #>s12
  sta.z printf_str.s+1
  jsr printf_str
  // [68] phi from main::@17 to main::@18 [phi:main::@17->main::@18]
  // main::@18
  // [69] call printf_uint
  // [131] phi from main::@18 to printf_uint [phi:main::@18->printf_uint]
  // [131] phi printf_uint::format_radix#2 = DECIMAL [phi:main::@18->printf_uint#0] -- vbuxx=vbuc1 
  ldx #DECIMAL
  // [131] phi printf_uint::uvalue#2 = main::ui [phi:main::@18->printf_uint#1] -- vwuz1=vwuc1 
  lda #<ui
  sta.z printf_uint.uvalue
  lda #>ui
  sta.z printf_uint.uvalue+1
  jsr printf_uint
  // [70] phi from main::@18 to main::@19 [phi:main::@18->main::@19]
  // main::@19
  // [71] call printf_str
  // [122] phi from main::@19 to printf_str [phi:main::@19->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@19->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s1 [phi:main::@19->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [72] phi from main::@19 to main::@20 [phi:main::@19->main::@20]
  // main::@20
  // [73] call printf_str
  // [122] phi from main::@20 to printf_str [phi:main::@20->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@20->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s14 [phi:main::@20->printf_str#1] -- pbuz1=pbuc1 
  lda #<s14
  sta.z printf_str.s
  lda #>s14
  sta.z printf_str.s+1
  jsr printf_str
  // [74] phi from main::@20 to main::@21 [phi:main::@20->main::@21]
  // main::@21
  // [75] call printf_slong
  jsr printf_slong
  // [76] phi from main::@21 to main::@22 [phi:main::@21->main::@22]
  // main::@22
  // [77] call printf_str
  // [122] phi from main::@22 to printf_str [phi:main::@22->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@22->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s1 [phi:main::@22->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [78] phi from main::@22 to main::@23 [phi:main::@22->main::@23]
  // main::@23
  // [79] call printf_str
  // [122] phi from main::@23 to printf_str [phi:main::@23->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@23->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s16 [phi:main::@23->printf_str#1] -- pbuz1=pbuc1 
  lda #<s16
  sta.z printf_str.s
  lda #>s16
  sta.z printf_str.s+1
  jsr printf_str
  // [80] phi from main::@23 to main::@24 [phi:main::@23->main::@24]
  // main::@24
  // [81] call printf_ulong
  // [166] phi from main::@24 to printf_ulong [phi:main::@24->printf_ulong]
  jsr printf_ulong
  // [82] phi from main::@24 to main::@25 [phi:main::@24->main::@25]
  // main::@25
  // [83] call printf_str
  // [122] phi from main::@25 to printf_str [phi:main::@25->printf_str]
  // [122] phi printf_str::putc#21 = &cputc [phi:main::@25->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [122] phi printf_str::s#21 = main::s1 [phi:main::@25->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // main::@return
  // [84] return 
  rts
.segment Data
  s: .text "A char: "
  .byte 0
.segment Data
  s1: .text @"\n"
  .byte 0
.segment Data
  s2: .text "A pointer: "
  .byte 0
.segment Data
  s4: .text "A percent: "
  .byte 0
.segment Data
  s6: .text "A signed char: "
  .byte 0
.segment Data
  s8: .text "An unsigned char: "
  .byte 0
.segment Data
  s10: .text "A signed int: "
  .byte 0
.segment Data
  s12: .text "An unsigned int: "
  .byte 0
.segment Data
  s14: .text "A signed long: "
  .byte 0
.segment Data
  s16: .text "An unsigned long: "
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
  // [1] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [2] conio_cursor_y = 0 -- vbuz1=vbuc1 
  sta.z conio_cursor_y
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
  // [5] call conio_c64_init
  jsr conio_c64_init
  // [6] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [7] call main
  // [28] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // The digits used for numbers
  DIGITS: .text "0123456789abcdef"
.segment Data
  // Values of decimal digits
  RADIX_DECIMAL_VALUES_CHAR: .byte $64, $a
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
  // Buffer used for stringified number being printed
  printf_buffer: .fill SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER, 0

