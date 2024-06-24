  // Commodore 64 PRG executable file
.file [name="ducks-total.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
/// @file
/// Functions for performing input and output.
  // Global constants and variables

    // constants
  .label down = $11
  .label right = $1d
  .label lock = 8
  .label lower = $e
  .label home = $13
  .label reverse_on = $12
  .label brick = $e6
  .label green = $1e
  .label yellow = $9e
  .label red = $1c
  .label c = $7800
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400

    // variables

  .label tu = 2
  .label conio_textcolor = 4
  .label hiscore = 5
  .label conio_line_text = 7
  .label score = 9
  .label conio_cursor_y = $b
  .label conio_cursor_x = $c
  .label duck = $d
  .label j_2 = $f
  .label j_1 = $10
  .label j_3 = $11
  .label rem8u = $12
  .label duck_1 = $13
  .label j = $15
  .label y_1 = $16
  .label k = $18
  .label l = $19
  .label m = $1a
  .label conio_line_color = $1b
  .label z_1 = $1d
  .label peephole = $1f
  .label n = $21
  .label hiscore_1 = $22
  .label y = $24
  .label z = $26
  .label time = $28
    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp($b) void *destination, __zp($d) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label src_end = $2a
  .label dst = $2c
  .label src = $2e
  .label destination = $2c
  .label source = $2e
    // [479] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [480] memcpy::src#4 = (char *)memcpy::source#2
  // [481] memcpy::dst#4 = (char *)memcpy::destination#2
  // [482] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [482] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [482] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [483] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [484] return 
  rts
  // memcpy::@2
__b2:
  // [485] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [486] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [487] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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
// void * memset(__zp($b) void *str, __zp($10) char c, unsigned int num)
memset: {

    // constants

    // variables

  .label str = $2c
  .label c = $30
  .label dst = $2c
  .label end = $31
    // memset::@1
  // [489] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [490] memset::dst#4 = (char *)memset::str#3
  // [491] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [491] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [492] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [493] return 
  rts
  // memset::@3
__b3:
  // [494] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuz2 
  lda.z c
  ldy #0
  sta (dst),y
  // [495] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // utoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void utoa(__zp(5) unsigned int value, __zp($d) char *buffer, char radix)
utoa: {

    // constants

    // variables

  .label utoa__11 = $3f
  .label utoa__10 = $36
  .label digit_value = $2a
  .label started = $30
  .label buffer = $2e
  .label value = $33
  .label digit = $37
    // [383] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
  // [383] phi utoa::buffer#10 = buffer [phi:utoa->utoa::@1#0] -- pbuz1=pbuc1 
  lda #<@buffer
  sta.z buffer
  lda #>@buffer
  sta.z buffer+1
  // [383] phi utoa::started#2 = 0 [phi:utoa->utoa::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z started
  // [383] phi utoa::value#3 = utoa::value#10 [phi:utoa->utoa::@1#2] -- register_copy 
  // [383] phi utoa::digit#2 = 0 [phi:utoa->utoa::@1#3] -- vbuz1=vbuc1 
  sta.z digit
  // utoa::@1
__b1:
  // [384] if(utoa::digit#2<5-1) goto utoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #5-1
  bcc __b2
  // utoa::@3
  // [385] utoa::$11 = (char)utoa::value#3 -- vbuz1=_byte_vwuz2 
  lda.z value
  sta.z utoa__11
  // [386] *utoa::buffer#10 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuz2 
  tay
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // [387] utoa::buffer#3 = ++ utoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [388] *utoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // utoa::@return
  // [389] return 
  rts
  // utoa::@2
__b2:
  // [390] utoa::$10 = utoa::digit#2 << 1 -- vbuz1=vbuz2_rol_1 
  lda.z digit
  asl
  sta.z utoa__10
  // [391] utoa::digit_value#0 = RADIX_DECIMAL_VALUES[utoa::$10] -- vwuz1=pwuc1_derefidx_vbuz2 
  tay
  lda RADIX_DECIMAL_VALUES,y
  sta.z digit_value
  lda RADIX_DECIMAL_VALUES+1,y
  sta.z digit_value+1
  // [392] if(0!=utoa::started#2) goto utoa::@5 -- 0_neq_vbuz1_then_la1 
  lda.z started
  bne __b5
  // utoa::@7
  // [393] if(utoa::value#3>=utoa::digit_value#0) goto utoa::@5 -- vwuz1_ge_vwuz2_then_la1 
  lda.z digit_value+1
  cmp.z value+1
  bne !+
  lda.z digit_value
  cmp.z value
  beq __b5
!:
  bcc __b5
  // [394] phi from utoa::@7 to utoa::@4 [phi:utoa::@7->utoa::@4]
  // [394] phi utoa::buffer#15 = utoa::buffer#10 [phi:utoa::@7->utoa::@4#0] -- register_copy 
  // [394] phi utoa::started#4 = utoa::started#2 [phi:utoa::@7->utoa::@4#1] -- register_copy 
  // [394] phi utoa::value#7 = utoa::value#3 [phi:utoa::@7->utoa::@4#2] -- register_copy 
  // utoa::@4
__b4:
  // [395] utoa::digit#1 = ++ utoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [383] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
  // [383] phi utoa::buffer#10 = utoa::buffer#15 [phi:utoa::@4->utoa::@1#0] -- register_copy 
  // [383] phi utoa::started#2 = utoa::started#4 [phi:utoa::@4->utoa::@1#1] -- register_copy 
  // [383] phi utoa::value#3 = utoa::value#7 [phi:utoa::@4->utoa::@1#2] -- register_copy 
  // [383] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@4->utoa::@1#3] -- register_copy 
  jmp __b1
  // utoa::@5
__b5:
  // [396] utoa_append::buffer#0 = utoa::buffer#10
  // [397] utoa_append::value#0 = utoa::value#3
  // [398] utoa_append::sub#0 = utoa::digit_value#0
  // [399] call utoa_append
  // [425] phi from utoa::@5 to utoa_append [phi:utoa::@5->utoa_append]
  jsr utoa_append
  // [400] utoa_append::return#0 = utoa_append::value#2
  // utoa::@6
  // [401] utoa::value#0 = utoa_append::return#0
  // [402] utoa::buffer#4 = ++ utoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [394] phi from utoa::@6 to utoa::@4 [phi:utoa::@6->utoa::@4]
  // [394] phi utoa::buffer#15 = utoa::buffer#4 [phi:utoa::@6->utoa::@4#0] -- register_copy 
  // [394] phi utoa::started#4 = 1 [phi:utoa::@6->utoa::@4#1] -- vbuz1=vbuc1 
  lda #1
  sta.z started
  // [394] phi utoa::value#7 = utoa::value#0 [phi:utoa::@6->utoa::@4#2] -- register_copy 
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
// __zp(5) unsigned int utoa_append(__zp($d) char *buffer, __zp(5) unsigned int value, __zp(9) unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label sub = $2a
  .label buffer = $2e
  .label value = $33
  .label return = $33
  .label digit = $35
    // [426] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [426] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z digit
  // [426] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [427] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwuz1_ge_vwuz2_then_la1 
  lda.z sub+1
  cmp.z value+1
  bne !+
  lda.z sub
  cmp.z value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [428] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuz2 
  ldy.z digit
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [429] return 
  rts
  // utoa_append::@2
__b2:
  // [430] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [431] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z value
  sec
  sbc.z sub
  sta.z value
  lda.z value+1
  sbc.z sub+1
  sta.z value+1
  // [426] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [426] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [426] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // gotoxy
// Set the cursor to the specified position
// void gotoxy(char x, __zp($46) char y)
gotoxy: {

    // constants

    // variables

  .label gotoxy__7 = $39
  .label y = $3b
  .label line_offset = $39
  .label gotoxy__9 = $39
  .label gotoxy__8 = $3c
    // [300] if(gotoxy::y#4<$19+1) goto gotoxy::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #$19+1
  bcc __b2
  // [302] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [302] phi gotoxy::y#5 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [301] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [302] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [302] phi gotoxy::y#5 = gotoxy::y#4 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
  // gotoxy::@2
__b2:
  // [303] conio_cursor_y#0 = gotoxy::y#5 -- vbuz1=vbuz2 
  lda.z y
  sta.z conio_cursor_y
  // [304] gotoxy::$7 = (unsigned int)gotoxy::y#5 -- vwuz1=_word_vbuz2 
  lda.z y
  sta.z gotoxy__7
  lda #0
  sta.z gotoxy__7+1
  // [305] gotoxy::$8 = gotoxy::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z gotoxy__7
  asl
  sta.z gotoxy__8
  lda.z gotoxy__7+1
  rol
  sta.z gotoxy__8+1
  asl.z gotoxy__8
  rol.z gotoxy__8+1
  // [306] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z gotoxy__9
  adc.z gotoxy__8
  sta.z gotoxy__9
  lda.z gotoxy__9+1
  adc.z gotoxy__8+1
  sta.z gotoxy__9+1
  // [307] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  // [308] conio_line_text#0 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda.z line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [309] conio_line_color#0 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<COLORRAM
  sta.z conio_line_color
  lda.z line_offset+1
  adc #>COLORRAM
  sta.z conio_line_color+1
  // gotoxy::@return
  // [310] return 
  rts
}

    // code segment
.segment Code
  // cputc
// Output one character at the current cursor position
// Moves the cursor forward. Scrolls the entire screen if needed
// void cputc(__zp(2) char c)
cputc: {

    // constants

    // variables

  .label c = $3f
    // [414] if(cputc::c#0==' ') goto cputc::@1 -- vbuz1_eq_vbuc1_then_la1 
  lda #'\n'
  cmp.z c
  beq __b1
  // cputc::@2
  // [415] conio_line_text#43[conio_cursor_x#10] = cputc::c#0 -- pbuz1_derefidx_vbuz2=vbuz3 
  lda.z c
  ldy.z conio_cursor_x
  sta (conio_line_text),y
  // [416] conio_line_color#43[conio_cursor_x#10] = conio_textcolor#0 -- pbuz1_derefidx_vbuz2=vbuz3 
  lda.z conio_textcolor
  sta (conio_line_color),y
  // [417] conio_cursor_x#3 = ++ conio_cursor_x#10 -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_x
  // [418] if(conio_cursor_x#3!=$28) goto cputc::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$28
  cmp.z conio_cursor_x
  bne __breturn
  // [419] phi from cputc::@2 to cputc::@3 [phi:cputc::@2->cputc::@3]
  // cputc::@3
  // [420] call cputln
  jsr cputln
  // [421] phi from cputc::@1 cputc::@3 to cputc::@return [phi:cputc::@1/cputc::@3->cputc::@return]
__b2:
  // [421] phi conio_cursor_y#37 = conio_cursor_y#12 [phi:cputc::@1/cputc::@3->cputc::@return#0] -- register_copy 
  // [421] phi conio_cursor_x#38 = 0 [phi:cputc::@1/cputc::@3->cputc::@return#1] -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [421] phi conio_line_color#38 = conio_line_color#12 [phi:cputc::@1/cputc::@3->cputc::@return#2] -- register_copy 
  // [421] phi conio_line_text#38 = conio_line_text#12 [phi:cputc::@1/cputc::@3->cputc::@return#3] -- register_copy 
  rts
  // [421] phi from cputc::@2 to cputc::@return [phi:cputc::@2->cputc::@return]
  // [421] phi conio_cursor_y#37 = conio_cursor_y#42 [phi:cputc::@2->cputc::@return#0] -- register_copy 
  // [421] phi conio_cursor_x#38 = conio_cursor_x#3 [phi:cputc::@2->cputc::@return#1] -- register_copy 
  // [421] phi conio_line_color#38 = conio_line_color#43 [phi:cputc::@2->cputc::@return#2] -- register_copy 
  // [421] phi conio_line_text#38 = conio_line_text#43 [phi:cputc::@2->cputc::@return#3] -- register_copy 
  // cputc::@return
__breturn:
  // [422] return 
  rts
  // [423] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
  // cputc::@1
__b1:
  // [424] call cputln
  jsr cputln
  jmp __b2
}

    // code segment
.segment Code
  // cputln
// Print a newline
// void cputln()
cputln: {

    // constants

    // variables

    // [443] conio_line_text#5 = conio_line_text#43 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [444] conio_line_color#5 = conio_line_color#43 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [445] conio_cursor_y#5 = ++ conio_cursor_y#42 -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_y
  // [446] call cscroll
  jsr cscroll
  // cputln::@return
  // [447] return 
  rts
}

    // code segment
.segment Code
  // cputs
// Output a NUL-terminated string at the current cursor position
// void cputs(__zp(5) const char *s)
cputs: {

    // constants

    // variables

  .label c = $3f
  .label s = $33
    // [330] phi from cputs cputs::@2 to cputs::@1 [phi:cputs/cputs::@2->cputs::@1]
  // [330] phi conio_cursor_y#42 = conio_cursor_y#91 [phi:cputs/cputs::@2->cputs::@1#0] -- register_copy 
  // [330] phi conio_cursor_x#10 = conio_cursor_x#89 [phi:cputs/cputs::@2->cputs::@1#1] -- register_copy 
  // [330] phi conio_line_color#43 = conio_line_color#91 [phi:cputs/cputs::@2->cputs::@1#2] -- register_copy 
  // [330] phi conio_line_text#43 = conio_line_text#91 [phi:cputs/cputs::@2->cputs::@1#3] -- register_copy 
  // [330] phi cputs::s#10 = cputs::s#11 [phi:cputs/cputs::@2->cputs::@1#4] -- register_copy 
  // cputs::@1
__b1:
  // [331] cputs::c#1 = *cputs::s#10 -- vbuz1=_deref_pbuz2 
  ldy #0
  lda (s),y
  sta.z c
  // [332] cputs::s#0 = ++ cputs::s#10 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [333] if(0!=cputs::c#1) goto cputs::@2 -- 0_neq_vbuz1_then_la1 
  lda.z c
  bne __b2
  // cputs::@return
  // [334] return 
  rts
  // cputs::@2
__b2:
  // [335] cputc::c#0 = cputs::c#1
  // [336] call cputc
  jsr cputc
  jmp __b1
}

    // code segment
.segment Code
  // textcolor
// Set the color for text output. The old color setting is returned.
// char textcolor(__zp(8) char color)
textcolor: {

    // constants

    // variables

  .label color = $42
    // [327] conio_textcolor#0 = textcolor::color#7 -- vbuz1=vbuz2 
  lda.z color
  sta.z conio_textcolor
  // textcolor::@return
  // [328] return 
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

    // [464] if(conio_cursor_y#5!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z conio_cursor_y
  bne __breturn
  // [465] phi from cscroll to cscroll::@1 [phi:cscroll->cscroll::@1]
  // cscroll::@1
  // [466] call memcpy
  // [478] phi from cscroll::@1 to memcpy [phi:cscroll::@1->memcpy]
  // [478] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@1->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [478] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@1->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [467] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [468] call memcpy
  // [478] phi from cscroll::@2 to memcpy [phi:cscroll::@2->memcpy]
  // [478] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@2->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [478] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@2->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [469] phi from cscroll::@2 to cscroll::@3 [phi:cscroll::@2->cscroll::@3]
  // cscroll::@3
  // [470] call memset
  // [488] phi from cscroll::@3 to memset [phi:cscroll::@3->memset]
  // [488] phi memset::c#4 = ' ' [phi:cscroll::@3->memset#0] -- vbuz1=vbuc1 
  lda #' '
  sta.z memset.c
  // [488] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@3->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@4
  // [471] memset::c#1 = conio_textcolor#0 -- vbuz1=vbuz2 
  lda.z conio_textcolor
  sta.z memset.c
  // [472] call memset
  // [488] phi from cscroll::@4 to memset [phi:cscroll::@4->memset]
  // [488] phi memset::c#4 = memset::c#1 [phi:cscroll::@4->memset#0] -- register_copy 
  // [488] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@4->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@5
  // [473] conio_line_text#10 = conio_line_text#5 - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [474] conio_line_color#10 = conio_line_color#5 - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [475] conio_cursor_y#10 = -- conio_cursor_y#5 -- vbuz1=_dec_vbuz1 
  dec.z conio_cursor_y
  // [476] phi from cscroll cscroll::@5 to cscroll::@return [phi:cscroll/cscroll::@5->cscroll::@return]
  // [476] phi conio_cursor_y#12 = conio_cursor_y#5 [phi:cscroll/cscroll::@5->cscroll::@return#0] -- register_copy 
  // [476] phi conio_line_color#12 = conio_line_color#5 [phi:cscroll/cscroll::@5->cscroll::@return#1] -- register_copy 
  // [476] phi conio_line_text#12 = conio_line_text#5 [phi:cscroll/cscroll::@5->cscroll::@return#2] -- register_copy 
  // cscroll::@return
__breturn:
  // [477] return 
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

  .label line = $3b
    // [7] conio_c64_init::line#0 = *conio_c64_init::BASIC_CURSOR_LINE -- vbuz1=_deref_pbuc1 
  lda.z BASIC_CURSOR_LINE
  sta.z line
  // [8] if(conio_c64_init::line#0<$19) goto conio_c64_init::@2 -- vbuz1_lt_vbuc1_then_la1 
  cmp #$19
  bcc __b1
  // [10] phi from conio_c64_init to conio_c64_init::@1 [phi:conio_c64_init->conio_c64_init::@1]
  // [10] phi conio_c64_init::line#2 = $19-1 [phi:conio_c64_init->conio_c64_init::@1#0] -- vbuz1=vbuc1 
  lda #$19-1
  sta.z line
  // [9] phi from conio_c64_init to conio_c64_init::@2 [phi:conio_c64_init->conio_c64_init::@2]
  // conio_c64_init::@2
  // [10] phi from conio_c64_init::@2 to conio_c64_init::@1 [phi:conio_c64_init::@2->conio_c64_init::@1]
  // [10] phi conio_c64_init::line#2 = conio_c64_init::line#0 [phi:conio_c64_init::@2->conio_c64_init::@1#0] -- register_copy 
  // conio_c64_init::@1
__b1:
  // [11] gotoxy::y#2 = conio_c64_init::line#2
  // [12] call gotoxy
  // [299] phi from conio_c64_init::@1 to gotoxy [phi:conio_c64_init::@1->gotoxy]
  // [299] phi gotoxy::y#4 = gotoxy::y#2 [phi:conio_c64_init::@1->gotoxy#0] -- register_copy 
  jsr gotoxy
  // conio_c64_init::@return
  // [13] return 
  rts
}

    // code segment
.segment Code
  // divr8u
// Performs division on two 8 bit unsigned chars and an initial remainder
// Returns dividend/divisor.
// The final remainder will be set into the global variable rem8u
// Implemented using simple binary division
// __zp($10) char divr8u(__zp(3) char dividend, char divisor, __zp($f) char rem)
divr8u: {

    // constants

    // variables

  .label quotient = $30
  .label divr8u__1 = $36
  .label dividend = $37
  .label i = $35
  .label rem = $38
  .label return = $30
    // [449] phi from divr8u to divr8u::@1 [phi:divr8u->divr8u::@1]
  // [449] phi divr8u::i#2 = 0 [phi:divr8u->divr8u::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [449] phi divr8u::quotient#3 = 0 [phi:divr8u->divr8u::@1#1] -- vbuz1=vbuc1 
  sta.z quotient
  // [449] phi divr8u::dividend#3 = divr8u::dividend#5 [phi:divr8u->divr8u::@1#2] -- register_copy 
  // [449] phi divr8u::rem#5 = divr8u::rem#10 [phi:divr8u->divr8u::@1#3] -- register_copy 
  // [449] phi from divr8u::@3 to divr8u::@1 [phi:divr8u::@3->divr8u::@1]
  // [449] phi divr8u::i#2 = divr8u::i#1 [phi:divr8u::@3->divr8u::@1#0] -- register_copy 
  // [449] phi divr8u::quotient#3 = divr8u::return#0 [phi:divr8u::@3->divr8u::@1#1] -- register_copy 
  // [449] phi divr8u::dividend#3 = divr8u::dividend#0 [phi:divr8u::@3->divr8u::@1#2] -- register_copy 
  // [449] phi divr8u::rem#5 = divr8u::rem#11 [phi:divr8u::@3->divr8u::@1#3] -- register_copy 
  // divr8u::@1
__b1:
  // [450] divr8u::rem#0 = divr8u::rem#5 << 1 -- vbuz1=vbuz1_rol_1 
  asl.z rem
  // [451] divr8u::$1 = divr8u::dividend#3 & $80 -- vbuz1=vbuz2_band_vbuc1 
  lda #$80
  and.z dividend
  sta.z divr8u__1
  // [452] if(divr8u::$1==0) goto divr8u::@2 -- vbuz1_eq_0_then_la1 
  beq __b2
  // divr8u::@4
  // [453] divr8u::rem#1 = divr8u::rem#0 | 1 -- vbuz1=vbuz1_bor_vbuc1 
  lda #1
  ora.z rem
  sta.z rem
  // [454] phi from divr8u::@1 divr8u::@4 to divr8u::@2 [phi:divr8u::@1/divr8u::@4->divr8u::@2]
  // [454] phi divr8u::rem#6 = divr8u::rem#0 [phi:divr8u::@1/divr8u::@4->divr8u::@2#0] -- register_copy 
  // divr8u::@2
__b2:
  // [455] divr8u::dividend#0 = divr8u::dividend#3 << 1 -- vbuz1=vbuz1_rol_1 
  asl.z dividend
  // [456] divr8u::quotient#1 = divr8u::quotient#3 << 1 -- vbuz1=vbuz1_rol_1 
  asl.z quotient
  // [457] if(divr8u::rem#6<div16u8u::divisor#0) goto divr8u::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z rem
  cmp #div16u8u.divisor
  bcc __b3
  // divr8u::@5
  // [458] divr8u::quotient#2 = ++ divr8u::quotient#1 -- vbuz1=_inc_vbuz1 
  inc.z quotient
  // [459] divr8u::rem#2 = divr8u::rem#6 - div16u8u::divisor#0 -- vbuz1=vbuz1_minus_vbuc1 
  lax.z rem
  axs #div16u8u.divisor
  stx.z rem
  // [460] phi from divr8u::@2 divr8u::@5 to divr8u::@3 [phi:divr8u::@2/divr8u::@5->divr8u::@3]
  // [460] phi divr8u::return#0 = divr8u::quotient#1 [phi:divr8u::@2/divr8u::@5->divr8u::@3#0] -- register_copy 
  // [460] phi divr8u::rem#11 = divr8u::rem#6 [phi:divr8u::@2/divr8u::@5->divr8u::@3#1] -- register_copy 
  // divr8u::@3
__b3:
  // [461] divr8u::i#1 = ++ divr8u::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [462] if(divr8u::i#1!=8) goto divr8u::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #8
  cmp.z i
  bne __b1
  // divr8u::@return
  // [463] return 
  rts
}

    // code segment
.segment Code
  // div16u8u
// Divide unsigned 16-bit unsigned long dividend with a 8-bit unsigned char divisor
// The 8-bit unsigned char remainder can be found in rem8u after the division
// __zp($26) unsigned int div16u8u(__zp($12) unsigned int dividend, char divisor)
div16u8u: {

    // constants
  .label divisor = $3c

    // variables

  .label quotient_hi = $3f
  .label quotient_lo = $30
  .label dividend = $31
  .label return = $40
    // [432] divr8u::dividend#1 = byte1  div16u8u::dividend#0 -- vbuz1=_byte1_vwuz2 
  lda.z dividend+1
  sta.z divr8u.dividend
  // [433] call divr8u
  // [448] phi from div16u8u to divr8u [phi:div16u8u->divr8u]
  // [448] phi divr8u::dividend#5 = divr8u::dividend#1 [phi:div16u8u->divr8u#0] -- register_copy 
  // [448] phi divr8u::rem#10 = 0 [phi:div16u8u->divr8u#1] -- vbuz1=vbuc1 
  lda #0
  sta.z divr8u.rem
  jsr divr8u
  // [434] divr8u::return#2 = divr8u::return#0
  // div16u8u::@1
  // [435] div16u8u::quotient_hi#0 = divr8u::return#2 -- vbuz1=vbuz2 
  lda.z divr8u.return
  sta.z quotient_hi
  // [436] divr8u::dividend#2 = byte0  div16u8u::dividend#0 -- vbuz1=_byte0_vwuz2 
  lda.z dividend
  sta.z divr8u.dividend
  // [437] divr8u::rem#4 = divr8u::rem#11
  // [438] call divr8u
  // [448] phi from div16u8u::@1 to divr8u [phi:div16u8u::@1->divr8u]
  // [448] phi divr8u::dividend#5 = divr8u::dividend#2 [phi:div16u8u::@1->divr8u#0] -- register_copy 
  // [448] phi divr8u::rem#10 = divr8u::rem#4 [phi:div16u8u::@1->divr8u#1] -- register_copy 
  jsr divr8u
  // [439] divr8u::return#3 = divr8u::return#0
  // div16u8u::@2
  // [440] div16u8u::quotient_lo#0 = divr8u::return#3
  // [441] div16u8u::return#0 = div16u8u::quotient_hi#0 w= div16u8u::quotient_lo#0 -- vwuz1=vbuz2_word_vbuz3 
  lda.z quotient_hi
  sta.z return+1
  lda.z quotient_lo
  sta.z return
  // div16u8u::@return
  // [442] return 
  rts
}

    // code segment
.segment Code
  // clear_screen
// void clear_screen(__zp(8) char n, char m)
clear_screen: {

    // constants

    // variables

  .label clear_screen__5 = $2a
  .label n = $42
  .label clear_screen__4 = $31
    // [314] phi from clear_screen to clear_screen::@1 [phi:clear_screen->clear_screen::@1]
  // [314] phi z#2 = 0 [phi:clear_screen->clear_screen::@1#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z z
  sta.z z+1
  // clear_screen::@1
__b1:
  // [315] if(z#2<$1fa) goto clear_screen::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z z+1
  cmp #>$1fa
  bcc __b2
  bne !+
  lda.z z
  cmp #<$1fa
  bcc __b2
!:
  // [316] phi from clear_screen::@1 to clear_screen::@3 [phi:clear_screen::@1->clear_screen::@3]
  // clear_screen::@3
  // [317] call gotoxy
// From 0-->505 (506 bytes). ClearScreen with byte 'n' with color 'm'
  // [299] phi from clear_screen::@3 to gotoxy [phi:clear_screen::@3->gotoxy]
  // [299] phi gotoxy::y#4 = 0 [phi:clear_screen::@3->gotoxy#0] -- vbuz1=vbuc1 
  lda #0
  sta.z gotoxy.y
  jsr gotoxy
  // clear_screen::@4
  // [318] chrout::petscii = home -- vbuz1=vbuc1 
  lda #home
  sta.z chrout.petscii
  // [319] call chrout
  jsr chrout
  // clear_screen::@return
  // [320] return 
  rts
  // clear_screen::@2
__b2:
  // [321] clear_screen::$5 = $1e00 + z#2 -- vwuz1=vwuc1_plus_vwuz2 
  lda.z z
  clc
  adc #<$1e00
  sta.z clear_screen__5
  lda.z z+1
  adc #>$1e00
  sta.z clear_screen__5+1
  // [322] clear_screen::$4 = clear_screen::$5 + c -- vwuz1=vwuz2_plus_vwuc1 
  lda.z clear_screen__5
  clc
  adc #<c
  sta.z clear_screen__4
  lda.z clear_screen__5+1
  adc #>c
  sta.z clear_screen__4+1
  // [323] *((char *)clear_screen::$4) = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (clear_screen__4),y
  // [324] *((char *)clear_screen::$5) = clear_screen::n#5 -- _deref_pbuz1=vbuz2 
  lda.z n
  sta (clear_screen__5),y
  // [325] z#1 = ++ z#2 -- vwuz1=_inc_vwuz1 
  inc.z z
  bne !+
  inc.z z+1
!:
  // [314] phi from clear_screen::@2 to clear_screen::@1 [phi:clear_screen::@2->clear_screen::@1]
  // [314] phi z#2 = z#1 [phi:clear_screen::@2->clear_screen::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // random
// Return to home position
// void random(__zp(3) char k, __zp(8) char n)
random: {

    // constants

    // variables

  .label k = $37
  .label random__3 = $3f
  .label n = $42
    // random::@1
__b1:
  // [338] m = *((char *) 37140) -- vbuz1=_deref_pbuc1 
  lda $9114
  sta.z m
  // [339] random::$3 = m -- vbuz1=vbuz2 
  sta.z random__3
  // [340] if(m<random::k#4) goto random::@1 -- vbuz1_lt_vbuz2_then_la1 
  lda.z m
  cmp.z k
  bcc __b1
  // random::@2
  // [341] if(random::$3>random::n#4) goto random::@1 -- vbuz1_gt_vbuz2_then_la1 
  lda.z n
  cmp.z random__3
  bcc __b1
  // random::@return
  // [342] return 
  rts
}

    // code segment
.segment Code
  // chrout
// void chrout(__zp($1d) volatile char petscii)
chrout: {

    // constants

    // variables

  .label petscii = $3e
    // asm { ldapetscii jsr$ffd2  }
  lda petscii
  jsr $ffd2
  // chrout::@return
  // [312] return 
  rts
}

    // code segment
.segment Code
  // write_score
// void write_score()
write_score: {

    // constants

    // variables

    // [344] if(score#13<=$fde8) goto write_score::@15 -- vwuz1_le_vwuc1_then_la1 
  lda.z score+1
  cmp #>$fde8
  bne !+
  lda.z score
  cmp #<$fde8
!:
  bcc __b1
  beq __b1
  // [346] phi from write_score to write_score::@1 [phi:write_score->write_score::@1]
  // [346] phi score#38 = 0 [phi:write_score->write_score::@1#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z score
  sta.z score+1
  // [345] phi from write_score to write_score::@15 [phi:write_score->write_score::@15]
  // write_score::@15
  // [346] phi from write_score::@15 to write_score::@1 [phi:write_score::@15->write_score::@1]
  // [346] phi score#38 = score#13 [phi:write_score::@15->write_score::@1#0] -- register_copy 
  // write_score::@1
__b1:
  // [347] m = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z m
  // write_score::@5
__b5:
  // [348] if(m<4) goto write_score::@6 -- vbuz1_lt_vbuc1_then_la1 
  lda.z m
  cmp #4
  bcc __b6
  // write_score::@7
  // [349] utoa::value#1 = score#38 -- vwuz1=vwuz2 
  lda.z score
  sta.z utoa.value
  lda.z score+1
  sta.z utoa.value+1
  // [350] call utoa
// (!!) Needed. Possibly a bug
  // [382] phi from write_score::@7 to utoa [phi:write_score::@7->utoa]
  // [382] phi utoa::value#10 = utoa::value#1 [phi:write_score::@7->utoa#0] -- register_copy 
  jsr utoa
  // write_score::@11
  // [351] if(score#38<9+1) goto write_score::@2 -- vwuz1_lt_vbuc1_then_la1 
  lda.z score+1
  bne !+
  lda.z score
  cmp #9+1
  bcc __b2
!:
  // write_score::@8
  // [352] *(points+2) = *buffer -- _deref_pbuc1=_deref_pbuc2 
  lda buffer
  sta points+2
  // [353] *(points+3) = *(buffer+1) -- _deref_pbuc1=_deref_pbuc2 
  lda buffer+1
  sta points+3
  // write_score::@2
__b2:
  // [354] if(score#38<$63+1) goto write_score::@3 -- vwuz1_lt_vbuc1_then_la1 
  lda.z score+1
  bne !+
  lda.z score
  cmp #$63+1
  bcc __b3
!:
  // write_score::@4
  // [355] *(points+1) = *buffer -- _deref_pbuc1=_deref_pbuc2 
  lda buffer
  sta points+1
  // [356] *(points+2) = *(buffer+1) -- _deref_pbuc1=_deref_pbuc2 
  lda buffer+1
  sta points+2
  // [357] *(points+3) = *(buffer+2) -- _deref_pbuc1=_deref_pbuc2 
  lda buffer+2
  sta points+3
  // write_score::@3
__b3:
  // [358] chrout::petscii = yellow -- vbuz1=vbuc1 
  lda #yellow
  sta.z chrout.petscii
  // [359] call chrout
  jsr chrout
  // write_score::@12
  // [360] chrout::petscii = home -- vbuz1=vbuc1 
  lda #home
  sta.z chrout.petscii
  // [361] call chrout
  jsr chrout
  // write_score::@13
  // [362] *((char *) 211) = 4 -- _deref_pbuc1=vbuc2 
  lda #4
  sta.z $d3
  // [363] m = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z m
  // write_score::@9
__b9:
  // [364] if(m<4) goto write_score::@10 -- vbuz1_lt_vbuc1_then_la1 
  lda.z m
  cmp #4
  bcc __b10
  // write_score::@return
  // [365] return 
  rts
  // write_score::@10
__b10:
  // [366] chrout::petscii = points[m] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z m
  lda points,y
  sta.z chrout.petscii
  // [367] call chrout
  jsr chrout
  // write_score::@14
  // [368] m = ++ m -- vbuz1=_inc_vbuz1 
  inc.z m
  jmp __b9
  // write_score::@6
__b6:
  // [369] points[m] = '0' -- pbuc1_derefidx_vbuz1=vbuc2 
  lda #'0'
  ldy.z m
  sta points,y
  // [370] m = ++ m -- vbuz1=_inc_vbuz1 
  inc.z m
  jmp __b5
}

    // code segment
.segment Code
  // wait
// void wait(__zp(3) char n)
wait: {

    // constants

    // variables

  .label n = $37
    // [374] m = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z m
  // [375] phi from wait wait::@4 to wait::@1 [phi:wait/wait::@4->wait::@1]
  // [375] phi z#25 = z#53 [phi:wait/wait::@4->wait::@1#0] -- register_copy 
  // wait::@1
__b1:
  // [376] if(m<wait::n#6) goto wait::@2 -- vbuz1_lt_vbuz2_then_la1 
  lda.z m
  cmp.z n
  bcc __b4
  // wait::@return
  // [377] return 
  rts
  // [378] phi from wait::@1 to wait::@2 [phi:wait::@1->wait::@2]
__b4:
  // [378] phi z#23 = 0 [phi:wait::@1->wait::@2#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z z_1
  sta.z z_1+1
  // wait::@2
__b2:
  // [379] if(z#23<$21c) goto wait::@3 -- vwuz1_lt_vwuc1_then_la1 
  lda.z z_1+1
  cmp #>$21c
  bcc __b3
  bne !+
  lda.z z_1
  cmp #<$21c
  bcc __b3
!:
  // wait::@4
  // [380] m = ++ m -- vbuz1=_inc_vbuz1 
  inc.z m
  jmp __b1
  // wait::@3
__b3:
  // [381] z#4 = ++ z#23 -- vwuz1=_inc_vwuz1 
  inc.z z_1
  bne !+
  inc.z z_1+1
!:
  // [378] phi from wait::@3 to wait::@2 [phi:wait::@3->wait::@2]
  // [378] phi z#23 = z#4 [phi:wait::@3->wait::@2#0] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // chrono_restart
// void chrono_restart()
chrono_restart: {

    // constants

    // variables

    // asm { lda#0 ldy#0 ldx#0 jsr$ffdb  }
  lda #0
  tay
  tax
  jsr $ffdb
  // chrono_restart::@return
  // [372] return 
  rts
}

    // code segment
.segment Code
  // read_chrono
// void read_chrono()
read_chrono: {

    // constants

    // variables

  .label read_chrono__5 = $2a
  .label read_chrono__0 = $31
    // asm { jsr$ffde stal stxm  }
  jsr $ffde
  sta l
  stx m
  // [404] read_chrono::$0 = m << 8 -- vwuz1=vbuz2_rol_8 
  txa
  sta.z read_chrono__0+1
  lda #0
  sta.z read_chrono__0
  // [405] div16u8u::dividend#0 = read_chrono::$0 + l -- vwuz1=vwuz1_plus_vbuz2 
  lda.z l
  clc
  adc.z div16u8u.dividend
  sta.z div16u8u.dividend
  bcc !+
  inc.z div16u8u.dividend+1
!:
  // [406] call div16u8u
  jsr div16u8u
  // [407] div16u8u::return#2 = div16u8u::return#0
  // read_chrono::@2
  // [408] *((char *)$1e15+c) = 7 -- _deref_pbuc1=vbuc2 
  lda #7
  sta $1e15+c
  // [409] *((char *) 7701) = $b9 -- _deref_pbuc1=vbuc2 
  lda #$b9
  sta $1e15
  // [410] if(div16u8u::return#2>=$a) goto read_chrono::@return -- vwuz1_ge_vbuc1_then_la1 
  lda.z div16u8u.return+1
  bne __breturn
  lda.z div16u8u.return
  cmp #$a
  bcs __breturn
!:
  // read_chrono::@1
  // [411] read_chrono::$5 = $b9 - div16u8u::return#2 -- vwuz1=vwuc1_minus_vwuz2 
  sec
  lda #<$b9
  sbc.z div16u8u.return
  sta.z read_chrono__5
  lda #>$b9
  sbc.z div16u8u.return+1
  sta.z read_chrono__5+1
  // [412] *((char *) 7701) = read_chrono::$5 -- _deref_pbuc1=vwuz1 
  lda.z read_chrono__5
  sta $1e15
  // read_chrono::@return
__breturn:
  // [413] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__107 = $43
  .label main__128 = $45
  .label main__127 = $45
  .label main__104 = $47
  .label main__125 = $49
  .label main__124 = $4b
  .label main__145 = $4d
  .label main__122 = $4f
  .label main__144 = $4d
  .label main__120 = $51
  .label main__142 = $53
  .label main__141 = $53
  .label main__180 = $55
  .label main__61 = $2e
  .label main__84 = $37
  .label main__81 = $35
  .label main__69 = $57
  .label main__26 = $42
  .label main__66 = $2c
  .label main__88 = $59
  .label main__119 = $4b
  .label main__139 = $5a
  .label main__138 = $5a
  .label main__29 = $33
  .label main__136 = $5c
  .label main__179 = $55
  .label main__134 = $5e
  .label main__156 = $60
  .label main__133 = $5e
  .label main__155 = $60
  .label main__177 = $42
  .label main__110 = $62
  .label main__154 = $64
  .label main__131 = $66
  .label main__153 = $64
  .label main__130 = $66
  .label main__152 = $68
  .label main__151 = $68
  .label main__150 = $6a
  .label main__72 = $6c
  .label main__3 = $6e
  .label main__96 = $40
  .label main__97 = $55
  .label main__92 = $70
  .label main__78 = $30
  .label main__35 = $71
  .label main__57 = $73
    // [14] *((char *) 36879) = 8 -- _deref_pbuc1=vbuc2 
  lda #8
  sta $900f
  // [15] chrout::petscii = lock -- vbuz1=vbuc1 
  lda #lock
  sta.z chrout.petscii
  // [16] call chrout
  // border and black paper
  jsr chrout
  // main::@50
  // [17] chrout::petscii = lower -- vbuz1=vbuc1 
  lda #lower
  sta.z chrout.petscii
  // [18] call chrout
  //Lock UpperCase to Lowercase key
  jsr chrout
  // main::@51
  // [19] m = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z m
//Put text in Lowercase set
  // main::@1
__b1:
  // [20] if(m<$28) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z m
  cmp #$28
  bcs !__b2+
  jmp __b2
!__b2:
  // [21] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [21] phi n#109 = 0 [phi:main::@1->main::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z n
  // [21] phi hiscore#110 = 0 [phi:main::@1->main::@3#1] -- vwuz1=vwuc1 
  sta.z hiscore_1
  sta.z hiscore_1+1
  // [21] phi y#114 = 0 [phi:main::@1->main::@3#2] -- vwuz1=vwuc1 
  sta.z y
  sta.z y+1
  // [21] phi rem8u#127 = 0 [phi:main::@1->main::@3#3] -- vbuz1=vbuc1 
  sta.z rem8u
// Load udgs. From 0-->39;
  // main::@3
__b3:
  // [22] call clear_screen
  // [313] phi from main::@3 to clear_screen [phi:main::@3->clear_screen]
  // [313] phi clear_screen::n#5 = $20 [phi:main::@3->clear_screen#0] -- vbuz1=vbuc1 
  lda #$20
  sta.z clear_screen.n
  jsr clear_screen
  // [23] phi from main::@3 to main::@52 [phi:main::@3->main::@52]
  // main::@52
  // [24] call textcolor
// Clear Screen with spaces & black ink
  // [326] phi from main::@52 to textcolor [phi:main::@52->textcolor]
  // [326] phi textcolor::color#7 = 7 [phi:main::@52->textcolor#0] -- vbuz1=vbuc1 
  lda #7
  sta.z textcolor.color
  jsr textcolor
  // [25] phi from main::@52 to main::@53 [phi:main::@52->main::@53]
  // main::@53
  // [26] call cputs
  // [329] phi from main::@53 to cputs [phi:main::@53->cputs]
  // [329] phi conio_cursor_y#91 = conio_cursor_y#0 [phi:main::@53->cputs#0] -- register_copy 
  // [329] phi conio_cursor_x#89 = 0 [phi:main::@53->cputs#1] -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [329] phi conio_line_color#91 = conio_line_color#0 [phi:main::@53->cputs#2] -- register_copy 
  // [329] phi conio_line_text#91 = conio_line_text#0 [phi:main::@53->cputs#3] -- register_copy 
  // [329] phi cputs::s#11 = intro [phi:main::@53->cputs#4] -- pbuz1=pbuc1 
  lda #<intro
  sta.z cputs.s
  lda #>intro
  sta.z cputs.s+1
  jsr cputs
  // [27] phi from main::@53 to main::@54 [phi:main::@53->main::@54]
  // main::@54
  // [28] call textcolor
// Yellow ink
  // [326] phi from main::@54 to textcolor [phi:main::@54->textcolor]
  // [326] phi textcolor::color#7 = 1 [phi:main::@54->textcolor#0] -- vbuz1=vbuc1 
  lda #1
  sta.z textcolor.color
  jsr textcolor
  // [29] phi from main::@54 to main::@55 [phi:main::@54->main::@55]
  // main::@55
  // [30] call cputs
  // [329] phi from main::@55 to cputs [phi:main::@55->cputs]
  // [329] phi conio_cursor_y#91 = conio_cursor_y#42 [phi:main::@55->cputs#0] -- register_copy 
  // [329] phi conio_cursor_x#89 = conio_cursor_x#10 [phi:main::@55->cputs#1] -- register_copy 
  // [329] phi conio_line_color#91 = conio_line_color#43 [phi:main::@55->cputs#2] -- register_copy 
  // [329] phi conio_line_text#91 = conio_line_text#43 [phi:main::@55->cputs#3] -- register_copy 
  // [329] phi cputs::s#11 = levels [phi:main::@55->cputs#4] -- pbuz1=pbuc1 
  lda #<levels
  sta.z cputs.s
  lda #>levels
  sta.z cputs.s+1
  jsr cputs
  // [31] phi from main::@55 to main::@56 [phi:main::@55->main::@56]
  // main::@56
  // [32] call textcolor
// White
  // [326] phi from main::@56 to textcolor [phi:main::@56->textcolor]
  // [326] phi textcolor::color#7 = 2 [phi:main::@56->textcolor#0] -- vbuz1=vbuc1 
  lda #2
  sta.z textcolor.color
  jsr textcolor
  // [33] phi from main::@56 to main::@57 [phi:main::@56->main::@57]
  // main::@57
  // [34] call cputs
  // [329] phi from main::@57 to cputs [phi:main::@57->cputs]
  // [329] phi conio_cursor_y#91 = conio_cursor_y#42 [phi:main::@57->cputs#0] -- register_copy 
  // [329] phi conio_cursor_x#89 = conio_cursor_x#10 [phi:main::@57->cputs#1] -- register_copy 
  // [329] phi conio_line_color#91 = conio_line_color#43 [phi:main::@57->cputs#2] -- register_copy 
  // [329] phi conio_line_text#91 = conio_line_text#43 [phi:main::@57->cputs#3] -- register_copy 
  // [329] phi cputs::s#11 = foot [phi:main::@57->cputs#4] -- pbuz1=pbuc1 
  lda #<foot
  sta.z cputs.s
  lda #>foot
  sta.z cputs.s+1
  jsr cputs
// Red
  // main::@4
__b4:
  // [35] l = *((char *) 197) -- vbuz1=_deref_pbuc1 
  lda.z $c5
  sta.z l
  // [36] l = ++ l -- vbuz1=_inc_vbuz1 
  inc.z l
  // [37] if(l>=5+1) goto main::@4 -- vbuz1_ge_vbuc1_then_la1 
  lda.z l
  cmp #5+1
  bcs __b4
  // [38] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [39] call clear_screen
// wait for 1-3-5-7-9 keys only
  // [313] phi from main::@5 to clear_screen [phi:main::@5->clear_screen]
  // [313] phi clear_screen::n#5 = 4 [phi:main::@5->clear_screen#0] -- vbuz1=vbuc1 
  lda #4
  sta.z clear_screen.n
  jsr clear_screen
  // main::@58
  // [40] *((char *) 36869) = $ff -- _deref_pbuc1=vbuc2 
  lda #$ff
  sta $9005
  // [41] chrout::petscii = reverse_on -- vbuz1=vbuc1 
  lda #reverse_on
  sta.z chrout.petscii
  // [42] call chrout
  // Graphic mode
  jsr chrout
  // main::@59
  // [43] chrout::petscii = red -- vbuz1=vbuc1 
  lda #red
  sta.z chrout.petscii
  // [44] call chrout
  jsr chrout
  // main::@60
  // [45] chrout::petscii = down -- vbuz1=vbuc1 
  lda #down
  sta.z chrout.petscii
  // [46] call chrout
  jsr chrout
  // [47] phi from main::@60 to main::@6 [phi:main::@60->main::@6]
  // [47] phi n#89 = n#109 [phi:main::@60->main::@6#0] -- register_copy 
  // [47] phi k#101 = 1 [phi:main::@60->main::@6#1] -- vbuz1=vbuc1 
  lda #1
  sta.z k
//for (z=1;z<23;z++) { POKE(7680+z*22,230);POKE(c+7680+z*22,2); POKE(7679+z*22,230); POKE(c+7679+z*22,2); }   // 23 rows * 22 columns (7680 to 8185). 506 positions.
//k=1; do { chrout(brick); POKE(211,20); chrout(brick);  ++k; } while (k<23);
//for (k=1;k<22;k++) { chrout(brick); POKE(211,22); chrout(brick); }; // 23 rows * 22 columns (7680 to 8185). 506 positions.
  // main::@6
__b6:
  // [48] if(k#101<$16) goto main::@7 -- vbuz1_lt_vbuc1_then_la1 
  lda.z k
  cmp #$16
  bcs !__b7+
  jmp __b7
!__b7:
  // main::@8
  // [49] chrout::petscii = brick -- vbuz1=vbuc1 
  lda #brick
  sta.z chrout.petscii
  // [50] call chrout
  // 23 rows * 22 columns (7680 to 8185). 506 positions.
  jsr chrout
  // main::@61
  // [51] *((char *) 8185) = brick -- _deref_pbuc1=vbuc2 
  lda #brick
  sta $1ff9
  // [52] *((char *)$1ff9+c) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta $1ff9+c
  // [53] chrout::petscii = home -- vbuz1=vbuc1 
  lda #home
  sta.z chrout.petscii
  // [54] call chrout
  //last brick from last line (#23) to avoid scrolling
  jsr chrout
  // main::@62
  // [55] if(l<1+1) goto main::@12 -- vbuz1_lt_vbuc1_then_la1 
  lda.z l
  cmp #1+1
  bcc __b8
  // [56] phi from main::@62 to main::@13 [phi:main::@62->main::@13]
  // [56] phi z#28 = 1 [phi:main::@62->main::@13#0] -- vwuz1=vbuc1 
  lda #<1
  sta.z z_1
  lda #>1
  sta.z z_1+1
  // [56] phi from main::@73 to main::@13 [phi:main::@73->main::@13]
  // [56] phi z#28 = z#9 [phi:main::@73->main::@13#0] -- register_copy 
  // main::@13
__b13:
  // [57] random::k#0 = 7 - l -- vbuz1=vbuc1_minus_vbuz2 
  lda #7
  sec
  sbc.z l
  sta.z random.k
  // [58] main::$177 = l << 1 -- vbuz1=vbuz2_rol_1 
  lda.z l
  asl
  sta.z main__177
  // [59] main::$26 = main::$177 + l -- vbuz1=vbuz1_plus_vbuz2 
  lda.z main__26
  clc
  adc.z l
  sta.z main__26
  // [60] random::n#0 = $1a - main::$26 -- vbuz1=vbuc1_minus_vbuz1 
  lda #$1a
  sec
  sbc.z random.n
  sta.z random.n
  // [61] call random
// Write differential random bricks depending on 'l' level choosen
  // [337] phi from main::@13 to random [phi:main::@13->random]
  // [337] phi random::n#4 = random::n#0 [phi:main::@13->random#0] -- register_copy 
  // [337] phi random::k#4 = random::k#0 [phi:main::@13->random#1] -- register_copy 
  jsr random
  // main::@71
  // [62] main::$29 = z#28 + m -- vwuz1=vwuz2_plus_vbuz3 
  lda.z m
  clc
  adc.z z_1
  sta.z main__29
  lda #0
  adc.z z_1+1
  sta.z main__29+1
  // [63] if(main::$29<=$1f9) goto main::@14 -- vwuz1_le_vwuc1_then_la1 
  cmp #>$1f9
  bne !+
  lda.z main__29
  cmp #<$1f9
!:
  bcs !__b24+
  jmp __b24
!__b24:
  bne !__b24+
  jmp __b24
!__b24:
  // [64] phi from main::@71 main::@73 to main::@12 [phi:main::@71/main::@73->main::@12]
  // [64] phi z#128 = z#28 [phi:main::@71/main::@73->main::@12#0] -- register_copy 
  jmp __b12
  // [64] phi from main::@62 to main::@12 [phi:main::@62->main::@12]
__b8:
  // [64] phi z#128 = 1 [phi:main::@62->main::@12#0] -- vwuz1=vbuc1 
  lda #<1
  sta.z z_1
  lda #>1
  sta.z z_1+1
  // main::@12
__b12:
  // [65] *((char *) 36878) = $f -- _deref_pbuc1=vbuc2 
  lda #$f
  sta $900e
  // [66] chrout::petscii = home -- vbuz1=vbuc1 
  lda #home
  sta.z chrout.petscii
  // [67] call chrout
  // Duck #1
  jsr chrout
  // main::@65
  // [68] chrout::petscii = yellow -- vbuz1=vbuc1 
  lda #yellow
  sta.z chrout.petscii
  // [69] call chrout
  jsr chrout
  // main::@66
  // [70] chrout::petscii = $50 -- vbuz1=vbuc1 
  lda #$50
  sta.z chrout.petscii
  // [71] call chrout
  jsr chrout
  // main::@67
  // [72] chrout::petscii = $54 -- vbuz1=vbuc1 
  lda #$54
  sta.z chrout.petscii
  // [73] call chrout
  jsr chrout
  // main::@68
  // [74] chrout::petscii = $53 -- vbuz1=vbuc1 
  lda #$53
  sta.z chrout.petscii
  // [75] call chrout
  jsr chrout
  // main::@69
  // [76] chrout::petscii = $3a -- vbuz1=vbuc1 
  lda #$3a
  sta.z chrout.petscii
  // [77] call chrout
  jsr chrout
  // main::@70
  // [78] *((char *) 211) = $12 -- _deref_pbuc1=vbuc2 
  lda #$12
  sta.z $d3
  // [79] phi from main::@70 to main::@17 [phi:main::@70->main::@17]
  // [79] phi j#13 = 0 [phi:main::@70->main::@17#0] -- vbuz1=vbuc1 
  lda #0
  sta.z j_1
// jump to Column 18
  // main::@17
__b17:
  // [80] if(j#13<4) goto main::@18 -- vbuz1_lt_vbuc1_then_la1 
  lda.z j_1
  cmp #4
  bcs !__b18+
  jmp __b18
!__b18:
  // [81] phi from main::@17 to main::@19 [phi:main::@17->main::@19]
  // main::@19
  // [82] call write_score
// Write 'TM:9', yellow
  // [343] phi from main::@19 to write_score [phi:main::@19->write_score]
  // [343] phi score#13 = 0 [phi:main::@19->write_score#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z score
  sta.z score+1
  jsr write_score
  // main::@75
  // [83] chrout::petscii = home -- vbuz1=vbuc1 
  lda #home
  sta.z chrout.petscii
  // [84] call chrout
  // Write Score (yellow)
  jsr chrout
  // main::@76
  // [85] chrout::petscii = green -- vbuz1=vbuc1 
  lda #green
  sta.z chrout.petscii
  // [86] call chrout
  jsr chrout
  // main::@77
  // [87] *((char *) 211) = $a -- _deref_pbuc1=vbuc2 
  lda #$a
  sta.z $d3
  // [88] phi from main::@77 to main::@20 [phi:main::@77->main::@20]
  // [88] phi j#16 = 0 [phi:main::@77->main::@20#0] -- vbuz1=vbuc1 
  lda #0
  sta.z j_2
// Jump to column 10
  // main::@20
__b20:
  // [89] if(j#16<5) goto main::@21 -- vbuz1_lt_vbuc1_then_la1 
  lda.z j_2
  cmp #5
  bcs !__b21+
  jmp __b21
!__b21:
  // [90] phi from main::@20 to main::@22 [phi:main::@20->main::@22]
  // [90] phi n#52 = n#89 [phi:main::@20->main::@22#0] -- register_copy 
  // [90] phi peephole#52 = $1f1f [phi:main::@20->main::@22#1] -- vwuz1=vwuc1 
  lda #<$1f1f
  sta.z peephole
  lda #>$1f1f
  sta.z peephole+1
  // [90] phi z#102 = z#128 [phi:main::@20->main::@22#2] -- register_copy 
  // [90] phi y#49 = y#114 [phi:main::@20->main::@22#3] -- register_copy 
  // [90] phi rem8u#48 = rem8u#127 [phi:main::@20->main::@22#4] -- register_copy 
  // [90] phi tu#13 = 1 [phi:main::@20->main::@22#5] -- vwuz1=vbuc1 
  lda #<1
  sta.z tu
  lda #>1
  sta.z tu+1
// Write 'DUCK', green
  // [90] phi from main::@87 to main::@22 [phi:main::@87->main::@22]
  // [90] phi n#52 = n#20 [phi:main::@87->main::@22#0] -- register_copy 
  // [90] phi peephole#52 = peephole#12 [phi:main::@87->main::@22#1] -- register_copy 
  // [90] phi z#102 = z#25 [phi:main::@87->main::@22#2] -- register_copy 
  // [90] phi y#49 = y#18 [phi:main::@87->main::@22#3] -- register_copy 
  // [90] phi rem8u#48 = rem8u#25 [phi:main::@87->main::@22#4] -- register_copy 
  // [90] phi tu#13 = tu#1 [phi:main::@87->main::@22#5] -- register_copy 
  // main::@22
__b22:
  // [91] chrout::petscii = home -- vbuz1=vbuc1 
  lda #home
  sta.z chrout.petscii
  // [92] call chrout
  jsr chrout
  // main::@79
  // [93] chrout::petscii = green -- vbuz1=vbuc1 
  lda #green
  sta.z chrout.petscii
  // [94] call chrout
  jsr chrout
  // main::@80
  // [95] chrout::petscii = reverse_on -- vbuz1=vbuc1 
  lda #reverse_on
  sta.z chrout.petscii
  // [96] call chrout
  jsr chrout
  // main::@81
  // [97] *((char *) 211) = $f -- _deref_pbuc1=vbuc2 
  lda #$f
  sta.z $d3
  // [98] if(tu#13<$a) goto main::@23 -- vwuz1_lt_vbuc1_then_la1 
  // Jump to column 15
  lda.z tu+1
  bne !+
  lda.z tu
  cmp #$a
  bcs !__b23+
  jmp __b23
!__b23:
!:
  // main::@45
  // [99] chrout::petscii = $31 -- vbuz1=vbuc1 
  lda #$31
  sta.z chrout.petscii
  // [100] call chrout
  jsr chrout
  // main::@82
  // [101] chrout::petscii = $30 -- vbuz1=vbuc1 
  lda #$30
  sta.z chrout.petscii
  // [102] call chrout
  jsr chrout
  // [103] phi from main::@103 main::@104 main::@105 main::@106 main::@23 main::@82 main::@84 to main::@24 [phi:main::@103/main::@104/main::@105/main::@106/main::@23/main::@82/main::@84->main::@24]
__b11:
// Write duck number
  // main::@24
  // [104] call random
  // [337] phi from main::@24 to random [phi:main::@24->random]
  // [337] phi random::n#4 = $ff [phi:main::@24->random#0] -- vbuz1=vbuc1 
  lda #$ff
  sta.z random.n
  // [337] phi random::k#4 = 0 [phi:main::@24->random#1] -- vbuz1=vbuc1 
  lda #0
  sta.z random.k
  jsr random
  // main::@83
  // [105] duck#0 = m -- vwuz1=vbuz2 
  lda.z m
  sta.z duck
  lda #0
  sta.z duck+1
  // [106] call random
  // [337] phi from main::@83 to random [phi:main::@83->random]
  // [337] phi random::n#4 = $ff [phi:main::@83->random#0] -- vbuz1=vbuc1 
  lda #$ff
  sta.z random.n
  // [337] phi random::k#4 = 0 [phi:main::@83->random#1] -- vbuz1=vbuc1 
  lda #0
  sta.z random.k
  jsr random
  // main::@84
  // [107] main::$61 = m + $1e15 -- vwuz1=vbuz2_plus_vwuc1 
  lda.z m
  clc
  adc #<$1e15
  sta.z main__61
  lda #>$1e15
  adc #0
  sta.z main__61+1
  // [108] duck#1 = main::$61 + duck#0 -- vwuz1=vwuz2_plus_vwuz3 
  lda.z main__61
  clc
  adc.z duck
  sta.z duck_1
  lda.z main__61+1
  adc.z duck+1
  sta.z duck_1+1
  // [109] main::$66 = duck#1 + 1 -- vwuz1=vwuz2_plus_1 
  clc
  lda.z duck_1
  adc #1
  sta.z main__66
  lda.z duck_1+1
  adc #0
  sta.z main__66+1
  // [110] main::$69 = duck#1 + $16 -- vwuz1=vwuz2_plus_vbuc1 
  lda #$16
  clc
  adc.z duck_1
  sta.z main__69
  lda #0
  adc.z duck_1+1
  sta.z main__69+1
  // [111] main::$72 = duck#1 + $17 -- vwuz1=vwuz2_plus_vbuc1 
  lda #$17
  clc
  adc.z duck_1
  sta.z main__72
  lda #0
  adc.z duck_1+1
  sta.z main__72+1
  // [112] if(duck#1>$1fe3) goto main::@24 -- vwuz1_gt_vwuc1_then_la1 
  lda #>$1fe3
  cmp.z duck_1+1
  bcc __b11
  bne !+
  lda #<$1fe3
  cmp.z duck_1
  bcc __b11
!:
  // main::@106
  // [113] if(*((char *)duck#1)==brick) goto main::@24 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #brick
  ldy #0
  cmp (duck_1),y
  beq __b11
  // main::@105
  // [114] if(*((char *)main::$66)==brick) goto main::@24 -- _deref_pbuz1_eq_vbuc1_then_la1 
  cmp (main__66),y
  beq __b11
  // main::@104
  // [115] if(*((char *)main::$69)==brick) goto main::@24 -- _deref_pbuz1_eq_vbuc1_then_la1 
  cmp (main__69),y
  beq __b11
  // main::@103
  // [116] if(*((char *)main::$72)==brick) goto main::@24 -- _deref_pbuz1_eq_vbuc1_then_la1 
  cmp (main__72),y
  bne !__b11+
  jmp __b11
!__b11:
  // [117] phi from main::@103 to main::@25 [phi:main::@103->main::@25]
  // main::@25
  // [118] call chrono_restart
  jsr chrono_restart
  // [119] phi from main::@25 to main::@26 [phi:main::@25->main::@26]
  // [119] phi n#20 = n#52 [phi:main::@25->main::@26#0] -- register_copy 
  // [119] phi peephole#12 = peephole#52 [phi:main::@25->main::@26#1] -- register_copy 
  // [119] phi z#100 = z#102 [phi:main::@25->main::@26#2] -- register_copy 
  // [119] phi y#18 = y#49 [phi:main::@25->main::@26#3] -- register_copy 
  // [119] phi rem8u#25 = rem8u#48 [phi:main::@25->main::@26#4] -- register_copy 
  // [119] phi score#19 = score#38 [phi:main::@25->main::@26#5] -- register_copy 
  // [119] phi time#11 = 0 [phi:main::@25->main::@26#6] -- vwuz1=vbuc1 
  lda #<0
  sta.z time
  sta.z time+1
  // main::@26
__b26:
  // [120] if(time#11<$a) goto main::@27 -- vwuz1_lt_vbuc1_then_la1 
  lda.z time+1
  bne !+
  lda.z time
  cmp #$a
  bcs !__b27+
  jmp __b27
!__b27:
!:
  // main::@28
  // [121] tu#1 = ++ tu#13 -- vwuz1=_inc_vwuz1 
  inc.z tu
  bne !+
  inc.z tu+1
!:
  // [122] score#4 = score#19 - $a -- vwuz1=vwuz1_minus_vbuc1 
  sec
  lda.z score
  sbc #$a
  sta.z score
  lda.z score+1
  sbc #0
  sta.z score+1
  // [123] call write_score
  // [343] phi from main::@28 to write_score [phi:main::@28->write_score]
  // [343] phi score#13 = score#4 [phi:main::@28->write_score#0] -- register_copy 
  jsr write_score
  // main::@86
  // [124] *((char *) 36877) = $82 -- _deref_pbuc1=vbuc2 
  lda #$82
  sta $900d
  // [125] call wait
  // [373] phi from main::@86 to wait [phi:main::@86->wait]
  // [373] phi z#53 = z#100 [phi:main::@86->wait#0] -- register_copy 
  // [373] phi wait::n#6 = $14 [phi:main::@86->wait#1] -- vbuz1=vbuc1 
  lda #$14
  sta.z wait.n
  jsr wait
  // main::@87
  // [126] *((char *) 36877) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta $900d
  // [127] main::$150 = duck#1 + c -- vwuz1=vwuz2_plus_vwuc1 
  lda.z duck_1
  clc
  adc #<c
  sta.z main__150
  lda.z duck_1+1
  adc #>c
  sta.z main__150+1
  // [128] *((char *)main::$150) = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (main__150),y
  // [129] main::$151 = duck#1 -- vwuz1=vwuz2 
  lda.z duck_1
  sta.z main__151
  lda.z duck_1+1
  sta.z main__151+1
  // [130] main::$152 = main::$151 + 1+c -- vwuz1=vwuz1_plus_vwuc1 
  lda.z main__152
  clc
  adc #<1+c
  sta.z main__152
  lda.z main__152+1
  adc #>1+c
  sta.z main__152+1
  // [131] *((char *)main::$152) = 0 -- _deref_pbuz1=vbuc1 
  tya
  sta (main__152),y
  // [132] main::$153 = duck#1 -- vwuz1=vwuz2 
  lda.z duck_1
  sta.z main__153
  lda.z duck_1+1
  sta.z main__153+1
  // [133] main::$154 = main::$153 + $16+c -- vwuz1=vwuz1_plus_vwuc1 
  lda.z main__154
  clc
  adc #<$16+c
  sta.z main__154
  lda.z main__154+1
  adc #>$16+c
  sta.z main__154+1
  // [134] *((char *)main::$154) = 0 -- _deref_pbuz1=vbuc1 
  tya
  sta (main__154),y
  // [135] main::$155 = duck#1 -- vwuz1=vwuz2 
  lda.z duck_1
  sta.z main__155
  lda.z duck_1+1
  sta.z main__155+1
  // [136] main::$156 = main::$155 + $17+c -- vwuz1=vwuz1_plus_vwuc1 
  lda.z main__156
  clc
  adc #<$17+c
  sta.z main__156
  lda.z main__156+1
  adc #>$17+c
  sta.z main__156+1
  // [137] *((char *)main::$156) = 0 -- _deref_pbuz1=vbuc1 
  tya
  sta (main__156),y
  // [138] if(tu#1<$b) goto main::@22 -- vwuz1_lt_vbuc1_then_la1 
  lda.z tu+1
  bne !+
  lda.z tu
  cmp #$b
  bcs !__b22+
  jmp __b22
!__b22:
!:
  // [139] phi from main::@87 to main::@44 [phi:main::@87->main::@44]
  // main::@44
  // [140] call clear_screen
// 10 ducks
  // [313] phi from main::@44 to clear_screen [phi:main::@44->clear_screen]
  // [313] phi clear_screen::n#5 = 4 [phi:main::@44->clear_screen#0] -- vbuz1=vbuc1 
  lda #4
  sta.z clear_screen.n
  jsr clear_screen
  // main::@91
  // [141] *((char *) 36869) = $f0 -- _deref_pbuc1=vbuc2 
  lda #$f0
  sta $9005
  // [142] chrout::petscii = lower -- vbuz1=vbuc1 
  lda #lower
  sta.z chrout.petscii
  // [143] call chrout
  jsr chrout
  // [144] phi from main::@91 to main::@92 [phi:main::@91->main::@92]
  // main::@92
  // [145] call textcolor
// Return to text mode, lowcase
  // [326] phi from main::@92 to textcolor [phi:main::@92->textcolor]
  // [326] phi textcolor::color#7 = 7 [phi:main::@92->textcolor#0] -- vbuz1=vbuc1 
  lda #7
  sta.z textcolor.color
  jsr textcolor
  // [146] phi from main::@92 to main::@93 [phi:main::@92->main::@93]
  // main::@93
  // [147] call cputs
  // [329] phi from main::@93 to cputs [phi:main::@93->cputs]
  // [329] phi conio_cursor_y#91 = conio_cursor_y#0 [phi:main::@93->cputs#0] -- register_copy 
  // [329] phi conio_cursor_x#89 = 0 [phi:main::@93->cputs#1] -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [329] phi conio_line_color#91 = conio_line_color#0 [phi:main::@93->cputs#2] -- register_copy 
  // [329] phi conio_line_text#91 = conio_line_text#0 [phi:main::@93->cputs#3] -- register_copy 
  // [329] phi cputs::s#11 = game_over [phi:main::@93->cputs#4] -- pbuz1=pbuc1 
  lda #<game_over
  sta.z cputs.s
  lda #>game_over
  sta.z cputs.s+1
  jsr cputs
  // [148] phi from main::@93 to main::@94 [phi:main::@93->main::@94]
  // main::@94
  // [149] call textcolor
// Yellow
  // [326] phi from main::@94 to textcolor [phi:main::@94->textcolor]
  // [326] phi textcolor::color#7 = 2 [phi:main::@94->textcolor#0] -- vbuz1=vbuc1 
  lda #2
  sta.z textcolor.color
  jsr textcolor
  // [150] phi from main::@94 to main::@95 [phi:main::@94->main::@95]
  // main::@95
  // [151] call cputs
  // [329] phi from main::@95 to cputs [phi:main::@95->cputs]
  // [329] phi conio_cursor_y#91 = conio_cursor_y#42 [phi:main::@95->cputs#0] -- register_copy 
  // [329] phi conio_cursor_x#89 = conio_cursor_x#10 [phi:main::@95->cputs#1] -- register_copy 
  // [329] phi conio_line_color#91 = conio_line_color#43 [phi:main::@95->cputs#2] -- register_copy 
  // [329] phi conio_line_text#91 = conio_line_text#43 [phi:main::@95->cputs#3] -- register_copy 
  // [329] phi cputs::s#11 = your_score [phi:main::@95->cputs#4] -- pbuz1=pbuc1 
  lda #<your_score
  sta.z cputs.s
  lda #>your_score
  sta.z cputs.s+1
  jsr cputs
  // [152] phi from main::@95 to main::@96 [phi:main::@95->main::@96]
  // main::@96
  // [153] call cputs
  // [329] phi from main::@96 to cputs [phi:main::@96->cputs]
  // [329] phi conio_cursor_y#91 = conio_cursor_y#42 [phi:main::@96->cputs#0] -- register_copy 
  // [329] phi conio_cursor_x#89 = conio_cursor_x#10 [phi:main::@96->cputs#1] -- register_copy 
  // [329] phi conio_line_color#91 = conio_line_color#43 [phi:main::@96->cputs#2] -- register_copy 
  // [329] phi conio_line_text#91 = conio_line_text#43 [phi:main::@96->cputs#3] -- register_copy 
  // [329] phi cputs::s#11 = buffer [phi:main::@96->cputs#4] -- pbuz1=pbuc1 
  lda #<buffer
  sta.z cputs.s
  lda #>buffer
  sta.z cputs.s+1
  jsr cputs
  // [154] phi from main::@96 to main::@97 [phi:main::@96->main::@97]
  // main::@97
  // [155] call textcolor
// Red
  // [326] phi from main::@97 to textcolor [phi:main::@97->textcolor]
  // [326] phi textcolor::color#7 = 3 [phi:main::@97->textcolor#0] -- vbuz1=vbuc1 
  lda #3
  sta.z textcolor.color
  jsr textcolor
  // [156] phi from main::@97 to main::@98 [phi:main::@97->main::@98]
  // main::@98
  // [157] call cputs
  // [329] phi from main::@98 to cputs [phi:main::@98->cputs]
  // [329] phi conio_cursor_y#91 = conio_cursor_y#42 [phi:main::@98->cputs#0] -- register_copy 
  // [329] phi conio_cursor_x#89 = conio_cursor_x#10 [phi:main::@98->cputs#1] -- register_copy 
  // [329] phi conio_line_color#91 = conio_line_color#43 [phi:main::@98->cputs#2] -- register_copy 
  // [329] phi conio_line_text#91 = conio_line_text#43 [phi:main::@98->cputs#3] -- register_copy 
  // [329] phi cputs::s#11 = high_score [phi:main::@98->cputs#4] -- pbuz1=pbuc1 
  lda #<high_score
  sta.z cputs.s
  lda #>high_score
  sta.z cputs.s+1
  jsr cputs
  // main::@99
  // [158] if(score#38<=hiscore#110) goto main::@114 -- vwuz1_le_vwuz2_then_la1 
  lda.z score+1
  cmp.z hiscore_1+1
  bne !+
  lda.z score
  cmp.z hiscore_1
  beq __b114
!:
  bcc __b114
  // [160] phi from main::@114 main::@99 to main::@46 [phi:main::@114/main::@99->main::@46]
  // [160] phi hiscore#19 = hiscore#124 [phi:main::@114/main::@99->main::@46#0] -- register_copy 
  jmp __b46
  // main::@114
__b114:
  // [159] hiscore#124 = hiscore#110 -- vwuz1=vwuz2 
  lda.z hiscore_1
  sta.z hiscore
  lda.z hiscore_1+1
  sta.z hiscore+1
  // main::@46
__b46:
  // [161] utoa::value#2 = hiscore#19 -- vwuz1=vwuz2 
  lda.z hiscore
  sta.z utoa.value
  lda.z hiscore+1
  sta.z utoa.value+1
  // [162] call utoa
  // [382] phi from main::@46 to utoa [phi:main::@46->utoa]
  // [382] phi utoa::value#10 = utoa::value#2 [phi:main::@46->utoa#0] -- register_copy 
  jsr utoa
  // [163] phi from main::@46 to main::@100 [phi:main::@46->main::@100]
  // main::@100
  // [164] call cputs
  // [329] phi from main::@100 to cputs [phi:main::@100->cputs]
  // [329] phi conio_cursor_y#91 = conio_cursor_y#42 [phi:main::@100->cputs#0] -- register_copy 
  // [329] phi conio_cursor_x#89 = conio_cursor_x#10 [phi:main::@100->cputs#1] -- register_copy 
  // [329] phi conio_line_color#91 = conio_line_color#43 [phi:main::@100->cputs#2] -- register_copy 
  // [329] phi conio_line_text#91 = conio_line_text#43 [phi:main::@100->cputs#3] -- register_copy 
  // [329] phi cputs::s#11 = buffer [phi:main::@100->cputs#4] -- pbuz1=pbuc1 
  lda #<buffer
  sta.z cputs.s
  lda #>buffer
  sta.z cputs.s+1
  jsr cputs
  // [165] phi from main::@100 to main::@101 [phi:main::@100->main::@101]
  // main::@101
  // [166] call textcolor
// Cyan
  // [326] phi from main::@101 to textcolor [phi:main::@101->textcolor]
  // [326] phi textcolor::color#7 = 1 [phi:main::@101->textcolor#0] -- vbuz1=vbuc1 
  lda #1
  sta.z textcolor.color
  jsr textcolor
  // [167] phi from main::@101 to main::@102 [phi:main::@101->main::@102]
  // main::@102
  // [168] call cputs
  // [329] phi from main::@102 to cputs [phi:main::@102->cputs]
  // [329] phi conio_cursor_y#91 = conio_cursor_y#42 [phi:main::@102->cputs#0] -- register_copy 
  // [329] phi conio_cursor_x#89 = conio_cursor_x#10 [phi:main::@102->cputs#1] -- register_copy 
  // [329] phi conio_line_color#91 = conio_line_color#43 [phi:main::@102->cputs#2] -- register_copy 
  // [329] phi conio_line_text#91 = conio_line_text#43 [phi:main::@102->cputs#3] -- register_copy 
  // [329] phi cputs::s#11 = play_again [phi:main::@102->cputs#4] -- pbuz1=pbuc1 
  lda #<play_again
  sta.z cputs.s
  lda #>play_again
  sta.z cputs.s+1
  jsr cputs
// white
  // main::@47
__b47:
  // [169] j#19 = *((char *) 197) -- vbuz1=_deref_pbuc1 
  lda.z $c5
  sta.z j_3
  // [170] if(j#19==$b) goto main::@48 -- vbuz1_eq_vbuc1_then_la1 
  lda #$b
  cmp.z j_3
  beq __b48
  // main::@112
  // [171] if(j#19!=$1c) goto main::@47 -- vbuz1_neq_vbuc1_then_la1 
  lda #$1c
  cmp.z j_3
  bne __b47
  // main::@48
__b48:
  // [172] if(j#19==$b) goto main::@113 -- vbuz1_eq_vbuc1_then_la1 
  lda #$b
  cmp.z j_3
  beq __b113
  // main::@49
  // asm { jsr$FD22  }
  // N pressed. Exit game
  jsr $fd22
  // main::@return
  // [174] return 
  rts
  // main::@113
__b113:
  // [175] hiscore#123 = hiscore#19 -- vwuz1=vwuz2 
  lda.z hiscore
  sta.z hiscore_1
  lda.z hiscore+1
  sta.z hiscore_1+1
  // [21] phi from main::@113 to main::@3 [phi:main::@113->main::@3]
  // [21] phi n#109 = n#20 [phi:main::@113->main::@3#0] -- register_copy 
  // [21] phi hiscore#110 = hiscore#123 [phi:main::@113->main::@3#1] -- register_copy 
  // [21] phi y#114 = y#18 [phi:main::@113->main::@3#2] -- register_copy 
  // [21] phi rem8u#127 = rem8u#25 [phi:main::@113->main::@3#3] -- register_copy 
  jmp __b3
  // [176] phi from main::@26 to main::@27 [phi:main::@26->main::@27]
  // main::@27
__b27:
  // [177] call read_chrono
  jsr read_chrono
  // main::@85
  // [178] m = *((char *) 37151) -- vbuz1=_deref_pbuc1 
  // Joystick routine
  lda $911f
  sta.z m
  // [179] *((char *) 37154) = $7f -- _deref_pbuc1=vbuc2 
  lda #$7f
  sta $9122
  // [180] n#14 = *((char *) 37152) -- vbuz1=_deref_pbuc1 
  lda $9120
  sta.z n
  // [181] *((char *) 37154) = $ff -- _deref_pbuc1=vbuc2 
  lda #$ff
  sta $9122
  // [182] main::$78 = $10 & m -- vbuz1=vbuc1_band_vbuz2 
  lda #$10
  and.z m
  sta.z main__78
  // [183] if(main::$78!=0) goto main::@29 -- vbuz1_neq_0_then_la1 
  bne __b29
  // main::@37
  // [184] y#0 = -- y#18 -- vwuz1=_dec_vwuz1 
  lda.z y
  bne !+
  dec.z y+1
!:
  dec.z y
  // [185] phi from main::@37 main::@85 to main::@29 [phi:main::@37/main::@85->main::@29]
  // [185] phi y#10 = y#0 [phi:main::@37/main::@85->main::@29#0] -- register_copy 
  // main::@29
__b29:
  // [186] main::$81 = $80 & n#14 -- vbuz1=vbuc1_band_vbuz2 
  lda #$80
  and.z n
  sta.z main__81
  // [187] if(main::$81!=0) goto main::@30 -- vbuz1_neq_0_then_la1 
  bne __b30
  // main::@38
  // [188] y#1 = ++ y#10 -- vwuz1=_inc_vwuz1 
  inc.z y
  bne !+
  inc.z y+1
!:
  // [189] phi from main::@29 main::@38 to main::@30 [phi:main::@29/main::@38->main::@30]
  // [189] phi y#11 = y#10 [phi:main::@29/main::@38->main::@30#0] -- register_copy 
  // main::@30
__b30:
  // [190] main::$84 = 4 & m -- vbuz1=vbuc1_band_vbuz2 
  lda #4
  and.z m
  sta.z main__84
  // [191] if(main::$84!=0) goto main::@31 -- vbuz1_neq_0_then_la1 
  bne __b31
  // main::@39
  // [192] y#2 = y#11 - $16 -- vwuz1=vwuz1_minus_vbuc1 
  sec
  lda.z y
  sbc #$16
  sta.z y
  lda.z y+1
  sbc #0
  sta.z y+1
  // [193] phi from main::@30 main::@39 to main::@31 [phi:main::@30/main::@39->main::@31]
  // [193] phi y#12 = y#11 [phi:main::@30/main::@39->main::@31#0] -- register_copy 
  // main::@31
__b31:
  // [194] main::$88 = 8 & m -- vbuz1=vbuc1_band_vbuz2 
  lda #8
  and.z m
  sta.z main__88
  // [195] if(main::$88!=0) goto main::@32 -- vbuz1_neq_0_then_la1 
  bne __b32
  // main::@40
  // [196] y#3 = y#12 + $16 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$16
  clc
  adc.z y
  sta.z y
  bcc !+
  inc.z y+1
!:
  // [197] phi from main::@31 main::@40 to main::@32 [phi:main::@31/main::@40->main::@32]
  // [197] phi y#13 = y#12 [phi:main::@31/main::@40->main::@32#0] -- register_copy 
  // main::@32
__b32:
  // [198] main::$92 = $20 & m -- vbuz1=vbuc1_band_vbuz2 
  lda #$20
  and.z m
  sta.z main__92
  // [199] if(main::$92!=0) goto main::@33 -- vbuz1_neq_0_then_la1 
  bne __b33
  // main::@41
  // [200] *((char *) 36877) = $82 -- _deref_pbuc1=vbuc2 
  lda #$82
  sta $900d
  // [201] if(peephole#12!=duck#1) goto main::@34 -- vwuz1_neq_vwuz2_then_la1 
  lda.z peephole+1
  cmp.z duck_1+1
  beq !__b34+
  jmp __b34
!__b34:
  lda.z peephole
  cmp.z duck_1
  beq !__b34+
  jmp __b34
!__b34:
  // main::@42
  // [202] main::$96 = $c - div16u8u::return#2 -- vwuz1=vwuc1_minus_vwuz1 
  lda #<$c
  sec
  sbc.z main__96
  sta.z main__96
  lda #>$c
  sbc.z main__96+1
  sta.z main__96+1
  // [203] main::$179 = main::$96 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z main__96
  asl
  sta.z main__179
  lda.z main__96+1
  rol
  sta.z main__179+1
  asl.z main__179
  rol.z main__179+1
  // [204] main::$180 = main::$179 + main::$96 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z main__180
  adc.z main__96
  sta.z main__180
  lda.z main__180+1
  adc.z main__96+1
  sta.z main__180+1
  // [205] main::$97 = main::$180 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z main__97
  rol.z main__97+1
  // [206] score#8 = score#19 + main::$97 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z score
  adc.z main__97
  sta.z score
  lda.z score+1
  adc.z main__97+1
  sta.z score+1
  // [207] call wait
  // [373] phi from main::@42 to wait [phi:main::@42->wait]
  // [373] phi z#53 = z#100 [phi:main::@42->wait#0] -- register_copy 
  // [373] phi wait::n#6 = $a [phi:main::@42->wait#1] -- vbuz1=vbuc1 
  lda #$a
  sta.z wait.n
  jsr wait
  // [208] phi from main::@42 to main::@35 [phi:main::@42->main::@35]
  // [208] phi score#81 = score#8 [phi:main::@42->main::@35#0] -- register_copy 
  // [208] phi time#38 = $a [phi:main::@42->main::@35#1] -- vwuz1=vbuc1 
  lda #<$a
  sta.z time
  lda #>$a
  sta.z time+1
  // main::@35
__b35:
  // [209] *((char *) 36877) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta $900d
  // [210] phi from main::@32 main::@35 to main::@33 [phi:main::@32/main::@35->main::@33]
  // [210] phi score#43 = score#19 [phi:main::@32/main::@35->main::@33#0] -- register_copy 
  // [210] phi time#17 = div16u8u::return#2 [phi:main::@32/main::@35->main::@33#1] -- register_copy 
  // [210] phi z#48 = z#100 [phi:main::@32/main::@35->main::@33#2] -- register_copy 
  // main::@33
__b33:
  // [211] main::$104 = y#13 + 1 -- vwuz1=vwuz2_plus_1 
  clc
  lda.z y
  adc #1
  sta.z main__104
  lda.z y+1
  adc #0
  sta.z main__104+1
  // [212] main::$107 = y#13 + $16 -- vwuz1=vwuz2_plus_vbuc1 
  lda #$16
  clc
  adc.z y
  sta.z main__107
  lda #0
  adc.z y+1
  sta.z main__107+1
  // [213] main::$110 = y#13 + $17 -- vwuz1=vwuz2_plus_vbuc1 
  lda #$17
  clc
  adc.z y
  sta.z main__110
  lda #0
  adc.z y+1
  sta.z main__110+1
  // [214] if(*((char *)y#13)==brick) goto main::@36 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #brick
  ldy #0
  cmp (y),y
  beq __b36
  // main::@111
  // [215] if(*((char *)main::$104)==brick) goto main::@36 -- _deref_pbuz1_eq_vbuc1_then_la1 
  cmp (main__104),y
  beq __b36
  // main::@110
  // [216] if(*((char *)main::$107)!=brick) goto main::@109 -- _deref_pbuz1_neq_vbuc1_then_la1 
  lda (main__107),y
  cmp #brick
  beq !__b109+
  jmp __b109
!__b109:
  // [217] phi from main::@107 main::@108 main::@109 main::@110 main::@111 to main::@36 [phi:main::@107/main::@108/main::@109/main::@110/main::@111->main::@36]
  // [217] phi from main::@33 main::@43 to main::@36 [phi:main::@33/main::@43->main::@36]
  // [217] phi y#35 = peephole#12 [phi:main::@33/main::@43->main::@36#0] -- register_copy 
  // main::@36
__b36:
  // [218] *((char *)y#35) = $fd -- _deref_pbuz1=vbuc1 
  lda #$fd
  ldy #0
  sta (y_1),y
  // [219] main::$125 = y#35 + c -- vwuz1=vwuz2_plus_vwuc1 
  lda.z y_1
  clc
  adc #<c
  sta.z main__125
  lda.z y_1+1
  adc #>c
  sta.z main__125+1
  // [220] *((char *)main::$125) = 1 -- _deref_pbuz1=vbuc1 
  lda #1
  sta (main__125),y
  // [221] main::$127 = y#35 + 1 -- vwuz1=vwuz2_plus_1 
  clc
  lda.z y_1
  adc #1
  sta.z main__127
  lda.z y_1+1
  adc #0
  sta.z main__127+1
  // [222] *((char *)main::$127) = $ed -- _deref_pbuz1=vbuc1 
  lda #$ed
  sta (main__127),y
  // [223] main::$128 = main::$127 + c -- vwuz1=vwuz1_plus_vwuc1 
  lda.z main__128
  clc
  adc #<c
  sta.z main__128
  lda.z main__128+1
  adc #>c
  sta.z main__128+1
  // [224] *((char *)main::$128) = 1 -- _deref_pbuz1=vbuc1 
  lda #1
  sta (main__128),y
  // [225] main::$130 = y#35 + $16 -- vwuz1=vwuz2_plus_vbuc1 
  lda #$16
  clc
  adc.z y_1
  sta.z main__130
  tya
  adc.z y_1+1
  sta.z main__130+1
  // [226] *((char *)main::$130) = $ee -- _deref_pbuz1=vbuc1 
  lda #$ee
  sta (main__130),y
  // [227] main::$131 = main::$130 + c -- vwuz1=vwuz1_plus_vwuc1 
  lda.z main__131
  clc
  adc #<c
  sta.z main__131
  lda.z main__131+1
  adc #>c
  sta.z main__131+1
  // [228] *((char *)main::$131) = 1 -- _deref_pbuz1=vbuc1 
  lda #1
  sta (main__131),y
  // [229] main::$133 = y#35 + $17 -- vwuz1=vwuz2_plus_vbuc1 
  lda #$17
  clc
  adc.z y_1
  sta.z main__133
  tya
  adc.z y_1+1
  sta.z main__133+1
  // [230] *((char *)main::$133) = $f0 -- _deref_pbuz1=vbuc1 
  lda #$f0
  sta (main__133),y
  // [231] main::$134 = main::$133 + c -- vwuz1=vwuz1_plus_vwuc1 
  lda.z main__134
  clc
  adc #<c
  sta.z main__134
  lda.z main__134+1
  adc #>c
  sta.z main__134+1
  // [232] *((char *)main::$134) = 1 -- _deref_pbuz1=vbuc1 
  lda #1
  sta (main__134),y
  // [233] call wait
// Clear peephole if there is not bricks contact
  // [373] phi from main::@36 to wait [phi:main::@36->wait]
  // [373] phi z#53 = z#48 [phi:main::@36->wait#0] -- register_copy 
  // [373] phi wait::n#6 = 5 [phi:main::@36->wait#1] -- vbuz1=vbuc1 
  lda #5
  sta.z wait.n
  jsr wait
  // main::@89
  // [234] *((char *)duck#1) = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (duck_1),y
  // [235] main::$136 = duck#1 + c -- vwuz1=vwuz2_plus_vwuc1 
  lda.z duck_1
  clc
  adc #<c
  sta.z main__136
  lda.z duck_1+1
  adc #>c
  sta.z main__136+1
  // [236] *((char *)main::$136) = 7 -- _deref_pbuz1=vbuc1 
  lda #7
  sta (main__136),y
  // [237] main::$138 = duck#1 + 1 -- vwuz1=vwuz2_plus_1 
  clc
  lda.z duck_1
  adc #1
  sta.z main__138
  lda.z duck_1+1
  adc #0
  sta.z main__138+1
  // [238] *((char *)main::$138) = 1 -- _deref_pbuz1=vbuc1 
  lda #1
  sta (main__138),y
  // [239] main::$139 = main::$138 + c -- vwuz1=vwuz1_plus_vwuc1 
  lda.z main__139
  clc
  adc #<c
  sta.z main__139
  lda.z main__139+1
  adc #>c
  sta.z main__139+1
  // [240] *((char *)main::$139) = 7 -- _deref_pbuz1=vbuc1 
  lda #7
  sta (main__139),y
  // [241] main::$141 = duck#1 + $16 -- vwuz1=vwuz2_plus_vbuc1 
  lda #$16
  clc
  adc.z duck_1
  sta.z main__141
  tya
  adc.z duck_1+1
  sta.z main__141+1
  // [242] *((char *)main::$141) = 2 -- _deref_pbuz1=vbuc1 
  lda #2
  sta (main__141),y
  // [243] main::$142 = main::$141 + c -- vwuz1=vwuz1_plus_vwuc1 
  lda.z main__142
  clc
  adc #<c
  sta.z main__142
  lda.z main__142+1
  adc #>c
  sta.z main__142+1
  // [244] *((char *)main::$142) = 7 -- _deref_pbuz1=vbuc1 
  lda #7
  sta (main__142),y
  // [245] main::$144 = duck#1 + $17 -- vwuz1=vwuz2_plus_vbuc1 
  lda #$17
  clc
  adc.z duck_1
  sta.z main__144
  tya
  adc.z duck_1+1
  sta.z main__144+1
  // [246] *((char *)main::$144) = 3 -- _deref_pbuz1=vbuc1 
  lda #3
  sta (main__144),y
  // [247] main::$145 = main::$144 + c -- vwuz1=vwuz1_plus_vwuc1 
  lda.z main__145
  clc
  adc #<c
  sta.z main__145
  lda.z main__145+1
  adc #>c
  sta.z main__145+1
  // [248] *((char *)main::$145) = 7 -- _deref_pbuz1=vbuc1 
  lda #7
  sta (main__145),y
  // [249] call wait
  // [373] phi from main::@89 to wait [phi:main::@89->wait]
  // [373] phi z#53 = z#25 [phi:main::@89->wait#0] -- register_copy 
  // [373] phi wait::n#6 = 5 [phi:main::@89->wait#1] -- vbuz1=vbuc1 
  lda #5
  sta.z wait.n
  jsr wait
  // main::@90
  // [250] y#130 = y#35 -- vwuz1=vwuz2 
  lda.z y_1
  sta.z y
  lda.z y_1+1
  sta.z y+1
  // [119] phi from main::@90 to main::@26 [phi:main::@90->main::@26]
  // [119] phi n#20 = n#14 [phi:main::@90->main::@26#0] -- register_copy 
  // [119] phi peephole#12 = y#35 [phi:main::@90->main::@26#1] -- register_copy 
  // [119] phi z#100 = z#25 [phi:main::@90->main::@26#2] -- register_copy 
  // [119] phi y#18 = y#130 [phi:main::@90->main::@26#3] -- register_copy 
  // [119] phi rem8u#25 = divr8u::rem#11 [phi:main::@90->main::@26#4] -- register_copy 
  // [119] phi score#19 = score#43 [phi:main::@90->main::@26#5] -- register_copy 
  // [119] phi time#11 = time#17 [phi:main::@90->main::@26#6] -- register_copy 
  jmp __b26
  // main::@109
__b109:
  // [251] if(*((char *)main::$110)==brick) goto main::@36 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #brick
  ldy #0
  cmp (main__110),y
  bne !__b36+
  jmp __b36
!__b36:
  // main::@108
  // [252] if(y#13>$1e16) goto main::@107 -- vwuz1_gt_vwuc1_then_la1 
  lda #>$1e16
  cmp.z y+1
  bcc __b107
  bne !+
  lda #<$1e16
  cmp.z y
  bcc __b107
!:
  jmp __b36
  // main::@107
__b107:
  // [253] if(y#13>=$1fe3) goto main::@36 -- vwuz1_ge_vwuc1_then_la1 
  lda.z y+1
  cmp #>$1fe3
  bcc !+
  beq !__b36+
  jmp __b36
!__b36:
  lda.z y
  cmp #<$1fe3
  bcc !__b36+
  jmp __b36
!__b36:
!:
  // main::@43
  // [254] main::$119 = peephole#12 + c -- vwuz1=vwuz2_plus_vwuc1 
  lda.z peephole
  clc
  adc #<c
  sta.z main__119
  lda.z peephole+1
  adc #>c
  sta.z main__119+1
  // [255] *((char *)main::$119) = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (main__119),y
  // [256] main::$120 = main::$119 + 1 -- vwuz1=vwuz2_plus_1 
  clc
  lda.z main__119
  adc #1
  sta.z main__120
  lda.z main__119+1
  adc #0
  sta.z main__120+1
  // [257] *((char *)main::$120) = 0 -- _deref_pbuz1=vbuc1 
  tya
  sta (main__120),y
  // [258] main::$122 = main::$119 + $16 -- vwuz1=vwuz2_plus_vbuc1 
  lda #$16
  clc
  adc.z main__119
  sta.z main__122
  tya
  adc.z main__119+1
  sta.z main__122+1
  // [259] *((char *)main::$122) = 0 -- _deref_pbuz1=vbuc1 
  tya
  sta (main__122),y
  // [260] main::$124 = main::$119 + $17 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$17
  clc
  adc.z main__124
  sta.z main__124
  bcc !+
  inc.z main__124+1
!:
  // [261] *((char *)main::$124) = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (main__124),y
  // [262] y#141 = y#13 -- vwuz1=vwuz2 
  lda.z y
  sta.z y_1
  lda.z y+1
  sta.z y_1+1
  jmp __b36
  // main::@34
__b34:
  // [263] score#6 = score#19 - $a -- vwuz1=vwuz1_minus_vbuc1 
  sec
  lda.z score
  sbc #$a
  sta.z score
  lda.z score+1
  sbc #0
  sta.z score+1
  // [264] call write_score
  // [343] phi from main::@34 to write_score [phi:main::@34->write_score]
  // [343] phi score#13 = score#6 [phi:main::@34->write_score#0] -- register_copy 
  jsr write_score
  // [265] phi from main::@34 to main::@88 [phi:main::@34->main::@88]
  // main::@88
  // [266] call wait
  // [373] phi from main::@88 to wait [phi:main::@88->wait]
  // [373] phi z#53 = z#100 [phi:main::@88->wait#0] -- register_copy 
  // [373] phi wait::n#6 = $a [phi:main::@88->wait#1] -- vbuz1=vbuc1 
  lda #$a
  sta.z wait.n
  jsr wait
  // [208] phi from main::@88 to main::@35 [phi:main::@88->main::@35]
  // [208] phi score#81 = score#38 [phi:main::@88->main::@35#0] -- register_copy 
  // [208] phi time#38 = div16u8u::return#2 [phi:main::@88->main::@35#1] -- register_copy 
  jmp __b35
  // main::@23
__b23:
  // [267] main::$57 = $30 + tu#13 -- vwuz1=vbuc1_plus_vwuz2 
  lda #$30
  clc
  adc.z tu
  sta.z main__57
  lda #0
  adc.z tu+1
  sta.z main__57+1
  // [268] chrout::petscii = main::$57 -- vbuz1=vwuz2 
  lda.z main__57
  sta.z chrout.petscii
  // [269] call chrout
  jsr chrout
  jmp __b11
  // main::@21
__b21:
  // [270] chrout::petscii = ducknumber[j#16] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z j_2
  lda ducknumber,y
  sta.z chrout.petscii
  // [271] call chrout
  jsr chrout
  // main::@78
  // [272] j#5 = ++ j#16 -- vbuz1=_inc_vbuz1 
  inc.z j_2
  // [88] phi from main::@78 to main::@20 [phi:main::@78->main::@20]
  // [88] phi j#16 = j#5 [phi:main::@78->main::@20#0] -- register_copy 
  jmp __b20
  // main::@18
__b18:
  // [273] chrout::petscii = chrono[j#13] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z j_1
  lda chrono,y
  sta.z chrout.petscii
  // [274] call chrout
  jsr chrout
  // main::@74
  // [275] j#3 = ++ j#13 -- vbuz1=_inc_vbuz1 
  inc.z j_1
  // [79] phi from main::@74 to main::@17 [phi:main::@74->main::@17]
  // [79] phi j#13 = j#3 [phi:main::@74->main::@17#0] -- register_copy 
  jmp __b17
  // [276] phi from main::@71 to main::@14 [phi:main::@71->main::@14]
__b24:
  // [276] phi j#11 = 1 [phi:main::@71->main::@14#0] -- vbuz1=vbuc1 
  lda #1
  sta.z j
  // main::@14
__b14:
  // [277] if(j#11<=m) goto main::@15 -- vbuz1_le_vbuz2_then_la1 
  lda.z m
  cmp.z j
  bcs __b15
  // main::@16
  // [278] chrout::petscii = brick -- vbuz1=vbuc1 
  lda #brick
  sta.z chrout.petscii
  // [279] call chrout
  jsr chrout
  // main::@73
  // [280] main::$35 = z#28 + m -- vwuz1=vwuz2_plus_vbuz3 
  lda.z m
  clc
  adc.z z_1
  sta.z main__35
  lda #0
  adc.z z_1+1
  sta.z main__35+1
  // [281] z#9 = main::$35 + 1 -- vwuz1=vwuz2_plus_1 
  clc
  lda.z main__35
  adc #1
  sta.z z_1
  lda.z main__35+1
  adc #0
  sta.z z_1+1
  // [282] if(z#9<$1fa) goto main::@13 -- vwuz1_lt_vwuc1_then_la1 
  cmp #>$1fa
  bcs !__b13+
  jmp __b13
!__b13:
  bne !+
  lda.z z_1
  cmp #<$1fa
  bcs !__b13+
  jmp __b13
!__b13:
!:
  jmp __b12
  // main::@15
__b15:
  // [283] chrout::petscii = right -- vbuz1=vbuc1 
  lda #right
  sta.z chrout.petscii
  // [284] call chrout
  jsr chrout
  // main::@72
  // [285] j#2 = ++ j#11 -- vbuz1=_inc_vbuz1 
  inc.z j
  // [276] phi from main::@72 to main::@14 [phi:main::@72->main::@14]
  // [276] phi j#11 = j#2 [phi:main::@72->main::@14#0] -- register_copy 
  jmp __b14
  // main::@7
__b7:
  // [286] chrout::petscii = brick -- vbuz1=vbuc1 
  lda #brick
  sta.z chrout.petscii
  // [287] call chrout
  jsr chrout
  // [288] phi from main::@7 to main::@9 [phi:main::@7->main::@9]
  // [288] phi n#101 = 2 [phi:main::@7->main::@9#0] -- vbuz1=vbuc1 
  lda #2
  sta.z n
  // main::@9
__b9:
  // [289] if(n#101<$16) goto main::@10 -- vbuz1_lt_vbuc1_then_la1 
  lda.z n
  cmp #$16
  bcc __b10
  // main::@11
  // [290] chrout::petscii = brick -- vbuz1=vbuc1 
  lda #brick
  sta.z chrout.petscii
  // [291] call chrout
  jsr chrout
  // main::@64
  // [292] k#1 = ++ k#101 -- vbuz1=_inc_vbuz1 
  inc.z k
  // [47] phi from main::@64 to main::@6 [phi:main::@64->main::@6]
  // [47] phi n#89 = n#101 [phi:main::@64->main::@6#0] -- register_copy 
  // [47] phi k#101 = k#1 [phi:main::@64->main::@6#1] -- register_copy 
  jmp __b6
  // main::@10
__b10:
  // [293] chrout::petscii = right -- vbuz1=vbuc1 
  lda #right
  sta.z chrout.petscii
  // [294] call chrout
  jsr chrout
  // main::@63
  // [295] n#1 = ++ n#101 -- vbuz1=_inc_vbuz1 
  inc.z n
  // [288] phi from main::@63 to main::@9 [phi:main::@63->main::@9]
  // [288] phi n#101 = n#1 [phi:main::@63->main::@9#0] -- register_copy 
  jmp __b9
  // main::@2
__b2:
  // [296] main::$3 = $1c00 + m -- vwuz1=vwuc1_plus_vbuz2 
  lda.z m
  clc
  adc #<$1c00
  sta.z main__3
  lda #>$1c00
  adc #0
  sta.z main__3+1
  // [297] *((char *)main::$3) = duck_udg[m] -- _deref_pbuz1=pbuc1_derefidx_vbuz2 
  ldy.z m
  lda duck_udg,y
  ldy #0
  sta (main__3),y
  // [298] m = ++ m -- vbuz1=_inc_vbuz1 
  inc.z m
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
  // [1] l = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z l
  // [2] m = 0 -- vbuz1=vbuc1 
  sta.z m
  // [3] call conio_c64_init
  jsr conio_c64_init
  // [4] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [5] call main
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
  // Values of decimal digits
  RADIX_DECIMAL_VALUES: .word $2710, $3e8, $64, $a
.segment Data
  // [0..65536]    16-bit
  points: .byte 0, 0, 0, 0
.segment Data
  buffer: .byte 0, 0, 0, 0
.segment Data
  // for unexpanded. 37888-4096 color for expanded
  ducknumber: .byte $44, $55, $43, $4b, $3a
.segment Data
  // DUCK:
  chrono: .byte $54, $4d, $3a, $39
.segment Data
  // TM:9
  duck_udg: .byte $e, $1b, $3f, $1f, $f, 7, $f, $1f, 0, 0, 0, 0, 0, $c0, $70, $bc, $1f, $1d, $1e, $f, 3, 1, 1, 3, $ce, $1e, $7c, $f8, $e0, $40, $40, $e0, 0, 0, 0, 0, 0, 0, 0, 0
.segment Data
  // POKE CODES = 0,1,2,3,4; CHROUT CODES = 64, 65, 66, 67, 68 (with previous reverse_off "chrout(146)")
  intro: .text @"\n\n\nDIFFICULTY\n----------\n\n\n"
  .byte 0
.segment Data
  levels: .text @"1.EASIEST\n\n3.EASY\n\n5.MEDIUM\n\n7.HARD\n\n9.EXPERT\n\n\n\n\n"
  .byte 0
.segment Data
  foot: .text @"PRESS: 1,3,5,7 or 9\n\n"
  .byte 0
.segment Data
  game_over: .text @"\n\n\n\nGAME OVER"
  .byte 0
.segment Data
  play_again: .text @"\n\n\nPlay Again (Y/N)?"
  .byte 0
.segment Data
  your_score: .text @"\n\n\nYour Score: "
  .byte 0
.segment Data
  high_score: .text @"\n\nHi-Score: "
  .byte 0

