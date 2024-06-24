  // Commodore 64 PRG executable file
.file [name="weeip-bbslist.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test initialization of array of struct with char* elements
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_BBS = 6
  .label OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS = 1
  .label OFFSET_STRUCT_MOS6569_VICII_MEMORY = $18
  .label OFFSET_STRUCT_BBS_HOST_NAME = 2
  .label OFFSET_STRUCT_BBS_PORT_NUMBER = 4
  .label STACK_BASE = $103
  .label SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER = $c
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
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
// void * memcpy(__zp(6) void *destination, __zp(2) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label src_end = $10
  .label dst = $12
  .label src = $14
  .label destination = $12
  .label source = $14
    // [132] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [133] memcpy::src#4 = (char *)memcpy::source#2
  // [134] memcpy::dst#4 = (char *)memcpy::destination#2
  // [135] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [135] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [135] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [136] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [137] return 
  rts
  // memcpy::@2
__b2:
  // [138] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [139] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [140] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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
  // [142] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [143] memset::dst#4 = (char *)memset::str#3
  // [144] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [144] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [145] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [146] return 
  rts
  // memset::@3
__b3:
  // [147] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [148] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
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
// void utoa(__zp(4) unsigned int value, __zp($12) char *buffer, char radix)
utoa: {

    // constants
  .const max_digits = 5

    // variables

  .label digit_value = $16
  .label buffer = $18
  .label value = $1a
  .label digit = $1c
    // [103] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
  // [103] phi utoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:utoa->utoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [103] phi utoa::started#2 = 0 [phi:utoa->utoa::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [103] phi utoa::value#2 = utoa::value#1 [phi:utoa->utoa::@1#2] -- register_copy 
  // [103] phi utoa::digit#2 = 0 [phi:utoa->utoa::@1#3] -- vbuz1=vbuc1 
  txa
  sta.z digit
  // utoa::@1
__b1:
  // [104] if(utoa::digit#2<utoa::max_digits#1-1) goto utoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #max_digits-1
  bcc __b2
  // utoa::@3
  // [105] utoa::$11 = (char)utoa::value#2 -- vbuxx=_byte_vwuz1 
  ldx.z value
  // [106] *utoa::buffer#11 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [107] utoa::buffer#3 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [108] *utoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // utoa::@return
  // [109] return 
  rts
  // utoa::@2
__b2:
  // [110] utoa::$10 = utoa::digit#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z digit
  asl
  // [111] utoa::digit_value#0 = RADIX_DECIMAL_VALUES[utoa::$10] -- vwuz1=pwuc1_derefidx_vbuaa 
  tay
  lda RADIX_DECIMAL_VALUES,y
  sta.z digit_value
  lda RADIX_DECIMAL_VALUES+1,y
  sta.z digit_value+1
  // [112] if(0!=utoa::started#2) goto utoa::@5 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b5
  // utoa::@7
  // [113] if(utoa::value#2>=utoa::digit_value#0) goto utoa::@5 -- vwuz1_ge_vwuz2_then_la1 
  cmp.z value+1
  bne !+
  lda.z digit_value
  cmp.z value
  beq __b5
!:
  bcc __b5
  // [114] phi from utoa::@7 to utoa::@4 [phi:utoa::@7->utoa::@4]
  // [114] phi utoa::buffer#14 = utoa::buffer#11 [phi:utoa::@7->utoa::@4#0] -- register_copy 
  // [114] phi utoa::started#4 = utoa::started#2 [phi:utoa::@7->utoa::@4#1] -- register_copy 
  // [114] phi utoa::value#6 = utoa::value#2 [phi:utoa::@7->utoa::@4#2] -- register_copy 
  // utoa::@4
__b4:
  // [115] utoa::digit#1 = ++ utoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [103] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
  // [103] phi utoa::buffer#11 = utoa::buffer#14 [phi:utoa::@4->utoa::@1#0] -- register_copy 
  // [103] phi utoa::started#2 = utoa::started#4 [phi:utoa::@4->utoa::@1#1] -- register_copy 
  // [103] phi utoa::value#2 = utoa::value#6 [phi:utoa::@4->utoa::@1#2] -- register_copy 
  // [103] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@4->utoa::@1#3] -- register_copy 
  jmp __b1
  // utoa::@5
__b5:
  // [116] utoa_append::buffer#0 = utoa::buffer#11
  // [117] utoa_append::value#0 = utoa::value#2
  // [118] utoa_append::sub#0 = utoa::digit_value#0
  // [119] call utoa_append
  // [149] phi from utoa::@5 to utoa_append [phi:utoa::@5->utoa_append]
  jsr utoa_append
  // [120] utoa_append::return#0 = utoa_append::value#2
  // utoa::@6
  // [121] utoa::value#0 = utoa_append::return#0
  // [122] utoa::buffer#4 = ++ utoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [114] phi from utoa::@6 to utoa::@4 [phi:utoa::@6->utoa::@4]
  // [114] phi utoa::buffer#14 = utoa::buffer#4 [phi:utoa::@6->utoa::@4#0] -- register_copy 
  // [114] phi utoa::started#4 = 1 [phi:utoa::@6->utoa::@4#1] -- vbuxx=vbuc1 
  ldx #1
  // [114] phi utoa::value#6 = utoa::value#0 [phi:utoa::@6->utoa::@4#2] -- register_copy 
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
// __zp(4) unsigned int utoa_append(__zp($12) char *buffer, __zp(4) unsigned int value, __zp(8) unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label sub = $16
  .label buffer = $18
  .label value = $1a
  .label return = $1a
    // [150] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [150] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [150] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [151] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwuz1_ge_vwuz2_then_la1 
  lda.z sub+1
  cmp.z value+1
  bne !+
  lda.z sub
  cmp.z value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [152] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [153] return 
  rts
  // utoa_append::@2
__b2:
  // [154] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [155] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z value
  sec
  sbc.z sub
  sta.z value
  lda.z value+1
  sbc.z sub+1
  sta.z value+1
  // [150] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [150] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [150] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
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
    // [46] if(gotoxy::y#3<$19+1) goto gotoxy::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19+1
  bcc __b2
  // [48] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [48] phi gotoxy::y#4 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [47] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [48] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [48] phi gotoxy::y#4 = gotoxy::y#3 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
  // gotoxy::@2
__b2:
  // [49] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [50] conio_cursor_y = gotoxy::y#4 -- vbuz1=vbuxx 
  stx.z conio_cursor_y
  // [51] gotoxy::$7 = (unsigned int)gotoxy::y#4 -- vwuz1=_word_vbuxx 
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
  // [20] conio_line_color[conio_cursor_x] = conio_textcolor#15 -- pbuz1_derefidx_vbuz2=vbuz3 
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

    // [86] if(conio_cursor_y!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [87] if(0!=conio_scroll_enable#11) goto cscroll::@3 -- 0_neq_vbuz1_then_la1 
  lda.z conio_scroll_enable
  bne __b3
  // [88] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [89] call gotoxy
  // [45] phi from cscroll::@2 to gotoxy [phi:cscroll::@2->gotoxy]
  // [45] phi gotoxy::y#3 = 0 [phi:cscroll::@2->gotoxy#0] -- vbuxx=vbuc1 
  ldx #0
  jsr gotoxy
  // cscroll::@return
__breturn:
  // [90] return 
  rts
  // [91] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [92] call memcpy
  // [131] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [131] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [131] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [93] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [94] call memcpy
  // [131] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [131] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [131] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [95] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [96] call memset
  // [141] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [141] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [141] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [97] memset::c#1 = conio_textcolor#15 -- vbuxx=vbuz1 
  ldx.z conio_textcolor
  // [98] call memset
  // [141] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [141] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [141] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [99] conio_line_text = conio_line_text - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [100] conio_line_color = conio_line_color - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [101] conio_cursor_y = -- conio_cursor_y -- vbuz1=_dec_vbuz1 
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
  // [45] phi gotoxy::y#3 = gotoxy::y#2 [phi:conio_c64_init::@1->gotoxy#0] -- register_copy 
  jsr gotoxy
  // conio_c64_init::@return
  // [15] return 
  rts
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(__zp($12) void (*putc)(char), __zp(4) const char *s)
printf_str: {

    // constants

    // variables

  .label putc = $18
  .label s = $1a
    // [71] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [71] phi printf_str::s#6 = printf_str::s#7 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [72] printf_str::c#1 = *printf_str::s#6 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [73] printf_str::s#0 = ++ printf_str::s#6 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [74] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [75] return 
  rts
  // printf_str::@2
__b2:
  // [76] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [77] callexecute *printf_str::putc#7  -- call__deref_pprz1 
  jsr icall1
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
icall1:
  jmp (putc)
}

    // code segment
.segment Code
  // printf_uint
// Print an unsigned int using a specific format
// void printf_uint(void (*putc)(char), __zp(4) unsigned int uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_uint: {

    // constants
  .label putc = cputc

    // variables

  .label uvalue = $1a
    // printf_uint::@1
  // [80] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // void printf_uint(void (*putc)(char), unsigned int uvalue, struct printf_format_number format) {
  // Handle any sign
  lda #0
  sta printf_buffer
  // [81] utoa::value#1 = printf_uint::uvalue#0
  // [82] call utoa
// Format number into buffer
  // [102] phi from printf_uint::@1 to utoa [phi:printf_uint::@1->utoa]
  jsr utoa
  // printf_uint::@2
  // [83] printf_number_buffer::buffer_sign#0 = *((char *)&printf_buffer) -- vbuaa=_deref_pbuc1 
  lda printf_buffer
  // [84] call printf_number_buffer
// Print using format
  // [123] phi from printf_uint::@2 to printf_number_buffer [phi:printf_uint::@2->printf_number_buffer]
  jsr printf_number_buffer
  // printf_uint::@return
  // [85] return 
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

    // variables

    // printf_number_buffer::@1
  // [124] if(0==printf_number_buffer::buffer_sign#0) goto printf_number_buffer::@2 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b2
  // printf_number_buffer::@3
  // [125] stackpush(char) = printf_number_buffer::buffer_sign#0 -- _stackpushbyte_=vbuaa 
  pha
  // [126] callexecute cputc  -- call_vprc1 
  jsr cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [128] phi from printf_number_buffer::@1 printf_number_buffer::@3 to printf_number_buffer::@2 [phi:printf_number_buffer::@1/printf_number_buffer::@3->printf_number_buffer::@2]
  // printf_number_buffer::@2
__b2:
  // [129] call printf_str
  // [70] phi from printf_number_buffer::@2 to printf_str [phi:printf_number_buffer::@2->printf_str]
  // [70] phi printf_str::putc#7 = printf_uint::putc#0 [phi:printf_number_buffer::@2->printf_str#0] -- pprz1=pprc1 
  lda #<printf_uint.putc
  sta.z printf_str.putc
  lda #>printf_uint.putc
  sta.z printf_str.putc+1
  // [70] phi printf_str::s#7 = printf_number_buffer::buffer_digits#0 [phi:printf_number_buffer::@2->printf_str#1] -- pbuz1=pbuc1 
  lda #<buffer_digits
  sta.z printf_str.s
  lda #>buffer_digits
  sta.z printf_str.s+1
  jsr printf_str
  // printf_number_buffer::@return
  // [130] return 
  rts
}

    // code segment
.segment Code
  // printf_string
// Print a string value using a specific format
// Handles justification and min length 
// void printf_string(void (*putc)(char), __zp(4) char *str, char format_min_length, char format_justify_left)
printf_string: {

    // constants

    // variables

  .label str = $1a
    // printf_string::@1
  // [67] printf_str::s#2 = printf_string::str#2
  // [68] call printf_str
  // [70] phi from printf_string::@1 to printf_str [phi:printf_string::@1->printf_str]
  // [70] phi printf_str::putc#7 = &cputc [phi:printf_string::@1->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [70] phi printf_str::s#7 = printf_str::s#2 [phi:printf_string::@1->printf_str#1] -- register_copy 
  jsr printf_str
  // printf_string::@return
  // [69] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label bbs = $1d
    // [28] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_MEMORY) = $17 -- _deref_pbuc1=vbuc2 
  lda #$17
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_MEMORY
  // [29] phi from main to main::@1 [phi:main->main::@1]
  // [29] phi main::bbs#2 = bbs_list [phi:main->main::@1#0] -- pssz1=pssc1 
  lda #<bbs_list
  sta.z bbs
  lda #>bbs_list
  sta.z bbs+1
  // main::@1
__b1:
  // [30] if((char *)0!=*((char **)main::bbs#2)) goto main::@2 -- pbuc1_neq__deref_qbuz1_then_la1 
  ldy #0
  tya
  cmp (bbs),y
  bne __b2
  iny
  cmp (bbs),y
  bne __b2
  // main::@return
  // [31] return 
  rts
  // main::@2
__b2:
  // [32] printf_string::str#0 = *((char **)main::bbs#2) -- pbuz1=_deref_qbuz2 
  ldy #0
  lda (bbs),y
  sta.z printf_string.str
  iny
  lda (bbs),y
  sta.z printf_string.str+1
  // [33] call printf_string
  // [66] phi from main::@2 to printf_string [phi:main::@2->printf_string]
  // [66] phi printf_string::str#2 = printf_string::str#0 [phi:main::@2->printf_string#0] -- register_copy 
  jsr printf_string
  // [34] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [35] call printf_str
  // [70] phi from main::@3 to printf_str [phi:main::@3->printf_str]
  // [70] phi printf_str::putc#7 = &cputc [phi:main::@3->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [70] phi printf_str::s#7 = main::s [phi:main::@3->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // main::@4
  // [36] printf_string::str#1 = ((char **)main::bbs#2)[OFFSET_STRUCT_BBS_HOST_NAME] -- pbuz1=qbuz2_derefidx_vbuc1 
  ldy #OFFSET_STRUCT_BBS_HOST_NAME
  lda (bbs),y
  sta.z printf_string.str
  iny
  lda (bbs),y
  sta.z printf_string.str+1
  // [37] call printf_string
  // [66] phi from main::@4 to printf_string [phi:main::@4->printf_string]
  // [66] phi printf_string::str#2 = printf_string::str#1 [phi:main::@4->printf_string#0] -- register_copy 
  jsr printf_string
  // [38] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [39] call printf_str
  // [70] phi from main::@5 to printf_str [phi:main::@5->printf_str]
  // [70] phi printf_str::putc#7 = &cputc [phi:main::@5->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [70] phi printf_str::s#7 = main::s [phi:main::@5->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // main::@6
  // [40] printf_uint::uvalue#0 = ((unsigned int *)main::bbs#2)[OFFSET_STRUCT_BBS_PORT_NUMBER] -- vwuz1=pwuz2_derefidx_vbuc1 
  ldy #OFFSET_STRUCT_BBS_PORT_NUMBER
  lda (bbs),y
  sta.z printf_uint.uvalue
  iny
  lda (bbs),y
  sta.z printf_uint.uvalue+1
  // [41] call printf_uint
  // [79] phi from main::@6 to printf_uint [phi:main::@6->printf_uint]
  jsr printf_uint
  // [42] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [43] call printf_str
  // [70] phi from main::@7 to printf_str [phi:main::@7->printf_str]
  // [70] phi printf_str::putc#7 = &cputc [phi:main::@7->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [70] phi printf_str::s#7 = main::s2 [phi:main::@7->printf_str#1] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // main::@8
  // [44] main::bbs#1 = main::bbs#2 + SIZEOF_STRUCT_BBS -- pssz1=pssz1_plus_vbuc1 
  lda #SIZEOF_STRUCT_BBS
  clc
  adc.z bbs
  sta.z bbs
  bcc !+
  inc.z bbs+1
!:
  // [29] phi from main::@8 to main::@1 [phi:main::@8->main::@1]
  // [29] phi main::bbs#2 = main::bbs#1 [phi:main::@8->main::@1#0] -- register_copy 
  jmp __b1
.segment Data
  s: .text " "
  .byte 0
.segment Data
  s2: .text @"\n"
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
  RADIX_DECIMAL_VALUES: .word $2710, $3e8, $64, $a
.segment Data
  bbs_list: .word bbs_name, bbs_host_name, $fa80, bbs_name1, bbs_host_name1, $fa80, bbs_name2, bbs_host_name2, $fa80, bbs_name3, bbs_host_name3, $17, bbs_name4, bbs_host_name4, $fa80, bbs_name5, bbs_host_name5, $1900, bbs_name6, bbs_host_name6, $17, bbs_name7, bbs_host_name7, $1900, bbs_name8, bbs_host_name8, $1900, bbs_name9, bbs_host_name9, $1900, bbs_name10, bbs_host_name10, $17, bbs_name11, bbs_host_name11, $1900, bbs_name12, bbs_host_name12, $8fc, bbs_name13, bbs_host_name13, $1900, bbs_name14, bbs_host_name14, $1900, bbs_name15, bbs_host_name15, $1966, bbs_name16, bbs_host_name8, $1904, bbs_name17, bbs_host_name1, $fa80, bbs_name18, bbs_host_name18, $1900, bbs_name19, bbs_host_name19, $1900, bbs_name20, bbs_host_name20, $1966, bbs_name21, bbs_host_name21, $1900, bbs_name22, bbs_host_name22, $1900, bbs_name23, bbs_host_name23, $fa80, bbs_name24, bbs_host_name24, $605, bbs_name25, bbs_host_name25, $fa80, 0, 0, 0
.segment Data
  bbs_name: .text "Boar's Head"
  .byte 0
.segment Data
  bbs_host_name: .text "byob.hopto.org"
  .byte 0
.segment Data
  bbs_name1: .text "RapidFire"
  .byte 0
.segment Data
  bbs_host_name1: .text "rapidfire.hopto.org"
  .byte 0
.segment Data
  bbs_name2: .text "Antidote by Triad"
  .byte 0
.segment Data
  bbs_host_name2: .text "antidote.hopto.org"
  .byte 0
.segment Data
  bbs_name3: .text "Wizards's Realm"
  .byte 0
.segment Data
  bbs_host_name3: .text "wizardsrealm.c64bbs.org"
  .byte 0
.segment Data
  bbs_name4: .text "The Hidden"
  .byte 0
.segment Data
  bbs_host_name4: .text "the-hidden.hopto.org"
  .byte 0
.segment Data
  bbs_name5: .text "Eaglewing BBS"
  .byte 0
.segment Data
  bbs_host_name5: .text "eagelbird.ddns.net"
  .byte 0
.segment Data
  bbs_name6: .text "Scorps Portal"
  .byte 0
.segment Data
  bbs_host_name6: .text "scorp.us.to"
  .byte 0
.segment Data
  bbs_name7: .text "My C=ult BBS"
  .byte 0
.segment Data
  bbs_host_name7: .text "maraud.dynalias.com"
  .byte 0
.segment Data
  bbs_name8: .text "Commodore Image"
  .byte 0
.segment Data
  bbs_host_name8: .text "cib.dyndns.org"
  .byte 0
.segment Data
  bbs_name9: .text "64 Vintag Remic"
  .byte 0
.segment Data
  bbs_host_name9: .text "64vintageremixbbs.dyndns.org"
  .byte 0
.segment Data
  bbs_name10: .text "Jamming Signal"
  .byte 0
.segment Data
  bbs_host_name10: .text "bbs.jammingsignal.com"
  .byte 0
.segment Data
  bbs_name11: .text "Centronian BBS"
  .byte 0
.segment Data
  bbs_host_name11: .text "centronian.servebeer.com"
  .byte 0
.segment Data
  bbs_name12: .text "Anrchy Undergrnd"
  .byte 0
.segment Data
  bbs_host_name12: .text "aubbs.dyndns.org"
  .byte 0
.segment Data
  bbs_name13: .text "The Oasis BBS"
  .byte 0
.segment Data
  bbs_host_name13: .text "oasisbbs.hopto.org"
  .byte 0
.segment Data
  bbs_name14: .text "The Disk Box"
  .byte 0
.segment Data
  bbs_host_name14: .text "bbs.thediskbox.com"
  .byte 0
.segment Data
  bbs_name15: .text "Cottonwood"
  .byte 0
.segment Data
  bbs_host_name15: .text "cottonwoodbbs.dyndns.org"
  .byte 0
.segment Data
  bbs_name16: .text "Wrong Number ]["
  .byte 0
.segment Data
  bbs_name17: .text "RabidFire"
  .byte 0
.segment Data
  bbs_name18: .text "Mad World"
  .byte 0
.segment Data
  bbs_host_name18: .text "madworld.bounceme.net"
  .byte 0
.segment Data
  bbs_name19: .text "Citadel 64"
  .byte 0
.segment Data
  bbs_host_name19: .text "bbs.thejlab.com"
  .byte 0
.segment Data
  bbs_name20: .text "Hotwire BBS"
  .byte 0
.segment Data
  bbs_host_name20: .text "hotwirebbs.zapto.org"
  .byte 0
.segment Data
  bbs_name21: .text "Endless Chaos"
  .byte 0
.segment Data
  bbs_host_name21: .text "endlesschaos.dyndns.org"
  .byte 0
.segment Data
  bbs_name22: .text "Borderline"
  .byte 0
.segment Data
  bbs_host_name22: .text "borderlinebbs.dyndns.org"
  .byte 0
.segment Data
  bbs_name23: .text "RAVELOUTION"
  .byte 0
.segment Data
  bbs_host_name23: .text "raveolution.hopto.org"
  .byte 0
.segment Data
  bbs_name24: .text "The Edge BBS"
  .byte 0
.segment Data
  bbs_host_name24: .text "theedgebbs.dyndns.org"
  .byte 0
.segment Data
  bbs_name25: .text "PGS Test"
  .byte 0
.segment Data
  bbs_host_name25: .text "F96NG92-L.fritz.box"
  .byte 0
.segment Data
  // Buffer used for stringified number being printed
  printf_buffer: .fill SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER, 0

