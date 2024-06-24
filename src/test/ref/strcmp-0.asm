  // Commodore 64 PRG executable file
.file [name="strcmp-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
/// Test strcmp()
  // Global constants and variables

    // constants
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
// void * memcpy(__zp(4) void *destination, __zp(2) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label src_end = $10
  .label dst = $12
  .label src = $14
  .label destination = $12
  .label source = $14
    // [244] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [245] memcpy::src#4 = (char *)memcpy::source#2
  // [246] memcpy::dst#4 = (char *)memcpy::destination#2
  // [247] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [247] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [247] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [248] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [249] return 
  rts
  // memcpy::@2
__b2:
  // [250] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [251] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [252] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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

  .label str = $14
  .label dst = $14
  .label end = $12
    // memset::@1
  // [254] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [255] memset::dst#4 = (char *)memset::str#3
  // [256] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [256] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [257] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [258] return 
  rts
  // memset::@3
__b3:
  // [259] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [260] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // memcmp
/// Compares the first n bytes of memory area str1 and memory area str2.
/// @param str1 This is the pointer to a block of memory.
/// @param str2 This is the pointer to a block of memory.
/// @param n This is the number of bytes to be compared.
/// @return if Return value < 0 then it indicates str1 is less than str2.
///         if Return value > 0 then it indicates str2 is less than str1.
///         if Return value = 0 then it indicates str1 is equal to str2.
// __zp($f) int memcmp(__zp($1d) const void *str1, __zp($18) const void *str2, __zp($1f) unsigned int n)
memcmp: {

    // constants

    // variables

  .label str1 = $1f
  .label str2 = $17
  .label n = $19
  .label s1 = $1f
  .label return = $1b
  .label s2 = $17
    // [191] memcmp::s1#6 = (char *)memcmp::str1#4
  // [192] memcmp::s2#6 = (char *)memcmp::str2#4
  // [193] phi from memcmp memcmp::@3 to memcmp::@1 [phi:memcmp/memcmp::@3->memcmp::@1]
  // [193] phi memcmp::s2#2 = memcmp::s2#6 [phi:memcmp/memcmp::@3->memcmp::@1#0] -- register_copy 
  // [193] phi memcmp::s1#2 = memcmp::s1#6 [phi:memcmp/memcmp::@3->memcmp::@1#1] -- register_copy 
  // [193] phi memcmp::n#5 = memcmp::n#7 [phi:memcmp/memcmp::@3->memcmp::@1#2] -- register_copy 
  // memcmp::@1
__b1:
  // [194] if(memcmp::n#5!=0) goto memcmp::@2 -- vwuz1_neq_0_then_la1 
  lda.z n
  ora.z n+1
  bne __b2
  // [195] phi from memcmp::@1 to memcmp::@return [phi:memcmp::@1->memcmp::@return]
  // [195] phi memcmp::return#2 = 0 [phi:memcmp::@1->memcmp::@return#0] -- vwsz1=vbsc1 
  lda #<0
  sta.z return
  sta.z return+1
  // memcmp::@return
  // [196] return 
  rts
  // memcmp::@2
__b2:
  // [197] if(*memcmp::s1#2==*memcmp::s2#2) goto memcmp::@3 -- _deref_pbuz1_eq__deref_pbuz2_then_la1 
  ldy #0
  lda (s1),y
  cmp (s2),y
  beq __b3
  // memcmp::@4
  // [198] memcmp::$3 = *memcmp::s1#2 - *memcmp::s2#2 -- vbuaa=_deref_pbuz1_minus__deref_pbuz2 
  lda (s1),y
  sec
  sbc (s2),y
  // [199] memcmp::return#1 = (int)(signed char)memcmp::$3 -- vwsz1=_sword_vbsaa 
  sta.z return
  ora #$7f
  bmi !+
  tya
!:
  sta.z return+1
  // [195] phi from memcmp::@4 to memcmp::@return [phi:memcmp::@4->memcmp::@return]
  // [195] phi memcmp::return#2 = memcmp::return#1 [phi:memcmp::@4->memcmp::@return#0] -- register_copy 
  rts
  // memcmp::@3
__b3:
  // [200] memcmp::n#0 = -- memcmp::n#5 -- vwuz1=_dec_vwuz1 
  lda.z n
  bne !+
  dec.z n+1
!:
  dec.z n
  // [201] memcmp::s1#1 = ++ memcmp::s1#2 -- pbuz1=_inc_pbuz1 
  inc.z s1
  bne !+
  inc.z s1+1
!:
  // [202] memcmp::s2#1 = ++ memcmp::s2#2 -- pbuz1=_inc_pbuz1 
  inc.z s2
  bne !+
  inc.z s2+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // strcmp
/// compares the string pointed to, by str1 to the string pointed to by str2.
/// @param str1 This is the first string to be compared.
/// @param str2 This is the second string to be compared.
/// @return if Return value < 0 then it indicates str1 is less than str2.
///         if Return value > 0 then it indicates str2 is less than str1.
///         if Return value = 0 then it indicates str1 is equal to str2.
// __zp($f) int strcmp(const char *str1, const char *str2)
strcmp: {

    // constants

    // variables

  .label s1 = $1f
  .label return = $1b
  .label s2 = $19
    // [136] phi from strcmp strcmp::@4 to strcmp::@1 [phi:strcmp/strcmp::@4->strcmp::@1]
  // [136] phi strcmp::s2#2 = strcmp::s2#0 [phi:strcmp/strcmp::@4->strcmp::@1#0] -- register_copy 
  // [136] phi strcmp::s1#2 = strcmp::s1#0 [phi:strcmp/strcmp::@4->strcmp::@1#1] -- register_copy 
  // strcmp::@1
__b1:
  // [137] if(*strcmp::s1#2==*strcmp::s2#2) goto strcmp::@2 -- _deref_pbuz1_eq__deref_pbuz2_then_la1 
  ldy #0
  lda (s1),y
  cmp (s2),y
  beq __b2
  // strcmp::@3
  // [138] strcmp::$0 = *strcmp::s1#2 - *strcmp::s2#2 -- vbuaa=_deref_pbuz1_minus__deref_pbuz2 
  lda (s1),y
  sec
  sbc (s2),y
  // [139] strcmp::return#0 = (int)(signed char)strcmp::$0 -- vwsz1=_sword_vbsaa 
  sta.z return
  ora #$7f
  bmi !+
  tya
!:
  sta.z return+1
  // [140] phi from strcmp::@3 to strcmp::@return [phi:strcmp::@3->strcmp::@return]
  // [140] phi strcmp::return#11 = strcmp::return#0 [phi:strcmp::@3->strcmp::@return#0] -- register_copy 
  // strcmp::@return
  // [141] return 
  rts
  // strcmp::@2
__b2:
  // [142] if(*strcmp::s1#2!=0) goto strcmp::@4 -- _deref_pbuz1_neq_0_then_la1 
  ldy #0
  lda (s1),y
  cmp #0
  bne __b4
  // [140] phi from strcmp::@2 to strcmp::@return [phi:strcmp::@2->strcmp::@return]
  // [140] phi strcmp::return#11 = 0 [phi:strcmp::@2->strcmp::@return#0] -- vwsz1=vbsc1 
  tya
  sta.z return
  sta.z return+1
  rts
  // strcmp::@4
__b4:
  // [143] strcmp::s1#1 = ++ strcmp::s1#2 -- pbuz1=_inc_pbuz1 
  inc.z s1
  bne !+
  inc.z s1+1
!:
  // [144] strcmp::s2#1 = ++ strcmp::s2#2 -- pbuz1=_inc_pbuz1 
  inc.z s2
  bne !+
  inc.z s2+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // strncmp
/// Compares at most the first n bytes of str1 and str2.
/// @param str1 This is the first string to be compared.
/// @param str2 This is the second string to be compared.
/// @param The maximum number of characters to be compared.
/// @return if Return value < 0 then it indicates str1 is less than str2.
///         if Return value > 0 then it indicates str2 is less than str1.
///         if Return value = 0 then it indicates str1 is equal to str2.
// __zp($18) int strncmp(const char *str1, const char *str2, __zp($1d) unsigned int n)
strncmp: {

    // constants

    // variables

  .label s1 = $19
  .label n = $1f
  .label return = $17
  .label s2 = $1b
    // [179] phi from strncmp strncmp::@4 to strncmp::@1 [phi:strncmp/strncmp::@4->strncmp::@1]
  // [179] phi strncmp::n#6 = strncmp::n#8 [phi:strncmp/strncmp::@4->strncmp::@1#0] -- register_copy 
  // [179] phi strncmp::s2#2 = strncmp::s2#0 [phi:strncmp/strncmp::@4->strncmp::@1#1] -- register_copy 
  // [179] phi strncmp::s1#2 = strncmp::s1#0 [phi:strncmp/strncmp::@4->strncmp::@1#2] -- register_copy 
  // strncmp::@1
__b1:
  // [180] if(*strncmp::s1#2==*strncmp::s2#2) goto strncmp::@2 -- _deref_pbuz1_eq__deref_pbuz2_then_la1 
  ldy #0
  lda (s1),y
  cmp (s2),y
  beq __b2
  // strncmp::@3
  // [181] strncmp::$0 = *strncmp::s1#2 - *strncmp::s2#2 -- vbuaa=_deref_pbuz1_minus__deref_pbuz2 
  lda (s1),y
  sec
  sbc (s2),y
  // [182] strncmp::return#0 = (int)(signed char)strncmp::$0 -- vwsz1=_sword_vbsaa 
  sta.z return
  ora #$7f
  bmi !+
  tya
!:
  sta.z return+1
  // [183] phi from strncmp::@3 to strncmp::@return [phi:strncmp::@3->strncmp::@return]
  // [183] phi strncmp::return#2 = strncmp::return#0 [phi:strncmp::@3->strncmp::@return#0] -- register_copy 
  rts
  // [183] phi from strncmp::@2 strncmp::@5 to strncmp::@return [phi:strncmp::@2/strncmp::@5->strncmp::@return]
__b3:
  // [183] phi strncmp::return#2 = 0 [phi:strncmp::@2/strncmp::@5->strncmp::@return#0] -- vwsz1=vbsc1 
  lda #<0
  sta.z return
  sta.z return+1
  // strncmp::@return
  // [184] return 
  rts
  // strncmp::@2
__b2:
  // [185] strncmp::n#0 = -- strncmp::n#6 -- vwuz1=_dec_vwuz1 
  lda.z n
  bne !+
  dec.z n+1
!:
  dec.z n
  // [186] if(*strncmp::s1#2==0) goto strncmp::@return -- _deref_pbuz1_eq_0_then_la1 
  ldy #0
  lda (s1),y
  cmp #0
  beq __b3
  // strncmp::@5
  // [187] if(strncmp::n#0==0) goto strncmp::@return -- vwuz1_eq_0_then_la1 
  lda.z n
  ora.z n+1
  beq __b3
  // strncmp::@4
  // [188] strncmp::s1#1 = ++ strncmp::s1#2 -- pbuz1=_inc_pbuz1 
  inc.z s1
  bne !+
  inc.z s1+1
!:
  // [189] strncmp::s2#1 = ++ strncmp::s2#2 -- pbuz1=_inc_pbuz1 
  inc.z s2
  bne !+
  inc.z s2+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // uctoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void uctoa(__register(X) char value, __zp($18) char *buffer, char radix)
uctoa: {

    // constants

    // variables

  .label digit_value = $16
  .label started = $1d
  .label buffer = $17
  .label digit = $1e
    // [262] phi from uctoa to uctoa::@1 [phi:uctoa->uctoa::@1]
  // [262] phi uctoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:uctoa->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [262] phi uctoa::started#2 = 0 [phi:uctoa->uctoa::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z started
  // [262] phi uctoa::value#2 = uctoa::value#1 [phi:uctoa->uctoa::@1#2] -- register_copy 
  // [262] phi uctoa::digit#2 = 0 [phi:uctoa->uctoa::@1#3] -- vbuz1=vbuc1 
  sta.z digit
  // uctoa::@1
__b1:
  // [263] if(uctoa::digit#2<3-1) goto uctoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #3-1
  bcc __b2
  // uctoa::@3
  // [264] *uctoa::buffer#11 = DIGITS[uctoa::value#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [265] uctoa::buffer#3 = ++ uctoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [266] *uctoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // uctoa::@return
  // [267] return 
  rts
  // uctoa::@2
__b2:
  // [268] uctoa::digit_value#0 = RADIX_DECIMAL_VALUES_CHAR[uctoa::digit#2] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z digit
  lda RADIX_DECIMAL_VALUES_CHAR,y
  sta.z digit_value
  // [269] if(0!=uctoa::started#2) goto uctoa::@5 -- 0_neq_vbuz1_then_la1 
  lda.z started
  bne __b5
  // uctoa::@7
  // [270] if(uctoa::value#2>=uctoa::digit_value#0) goto uctoa::@5 -- vbuxx_ge_vbuz1_then_la1 
  cpx.z digit_value
  bcs __b5
  // [271] phi from uctoa::@7 to uctoa::@4 [phi:uctoa::@7->uctoa::@4]
  // [271] phi uctoa::buffer#14 = uctoa::buffer#11 [phi:uctoa::@7->uctoa::@4#0] -- register_copy 
  // [271] phi uctoa::started#4 = uctoa::started#2 [phi:uctoa::@7->uctoa::@4#1] -- register_copy 
  // [271] phi uctoa::value#6 = uctoa::value#2 [phi:uctoa::@7->uctoa::@4#2] -- register_copy 
  // uctoa::@4
__b4:
  // [272] uctoa::digit#1 = ++ uctoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [262] phi from uctoa::@4 to uctoa::@1 [phi:uctoa::@4->uctoa::@1]
  // [262] phi uctoa::buffer#11 = uctoa::buffer#14 [phi:uctoa::@4->uctoa::@1#0] -- register_copy 
  // [262] phi uctoa::started#2 = uctoa::started#4 [phi:uctoa::@4->uctoa::@1#1] -- register_copy 
  // [262] phi uctoa::value#2 = uctoa::value#6 [phi:uctoa::@4->uctoa::@1#2] -- register_copy 
  // [262] phi uctoa::digit#2 = uctoa::digit#1 [phi:uctoa::@4->uctoa::@1#3] -- register_copy 
  jmp __b1
  // uctoa::@5
__b5:
  // [273] uctoa_append::buffer#0 = uctoa::buffer#11
  // [274] uctoa_append::value#0 = uctoa::value#2
  // [275] uctoa_append::sub#0 = uctoa::digit_value#0
  // [276] call uctoa_append
  // [288] phi from uctoa::@5 to uctoa_append [phi:uctoa::@5->uctoa_append]
  jsr uctoa_append
  // [277] uctoa_append::return#0 = uctoa_append::value#2
  // uctoa::@6
  // [278] uctoa::value#0 = uctoa_append::return#0
  // [279] uctoa::buffer#4 = ++ uctoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [271] phi from uctoa::@6 to uctoa::@4 [phi:uctoa::@6->uctoa::@4]
  // [271] phi uctoa::buffer#14 = uctoa::buffer#4 [phi:uctoa::@6->uctoa::@4#0] -- register_copy 
  // [271] phi uctoa::started#4 = 1 [phi:uctoa::@6->uctoa::@4#1] -- vbuz1=vbuc1 
  lda #1
  sta.z started
  // [271] phi uctoa::value#6 = uctoa::value#0 [phi:uctoa::@6->uctoa::@4#2] -- register_copy 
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
// __register(X) char uctoa_append(__zp($18) char *buffer, __register(X) char value, __zp($e) char sub)
uctoa_append: {

    // constants

    // variables

  .label sub = $16
  .label buffer = $17
    // [289] phi from uctoa_append to uctoa_append::@1 [phi:uctoa_append->uctoa_append::@1]
  // [289] phi uctoa_append::digit#2 = 0 [phi:uctoa_append->uctoa_append::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [289] phi uctoa_append::value#2 = uctoa_append::value#0 [phi:uctoa_append->uctoa_append::@1#1] -- register_copy 
  // uctoa_append::@1
__b1:
  // [290] if(uctoa_append::value#2>=uctoa_append::sub#0) goto uctoa_append::@2 -- vbuxx_ge_vbuz1_then_la1 
  cpx.z sub
  bcs __b2
  // uctoa_append::@3
  // [291] *uctoa_append::buffer#0 = DIGITS[uctoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // uctoa_append::@return
  // [292] return 
  rts
  // uctoa_append::@2
__b2:
  // [293] uctoa_append::digit#1 = ++ uctoa_append::digit#2 -- vbuyy=_inc_vbuyy 
  iny
  // [294] uctoa_append::value#1 = uctoa_append::value#2 - uctoa_append::sub#0 -- vbuxx=vbuxx_minus_vbuz1 
  txa
  sec
  sbc.z sub
  tax
  // [289] phi from uctoa_append::@2 to uctoa_append::@1 [phi:uctoa_append::@2->uctoa_append::@1]
  // [289] phi uctoa_append::digit#2 = uctoa_append::digit#1 [phi:uctoa_append::@2->uctoa_append::@1#0] -- register_copy 
  // [289] phi uctoa_append::value#2 = uctoa_append::value#1 [phi:uctoa_append::@2->uctoa_append::@1#1] -- register_copy 
  jmp __b1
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
    // [115] if(gotoxy::y#3<$19+1) goto gotoxy::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19+1
  bcc __b2
  // [117] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [117] phi gotoxy::y#4 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [116] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [117] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [117] phi gotoxy::y#4 = gotoxy::y#3 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
  // gotoxy::@2
__b2:
  // [118] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [119] conio_cursor_y = gotoxy::y#4 -- vbuz1=vbuxx 
  stx.z conio_cursor_y
  // [120] gotoxy::$7 = (unsigned int)gotoxy::y#4 -- vwuz1=_word_vbuxx 
  txa
  sta.z gotoxy__7
  lda #0
  sta.z gotoxy__7+1
  // [121] gotoxy::$8 = gotoxy::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z gotoxy__7
  asl
  sta.z gotoxy__8
  lda.z gotoxy__7+1
  rol
  sta.z gotoxy__8+1
  asl.z gotoxy__8
  rol.z gotoxy__8+1
  // [122] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z gotoxy__9
  adc.z gotoxy__8
  sta.z gotoxy__9
  lda.z gotoxy__9+1
  adc.z gotoxy__8+1
  sta.z gotoxy__9+1
  // [123] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  // [124] gotoxy::$5 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z gotoxy__5
  lda.z line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z gotoxy__5+1
  // [125] conio_line_text = gotoxy::$5 -- pbuz1=pbuz2 
  lda.z gotoxy__5
  sta.z conio_line_text
  lda.z gotoxy__5+1
  sta.z conio_line_text+1
  // [126] gotoxy::$6 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z gotoxy__6
  clc
  adc #<COLORRAM
  sta.z gotoxy__6
  lda.z gotoxy__6+1
  adc #>COLORRAM
  sta.z gotoxy__6+1
  // [127] conio_line_color = gotoxy::$6 -- pbuz1=pbuz2 
  lda.z gotoxy__6
  sta.z conio_line_color
  lda.z gotoxy__6+1
  sta.z conio_line_color+1
  // gotoxy::@return
  // [128] return 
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
  // [20] conio_line_color[conio_cursor_x] = conio_textcolor#26 -- pbuz1_derefidx_vbuz2=vbuz3 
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

    // [129] conio_line_text = conio_line_text + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [130] conio_line_color = conio_line_color + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [131] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [132] conio_cursor_y = ++ conio_cursor_y -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_y
  // [133] call cscroll
  jsr cscroll
  // cputln::@return
  // [134] return 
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

    // [203] if(conio_cursor_y!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [204] if(0!=conio_scroll_enable#11) goto cscroll::@3 -- 0_neq_vbuz1_then_la1 
  lda.z conio_scroll_enable
  bne __b3
  // [205] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [206] call gotoxy
  // [114] phi from cscroll::@2 to gotoxy [phi:cscroll::@2->gotoxy]
  // [114] phi gotoxy::y#3 = 0 [phi:cscroll::@2->gotoxy#0] -- vbuxx=vbuc1 
  ldx #0
  jsr gotoxy
  // cscroll::@return
__breturn:
  // [207] return 
  rts
  // [208] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [209] call memcpy
  // [243] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [243] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [243] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [210] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [211] call memcpy
  // [243] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [243] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [243] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [212] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [213] call memset
  // [253] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [253] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [253] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [214] memset::c#1 = conio_textcolor#26 -- vbuxx=vbuz1 
  ldx.z conio_textcolor
  // [215] call memset
  // [253] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [253] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [253] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [216] conio_line_text = conio_line_text - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [217] conio_line_color = conio_line_color - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [218] conio_cursor_y = -- conio_cursor_y -- vbuz1=_dec_vbuz1 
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
  // [114] phi from conio_c64_init::@1 to gotoxy [phi:conio_c64_init::@1->gotoxy]
  // [114] phi gotoxy::y#3 = gotoxy::y#2 [phi:conio_c64_init::@1->gotoxy#0] -- register_copy 
  jsr gotoxy
  // conio_c64_init::@return
  // [15] return 
  rts
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(__zp($1f) void (*putc)(char), __zp($f) const char *s)
printf_str: {

    // constants

    // variables

  .label putc = $19
  .label s = $1b
    // [220] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [220] phi printf_str::s#9 = printf_str::s#10 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [221] printf_str::c#1 = *printf_str::s#9 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [222] printf_str::s#0 = ++ printf_str::s#9 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [223] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [224] return 
  rts
  // printf_str::@2
__b2:
  // [225] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [226] callexecute *printf_str::putc#10  -- call__deref_pprz1 
  jsr icall1
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
icall1:
  jmp (putc)
}

    // code segment
.segment Code
  // printf_schar
// Print a signed char using a specific format
// void printf_schar(void (*putc)(char), __register(X) signed char value, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_schar: {

    // constants

    // variables

    // [229] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [230] if(printf_schar::value#3<0) goto printf_schar::@1 -- vbsxx_lt_0_then_la1 
  cpx #0
  bmi __b1
  // [233] phi from printf_schar printf_schar::@1 to printf_schar::@2 [phi:printf_schar/printf_schar::@1->printf_schar::@2]
  // [233] phi printf_schar::value#5 = printf_schar::value#3 [phi:printf_schar/printf_schar::@1->printf_schar::@2#0] -- register_copy 
  jmp __b2
  // printf_schar::@1
__b1:
  // [231] printf_schar::value#0 = - printf_schar::value#3 -- vbsxx=_neg_vbsxx 
  txa
  eor #$ff
  clc
  adc #1
  tax
  // [232] *((char *)&printf_buffer) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta printf_buffer
  // printf_schar::@2
__b2:
  // [234] uctoa::value#1 = (char)printf_schar::value#5
  // [235] call uctoa
  // [261] phi from printf_schar::@2 to uctoa [phi:printf_schar::@2->uctoa]
  jsr uctoa
  // printf_schar::@3
  // [236] printf_number_buffer::buffer_sign#0 = *((char *)&printf_buffer) -- vbuaa=_deref_pbuc1 
  lda printf_buffer
  // [237] call printf_number_buffer
// Print using format
  // [280] phi from printf_schar::@3 to printf_number_buffer [phi:printf_schar::@3->printf_number_buffer]
  jsr printf_number_buffer
  // printf_schar::@return
  // [238] return 
  rts
}

    // code segment
.segment Code
  // printf_number_buffer
// Print the contents of the number buffer using a specific format.
// This handles minimum length, zero-filling, and left/right justification from the format
// void printf_number_buffer(void (*putc)(char), __register(A) char buffer_sign, char *buffer_digits, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_number_buffer: {

    // constants
  .label buffer_digits = printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  .label putc = cputc

    // variables

    // printf_number_buffer::@1
  // [281] if(0==printf_number_buffer::buffer_sign#0) goto printf_number_buffer::@2 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b2
  // printf_number_buffer::@3
  // [282] stackpush(char) = printf_number_buffer::buffer_sign#0 -- _stackpushbyte_=vbuaa 
  pha
  // [283] callexecute cputc  -- call_vprc1 
  jsr cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [285] phi from printf_number_buffer::@1 printf_number_buffer::@3 to printf_number_buffer::@2 [phi:printf_number_buffer::@1/printf_number_buffer::@3->printf_number_buffer::@2]
  // printf_number_buffer::@2
__b2:
  // [286] call printf_str
  // [219] phi from printf_number_buffer::@2 to printf_str [phi:printf_number_buffer::@2->printf_str]
  // [219] phi printf_str::putc#10 = printf_number_buffer::putc#0 [phi:printf_number_buffer::@2->printf_str#0] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_str.putc
  lda #>putc
  sta.z printf_str.putc+1
  // [219] phi printf_str::s#10 = printf_number_buffer::buffer_digits#0 [phi:printf_number_buffer::@2->printf_str#1] -- pbuz1=pbuc1 
  lda #<buffer_digits
  sta.z printf_str.s
  lda #>buffer_digits
  sta.z printf_str.s+1
  jsr printf_str
  // printf_number_buffer::@return
  // [287] return 
  rts
}

    // code segment
.segment Code
  // printf_string
// Print a string value using a specific format
// Handles justification and min length 
// void printf_string(void (*putc)(char), __zp($1d) char *str, char format_min_length, char format_justify_left)
printf_string: {

    // constants

    // variables

  .label str = $1f
    // printf_string::@1
  // [240] printf_str::s#2 = printf_string::str#2 -- pbuz1=pbuz2 
  lda.z str
  sta.z printf_str.s
  lda.z str+1
  sta.z printf_str.s+1
  // [241] call printf_str
  // [219] phi from printf_string::@1 to printf_str [phi:printf_string::@1->printf_str]
  // [219] phi printf_str::putc#10 = &cputc [phi:printf_string::@1->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [219] phi printf_str::s#10 = printf_str::s#2 [phi:printf_string::@1->printf_str#1] -- register_copy 
  jsr printf_str
  // printf_string::@return
  // [242] return 
  rts
}

    // code segment
.segment Code
  // assert_cmp
// void assert_cmp(__zp($22) signed char expect, __zp($21) signed char actual, __zp($1d) char *message)
assert_cmp: {

    // constants

    // variables

  .label actual = $21
  .label expect = $22
  .label message = $1f
    // [146] if(assert_cmp::expect#17==-1) goto assert_cmp::@3 -- vbsz1_eq_vbsc1_then_la1 
  lda #-1
  cmp.z expect
  bne !__b3+
  jmp __b3
!__b3:
  // assert_cmp::@1
  // [147] if(assert_cmp::expect#17==0) goto assert_cmp::@4 -- vbsz1_eq_0_then_la1 
  lda.z expect
  cmp #0
  bne !__b4+
  jmp __b4
!__b4:
  // assert_cmp::@2
  // [148] if(assert_cmp::expect#17!=1) goto assert_cmp::@6 -- vbsz1_neq_vbsc1_then_la1 
  lda #1
  cmp.z expect
  bne __b2
  // assert_cmp::@5
  // [149] assert_cmp::$2 = assert_cmp::actual#17 > 0 -- vboaa=vbsz1_gt_vbsc1 
  lda.z actual
  sec
  sbc #0
  beq !a+
  bvs !+
  eor #$80
!:
  asl
  lda #0
  rol
!a:
  // [150] assert_cmp::ok#3 = (char)assert_cmp::$2
  // [151] phi from assert_cmp::@3 assert_cmp::@4 assert_cmp::@5 to assert_cmp::@6 [phi:assert_cmp::@3/assert_cmp::@4/assert_cmp::@5->assert_cmp::@6]
  // [151] phi assert_cmp::ok#4 = assert_cmp::ok#1 [phi:assert_cmp::@3/assert_cmp::@4/assert_cmp::@5->assert_cmp::@6#0] -- register_copy 
  jmp __b6
  // [151] phi from assert_cmp::@2 to assert_cmp::@6 [phi:assert_cmp::@2->assert_cmp::@6]
__b2:
  // [151] phi assert_cmp::ok#4 = 0 [phi:assert_cmp::@2->assert_cmp::@6#0] -- vbuaa=vbuc1 
  lda #0
  // assert_cmp::@6
__b6:
  // [152] if(0!=assert_cmp::ok#4) goto assert_cmp::@7 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b7
  // [153] phi from assert_cmp::@6 to assert_cmp::@10 [phi:assert_cmp::@6->assert_cmp::@10]
  // assert_cmp::@10
  // [154] call printf_str
  // [219] phi from assert_cmp::@10 to printf_str [phi:assert_cmp::@10->printf_str]
  // [219] phi printf_str::putc#10 = &cputc [phi:assert_cmp::@10->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [219] phi printf_str::s#10 = assert_cmp::s2 [phi:assert_cmp::@10->printf_str#1] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // assert_cmp::@11
  // [155] printf_schar::value#1 = assert_cmp::expect#17 -- vbsxx=vbsz1 
  ldx.z expect
  // [156] call printf_schar
  // [228] phi from assert_cmp::@11 to printf_schar [phi:assert_cmp::@11->printf_schar]
  // [228] phi printf_schar::value#3 = printf_schar::value#1 [phi:assert_cmp::@11->printf_schar#0] -- register_copy 
  jsr printf_schar
  // [157] phi from assert_cmp::@11 to assert_cmp::@12 [phi:assert_cmp::@11->assert_cmp::@12]
  // assert_cmp::@12
  // [158] call printf_str
  // [219] phi from assert_cmp::@12 to printf_str [phi:assert_cmp::@12->printf_str]
  // [219] phi printf_str::putc#10 = &cputc [phi:assert_cmp::@12->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [219] phi printf_str::s#10 = assert_cmp::s3 [phi:assert_cmp::@12->printf_str#1] -- pbuz1=pbuc1 
  lda #<s3
  sta.z printf_str.s
  lda #>s3
  sta.z printf_str.s+1
  jsr printf_str
  // assert_cmp::@13
  // [159] printf_schar::value#2 = assert_cmp::actual#17 -- vbsxx=vbsz1 
  ldx.z actual
  // [160] call printf_schar
  // [228] phi from assert_cmp::@13 to printf_schar [phi:assert_cmp::@13->printf_schar]
  // [228] phi printf_schar::value#3 = printf_schar::value#2 [phi:assert_cmp::@13->printf_schar#0] -- register_copy 
  jsr printf_schar
  // [161] phi from assert_cmp::@13 to assert_cmp::@14 [phi:assert_cmp::@13->assert_cmp::@14]
  // assert_cmp::@14
  // [162] call printf_str
  // [219] phi from assert_cmp::@14 to printf_str [phi:assert_cmp::@14->printf_str]
  // [219] phi printf_str::putc#10 = &cputc [phi:assert_cmp::@14->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [219] phi printf_str::s#10 = assert_cmp::s4 [phi:assert_cmp::@14->printf_str#1] -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_str.s
  lda #>s4
  sta.z printf_str.s+1
  jsr printf_str
  // assert_cmp::@15
  // [163] printf_string::str#1 = assert_cmp::message#17
  // [164] call printf_string
  // [239] phi from assert_cmp::@15 to printf_string [phi:assert_cmp::@15->printf_string]
  // [239] phi printf_string::str#2 = printf_string::str#1 [phi:assert_cmp::@15->printf_string#0] -- register_copy 
  jsr printf_string
  // [165] phi from assert_cmp::@15 to assert_cmp::@16 [phi:assert_cmp::@15->assert_cmp::@16]
  // assert_cmp::@16
  // [166] call printf_str
  // [219] phi from assert_cmp::@16 to printf_str [phi:assert_cmp::@16->printf_str]
  // [219] phi printf_str::putc#10 = &cputc [phi:assert_cmp::@16->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [219] phi printf_str::s#10 = assert_cmp::s1 [phi:assert_cmp::@16->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // assert_cmp::@return
  // [167] return 
  rts
  // [168] phi from assert_cmp::@6 to assert_cmp::@7 [phi:assert_cmp::@6->assert_cmp::@7]
  // assert_cmp::@7
__b7:
  // [169] call printf_str
  // [219] phi from assert_cmp::@7 to printf_str [phi:assert_cmp::@7->printf_str]
  // [219] phi printf_str::putc#10 = &cputc [phi:assert_cmp::@7->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [219] phi printf_str::s#10 = assert_cmp::s [phi:assert_cmp::@7->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // assert_cmp::@8
  // [170] printf_string::str#0 = assert_cmp::message#17
  // [171] call printf_string
  // [239] phi from assert_cmp::@8 to printf_string [phi:assert_cmp::@8->printf_string]
  // [239] phi printf_string::str#2 = printf_string::str#0 [phi:assert_cmp::@8->printf_string#0] -- register_copy 
  jsr printf_string
  // [172] phi from assert_cmp::@8 to assert_cmp::@9 [phi:assert_cmp::@8->assert_cmp::@9]
  // assert_cmp::@9
  // [173] call printf_str
  // [219] phi from assert_cmp::@9 to printf_str [phi:assert_cmp::@9->printf_str]
  // [219] phi printf_str::putc#10 = &cputc [phi:assert_cmp::@9->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [219] phi printf_str::s#10 = assert_cmp::s1 [phi:assert_cmp::@9->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  rts
  // assert_cmp::@4
__b4:
  // [174] assert_cmp::$1 = assert_cmp::actual#17 == 0 -- vboaa=vbsz1_eq_vbsc1 
  lda.z actual
  eor #0
  beq !+
  lda #1
!:
  eor #1
  // [175] assert_cmp::ok#2 = (char)assert_cmp::$1
  jmp __b6
  // assert_cmp::@3
__b3:
  // [176] assert_cmp::$0 = assert_cmp::actual#17 < 0 -- vboaa=vbsz1_lt_vbsc1 
  lda.z actual
  sec
  sbc #0
  bvc !+
  eor #$80
!:
  asl
  lda #0
  rol
  // [177] assert_cmp::ok#1 = (char)assert_cmp::$0
  jmp __b6
.segment Data
  s: .text "ok! "
  .byte 0
.segment Data
  s1: .text @"\n"
  .byte 0
.segment Data
  s2: .text "Assert failed. expected:"
  .byte 0
.segment Data
  s3: .text " actual:"
  .byte 0
.segment Data
  s4: .text ". "
  .byte 0
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [29] call strcmp
  // [135] phi from main to strcmp [phi:main->strcmp]
  // [135] phi strcmp::s2#0 = main::str2 [phi:main->strcmp#0] -- pbuz1=pbuc1 
  lda #<str2
  sta.z strcmp.s2
  lda #>str2
  sta.z strcmp.s2+1
  // [135] phi strcmp::s1#0 = main::str1 [phi:main->strcmp#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z strcmp.s1
  lda #>str1
  sta.z strcmp.s1+1
  jsr strcmp
  // [30] strcmp::return#12 = strcmp::return#11
  // main::@2
  // [31] assert_cmp::actual#0 = strcmp::return#12 -- vbsz1=vwsz2 
  lda.z strcmp.return
  sta.z assert_cmp.actual
  // [32] call assert_cmp
  // [145] phi from main::@2 to assert_cmp [phi:main::@2->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message [phi:main::@2->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message
  sta.z assert_cmp.message
  lda #>message
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#0 [phi:main::@2->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = -1 [phi:main::@2->assert_cmp#2] -- vbsz1=vbsc1 
  lda #-1
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [33] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [34] call strcmp
  // [135] phi from main::@3 to strcmp [phi:main::@3->strcmp]
  // [135] phi strcmp::s2#0 = main::str21 [phi:main::@3->strcmp#0] -- pbuz1=pbuc1 
  lda #<str21
  sta.z strcmp.s2
  lda #>str21
  sta.z strcmp.s2+1
  // [135] phi strcmp::s1#0 = main::str11 [phi:main::@3->strcmp#1] -- pbuz1=pbuc1 
  lda #<str11
  sta.z strcmp.s1
  lda #>str11
  sta.z strcmp.s1+1
  jsr strcmp
  // [35] strcmp::return#13 = strcmp::return#11
  // main::@4
  // [36] assert_cmp::actual#1 = strcmp::return#13 -- vbsz1=vwsz2 
  lda.z strcmp.return
  sta.z assert_cmp.actual
  // [37] call assert_cmp
  // [145] phi from main::@4 to assert_cmp [phi:main::@4->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message1 [phi:main::@4->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message1
  sta.z assert_cmp.message
  lda #>message1
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#1 [phi:main::@4->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = -1 [phi:main::@4->assert_cmp#2] -- vbsz1=vbsc1 
  lda #-1
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [38] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [39] call strcmp
  // [135] phi from main::@5 to strcmp [phi:main::@5->strcmp]
  // [135] phi strcmp::s2#0 = main::str11 [phi:main::@5->strcmp#0] -- pbuz1=pbuc1 
  lda #<str11
  sta.z strcmp.s2
  lda #>str11
  sta.z strcmp.s2+1
  // [135] phi strcmp::s1#0 = main::str12 [phi:main::@5->strcmp#1] -- pbuz1=pbuc1 
  lda #<str12
  sta.z strcmp.s1
  lda #>str12
  sta.z strcmp.s1+1
  jsr strcmp
  // [40] strcmp::return#14 = strcmp::return#11
  // main::@6
  // [41] assert_cmp::actual#2 = strcmp::return#14 -- vbsz1=vwsz2 
  lda.z strcmp.return
  sta.z assert_cmp.actual
  // [42] call assert_cmp
  // [145] phi from main::@6 to assert_cmp [phi:main::@6->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message2 [phi:main::@6->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message2
  sta.z assert_cmp.message
  lda #>message2
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#2 [phi:main::@6->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = -1 [phi:main::@6->assert_cmp#2] -- vbsz1=vbsc1 
  lda #-1
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [43] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [44] call strcmp
  // [135] phi from main::@7 to strcmp [phi:main::@7->strcmp]
  // [135] phi strcmp::s2#0 = main::str13 [phi:main::@7->strcmp#0] -- pbuz1=pbuc1 
  lda #<str13
  sta.z strcmp.s2
  lda #>str13
  sta.z strcmp.s2+1
  // [135] phi strcmp::s1#0 = main::str13 [phi:main::@7->strcmp#1] -- pbuz1=pbuc1 
  lda #<str13
  sta.z strcmp.s1
  lda #>str13
  sta.z strcmp.s1+1
  jsr strcmp
  // [45] strcmp::return#15 = strcmp::return#11
  // main::@8
  // [46] assert_cmp::actual#3 = strcmp::return#15 -- vbsz1=vwsz2 
  lda.z strcmp.return
  sta.z assert_cmp.actual
  // [47] call assert_cmp
  // [145] phi from main::@8 to assert_cmp [phi:main::@8->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message3 [phi:main::@8->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message3
  sta.z assert_cmp.message
  lda #>message3
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#3 [phi:main::@8->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = 0 [phi:main::@8->assert_cmp#2] -- vbsz1=vbsc1 
  lda #0
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [48] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [49] call strcmp
  // [135] phi from main::@9 to strcmp [phi:main::@9->strcmp]
  // [135] phi strcmp::s2#0 = main::str14 [phi:main::@9->strcmp#0] -- pbuz1=pbuc1 
  lda #<str14
  sta.z strcmp.s2
  lda #>str14
  sta.z strcmp.s2+1
  // [135] phi strcmp::s1#0 = main::str14 [phi:main::@9->strcmp#1] -- pbuz1=pbuc1 
  lda #<str14
  sta.z strcmp.s1
  lda #>str14
  sta.z strcmp.s1+1
  jsr strcmp
  // [50] strcmp::return#16 = strcmp::return#11
  // main::@10
  // [51] assert_cmp::actual#4 = strcmp::return#16 -- vbsz1=vwsz2 
  lda.z strcmp.return
  sta.z assert_cmp.actual
  // [52] call assert_cmp
  // [145] phi from main::@10 to assert_cmp [phi:main::@10->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message4 [phi:main::@10->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message4
  sta.z assert_cmp.message
  lda #>message4
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#4 [phi:main::@10->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = 0 [phi:main::@10->assert_cmp#2] -- vbsz1=vbsc1 
  lda #0
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [53] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [54] call strcmp
  // [135] phi from main::@11 to strcmp [phi:main::@11->strcmp]
  // [135] phi strcmp::s2#0 = main::str25 [phi:main::@11->strcmp#0] -- pbuz1=pbuc1 
  lda #<str25
  sta.z strcmp.s2
  lda #>str25
  sta.z strcmp.s2+1
  // [135] phi strcmp::s1#0 = main::str15 [phi:main::@11->strcmp#1] -- pbuz1=pbuc1 
  lda #<str15
  sta.z strcmp.s1
  lda #>str15
  sta.z strcmp.s1+1
  jsr strcmp
  // [55] strcmp::return#17 = strcmp::return#11
  // main::@12
  // [56] assert_cmp::actual#5 = strcmp::return#17 -- vbsz1=vwsz2 
  lda.z strcmp.return
  sta.z assert_cmp.actual
  // [57] call assert_cmp
  // [145] phi from main::@12 to assert_cmp [phi:main::@12->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message5 [phi:main::@12->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message5
  sta.z assert_cmp.message
  lda #>message5
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#5 [phi:main::@12->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = 1 [phi:main::@12->assert_cmp#2] -- vbsz1=vbsc1 
  lda #1
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [58] phi from main::@12 to main::@13 [phi:main::@12->main::@13]
  // main::@13
  // [59] call strcmp
  // [135] phi from main::@13 to strcmp [phi:main::@13->strcmp]
  // [135] phi strcmp::s2#0 = main::str26 [phi:main::@13->strcmp#0] -- pbuz1=pbuc1 
  lda #<str26
  sta.z strcmp.s2
  lda #>str26
  sta.z strcmp.s2+1
  // [135] phi strcmp::s1#0 = main::str16 [phi:main::@13->strcmp#1] -- pbuz1=pbuc1 
  lda #<str16
  sta.z strcmp.s1
  lda #>str16
  sta.z strcmp.s1+1
  jsr strcmp
  // [60] strcmp::return#18 = strcmp::return#11
  // main::@14
  // [61] assert_cmp::actual#6 = strcmp::return#18 -- vbsz1=vwsz2 
  lda.z strcmp.return
  sta.z assert_cmp.actual
  // [62] call assert_cmp
  // [145] phi from main::@14 to assert_cmp [phi:main::@14->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message6 [phi:main::@14->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message6
  sta.z assert_cmp.message
  lda #>message6
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#6 [phi:main::@14->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = 1 [phi:main::@14->assert_cmp#2] -- vbsz1=vbsc1 
  lda #1
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [63] phi from main::@14 to main::@15 [phi:main::@14->main::@15]
  // main::@15
  // [64] call strcmp
  // [135] phi from main::@15 to strcmp [phi:main::@15->strcmp]
  // [135] phi strcmp::s2#0 = main::str27 [phi:main::@15->strcmp#0] -- pbuz1=pbuc1 
  lda #<str27
  sta.z strcmp.s2
  lda #>str27
  sta.z strcmp.s2+1
  // [135] phi strcmp::s1#0 = main::str16 [phi:main::@15->strcmp#1] -- pbuz1=pbuc1 
  lda #<str16
  sta.z strcmp.s1
  lda #>str16
  sta.z strcmp.s1+1
  jsr strcmp
  // [65] strcmp::return#10 = strcmp::return#11
  // main::@16
  // [66] assert_cmp::actual#7 = strcmp::return#10 -- vbsz1=vwsz2 
  lda.z strcmp.return
  sta.z assert_cmp.actual
  // [67] call assert_cmp
  // [145] phi from main::@16 to assert_cmp [phi:main::@16->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message7 [phi:main::@16->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message7
  sta.z assert_cmp.message
  lda #>message7
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#7 [phi:main::@16->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = 1 [phi:main::@16->assert_cmp#2] -- vbsz1=vbsc1 
  lda #1
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [68] phi from main::@16 to main::@17 [phi:main::@16->main::@17]
  // main::@17
  // [69] call strncmp
  // [178] phi from main::@17 to strncmp [phi:main::@17->strncmp]
  // [178] phi strncmp::n#8 = 3 [phi:main::@17->strncmp#0] -- vwuz1=vbuc1 
  lda #<3
  sta.z strncmp.n
  lda #>3
  sta.z strncmp.n+1
  // [178] phi strncmp::s2#0 = main::str28 [phi:main::@17->strncmp#1] -- pbuz1=pbuc1 
  lda #<str28
  sta.z strncmp.s2
  lda #>str28
  sta.z strncmp.s2+1
  // [178] phi strncmp::s1#0 = main::str18 [phi:main::@17->strncmp#2] -- pbuz1=pbuc1 
  lda #<str18
  sta.z strncmp.s1
  lda #>str18
  sta.z strncmp.s1+1
  jsr strncmp
  // [70] strncmp::return#3 = strncmp::return#2
  // main::@18
  // [71] assert_cmp::actual#8 = strncmp::return#3 -- vbsz1=vwsz2 
  lda.z strncmp.return
  sta.z assert_cmp.actual
  // [72] call assert_cmp
  // [145] phi from main::@18 to assert_cmp [phi:main::@18->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message8 [phi:main::@18->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message8
  sta.z assert_cmp.message
  lda #>message8
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#8 [phi:main::@18->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = -1 [phi:main::@18->assert_cmp#2] -- vbsz1=vbsc1 
  lda #-1
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [73] phi from main::@18 to main::@19 [phi:main::@18->main::@19]
  // main::@19
  // [74] call strncmp
  // [178] phi from main::@19 to strncmp [phi:main::@19->strncmp]
  // [178] phi strncmp::n#8 = 3 [phi:main::@19->strncmp#0] -- vwuz1=vbuc1 
  lda #<3
  sta.z strncmp.n
  lda #>3
  sta.z strncmp.n+1
  // [178] phi strncmp::s2#0 = main::str29 [phi:main::@19->strncmp#1] -- pbuz1=pbuc1 
  lda #<str29
  sta.z strncmp.s2
  lda #>str29
  sta.z strncmp.s2+1
  // [178] phi strncmp::s1#0 = main::str19 [phi:main::@19->strncmp#2] -- pbuz1=pbuc1 
  lda #<str19
  sta.z strncmp.s1
  lda #>str19
  sta.z strncmp.s1+1
  jsr strncmp
  // [75] strncmp::return#10 = strncmp::return#2
  // main::@20
  // [76] assert_cmp::actual#9 = strncmp::return#10 -- vbsz1=vwsz2 
  lda.z strncmp.return
  sta.z assert_cmp.actual
  // [77] call assert_cmp
  // [145] phi from main::@20 to assert_cmp [phi:main::@20->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message9 [phi:main::@20->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message9
  sta.z assert_cmp.message
  lda #>message9
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#9 [phi:main::@20->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = 1 [phi:main::@20->assert_cmp#2] -- vbsz1=vbsc1 
  lda #1
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [78] phi from main::@20 to main::@21 [phi:main::@20->main::@21]
  // main::@21
  // [79] call strncmp
  // [178] phi from main::@21 to strncmp [phi:main::@21->strncmp]
  // [178] phi strncmp::n#8 = 2 [phi:main::@21->strncmp#0] -- vwuz1=vbuc1 
  lda #<2
  sta.z strncmp.n
  lda #>2
  sta.z strncmp.n+1
  // [178] phi strncmp::s2#0 = main::str210 [phi:main::@21->strncmp#1] -- pbuz1=pbuc1 
  lda #<str210
  sta.z strncmp.s2
  lda #>str210
  sta.z strncmp.s2+1
  // [178] phi strncmp::s1#0 = main::str21 [phi:main::@21->strncmp#2] -- pbuz1=pbuc1 
  lda #<str21
  sta.z strncmp.s1
  lda #>str21
  sta.z strncmp.s1+1
  jsr strncmp
  // [80] strncmp::return#11 = strncmp::return#2
  // main::@22
  // [81] assert_cmp::actual#10 = strncmp::return#11 -- vbsz1=vwsz2 
  lda.z strncmp.return
  sta.z assert_cmp.actual
  // [82] call assert_cmp
  // [145] phi from main::@22 to assert_cmp [phi:main::@22->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message10 [phi:main::@22->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message10
  sta.z assert_cmp.message
  lda #>message10
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#10 [phi:main::@22->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = 0 [phi:main::@22->assert_cmp#2] -- vbsz1=vbsc1 
  lda #0
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [83] phi from main::@22 to main::@23 [phi:main::@22->main::@23]
  // main::@23
  // [84] call strncmp
  // [178] phi from main::@23 to strncmp [phi:main::@23->strncmp]
  // [178] phi strncmp::n#8 = 3 [phi:main::@23->strncmp#0] -- vwuz1=vbuc1 
  lda #<3
  sta.z strncmp.n
  lda #>3
  sta.z strncmp.n+1
  // [178] phi strncmp::s2#0 = main::str211 [phi:main::@23->strncmp#1] -- pbuz1=pbuc1 
  lda #<str211
  sta.z strncmp.s2
  lda #>str211
  sta.z strncmp.s2+1
  // [178] phi strncmp::s1#0 = main::str111 [phi:main::@23->strncmp#2] -- pbuz1=pbuc1 
  lda #<str111
  sta.z strncmp.s1
  lda #>str111
  sta.z strncmp.s1+1
  jsr strncmp
  // [85] strncmp::return#12 = strncmp::return#2
  // main::@24
  // [86] assert_cmp::actual#11 = strncmp::return#12 -- vbsz1=vwsz2 
  lda.z strncmp.return
  sta.z assert_cmp.actual
  // [87] call assert_cmp
  // [145] phi from main::@24 to assert_cmp [phi:main::@24->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message11 [phi:main::@24->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message11
  sta.z assert_cmp.message
  lda #>message11
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#11 [phi:main::@24->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = 0 [phi:main::@24->assert_cmp#2] -- vbsz1=vbsc1 
  lda #0
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [88] phi from main::@24 to main::@25 [phi:main::@24->main::@25]
  // main::@25
  // [89] call strncmp
  // [178] phi from main::@25 to strncmp [phi:main::@25->strncmp]
  // [178] phi strncmp::n#8 = 3 [phi:main::@25->strncmp#0] -- vwuz1=vbuc1 
  lda #<3
  sta.z strncmp.n
  lda #>3
  sta.z strncmp.n+1
  // [178] phi strncmp::s2#0 = main::str212 [phi:main::@25->strncmp#1] -- pbuz1=pbuc1 
  lda #<str212
  sta.z strncmp.s2
  lda #>str212
  sta.z strncmp.s2+1
  // [178] phi strncmp::s1#0 = main::str12 [phi:main::@25->strncmp#2] -- pbuz1=pbuc1 
  lda #<str12
  sta.z strncmp.s1
  lda #>str12
  sta.z strncmp.s1+1
  jsr strncmp
  // [90] strncmp::return#13 = strncmp::return#2
  // main::@26
  // [91] assert_cmp::actual#12 = strncmp::return#13 -- vbsz1=vwsz2 
  lda.z strncmp.return
  sta.z assert_cmp.actual
  // [92] call assert_cmp
  // [145] phi from main::@26 to assert_cmp [phi:main::@26->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message12 [phi:main::@26->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message12
  sta.z assert_cmp.message
  lda #>message12
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#12 [phi:main::@26->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = -1 [phi:main::@26->assert_cmp#2] -- vbsz1=vbsc1 
  lda #-1
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [93] phi from main::@26 to main::@27 [phi:main::@26->main::@27]
  // main::@27
  // [94] call memcmp
  // [190] phi from main::@27 to memcmp [phi:main::@27->memcmp]
  // [190] phi memcmp::n#7 = 2 [phi:main::@27->memcmp#0] -- vwuz1=vbuc1 
  lda #<2
  sta.z memcmp.n
  lda #>2
  sta.z memcmp.n+1
  // [190] phi memcmp::str2#4 = (const void *)main::$35 [phi:main::@27->memcmp#1] -- pvoz1=pvoc1 
  lda #<main__35
  sta.z memcmp.str2
  lda #>main__35
  sta.z memcmp.str2+1
  // [190] phi memcmp::str1#4 = (const void *)main::str12 [phi:main::@27->memcmp#2] -- pvoz1=pvoc1 
  lda #<str12
  sta.z memcmp.str1
  lda #>str12
  sta.z memcmp.str1+1
  jsr memcmp
  // [95] memcmp::return#3 = memcmp::return#2
  // main::@28
  // [96] assert_cmp::actual#13 = memcmp::return#3 -- vbsz1=vwsz2 
  lda.z memcmp.return
  sta.z assert_cmp.actual
  // [97] call assert_cmp
  // [145] phi from main::@28 to assert_cmp [phi:main::@28->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message13 [phi:main::@28->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message13
  sta.z assert_cmp.message
  lda #>message13
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#13 [phi:main::@28->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = -1 [phi:main::@28->assert_cmp#2] -- vbsz1=vbsc1 
  lda #-1
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [98] phi from main::@28 to main::@29 [phi:main::@28->main::@29]
  // main::@29
  // [99] call memcmp
  // [190] phi from main::@29 to memcmp [phi:main::@29->memcmp]
  // [190] phi memcmp::n#7 = 2 [phi:main::@29->memcmp#0] -- vwuz1=vbuc1 
  lda #<2
  sta.z memcmp.n
  lda #>2
  sta.z memcmp.n+1
  // [190] phi memcmp::str2#4 = (const void *)main::str13 [phi:main::@29->memcmp#1] -- pvoz1=pvoc1 
  lda #<str13
  sta.z memcmp.str2
  lda #>str13
  sta.z memcmp.str2+1
  // [190] phi memcmp::str1#4 = (const void *)main::str13 [phi:main::@29->memcmp#2] -- pvoz1=pvoc1 
  lda #<str13
  sta.z memcmp.str1
  lda #>str13
  sta.z memcmp.str1+1
  jsr memcmp
  // [100] memcmp::return#4 = memcmp::return#2
  // main::@30
  // [101] assert_cmp::actual#14 = memcmp::return#4 -- vbsz1=vwsz2 
  lda.z memcmp.return
  sta.z assert_cmp.actual
  // [102] call assert_cmp
  // [145] phi from main::@30 to assert_cmp [phi:main::@30->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message14 [phi:main::@30->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message14
  sta.z assert_cmp.message
  lda #>message14
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#14 [phi:main::@30->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = 0 [phi:main::@30->assert_cmp#2] -- vbsz1=vbsc1 
  lda #0
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [103] phi from main::@30 to main::@31 [phi:main::@30->main::@31]
  // main::@31
  // [104] call memcmp
  // [190] phi from main::@31 to memcmp [phi:main::@31->memcmp]
  // [190] phi memcmp::n#7 = 1 [phi:main::@31->memcmp#0] -- vwuz1=vbuc1 
  lda #<1
  sta.z memcmp.n
  lda #>1
  sta.z memcmp.n+1
  // [190] phi memcmp::str2#4 = (const void *)main::$39 [phi:main::@31->memcmp#1] -- pvoz1=pvoc1 
  lda #<main__39
  sta.z memcmp.str2
  lda #>main__39
  sta.z memcmp.str2+1
  // [190] phi memcmp::str1#4 = (const void *)main::$38 [phi:main::@31->memcmp#2] -- pvoz1=pvoc1 
  lda #<main__38
  sta.z memcmp.str1
  lda #>main__38
  sta.z memcmp.str1+1
  jsr memcmp
  // [105] memcmp::return#10 = memcmp::return#2
  // main::@32
  // [106] assert_cmp::actual#15 = memcmp::return#10 -- vbsz1=vwsz2 
  lda.z memcmp.return
  sta.z assert_cmp.actual
  // [107] call assert_cmp
  // [145] phi from main::@32 to assert_cmp [phi:main::@32->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message15 [phi:main::@32->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message15
  sta.z assert_cmp.message
  lda #>message15
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#15 [phi:main::@32->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = 0 [phi:main::@32->assert_cmp#2] -- vbsz1=vbsc1 
  lda #0
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [108] phi from main::@32 to main::@33 [phi:main::@32->main::@33]
  // main::@33
  // [109] call memcmp
  // [190] phi from main::@33 to memcmp [phi:main::@33->memcmp]
  // [190] phi memcmp::n#7 = 4 [phi:main::@33->memcmp#0] -- vwuz1=vbuc1 
  lda #<4
  sta.z memcmp.n
  lda #>4
  sta.z memcmp.n+1
  // [190] phi memcmp::str2#4 = (const void *)main::str111 [phi:main::@33->memcmp#1] -- pvoz1=pvoc1 
  lda #<str111
  sta.z memcmp.str2
  lda #>str111
  sta.z memcmp.str2+1
  // [190] phi memcmp::str1#4 = (const void *)main::str14 [phi:main::@33->memcmp#2] -- pvoz1=pvoc1 
  lda #<str14
  sta.z memcmp.str1
  lda #>str14
  sta.z memcmp.str1+1
  jsr memcmp
  // [110] memcmp::return#11 = memcmp::return#2
  // main::@34
  // [111] assert_cmp::actual#16 = memcmp::return#11 -- vbsz1=vwsz2 
  lda.z memcmp.return
  sta.z assert_cmp.actual
  // [112] call assert_cmp
  // [145] phi from main::@34 to assert_cmp [phi:main::@34->assert_cmp]
  // [145] phi assert_cmp::message#17 = main::message16 [phi:main::@34->assert_cmp#0] -- pbuz1=pbuc1 
  lda #<message16
  sta.z assert_cmp.message
  lda #>message16
  sta.z assert_cmp.message+1
  // [145] phi assert_cmp::actual#17 = assert_cmp::actual#16 [phi:main::@34->assert_cmp#1] -- register_copy 
  // [145] phi assert_cmp::expect#17 = 1 [phi:main::@34->assert_cmp#2] -- vbsz1=vbsc1 
  lda #1
  sta.z assert_cmp.expect
  jsr assert_cmp
  // [113] phi from main::@1 main::@34 to main::@1 [phi:main::@1/main::@34->main::@1]
  // main::@1
__b1:
  jmp __b1
.segment Data
  str1: .text "a"
  .byte 0
.segment Data
  str2: .text "b"
  .byte 0
.segment Data
  message: .text "a<b strcmp()"
  .byte 0
.segment Data
  str11: .text "aaa"
  .byte 0
.segment Data
  str21: .text "aab"
  .byte 0
.segment Data
  message1: .text "aaa<aab strcmp()"
  .byte 0
.segment Data
  str12: .text "aa"
  .byte 0
.segment Data
  message2: .text "aa<aaa strcmp()"
  .byte 0
.segment Data
  str13: .text "x"
  .byte 0
.segment Data
  message3: .text "x=x strcmp()"
  .byte 0
.segment Data
  str14: .text "qwez"
  .byte 0
.segment Data
  message4: .text "qwez=qwez strcmp()"
  .byte 0
.segment Data
  str15: .text "q"
  .byte 0
.segment Data
  str25: .text "k"
  .byte 0
.segment Data
  message5: .text "q>k strcmp()"
  .byte 0
.segment Data
  str16: .text "kkkq"
  .byte 0
.segment Data
  str26: .text "kkkp"
  .byte 0
.segment Data
  message6: .text "kkkq>kkkp strcmp()"
  .byte 0
.segment Data
  str27: .text "kkk"
  .byte 0
.segment Data
  message7: .text "kkkq>kkk strcmp()"
  .byte 0
.segment Data
  str18: .text "aaax"
  .byte 0
.segment Data
  str28: .text "aabx"
  .byte 0
.segment Data
  message8: .text "aaax<aabx strncmp(3)"
  .byte 0
.segment Data
  str19: .text "qwe"
  .byte 0
.segment Data
  str29: .text "qee"
  .byte 0
.segment Data
  message9: .text "qwe>qee strncmp(2)"
  .byte 0
.segment Data
  str210: .text "aac"
  .byte 0
.segment Data
  message10: .text "aab=aac strncmp(2)"
  .byte 0
.segment Data
  str111: .text "qwex"
  .byte 0
.segment Data
  str211: .text "qwea"
  .byte 0
.segment Data
  message11: .text "qwex=qwea strncmp(3)"
  .byte 0
.segment Data
  str212: .text "aacx"
  .byte 0
.segment Data
  message12: .text "aa<aacx strncmp(3)"
  .byte 0
.segment Data
  main__35: .text "aba"
  .byte 0
.segment Data
  message13: .text "aa<ab memcmp(2)"
  .byte 0
.segment Data
  message14: .text "x=x memcmp(2)"
  .byte 0
.segment Data
  main__38: .text "xy"
  .byte 0
.segment Data
  main__39: .text "xz"
  .byte 0
.segment Data
  message15: .text "xy=xz memcmp(1)"
  .byte 0
.segment Data
  message16: .text "qwez>qwex memcmp(4)"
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
  // Buffer used for stringified number being printed
  printf_buffer: .fill SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER, 0

