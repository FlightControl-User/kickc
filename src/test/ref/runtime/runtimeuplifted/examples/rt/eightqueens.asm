  .cpu _6502NoIllegals// Runtime test platform linker for C64 without BASIC upstart
.file [name="eightqueens.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Entry, Code, Data"]
.segmentdef Entry [start=$0801]
.segmentdef Code [startAfter="Entry"]
.segmentdef Data [startAfter="Code"]
.segment Entry
  jsr __start
  brk
.segment Code


    // File Comments
// N Queens Problem in C Using Backtracking
//
// N Queens Problem is a famous puzzle in which n-queens are to be placed on a nxn chess board such that no two queens are in the same row, column or diagonal.
//
// This is an iterative solution.
  // Global constants and variables

    // constants
  .label LIGHT_BLUE = $e
  .label OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS = 1
  .label STACK_BASE = $103
  .label SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER = $c
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400

    // variables

  .label conio_cursor_x = 2
  .label conio_cursor_y = 3
  .label conio_line_color = 4
  .label conio_line_text = 6
  .label conio_scroll_enable = 8
  .label conio_textcolor = 9
  .label count = $a
    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp($20) void *destination, __zp($1e) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label destination = $20
  .label dst = $20
  .label source = $1e
  .label src = $1e
  .label src_end = $28
    // [269] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [270] memcpy::src#4 = (char *)memcpy::source#2
  // [271] memcpy::dst#4 = (char *)memcpy::destination#2
  // [272] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [272] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [272] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [273] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [274] return 
  rts
  // memcpy::@2
__b2:
  // [275] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [276] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [277] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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
// void * memset(__zp($1e) void *str, __register(X) char c, unsigned int num)
memset: {

    // constants

    // variables

  .label dst = $1e
  .label end = $20
  .label str = $1e
    // memset::@1
  // [279] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [280] memset::dst#4 = (char *)memset::str#3
  // [281] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [281] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [282] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [283] return 
  rts
  // memset::@3
__b3:
  // [284] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [285] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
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
// __zp(3) unsigned int strlen(__zp(5) char *str)
strlen: {

    // constants

    // variables

  .label len = $18
  .label return = $18
  .label str = $1a
    // [294] phi from strlen to strlen::@1 [phi:strlen->strlen::@1]
  // [294] phi strlen::len#2 = 0 [phi:strlen->strlen::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z len
  sta.z len+1
  // [294] phi strlen::str#2 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:strlen->strlen::@1#1] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str+1
  // strlen::@1
__b1:
  // [295] if(0!=*strlen::str#2) goto strlen::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // strlen::@return
  // [296] return 
  rts
  // strlen::@2
__b2:
  // [297] strlen::len#1 = ++ strlen::len#2 -- vwuz1=_inc_vwuz1 
  inc.z len
  bne !+
  inc.z len+1
!:
  // [298] strlen::str#0 = ++ strlen::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [294] phi from strlen::@2 to strlen::@1 [phi:strlen::@2->strlen::@1]
  // [294] phi strlen::len#2 = strlen::len#1 [phi:strlen::@2->strlen::@1#0] -- register_copy 
  // [294] phi strlen::str#2 = strlen::str#0 [phi:strlen::@2->strlen::@1#1] -- register_copy 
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

    // [331] if(toupper::ch#0<'a') goto toupper::@return -- vbuaa_lt_vbuc1_then_la1 
  cmp #'a'
  bcc __breturn
  // toupper::@2
  // [332] if(toupper::ch#0<='z') goto toupper::@1 -- vbuaa_le_vbuc1_then_la1 
  cmp #'z'
  bcc __b1
  beq __b1
  // [334] phi from toupper toupper::@1 toupper::@2 to toupper::@return [phi:toupper/toupper::@1/toupper::@2->toupper::@return]
  // [334] phi toupper::return#2 = toupper::ch#0 [phi:toupper/toupper::@1/toupper::@2->toupper::@return#0] -- register_copy 
  rts
  // toupper::@1
__b1:
  // [333] toupper::return#0 = toupper::ch#0 + 'A'-'a' -- vbuaa=vbuaa_plus_vbuc1 
  clc
  adc #'A'-'a'
  // toupper::@return
__breturn:
  // [335] return 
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
    // [308] phi from strupr to strupr::@1 [phi:strupr->strupr::@1]
  // [308] phi strupr::src#2 = strupr::str#0 [phi:strupr->strupr::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z src
  lda #>str
  sta.z src+1
  // strupr::@1
__b1:
  // [309] if(0!=*strupr::src#2) goto strupr::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (src),y
  cmp #0
  bne __b2
  // strupr::@return
  // [310] return 
  rts
  // strupr::@2
__b2:
  // [311] toupper::ch#0 = *strupr::src#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (src),y
  // [312] call toupper
  jsr toupper
  // [313] toupper::return#3 = toupper::return#2
  // strupr::@3
  // [314] strupr::$0 = toupper::return#3
  // [315] *strupr::src#2 = strupr::$0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (src),y
  // [316] strupr::src#1 = ++ strupr::src#2 -- pbuz1=_inc_pbuz1 
  inc.z src
  bne !+
  inc.z src+1
!:
  // [308] phi from strupr::@3 to strupr::@1 [phi:strupr::@3->strupr::@1]
  // [308] phi strupr::src#2 = strupr::src#1 [phi:strupr::@3->strupr::@1#0] -- register_copy 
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
// void utoa(__zp($13) unsigned int value, __zp(5) char *buffer, char radix)
utoa: {

    // constants
  .const max_digits = 5

    // variables

  .label buffer = $1a
  .label digit = $28
  .label digit_value = $18
  .label value = $e
    // [139] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
  // [139] phi utoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:utoa->utoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [139] phi utoa::started#2 = 0 [phi:utoa->utoa::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [139] phi utoa::value#2 = printf_uint::uvalue#0 [phi:utoa->utoa::@1#2] -- vwuz1=vwuc1 
  lda #<printf_uint.uvalue
  sta.z value
  lda #>printf_uint.uvalue
  sta.z value+1
  // [139] phi utoa::digit#2 = 0 [phi:utoa->utoa::@1#3] -- vbuz1=vbuc1 
  txa
  sta.z digit
  // utoa::@1
__b1:
  // [140] if(utoa::digit#2<utoa::max_digits#1-1) goto utoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #max_digits-1
  bcc __b2
  // utoa::@3
  // [141] utoa::$11 = (char)utoa::value#2 -- vbuxx=_byte_vwuz1 
  ldx.z value
  // [142] *utoa::buffer#11 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [143] utoa::buffer#3 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [144] *utoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // utoa::@return
  // [145] return 
  rts
  // utoa::@2
__b2:
  // [146] utoa::$10 = utoa::digit#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z digit
  asl
  // [147] utoa::digit_value#0 = RADIX_DECIMAL_VALUES[utoa::$10] -- vwuz1=pwuc1_derefidx_vbuaa 
  tay
  lda RADIX_DECIMAL_VALUES,y
  sta.z digit_value
  lda RADIX_DECIMAL_VALUES+1,y
  sta.z digit_value+1
  // [148] if(0!=utoa::started#2) goto utoa::@5 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b5
  // utoa::@7
  // [149] if(utoa::value#2>=utoa::digit_value#0) goto utoa::@5 -- vwuz1_ge_vwuz2_then_la1 
  cmp.z value+1
  bne !+
  lda.z digit_value
  cmp.z value
  beq __b5
!:
  bcc __b5
  // [150] phi from utoa::@7 to utoa::@4 [phi:utoa::@7->utoa::@4]
  // [150] phi utoa::buffer#14 = utoa::buffer#11 [phi:utoa::@7->utoa::@4#0] -- register_copy 
  // [150] phi utoa::started#4 = utoa::started#2 [phi:utoa::@7->utoa::@4#1] -- register_copy 
  // [150] phi utoa::value#6 = utoa::value#2 [phi:utoa::@7->utoa::@4#2] -- register_copy 
  // utoa::@4
__b4:
  // [151] utoa::digit#1 = ++ utoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [139] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
  // [139] phi utoa::buffer#11 = utoa::buffer#14 [phi:utoa::@4->utoa::@1#0] -- register_copy 
  // [139] phi utoa::started#2 = utoa::started#4 [phi:utoa::@4->utoa::@1#1] -- register_copy 
  // [139] phi utoa::value#2 = utoa::value#6 [phi:utoa::@4->utoa::@1#2] -- register_copy 
  // [139] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@4->utoa::@1#3] -- register_copy 
  jmp __b1
  // utoa::@5
__b5:
  // [152] utoa_append::buffer#0 = utoa::buffer#11
  // [153] utoa_append::value#0 = utoa::value#2
  // [154] utoa_append::sub#0 = utoa::digit_value#0
  // [155] call utoa_append
  // [286] phi from utoa::@5 to utoa_append [phi:utoa::@5->utoa_append]
  jsr utoa_append
  // [156] utoa_append::return#0 = utoa_append::value#2
  // utoa::@6
  // [157] utoa::value#0 = utoa_append::return#0
  // [158] utoa::buffer#4 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [150] phi from utoa::@6 to utoa::@4 [phi:utoa::@6->utoa::@4]
  // [150] phi utoa::buffer#14 = utoa::buffer#4 [phi:utoa::@6->utoa::@4#0] -- register_copy 
  // [150] phi utoa::started#4 = 1 [phi:utoa::@6->utoa::@4#1] -- vbuxx=vbuc1 
  ldx #1
  // [150] phi utoa::value#6 = utoa::value#0 [phi:utoa::@6->utoa::@4#2] -- register_copy 
  jmp __b4
}

    // code segment
.segment Code
  // ultoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void ultoa(__zp(8) unsigned long value, __zp($13) char *buffer, char radix)
ultoa: {

    // constants

    // variables

  .label buffer = $e
  .label digit = $1f
  .label digit_value = $14
  .label value = $10
    // [248] phi from ultoa to ultoa::@1 [phi:ultoa->ultoa::@1]
  // [248] phi ultoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:ultoa->ultoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [248] phi ultoa::started#2 = 0 [phi:ultoa->ultoa::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [248] phi ultoa::value#2 = ultoa::value#1 [phi:ultoa->ultoa::@1#2] -- register_copy 
  // [248] phi ultoa::digit#2 = 0 [phi:ultoa->ultoa::@1#3] -- vbuz1=vbuc1 
  txa
  sta.z digit
  // ultoa::@1
__b1:
  // [249] if(ultoa::digit#2<$a-1) goto ultoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #$a-1
  bcc __b2
  // ultoa::@3
  // [250] ultoa::$11 = (char)ultoa::value#2 -- vbuaa=_byte_vduz1 
  lda.z value
  // [251] *ultoa::buffer#11 = DIGITS[ultoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuaa 
  tay
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // [252] ultoa::buffer#3 = ++ ultoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [253] *ultoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // ultoa::@return
  // [254] return 
  rts
  // ultoa::@2
__b2:
  // [255] ultoa::$10 = ultoa::digit#2 << 2 -- vbuaa=vbuz1_rol_2 
  lda.z digit
  asl
  asl
  // [256] ultoa::digit_value#0 = RADIX_DECIMAL_VALUES_LONG[ultoa::$10] -- vduz1=pduc1_derefidx_vbuaa 
  tay
  lda RADIX_DECIMAL_VALUES_LONG,y
  sta.z digit_value
  lda RADIX_DECIMAL_VALUES_LONG+1,y
  sta.z digit_value+1
  lda RADIX_DECIMAL_VALUES_LONG+2,y
  sta.z digit_value+2
  lda RADIX_DECIMAL_VALUES_LONG+3,y
  sta.z digit_value+3
  // [257] if(0!=ultoa::started#2) goto ultoa::@5 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b5
  // ultoa::@7
  // [258] if(ultoa::value#2>=ultoa::digit_value#0) goto ultoa::@5 -- vduz1_ge_vduz2_then_la1 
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
  // [259] phi from ultoa::@7 to ultoa::@4 [phi:ultoa::@7->ultoa::@4]
  // [259] phi ultoa::buffer#14 = ultoa::buffer#11 [phi:ultoa::@7->ultoa::@4#0] -- register_copy 
  // [259] phi ultoa::started#4 = ultoa::started#2 [phi:ultoa::@7->ultoa::@4#1] -- register_copy 
  // [259] phi ultoa::value#6 = ultoa::value#2 [phi:ultoa::@7->ultoa::@4#2] -- register_copy 
  // ultoa::@4
__b4:
  // [260] ultoa::digit#1 = ++ ultoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [248] phi from ultoa::@4 to ultoa::@1 [phi:ultoa::@4->ultoa::@1]
  // [248] phi ultoa::buffer#11 = ultoa::buffer#14 [phi:ultoa::@4->ultoa::@1#0] -- register_copy 
  // [248] phi ultoa::started#2 = ultoa::started#4 [phi:ultoa::@4->ultoa::@1#1] -- register_copy 
  // [248] phi ultoa::value#2 = ultoa::value#6 [phi:ultoa::@4->ultoa::@1#2] -- register_copy 
  // [248] phi ultoa::digit#2 = ultoa::digit#1 [phi:ultoa::@4->ultoa::@1#3] -- register_copy 
  jmp __b1
  // ultoa::@5
__b5:
  // [261] ultoa_append::buffer#0 = ultoa::buffer#11
  // [262] ultoa_append::value#0 = ultoa::value#2
  // [263] ultoa_append::sub#0 = ultoa::digit_value#0
  // [264] call ultoa_append
  // [324] phi from ultoa::@5 to ultoa_append [phi:ultoa::@5->ultoa_append]
  jsr ultoa_append
  // [265] ultoa_append::return#0 = ultoa_append::value#2
  // ultoa::@6
  // [266] ultoa::value#0 = ultoa_append::return#0
  // [267] ultoa::buffer#4 = ++ ultoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [259] phi from ultoa::@6 to ultoa::@4 [phi:ultoa::@6->ultoa::@4]
  // [259] phi ultoa::buffer#14 = ultoa::buffer#4 [phi:ultoa::@6->ultoa::@4#0] -- register_copy 
  // [259] phi ultoa::started#4 = 1 [phi:ultoa::@6->ultoa::@4#1] -- vbuxx=vbuc1 
  ldx #1
  // [259] phi ultoa::value#6 = ultoa::value#0 [phi:ultoa::@6->ultoa::@4#2] -- register_copy 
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
// void uctoa(__register(X) char value, __zp(3) char *buffer, char radix)
uctoa: {

    // constants

    // variables

  .label buffer = $18
  .label digit = $21
  .label digit_value = $1d
  .label started = $23
    // [337] phi from uctoa to uctoa::@1 [phi:uctoa->uctoa::@1]
  // [337] phi uctoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:uctoa->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [337] phi uctoa::started#2 = 0 [phi:uctoa->uctoa::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z started
  // [337] phi uctoa::value#2 = uctoa::value#1 [phi:uctoa->uctoa::@1#2] -- register_copy 
  // [337] phi uctoa::digit#2 = 0 [phi:uctoa->uctoa::@1#3] -- vbuz1=vbuc1 
  sta.z digit
  // uctoa::@1
__b1:
  // [338] if(uctoa::digit#2<2-1) goto uctoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #2-1
  bcc __b2
  // uctoa::@3
  // [339] *uctoa::buffer#11 = DIGITS[uctoa::value#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [340] uctoa::buffer#3 = ++ uctoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [341] *uctoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // uctoa::@return
  // [342] return 
  rts
  // uctoa::@2
__b2:
  // [343] uctoa::digit_value#0 = RADIX_HEXADECIMAL_VALUES_CHAR[uctoa::digit#2] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z digit
  lda RADIX_HEXADECIMAL_VALUES_CHAR,y
  sta.z digit_value
  // [344] if(0!=uctoa::started#2) goto uctoa::@5 -- 0_neq_vbuz1_then_la1 
  lda.z started
  bne __b5
  // uctoa::@7
  // [345] if(uctoa::value#2>=uctoa::digit_value#0) goto uctoa::@5 -- vbuxx_ge_vbuz1_then_la1 
  cpx.z digit_value
  bcs __b5
  // [346] phi from uctoa::@7 to uctoa::@4 [phi:uctoa::@7->uctoa::@4]
  // [346] phi uctoa::buffer#14 = uctoa::buffer#11 [phi:uctoa::@7->uctoa::@4#0] -- register_copy 
  // [346] phi uctoa::started#4 = uctoa::started#2 [phi:uctoa::@7->uctoa::@4#1] -- register_copy 
  // [346] phi uctoa::value#6 = uctoa::value#2 [phi:uctoa::@7->uctoa::@4#2] -- register_copy 
  // uctoa::@4
__b4:
  // [347] uctoa::digit#1 = ++ uctoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [337] phi from uctoa::@4 to uctoa::@1 [phi:uctoa::@4->uctoa::@1]
  // [337] phi uctoa::buffer#11 = uctoa::buffer#14 [phi:uctoa::@4->uctoa::@1#0] -- register_copy 
  // [337] phi uctoa::started#2 = uctoa::started#4 [phi:uctoa::@4->uctoa::@1#1] -- register_copy 
  // [337] phi uctoa::value#2 = uctoa::value#6 [phi:uctoa::@4->uctoa::@1#2] -- register_copy 
  // [337] phi uctoa::digit#2 = uctoa::digit#1 [phi:uctoa::@4->uctoa::@1#3] -- register_copy 
  jmp __b1
  // uctoa::@5
__b5:
  // [348] uctoa_append::buffer#0 = uctoa::buffer#11
  // [349] uctoa_append::value#0 = uctoa::value#2
  // [350] uctoa_append::sub#0 = uctoa::digit_value#0
  // [351] call uctoa_append
  // [355] phi from uctoa::@5 to uctoa_append [phi:uctoa::@5->uctoa_append]
  jsr uctoa_append
  // [352] uctoa_append::return#0 = uctoa_append::value#2
  // uctoa::@6
  // [353] uctoa::value#0 = uctoa_append::return#0
  // [354] uctoa::buffer#4 = ++ uctoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [346] phi from uctoa::@6 to uctoa::@4 [phi:uctoa::@6->uctoa::@4]
  // [346] phi uctoa::buffer#14 = uctoa::buffer#4 [phi:uctoa::@6->uctoa::@4#0] -- register_copy 
  // [346] phi uctoa::started#4 = 1 [phi:uctoa::@6->uctoa::@4#1] -- vbuz1=vbuc1 
  lda #1
  sta.z started
  // [346] phi uctoa::value#6 = uctoa::value#0 [phi:uctoa::@6->uctoa::@4#2] -- register_copy 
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
// __register(X) char uctoa_append(__zp(3) char *buffer, __register(X) char value, __zp(2) char sub)
uctoa_append: {

    // constants

    // variables

  .label buffer = $18
  .label sub = $1d
    // [356] phi from uctoa_append to uctoa_append::@1 [phi:uctoa_append->uctoa_append::@1]
  // [356] phi uctoa_append::digit#2 = 0 [phi:uctoa_append->uctoa_append::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [356] phi uctoa_append::value#2 = uctoa_append::value#0 [phi:uctoa_append->uctoa_append::@1#1] -- register_copy 
  // uctoa_append::@1
__b1:
  // [357] if(uctoa_append::value#2>=uctoa_append::sub#0) goto uctoa_append::@2 -- vbuxx_ge_vbuz1_then_la1 
  cpx.z sub
  bcs __b2
  // uctoa_append::@3
  // [358] *uctoa_append::buffer#0 = DIGITS[uctoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // uctoa_append::@return
  // [359] return 
  rts
  // uctoa_append::@2
__b2:
  // [360] uctoa_append::digit#1 = ++ uctoa_append::digit#2 -- vbuyy=_inc_vbuyy 
  iny
  // [361] uctoa_append::value#1 = uctoa_append::value#2 - uctoa_append::sub#0 -- vbuxx=vbuxx_minus_vbuz1 
  txa
  sec
  sbc.z sub
  tax
  // [356] phi from uctoa_append::@2 to uctoa_append::@1 [phi:uctoa_append::@2->uctoa_append::@1]
  // [356] phi uctoa_append::digit#2 = uctoa_append::digit#1 [phi:uctoa_append::@2->uctoa_append::@1#0] -- register_copy 
  // [356] phi uctoa_append::value#2 = uctoa_append::value#1 [phi:uctoa_append::@2->uctoa_append::@1#1] -- register_copy 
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
// __zp($13) unsigned int utoa_append(__zp(5) char *buffer, __zp($13) unsigned int value, __zp(3) unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label buffer = $1a
  .label return = $e
  .label sub = $18
  .label value = $e
    // [287] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [287] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [287] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [288] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwuz1_ge_vwuz2_then_la1 
  lda.z sub+1
  cmp.z value+1
  bne !+
  lda.z sub
  cmp.z value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [289] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [290] return 
  rts
  // utoa_append::@2
__b2:
  // [291] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [292] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z value
  sec
  sbc.z sub
  sta.z value
  lda.z value+1
  sbc.z sub+1
  sta.z value+1
  // [287] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [287] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [287] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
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
// __zp(8) unsigned long ultoa_append(__zp($13) char *buffer, __zp(8) unsigned long value, __zp($c) unsigned long sub)
ultoa_append: {

    // constants

    // variables

  .label buffer = $e
  .label return = $10
  .label sub = $14
  .label value = $10
    // [325] phi from ultoa_append to ultoa_append::@1 [phi:ultoa_append->ultoa_append::@1]
  // [325] phi ultoa_append::digit#2 = 0 [phi:ultoa_append->ultoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [325] phi ultoa_append::value#2 = ultoa_append::value#0 [phi:ultoa_append->ultoa_append::@1#1] -- register_copy 
  // ultoa_append::@1
__b1:
  // [326] if(ultoa_append::value#2>=ultoa_append::sub#0) goto ultoa_append::@2 -- vduz1_ge_vduz2_then_la1 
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
  // [327] *ultoa_append::buffer#0 = DIGITS[ultoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // ultoa_append::@return
  // [328] return 
  rts
  // ultoa_append::@2
__b2:
  // [329] ultoa_append::digit#1 = ++ ultoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [330] ultoa_append::value#1 = ultoa_append::value#2 - ultoa_append::sub#0 -- vduz1=vduz1_minus_vduz2 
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
  // [325] phi from ultoa_append::@2 to ultoa_append::@1 [phi:ultoa_append::@2->ultoa_append::@1]
  // [325] phi ultoa_append::digit#2 = ultoa_append::digit#1 [phi:ultoa_append::@2->ultoa_append::@1#0] -- register_copy 
  // [325] phi ultoa_append::value#2 = ultoa_append::value#1 [phi:ultoa_append::@2->ultoa_append::@1#1] -- register_copy 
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

  .label line_cols = $1a
  .label line_text = $e
    // [67] phi from clrscr to clrscr::@1 [phi:clrscr->clrscr::@1]
  // [67] phi clrscr::line_cols#5 = COLORRAM [phi:clrscr->clrscr::@1#0] -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z line_cols
  lda #>COLORRAM
  sta.z line_cols+1
  // [67] phi clrscr::line_text#5 = DEFAULT_SCREEN [phi:clrscr->clrscr::@1#1] -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z line_text
  lda #>DEFAULT_SCREEN
  sta.z line_text+1
  // [67] phi clrscr::l#2 = 0 [phi:clrscr->clrscr::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // clrscr::@1
__b1:
  // [68] if(clrscr::l#2<$19) goto clrscr::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b2
  // clrscr::@2
  // [69] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [70] conio_cursor_y = 0 -- vbuz1=vbuc1 
  sta.z conio_cursor_y
  // [71] conio_line_text = DEFAULT_SCREEN -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [72] conio_line_color = COLORRAM -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z conio_line_color
  lda #>COLORRAM
  sta.z conio_line_color+1
  // clrscr::@return
  // [73] return 
  rts
  // [74] phi from clrscr::@1 to clrscr::@3 [phi:clrscr::@1->clrscr::@3]
__b2:
  // [74] phi clrscr::c#2 = 0 [phi:clrscr::@1->clrscr::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // clrscr::@3
__b3:
  // [75] if(clrscr::c#2<$28) goto clrscr::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b4
  // clrscr::@5
  // [76] clrscr::line_text#1 = clrscr::line_text#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_text
  sta.z line_text
  bcc !+
  inc.z line_text+1
!:
  // [77] clrscr::line_cols#1 = clrscr::line_cols#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_cols
  sta.z line_cols
  bcc !+
  inc.z line_cols+1
!:
  // [78] clrscr::l#1 = ++ clrscr::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [67] phi from clrscr::@5 to clrscr::@1 [phi:clrscr::@5->clrscr::@1]
  // [67] phi clrscr::line_cols#5 = clrscr::line_cols#1 [phi:clrscr::@5->clrscr::@1#0] -- register_copy 
  // [67] phi clrscr::line_text#5 = clrscr::line_text#1 [phi:clrscr::@5->clrscr::@1#1] -- register_copy 
  // [67] phi clrscr::l#2 = clrscr::l#1 [phi:clrscr::@5->clrscr::@1#2] -- register_copy 
  jmp __b1
  // clrscr::@4
__b4:
  // [79] clrscr::line_text#5[clrscr::c#2] = ' ' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #' '
  sta (line_text),y
  // [80] clrscr::line_cols#5[clrscr::c#2] = LIGHT_BLUE -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #LIGHT_BLUE
  sta (line_cols),y
  // [81] clrscr::c#1 = ++ clrscr::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [74] phi from clrscr::@4 to clrscr::@3 [phi:clrscr::@4->clrscr::@3]
  // [74] phi clrscr::c#2 = clrscr::c#1 [phi:clrscr::@4->clrscr::@3#0] -- register_copy 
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

  .label gotoxy__5 = $24
  .label gotoxy__6 = $26
  .label gotoxy__7 = $26
  .label gotoxy__8 = $24
  .label gotoxy__9 = $26
  .label line_offset = $26
    // [46] if(gotoxy::y#4<$19+1) goto gotoxy::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19+1
  bcc __b2
  // [48] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [48] phi gotoxy::y#5 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [47] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [48] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [48] phi gotoxy::y#5 = gotoxy::y#4 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
  // gotoxy::@2
__b2:
  // [49] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [50] conio_cursor_y = gotoxy::y#5 -- vbuz1=vbuxx 
  stx.z conio_cursor_y
  // [51] gotoxy::$7 = (unsigned int)gotoxy::y#5 -- vwuz1=_word_vbuxx 
  txa
  sta.z gotoxy__7
  lda #0
  sta.z gotoxy__7+1
  // [52] gotoxy::$8 = gotoxy::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z gotoxy__7
  asl
  sta.z gotoxy__8
  lda.z gotoxy__7+1
  rol
  sta.z gotoxy__8+1
  asl.z gotoxy__8
  rol.z gotoxy__8+1
  // [53] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z gotoxy__9
  adc.z gotoxy__8
  sta.z gotoxy__9
  lda.z gotoxy__9+1
  adc.z gotoxy__8+1
  sta.z gotoxy__9+1
  // [54] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  // [55] gotoxy::$5 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z gotoxy__5
  lda.z line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z gotoxy__5+1
  // [56] conio_line_text = gotoxy::$5 -- pbuz1=pbuz2 
  lda.z gotoxy__5
  sta.z conio_line_text
  lda.z gotoxy__5+1
  sta.z conio_line_text+1
  // [57] gotoxy::$6 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z gotoxy__6
  clc
  adc #<COLORRAM
  sta.z gotoxy__6
  lda.z gotoxy__6+1
  adc #>COLORRAM
  sta.z gotoxy__6+1
  // [58] conio_line_color = gotoxy::$6 -- pbuz1=pbuz2 
  lda.z gotoxy__6
  sta.z conio_line_color
  lda.z gotoxy__6+1
  sta.z conio_line_color+1
  // gotoxy::@return
  // [59] return 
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

    // [60] conio_line_text = conio_line_text + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [61] conio_line_color = conio_line_color + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [62] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [63] conio_cursor_y = ++ conio_cursor_y -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_y
  // [64] call cscroll
  jsr cscroll
  // cputln::@return
  // [65] return 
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

    // [122] if(conio_cursor_y!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [123] if(0!=conio_scroll_enable#11) goto cscroll::@3 -- 0_neq_vbuz1_then_la1 
  lda.z conio_scroll_enable
  bne __b3
  // [124] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [125] call gotoxy
  // [45] phi from cscroll::@2 to gotoxy [phi:cscroll::@2->gotoxy]
  // [45] phi gotoxy::y#4 = 0 [phi:cscroll::@2->gotoxy#0] -- vbuxx=vbuc1 
  ldx #0
  jsr gotoxy
  // cscroll::@return
__breturn:
  // [126] return 
  rts
  // [127] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [128] call memcpy
  // [268] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [268] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [268] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [129] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [130] call memcpy
  // [268] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [268] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [268] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [131] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [132] call memset
  // [278] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [278] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [278] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [133] memset::c#1 = conio_textcolor#22 -- vbuxx=vbuz1 
  ldx.z conio_textcolor
  // [134] call memset
  // [278] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [278] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [278] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [135] conio_line_text = conio_line_text - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [136] conio_line_color = conio_line_color - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [137] conio_cursor_y = -- conio_cursor_y -- vbuz1=_dec_vbuz1 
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
  // [45] phi from conio_c64_init::@1 to gotoxy [phi:conio_c64_init::@1->gotoxy]
  // [45] phi gotoxy::y#4 = gotoxy::y#2 [phi:conio_c64_init::@1->gotoxy#0] -- register_copy 
  jsr gotoxy
  // conio_c64_init::@return
  // [15] return 
  rts
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(__zp($13) void (*putc)(char), __zp(5) const char *s)
printf_str: {

    // constants

    // variables

  .label putc = $e
  .label s = $1a
    // [83] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [83] phi printf_str::s#11 = printf_str::s#12 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [84] printf_str::c#1 = *printf_str::s#11 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [85] printf_str::s#0 = ++ printf_str::s#11 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [86] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [87] return 
  rts
  // printf_str::@2
__b2:
  // [88] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [89] callexecute *printf_str::putc#12  -- call__deref_pprz1 
  jsr icall1
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
icall1:
  jmp (putc)
}

    // code segment
.segment Code
  // printf_padding
// Print a padding char a number of times
// void printf_padding(__zp($13) void (*putc)(char), __zp($11) char pad, __zp(2) char length)
printf_padding: {

    // constants

    // variables

  .label i = $1c
  .label length = $1d
  .label pad = $1e
  .label putc = $e
    // [300] phi from printf_padding to printf_padding::@1 [phi:printf_padding->printf_padding::@1]
  // [300] phi printf_padding::i#2 = 0 [phi:printf_padding->printf_padding::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // printf_padding::@1
__b1:
  // [301] if(printf_padding::i#2<printf_padding::length#4) goto printf_padding::@2 -- vbuz1_lt_vbuz2_then_la1 
  lda.z i
  cmp.z length
  bcc __b2
  // printf_padding::@return
  // [302] return 
  rts
  // printf_padding::@2
__b2:
  // [303] stackpush(char) = printf_padding::pad#5 -- _stackpushbyte_=vbuz1 
  lda.z pad
  pha
  // [304] callexecute *printf_padding::putc#5  -- call__deref_pprz1 
  jsr icall3
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_padding::@3
  // [306] printf_padding::i#1 = ++ printf_padding::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [300] phi from printf_padding::@3 to printf_padding::@1 [phi:printf_padding::@3->printf_padding::@1]
  // [300] phi printf_padding::i#2 = printf_padding::i#1 [phi:printf_padding::@3->printf_padding::@1#0] -- register_copy 
  jmp __b1
icall3:
  jmp (putc)
}

    // code segment
.segment Code
  // printf_ulong
// Print an unsigned int using a specific format
// void printf_ulong(void (*putc)(char), __zp(8) unsigned long uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_ulong: {

    // constants

    // variables

  .label uvalue = $10
    // printf_ulong::@1
  // [116] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [117] ultoa::value#1 = printf_ulong::uvalue#2
  // [118] call ultoa
// Format number into buffer
  // [247] phi from printf_ulong::@1 to ultoa [phi:printf_ulong::@1->ultoa]
  jsr ultoa
  // printf_ulong::@2
  // [119] printf_number_buffer::buffer_sign#0 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [120] call printf_number_buffer
// Print using format
  // [159] phi from printf_ulong::@2 to printf_number_buffer [phi:printf_ulong::@2->printf_number_buffer]
  // [159] phi printf_number_buffer::format_upper_case#10 = 0 [phi:printf_ulong::@2->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #0
  sta.z printf_number_buffer.format_upper_case
  // [159] phi printf_number_buffer::putc#10 = &cputc [phi:printf_ulong::@2->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_number_buffer.putc
  lda #>cputc
  sta.z printf_number_buffer.putc+1
  // [159] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#0 [phi:printf_ulong::@2->printf_number_buffer#2] -- register_copy 
  // [159] phi printf_number_buffer::format_zero_padding#10 = 0 [phi:printf_ulong::@2->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #0
  sta.z printf_number_buffer.format_zero_padding
  // [159] phi printf_number_buffer::format_justify_left#10 = 0 [phi:printf_ulong::@2->printf_number_buffer#4] -- vbuz1=vbuc1 
  sta.z printf_number_buffer.format_justify_left
  // [159] phi printf_number_buffer::format_min_length#3 = 0 [phi:printf_ulong::@2->printf_number_buffer#5] -- vbuxx=vbuc1 
  tax
  jsr printf_number_buffer
  // printf_ulong::@return
  // [121] return 
  rts
}

    // code segment
.segment Code
  // printf_uint
// Print an unsigned int using a specific format
// void printf_uint(void (*putc)(char), unsigned int uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_uint: {

    // constants
  .const format_min_length = 0
  .const format_justify_left = 0
  .const format_zero_padding = 0
  .const format_upper_case = 0
  .label putc = cputc
  .label uvalue = 8

    // variables

    // printf_uint::@1
  // [92] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // void printf_uint(void (*putc)(char), unsigned int uvalue, struct printf_format_number format) {
  // Handle any sign
  lda #0
  sta printf_buffer
  // [93] call utoa
// Format number into buffer
  // [138] phi from printf_uint::@1 to utoa [phi:printf_uint::@1->utoa]
  jsr utoa
  // printf_uint::@2
  // [94] printf_number_buffer::buffer_sign#1 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [95] call printf_number_buffer
// Print using format
  // [159] phi from printf_uint::@2 to printf_number_buffer [phi:printf_uint::@2->printf_number_buffer]
  // [159] phi printf_number_buffer::format_upper_case#10 = printf_uint::format_upper_case#0 [phi:printf_uint::@2->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #format_upper_case
  sta.z printf_number_buffer.format_upper_case
  // [159] phi printf_number_buffer::putc#10 = printf_uint::putc#0 [phi:printf_uint::@2->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_number_buffer.putc
  lda #>putc
  sta.z printf_number_buffer.putc+1
  // [159] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#1 [phi:printf_uint::@2->printf_number_buffer#2] -- register_copy 
  // [159] phi printf_number_buffer::format_zero_padding#10 = printf_uint::format_zero_padding#0 [phi:printf_uint::@2->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #format_zero_padding
  sta.z printf_number_buffer.format_zero_padding
  // [159] phi printf_number_buffer::format_justify_left#10 = printf_uint::format_justify_left#0 [phi:printf_uint::@2->printf_number_buffer#4] -- vbuz1=vbuc1 
  lda #format_justify_left
  sta.z printf_number_buffer.format_justify_left
  // [159] phi printf_number_buffer::format_min_length#3 = printf_uint::format_min_length#0 [phi:printf_uint::@2->printf_number_buffer#5] -- vbuxx=vbuc1 
  ldx #format_min_length
  jsr printf_number_buffer
  // printf_uint::@return
  // [96] return 
  rts
}

    // code segment
.segment Code
  // printf_uchar
// Print an unsigned char using a specific format
// void printf_uchar(void (*putc)(char), __register(X) char uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_uchar: {

    // constants

    // variables

    // printf_uchar::@1
  // [318] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [319] uctoa::value#1 = printf_uchar::uvalue#2
  // [320] call uctoa
// Format number into buffer
  // [336] phi from printf_uchar::@1 to uctoa [phi:printf_uchar::@1->uctoa]
  jsr uctoa
  // printf_uchar::@2
  // [321] printf_number_buffer::buffer_sign#2 = *((char *)&printf_buffer) -- vbuz1=_deref_pbuc1 
  lda printf_buffer
  sta.z printf_number_buffer.buffer_sign
  // [322] call printf_number_buffer
// Print using format
  // [159] phi from printf_uchar::@2 to printf_number_buffer [phi:printf_uchar::@2->printf_number_buffer]
  // [159] phi printf_number_buffer::format_upper_case#10 = 0 [phi:printf_uchar::@2->printf_number_buffer#0] -- vbuz1=vbuc1 
  lda #0
  sta.z printf_number_buffer.format_upper_case
  // [159] phi printf_number_buffer::putc#10 = &cputc [phi:printf_uchar::@2->printf_number_buffer#1] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_number_buffer.putc
  lda #>cputc
  sta.z printf_number_buffer.putc+1
  // [159] phi printf_number_buffer::buffer_sign#10 = printf_number_buffer::buffer_sign#2 [phi:printf_uchar::@2->printf_number_buffer#2] -- register_copy 
  // [159] phi printf_number_buffer::format_zero_padding#10 = 0 [phi:printf_uchar::@2->printf_number_buffer#3] -- vbuz1=vbuc1 
  lda #0
  sta.z printf_number_buffer.format_zero_padding
  // [159] phi printf_number_buffer::format_justify_left#10 = 0 [phi:printf_uchar::@2->printf_number_buffer#4] -- vbuz1=vbuc1 
  sta.z printf_number_buffer.format_justify_left
  // [159] phi printf_number_buffer::format_min_length#3 = 0 [phi:printf_uchar::@2->printf_number_buffer#5] -- vbuxx=vbuc1 
  tax
  jsr printf_number_buffer
  // printf_uchar::@return
  // [323] return 
  rts
}

    // code segment
.segment Code
  // printf_number_buffer
// Print the contents of the number buffer using a specific format.
// This handles minimum length, zero-filling, and left/right justification from the format
// void printf_number_buffer(__zp($13) void (*putc)(char), __zp($15) char buffer_sign, char *buffer_digits, __register(X) char format_min_length, __zp($17) char format_justify_left, char format_sign_always, __zp($16) char format_zero_padding, __zp($10) char format_upper_case, char format_radix)
printf_number_buffer: {

    // constants

    // variables

  .label buffer_sign = $1f
  .label format_justify_left = $20
  .label format_upper_case = $21
  .label format_zero_padding = $22
  .label padding = $23
  .label printf_number_buffer__19 = $18
  .label putc = $e
    // [160] if(0==printf_number_buffer::format_min_length#3) goto printf_number_buffer::@1 -- 0_eq_vbuxx_then_la1 
  cpx #0
  beq __b6
  // [161] phi from printf_number_buffer to printf_number_buffer::@6 [phi:printf_number_buffer->printf_number_buffer::@6]
  // printf_number_buffer::@6
  // [162] call strlen
  // [293] phi from printf_number_buffer::@6 to strlen [phi:printf_number_buffer::@6->strlen]
  jsr strlen
  // [163] strlen::return#2 = strlen::len#2
  // printf_number_buffer::@14
  // [164] printf_number_buffer::$19 = strlen::return#2
  // [165] printf_number_buffer::len#0 = (signed char)printf_number_buffer::$19 -- vbsyy=_sbyte_vwuz1 
  // There is a minimum length - work out the padding
  ldy.z printf_number_buffer__19
  // [166] if(0==printf_number_buffer::buffer_sign#10) goto printf_number_buffer::@13 -- 0_eq_vbuz1_then_la1 
  lda.z buffer_sign
  beq __b13
  // printf_number_buffer::@7
  // [167] printf_number_buffer::len#1 = ++ printf_number_buffer::len#0 -- vbsyy=_inc_vbsyy 
  iny
  // [168] phi from printf_number_buffer::@14 printf_number_buffer::@7 to printf_number_buffer::@13 [phi:printf_number_buffer::@14/printf_number_buffer::@7->printf_number_buffer::@13]
  // [168] phi printf_number_buffer::len#2 = printf_number_buffer::len#0 [phi:printf_number_buffer::@14/printf_number_buffer::@7->printf_number_buffer::@13#0] -- register_copy 
  // printf_number_buffer::@13
__b13:
  // [169] printf_number_buffer::padding#1 = (signed char)printf_number_buffer::format_min_length#3 - printf_number_buffer::len#2 -- vbsz1=vbsxx_minus_vbsyy 
  txa
  sty.z $ff
  sec
  sbc.z $ff
  sta.z padding
  // [170] if(printf_number_buffer::padding#1>=0) goto printf_number_buffer::@21 -- vbsz1_ge_0_then_la1 
  cmp #0
  bpl __b1
  // [172] phi from printf_number_buffer printf_number_buffer::@13 to printf_number_buffer::@1 [phi:printf_number_buffer/printf_number_buffer::@13->printf_number_buffer::@1]
__b6:
  // [172] phi printf_number_buffer::padding#10 = 0 [phi:printf_number_buffer/printf_number_buffer::@13->printf_number_buffer::@1#0] -- vbsz1=vbsc1 
  lda #0
  sta.z padding
  // [171] phi from printf_number_buffer::@13 to printf_number_buffer::@21 [phi:printf_number_buffer::@13->printf_number_buffer::@21]
  // printf_number_buffer::@21
  // [172] phi from printf_number_buffer::@21 to printf_number_buffer::@1 [phi:printf_number_buffer::@21->printf_number_buffer::@1]
  // [172] phi printf_number_buffer::padding#10 = printf_number_buffer::padding#1 [phi:printf_number_buffer::@21->printf_number_buffer::@1#0] -- register_copy 
  // printf_number_buffer::@1
__b1:
  // [173] if(0!=printf_number_buffer::format_justify_left#10) goto printf_number_buffer::@2 -- 0_neq_vbuz1_then_la1 
  lda.z format_justify_left
  bne __b2
  // printf_number_buffer::@17
  // [174] if(0!=printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@2 -- 0_neq_vbuz1_then_la1 
  lda.z format_zero_padding
  bne __b2
  // printf_number_buffer::@16
  // [175] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@8 -- 0_neq_vbsz1_then_la1 
  lda.z padding
  cmp #0
  bne __b8
  jmp __b2
  // printf_number_buffer::@8
__b8:
  // [176] printf_padding::putc#0 = printf_number_buffer::putc#10
  // [177] printf_padding::length#0 = (char)printf_number_buffer::padding#10 -- vbuz1=vbuz2 
  lda.z padding
  sta.z printf_padding.length
  // [178] call printf_padding
  // [299] phi from printf_number_buffer::@8 to printf_padding [phi:printf_number_buffer::@8->printf_padding]
  // [299] phi printf_padding::putc#5 = printf_padding::putc#0 [phi:printf_number_buffer::@8->printf_padding#0] -- register_copy 
  // [299] phi printf_padding::pad#5 = ' ' [phi:printf_number_buffer::@8->printf_padding#1] -- vbuz1=vbuc1 
  lda #' '
  sta.z printf_padding.pad
  // [299] phi printf_padding::length#4 = printf_padding::length#0 [phi:printf_number_buffer::@8->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@2
__b2:
  // [179] if(0==printf_number_buffer::buffer_sign#10) goto printf_number_buffer::@3 -- 0_eq_vbuz1_then_la1 
  lda.z buffer_sign
  beq __b3
  // printf_number_buffer::@9
  // [180] stackpush(char) = printf_number_buffer::buffer_sign#10 -- _stackpushbyte_=vbuz1 
  pha
  // [181] callexecute *printf_number_buffer::putc#10  -- call__deref_pprz1 
  jsr icall2
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_number_buffer::@3
__b3:
  // [183] if(0==printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@4 -- 0_eq_vbuz1_then_la1 
  lda.z format_zero_padding
  beq __b4
  // printf_number_buffer::@18
  // [184] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@10 -- 0_neq_vbsz1_then_la1 
  lda.z padding
  cmp #0
  bne __b10
  jmp __b4
  // printf_number_buffer::@10
__b10:
  // [185] printf_padding::putc#1 = printf_number_buffer::putc#10
  // [186] printf_padding::length#1 = (char)printf_number_buffer::padding#10 -- vbuz1=vbuz2 
  lda.z padding
  sta.z printf_padding.length
  // [187] call printf_padding
  // [299] phi from printf_number_buffer::@10 to printf_padding [phi:printf_number_buffer::@10->printf_padding]
  // [299] phi printf_padding::putc#5 = printf_padding::putc#1 [phi:printf_number_buffer::@10->printf_padding#0] -- register_copy 
  // [299] phi printf_padding::pad#5 = '0' [phi:printf_number_buffer::@10->printf_padding#1] -- vbuz1=vbuc1 
  lda #'0'
  sta.z printf_padding.pad
  // [299] phi printf_padding::length#4 = printf_padding::length#1 [phi:printf_number_buffer::@10->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@4
__b4:
  // [188] if(0==printf_number_buffer::format_upper_case#10) goto printf_number_buffer::@5 -- 0_eq_vbuz1_then_la1 
  lda.z format_upper_case
  beq __b5
  // [189] phi from printf_number_buffer::@4 to printf_number_buffer::@11 [phi:printf_number_buffer::@4->printf_number_buffer::@11]
  // printf_number_buffer::@11
  // [190] call strupr
  // [307] phi from printf_number_buffer::@11 to strupr [phi:printf_number_buffer::@11->strupr]
  jsr strupr
  // printf_number_buffer::@5
__b5:
  // [191] printf_str::putc#0 = printf_number_buffer::putc#10
  // [192] call printf_str
  // [82] phi from printf_number_buffer::@5 to printf_str [phi:printf_number_buffer::@5->printf_str]
  // [82] phi printf_str::putc#12 = printf_str::putc#0 [phi:printf_number_buffer::@5->printf_str#0] -- register_copy 
  // [82] phi printf_str::s#12 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:printf_number_buffer::@5->printf_str#1] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_str.s
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_str.s+1
  jsr printf_str
  // printf_number_buffer::@15
  // [193] if(0==printf_number_buffer::format_justify_left#10) goto printf_number_buffer::@return -- 0_eq_vbuz1_then_la1 
  lda.z format_justify_left
  beq __breturn
  // printf_number_buffer::@20
  // [194] if(0!=printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@return -- 0_neq_vbuz1_then_la1 
  lda.z format_zero_padding
  bne __breturn
  // printf_number_buffer::@19
  // [195] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@12 -- 0_neq_vbsz1_then_la1 
  lda.z padding
  cmp #0
  bne __b12
  rts
  // printf_number_buffer::@12
__b12:
  // [196] printf_padding::putc#2 = printf_number_buffer::putc#10
  // [197] printf_padding::length#2 = (char)printf_number_buffer::padding#10 -- vbuz1=vbuz2 
  lda.z padding
  sta.z printf_padding.length
  // [198] call printf_padding
  // [299] phi from printf_number_buffer::@12 to printf_padding [phi:printf_number_buffer::@12->printf_padding]
  // [299] phi printf_padding::putc#5 = printf_padding::putc#2 [phi:printf_number_buffer::@12->printf_padding#0] -- register_copy 
  // [299] phi printf_padding::pad#5 = ' ' [phi:printf_number_buffer::@12->printf_padding#1] -- vbuz1=vbuc1 
  lda #' '
  sta.z printf_padding.pad
  // [299] phi printf_padding::length#4 = printf_padding::length#2 [phi:printf_number_buffer::@12->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@return
__breturn:
  // [199] return 
  rts
icall2:
  jmp (putc)
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [29] call clrscr
  // [66] phi from main to clrscr [phi:main->clrscr]
  jsr clrscr
  // [30] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [31] call printf_str
  // [82] phi from main::@1 to printf_str [phi:main::@1->printf_str]
  // [82] phi printf_str::putc#12 = &cputc [phi:main::@1->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [82] phi printf_str::s#12 = main::s [phi:main::@1->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // [32] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [33] call printf_str
  // [82] phi from main::@2 to printf_str [phi:main::@2->printf_str]
  // [82] phi printf_str::putc#12 = &cputc [phi:main::@2->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [82] phi printf_str::s#12 = main::s1 [phi:main::@2->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [34] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [35] call printf_uint
  // [91] phi from main::@3 to printf_uint [phi:main::@3->printf_uint]
  jsr printf_uint
  // [36] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [37] call queens
  // [97] phi from main::@4 to queens [phi:main::@4->queens]
  jsr queens
  // [38] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [39] call printf_str
  // [82] phi from main::@5 to printf_str [phi:main::@5->printf_str]
  // [82] phi printf_str::putc#12 = &cputc [phi:main::@5->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [82] phi printf_str::s#12 = main::s2 [phi:main::@5->printf_str#1] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // main::@6
  // [40] printf_ulong::uvalue#0 = count#10 -- vduz1=vduz2 
  lda.z count
  sta.z printf_ulong.uvalue
  lda.z count+1
  sta.z printf_ulong.uvalue+1
  lda.z count+2
  sta.z printf_ulong.uvalue+2
  lda.z count+3
  sta.z printf_ulong.uvalue+3
  // [41] call printf_ulong
  // [115] phi from main::@6 to printf_ulong [phi:main::@6->printf_ulong]
  // [115] phi printf_ulong::uvalue#2 = printf_ulong::uvalue#0 [phi:main::@6->printf_ulong#0] -- register_copy 
  jsr printf_ulong
  // [42] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [43] call printf_str
  // [82] phi from main::@7 to printf_str [phi:main::@7->printf_str]
  // [82] phi printf_str::putc#12 = &cputc [phi:main::@7->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [82] phi printf_str::s#12 = s3 [phi:main::@7->printf_str#1] -- pbuz1=pbuc1 
  lda #<s3
  sta.z printf_str.s
  lda #>s3
  sta.z printf_str.s+1
  jsr printf_str
  // main::@return
  // [44] return 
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

  .label row = $28
    // [98] phi from queens to queens::@1 [phi:queens->queens::@1]
  // [98] phi count#10 = 0 [phi:queens->queens::@1#0] -- vduz1=vduc1 
  lda #<0
  sta.z count
  sta.z count+1
  lda #<0>>$10
  sta.z count+2
  lda #>0>>$10
  sta.z count+3
  // [98] phi queens::row#10 = 1 [phi:queens->queens::@1#1] -- vbuz1=vbuc1 
  lda #1
  sta.z row
  // [98] phi from queens::@4 queens::@7 queens::@8 queens::@9 to queens::@1 [phi:queens::@4/queens::@7/queens::@8/queens::@9->queens::@1]
  // [98] phi count#10 = count#2 [phi:queens::@4/queens::@7/queens::@8/queens::@9->queens::@1#0] -- register_copy 
  // [98] phi queens::row#10 = queens::row#10 [phi:queens::@4/queens::@7/queens::@8/queens::@9->queens::@1#1] -- register_copy 
  // queens::@1
  // queens::@2
__b2:
  // [99] board[queens::row#10] = ++ board[queens::row#10] -- pbuc1_derefidx_vbuz1=_inc_pbuc1_derefidx_vbuz1 
  ldx.z row
  inc board,x
  // [100] if(board[queens::row#10]==8+1) goto queens::@3 -- pbuc1_derefidx_vbuz1_eq_vbuc2_then_la1 
  ldy.z row
  lda board,y
  cmp #8+1
  beq __b3
  // queens::@5
  // [101] legal::row#0 = queens::row#10
  // [102] legal::column#0 = board[queens::row#10] -- vbuz1=pbuc1_derefidx_vbuz2 
  lda board,y
  sta.z legal.column
  // [103] call legal
  // [200] phi from queens::@5 to legal [phi:queens::@5->legal]
  jsr legal
  // [104] legal::return#0 = legal::return#4
  // queens::@9
  // [105] queens::$2 = legal::return#0
  // [106] if(0==queens::$2) goto queens::@1 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b2
  // queens::@6
  // [107] if(queens::row#10==8) goto queens::@4 -- vbuz1_eq_vbuc1_then_la1 
  // position is legal - move up to the next row
  lda #8
  cmp.z row
  beq __b4
  // queens::@7
  // [108] queens::row#1 = ++ queens::row#10 -- vbuz1=_inc_vbuz1 
  inc.z row
  jmp __b2
  // queens::@4
__b4:
  // [109] count#2 = ++ count#10 -- vduz1=_inc_vduz1 
  inc.z count
  bne !+
  inc.z count+1
  bne !+
  inc.z count+2
  bne !+
  inc.z count+3
!:
  // [110] call print
  // [218] phi from queens::@4 to print [phi:queens::@4->print]
  jsr print
  jmp __b2
  // queens::@3
__b3:
  // [111] board[queens::row#10] = 0 -- pbuc1_derefidx_vbuz1=vbuc2 
  // We moved past the end of the row - reset position and go down to the lower row
  lda #0
  ldy.z row
  sta board,y
  // [112] if(queens::row#10==1) goto queens::@return -- vbuz1_eq_vbuc1_then_la1 
  lda #1
  cmp.z row
  beq __breturn
  // queens::@8
  // [113] queens::row#2 = -- queens::row#10 -- vbuz1=_dec_vbuz1 
  dec.z row
  jmp __b2
  // queens::@return
__breturn:
  // [114] return 
  rts
}

    // code segment
.segment Code
  // legal
// Checks is a placement of the queen on the board is legal.
// Checks the passed (row, column) against all queens placed on the board on lower rows.
// If no conflict for desired position returns 1 otherwise returns 0
// __register(A) char legal(__zp($1d) char row, __zp($18) char column)
legal: {

    // constants

    // variables

  .label column = $29
  .label diff1_return = $20
  .label row = $28
    // [201] phi from legal to legal::@1 [phi:legal->legal::@1]
  // [201] phi legal::i#10 = 1 [phi:legal->legal::@1#0] -- vbuyy=vbuc1 
  ldy #1
  // legal::@1
__b1:
  // [202] legal::$0 = legal::row#0 - 1 -- vbuxx=vbuz1_minus_1 
  ldx.z row
  dex
  // [203] if(legal::i#10<=legal::$0) goto legal::@2 -- vbuyy_le_vbuxx_then_la1 
  sty.z $ff
  cpx.z $ff
  bcs __b2
  // [204] phi from legal::@1 to legal::@return [phi:legal::@1->legal::@return]
  // [204] phi legal::return#4 = 1 [phi:legal::@1->legal::@return#0] -- vbuaa=vbuc1 
  lda #1
  rts
  // [204] phi from legal::@2 legal::@5 to legal::@return [phi:legal::@2/legal::@5->legal::@return]
__b4:
  // [204] phi legal::return#4 = 0 [phi:legal::@2/legal::@5->legal::@return#0] -- vbuaa=vbuc1 
  lda #0
  // legal::@return
  // [205] return 
  rts
  // legal::@2
__b2:
  // [206] if(board[legal::i#10]==legal::column#0) goto legal::@return -- pbuc1_derefidx_vbuyy_eq_vbuz1_then_la1 
  lda board,y
  cmp.z column
  beq __b4
  // legal::@4
  // [207] legal::diff1_a#0 = board[legal::i#10] -- vbuaa=pbuc1_derefidx_vbuyy 
  lda board,y
  // legal::diff1
  // [208] if(legal::diff1_a#0<legal::column#0) goto legal::diff1_@1 -- vbuaa_lt_vbuz1_then_la1 
  cmp.z column
  bcc diff1___b1
  // legal::diff1_@3
  // [209] legal::diff1_return#1 = legal::diff1_a#0 - legal::column#0 -- vbuz1=vbuaa_minus_vbuz2 
  sec
  sbc.z column
  sta.z diff1_return
  // [210] phi from legal::diff1_@1 legal::diff1_@3 to legal::diff1_@return [phi:legal::diff1_@1/legal::diff1_@3->legal::diff1_@return]
  // [210] phi legal::diff1_return#2 = legal::diff1_return#0 [phi:legal::diff1_@1/legal::diff1_@3->legal::diff1_@return#0] -- register_copy 
  // legal::diff1_@return
  // legal::diff2
diff2:
  // [211] if(legal::i#10<legal::row#0) goto legal::diff2_@1 -- vbuyy_lt_vbuz1_then_la1 
  cpy.z row
  bcc diff2___b1
  // legal::diff2_@3
  // [212] legal::diff2_return#1 = legal::i#10 - legal::row#0 -- vbuaa=vbuyy_minus_vbuz1 
  tya
  sec
  sbc.z row
  // [213] phi from legal::diff2_@1 legal::diff2_@3 to legal::diff2_@return [phi:legal::diff2_@1/legal::diff2_@3->legal::diff2_@return]
  // [213] phi legal::diff2_return#2 = legal::diff2_return#0 [phi:legal::diff2_@1/legal::diff2_@3->legal::diff2_@return#0] -- register_copy 
  // legal::diff2_@return
  // legal::@5
__b5:
  // [214] if(legal::diff1_return#2!=legal::diff2_return#2) goto legal::@3 -- vbuz1_neq_vbuaa_then_la1 
  cmp.z diff1_return
  bne __b3
  jmp __b4
  // legal::@3
__b3:
  // [215] legal::i#1 = ++ legal::i#10 -- vbuyy=_inc_vbuyy 
  iny
  // [201] phi from legal::@3 to legal::@1 [phi:legal::@3->legal::@1]
  // [201] phi legal::i#10 = legal::i#1 [phi:legal::@3->legal::@1#0] -- register_copy 
  jmp __b1
  // legal::diff2_@1
diff2___b1:
  // [216] legal::diff2_return#0 = legal::row#0 - legal::i#10 -- vbuaa=vbuz1_minus_vbuyy 
  tya
  eor #$ff
  sec
  adc.z row
  jmp __b5
  // legal::diff1_@1
diff1___b1:
  // [217] legal::diff1_return#0 = legal::column#0 - legal::diff1_a#0 -- vbuz1=vbuz2_minus_vbuaa 
  eor #$ff
  sec
  adc.z column
  sta.z diff1_return
  jmp diff2
}

    // code segment
.segment Code
  // print
// Print the board with a legal placement.
// void print()
print: {

    // constants

    // variables

  .label i = $29
  .label i1 = $29
  .label j = $22
    // [219] call gotoxy
  // [45] phi from print to gotoxy [phi:print->gotoxy]
  // [45] phi gotoxy::y#4 = 5 [phi:print->gotoxy#0] -- vbuxx=vbuc1 
  ldx #5
  jsr gotoxy
  // [220] phi from print to print::@11 [phi:print->print::@11]
  // print::@11
  // [221] call printf_str
  // [82] phi from print::@11 to printf_str [phi:print::@11->printf_str]
  // [82] phi printf_str::putc#12 = &cputc [phi:print::@11->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [82] phi printf_str::s#12 = print::s [phi:print::@11->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // print::@12
  // [222] printf_ulong::uvalue#1 = count#2 -- vduz1=vduz2 
  lda.z count
  sta.z printf_ulong.uvalue
  lda.z count+1
  sta.z printf_ulong.uvalue+1
  lda.z count+2
  sta.z printf_ulong.uvalue+2
  lda.z count+3
  sta.z printf_ulong.uvalue+3
  // [223] call printf_ulong
  // [115] phi from print::@12 to printf_ulong [phi:print::@12->printf_ulong]
  // [115] phi printf_ulong::uvalue#2 = printf_ulong::uvalue#1 [phi:print::@12->printf_ulong#0] -- register_copy 
  jsr printf_ulong
  // [224] phi from print::@12 to print::@13 [phi:print::@12->print::@13]
  // print::@13
  // [225] call printf_str
  // [82] phi from print::@13 to printf_str [phi:print::@13->printf_str]
  // [82] phi printf_str::putc#12 = &cputc [phi:print::@13->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [82] phi printf_str::s#12 = print::s1 [phi:print::@13->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [226] phi from print::@13 to print::@1 [phi:print::@13->print::@1]
  // [226] phi print::i#2 = 1 [phi:print::@13->print::@1#0] -- vbuz1=vbuc1 
  lda #1
  sta.z i
  // print::@1
__b1:
  // [227] if(print::i#2<8+1) goto print::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #8+1
  bcc __b2
  // [228] phi from print::@1 to print::@3 [phi:print::@1->print::@3]
  // [228] phi print::i1#2 = 1 [phi:print::@1->print::@3#0] -- vbuz1=vbuc1 
  lda #1
  sta.z i1
  // print::@3
__b3:
  // [229] if(print::i1#2<8+1) goto print::@4 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i1
  cmp #8+1
  bcc __b4
  // print::@return
  // [230] return 
  rts
  // [231] phi from print::@3 to print::@4 [phi:print::@3->print::@4]
  // print::@4
__b4:
  // [232] call printf_str
  // [82] phi from print::@4 to printf_str [phi:print::@4->printf_str]
  // [82] phi printf_str::putc#12 = &cputc [phi:print::@4->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [82] phi printf_str::s#12 = s3 [phi:print::@4->printf_str#1] -- pbuz1=pbuc1 
  lda #<@s3
  sta.z printf_str.s
  lda #>@s3
  sta.z printf_str.s+1
  jsr printf_str
  // print::@15
  // [233] printf_uchar::uvalue#1 = print::i1#2 -- vbuxx=vbuz1 
  ldx.z i1
  // [234] call printf_uchar
  // [317] phi from print::@15 to printf_uchar [phi:print::@15->printf_uchar]
  // [317] phi printf_uchar::uvalue#2 = printf_uchar::uvalue#1 [phi:print::@15->printf_uchar#0] -- register_copy 
  jsr printf_uchar
  // [235] phi from print::@15 to print::@5 [phi:print::@15->print::@5]
  // [235] phi print::j#2 = 1 [phi:print::@15->print::@5#0] -- vbuz1=vbuc1 
  lda #1
  sta.z j
  // print::@5
__b5:
  // [236] if(print::j#2<8+1) goto print::@6 -- vbuz1_lt_vbuc1_then_la1 
  lda.z j
  cmp #8+1
  bcc __b6
  // print::@7
  // [237] print::i1#1 = ++ print::i1#2 -- vbuz1=_inc_vbuz1 
  inc.z i1
  // [228] phi from print::@7 to print::@3 [phi:print::@7->print::@3]
  // [228] phi print::i1#2 = print::i1#1 [phi:print::@7->print::@3#0] -- register_copy 
  jmp __b3
  // print::@6
__b6:
  // [238] if(board[print::i1#2]==print::j#2) goto print::@8 -- pbuc1_derefidx_vbuz1_eq_vbuz2_then_la1 
  ldy.z i1
  lda board,y
  cmp.z j
  beq __b8
  // [239] phi from print::@6 to print::@10 [phi:print::@6->print::@10]
  // print::@10
  // [240] call printf_str
  // [82] phi from print::@10 to printf_str [phi:print::@10->printf_str]
  // [82] phi printf_str::putc#12 = &cputc [phi:print::@10->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [82] phi printf_str::s#12 = print::s4 [phi:print::@10->printf_str#1] -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_str.s
  lda #>s4
  sta.z printf_str.s+1
  jsr printf_str
  // print::@9
__b9:
  // [241] print::j#1 = ++ print::j#2 -- vbuz1=_inc_vbuz1 
  inc.z j
  // [235] phi from print::@9 to print::@5 [phi:print::@9->print::@5]
  // [235] phi print::j#2 = print::j#1 [phi:print::@9->print::@5#0] -- register_copy 
  jmp __b5
  // [242] phi from print::@6 to print::@8 [phi:print::@6->print::@8]
  // print::@8
__b8:
  // [243] call printf_str
  // [82] phi from print::@8 to printf_str [phi:print::@8->printf_str]
  // [82] phi printf_str::putc#12 = &cputc [phi:print::@8->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [82] phi printf_str::s#12 = print::s3 [phi:print::@8->printf_str#1] -- pbuz1=pbuc1 
  lda #<s3
  sta.z printf_str.s
  lda #>s3
  sta.z printf_str.s+1
  jsr printf_str
  jmp __b9
  // print::@2
__b2:
  // [244] printf_uchar::uvalue#0 = print::i#2 -- vbuxx=vbuz1 
  ldx.z i
  // [245] call printf_uchar
  // [317] phi from print::@2 to printf_uchar [phi:print::@2->printf_uchar]
  // [317] phi printf_uchar::uvalue#2 = printf_uchar::uvalue#0 [phi:print::@2->printf_uchar#0] -- register_copy 
  jsr printf_uchar
  // print::@14
  // [246] print::i#1 = ++ print::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [226] phi from print::@14 to print::@1 [phi:print::@14->print::@1]
  // [226] phi print::i#2 = print::i#1 [phi:print::@14->print::@1#0] -- register_copy 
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
  // Values of hexadecimal digits
  RADIX_HEXADECIMAL_VALUES_CHAR: .byte $10
.segment Data
  // Values of decimal digits
  RADIX_DECIMAL_VALUES: .word $2710, $3e8, $64, $a
.segment Data
  // Values of decimal digits
  RADIX_DECIMAL_VALUES_LONG: .dword $3b9aca00, $5f5e100, $989680, $f4240, $186a0, $2710, $3e8, $64, $a
.segment Data
  // The board. board[i] holds the column position of the queen on row i. 
  board: .fill $14, 0
.segment Data
  s3: .text @"\n"
  .byte 0
.segment Data
  // Buffer used for stringified number being printed
  printf_buffer: .fill SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER, 0

