  // Commodore 64 PRG executable file
.file [name="stars-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Stars struct of array
/// @file
/// Functions for performing input and output.
  // Global constants and variables

    // constants
  .label LIGHT_BLUE = $e
  .label OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS = 1
  .label OFFSET_STRUCT_STAR_T_STAR_Y = 5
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
    // [139] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [140] memcpy::src#4 = (char *)memcpy::source#2
  // [141] memcpy::dst#4 = (char *)memcpy::destination#2
  // [142] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [142] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [142] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [143] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [144] return 
  rts
  // memcpy::@2
__b2:
  // [145] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [146] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [147] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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
  // [149] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [150] memset::dst#4 = (char *)memset::str#3
  // [151] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [151] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [152] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [153] return 
  rts
  // memset::@3
__b3:
  // [154] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [155] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // uctoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void uctoa(__register(X) char value, __zp($11) char *buffer, char radix)
uctoa: {

    // constants

    // variables

  .label digit_value = $16
  .label started = $1b
  .label buffer = $17
  .label digit = $1c
    // [112] phi from uctoa to uctoa::@1 [phi:uctoa->uctoa::@1]
  // [112] phi uctoa::buffer#11 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:uctoa->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [112] phi uctoa::started#2 = 0 [phi:uctoa->uctoa::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z started
  // [112] phi uctoa::value#2 = uctoa::value#1 [phi:uctoa->uctoa::@1#2] -- register_copy 
  // [112] phi uctoa::digit#2 = 0 [phi:uctoa->uctoa::@1#3] -- vbuz1=vbuc1 
  sta.z digit
  // uctoa::@1
__b1:
  // [113] if(uctoa::digit#2<3-1) goto uctoa::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z digit
  cmp #3-1
  bcc __b2
  // uctoa::@3
  // [114] *uctoa::buffer#11 = DIGITS[uctoa::value#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [115] uctoa::buffer#3 = ++ uctoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [116] *uctoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  // uctoa::@return
  // [117] return 
  rts
  // uctoa::@2
__b2:
  // [118] uctoa::digit_value#0 = RADIX_DECIMAL_VALUES_CHAR[uctoa::digit#2] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z digit
  lda RADIX_DECIMAL_VALUES_CHAR,y
  sta.z digit_value
  // [119] if(0!=uctoa::started#2) goto uctoa::@5 -- 0_neq_vbuz1_then_la1 
  lda.z started
  bne __b5
  // uctoa::@7
  // [120] if(uctoa::value#2>=uctoa::digit_value#0) goto uctoa::@5 -- vbuxx_ge_vbuz1_then_la1 
  cpx.z digit_value
  bcs __b5
  // [121] phi from uctoa::@7 to uctoa::@4 [phi:uctoa::@7->uctoa::@4]
  // [121] phi uctoa::buffer#14 = uctoa::buffer#11 [phi:uctoa::@7->uctoa::@4#0] -- register_copy 
  // [121] phi uctoa::started#4 = uctoa::started#2 [phi:uctoa::@7->uctoa::@4#1] -- register_copy 
  // [121] phi uctoa::value#6 = uctoa::value#2 [phi:uctoa::@7->uctoa::@4#2] -- register_copy 
  // uctoa::@4
__b4:
  // [122] uctoa::digit#1 = ++ uctoa::digit#2 -- vbuz1=_inc_vbuz1 
  inc.z digit
  // [112] phi from uctoa::@4 to uctoa::@1 [phi:uctoa::@4->uctoa::@1]
  // [112] phi uctoa::buffer#11 = uctoa::buffer#14 [phi:uctoa::@4->uctoa::@1#0] -- register_copy 
  // [112] phi uctoa::started#2 = uctoa::started#4 [phi:uctoa::@4->uctoa::@1#1] -- register_copy 
  // [112] phi uctoa::value#2 = uctoa::value#6 [phi:uctoa::@4->uctoa::@1#2] -- register_copy 
  // [112] phi uctoa::digit#2 = uctoa::digit#1 [phi:uctoa::@4->uctoa::@1#3] -- register_copy 
  jmp __b1
  // uctoa::@5
__b5:
  // [123] uctoa_append::buffer#0 = uctoa::buffer#11
  // [124] uctoa_append::value#0 = uctoa::value#2
  // [125] uctoa_append::sub#0 = uctoa::digit_value#0
  // [126] call uctoa_append
  // [156] phi from uctoa::@5 to uctoa_append [phi:uctoa::@5->uctoa_append]
  jsr uctoa_append
  // [127] uctoa_append::return#0 = uctoa_append::value#2
  // uctoa::@6
  // [128] uctoa::value#0 = uctoa_append::return#0
  // [129] uctoa::buffer#4 = ++ uctoa::buffer#11 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [121] phi from uctoa::@6 to uctoa::@4 [phi:uctoa::@6->uctoa::@4]
  // [121] phi uctoa::buffer#14 = uctoa::buffer#4 [phi:uctoa::@6->uctoa::@4#0] -- register_copy 
  // [121] phi uctoa::started#4 = 1 [phi:uctoa::@6->uctoa::@4#1] -- vbuz1=vbuc1 
  lda #1
  sta.z started
  // [121] phi uctoa::value#6 = uctoa::value#0 [phi:uctoa::@6->uctoa::@4#2] -- register_copy 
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
// __register(X) char uctoa_append(__zp($11) char *buffer, __register(X) char value, __zp(6) char sub)
uctoa_append: {

    // constants

    // variables

  .label sub = $16
  .label buffer = $17
    // [157] phi from uctoa_append to uctoa_append::@1 [phi:uctoa_append->uctoa_append::@1]
  // [157] phi uctoa_append::digit#2 = 0 [phi:uctoa_append->uctoa_append::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [157] phi uctoa_append::value#2 = uctoa_append::value#0 [phi:uctoa_append->uctoa_append::@1#1] -- register_copy 
  // uctoa_append::@1
__b1:
  // [158] if(uctoa_append::value#2>=uctoa_append::sub#0) goto uctoa_append::@2 -- vbuxx_ge_vbuz1_then_la1 
  cpx.z sub
  bcs __b2
  // uctoa_append::@3
  // [159] *uctoa_append::buffer#0 = DIGITS[uctoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // uctoa_append::@return
  // [160] return 
  rts
  // uctoa_append::@2
__b2:
  // [161] uctoa_append::digit#1 = ++ uctoa_append::digit#2 -- vbuyy=_inc_vbuyy 
  iny
  // [162] uctoa_append::value#1 = uctoa_append::value#2 - uctoa_append::sub#0 -- vbuxx=vbuxx_minus_vbuz1 
  txa
  sec
  sbc.z sub
  tax
  // [157] phi from uctoa_append::@2 to uctoa_append::@1 [phi:uctoa_append::@2->uctoa_append::@1]
  // [157] phi uctoa_append::digit#2 = uctoa_append::digit#1 [phi:uctoa_append::@2->uctoa_append::@1#0] -- register_copy 
  // [157] phi uctoa_append::value#2 = uctoa_append::value#1 [phi:uctoa_append::@2->uctoa_append::@1#1] -- register_copy 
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

  .label line_cols = $19
  .label line_text = $17
    // [64] phi from clrscr to clrscr::@1 [phi:clrscr->clrscr::@1]
  // [64] phi clrscr::line_cols#5 = COLORRAM [phi:clrscr->clrscr::@1#0] -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z line_cols
  lda #>COLORRAM
  sta.z line_cols+1
  // [64] phi clrscr::line_text#5 = DEFAULT_SCREEN [phi:clrscr->clrscr::@1#1] -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z line_text
  lda #>DEFAULT_SCREEN
  sta.z line_text+1
  // [64] phi clrscr::l#2 = 0 [phi:clrscr->clrscr::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // clrscr::@1
__b1:
  // [65] if(clrscr::l#2<$19) goto clrscr::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b2
  // clrscr::@2
  // [66] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [67] conio_cursor_y = 0 -- vbuz1=vbuc1 
  sta.z conio_cursor_y
  // [68] conio_line_text = DEFAULT_SCREEN -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [69] conio_line_color = COLORRAM -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z conio_line_color
  lda #>COLORRAM
  sta.z conio_line_color+1
  // clrscr::@return
  // [70] return 
  rts
  // [71] phi from clrscr::@1 to clrscr::@3 [phi:clrscr::@1->clrscr::@3]
__b2:
  // [71] phi clrscr::c#2 = 0 [phi:clrscr::@1->clrscr::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // clrscr::@3
__b3:
  // [72] if(clrscr::c#2<$28) goto clrscr::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b4
  // clrscr::@5
  // [73] clrscr::line_text#1 = clrscr::line_text#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_text
  sta.z line_text
  bcc !+
  inc.z line_text+1
!:
  // [74] clrscr::line_cols#1 = clrscr::line_cols#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_cols
  sta.z line_cols
  bcc !+
  inc.z line_cols+1
!:
  // [75] clrscr::l#1 = ++ clrscr::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [64] phi from clrscr::@5 to clrscr::@1 [phi:clrscr::@5->clrscr::@1]
  // [64] phi clrscr::line_cols#5 = clrscr::line_cols#1 [phi:clrscr::@5->clrscr::@1#0] -- register_copy 
  // [64] phi clrscr::line_text#5 = clrscr::line_text#1 [phi:clrscr::@5->clrscr::@1#1] -- register_copy 
  // [64] phi clrscr::l#2 = clrscr::l#1 [phi:clrscr::@5->clrscr::@1#2] -- register_copy 
  jmp __b1
  // clrscr::@4
__b4:
  // [76] clrscr::line_text#5[clrscr::c#2] = ' ' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #' '
  sta (line_text),y
  // [77] clrscr::line_cols#5[clrscr::c#2] = LIGHT_BLUE -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #LIGHT_BLUE
  sta (line_cols),y
  // [78] clrscr::c#1 = ++ clrscr::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [71] phi from clrscr::@4 to clrscr::@3 [phi:clrscr::@4->clrscr::@3]
  // [71] phi clrscr::c#2 = clrscr::c#1 [phi:clrscr::@4->clrscr::@3#0] -- register_copy 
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
    // [43] if(gotoxy::y#3<$19+1) goto gotoxy::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19+1
  bcc __b2
  // [45] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [45] phi gotoxy::y#4 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [44] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [45] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [45] phi gotoxy::y#4 = gotoxy::y#3 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
  // gotoxy::@2
__b2:
  // [46] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [47] conio_cursor_y = gotoxy::y#4 -- vbuz1=vbuxx 
  stx.z conio_cursor_y
  // [48] gotoxy::$7 = (unsigned int)gotoxy::y#4 -- vwuz1=_word_vbuxx 
  txa
  sta.z gotoxy__7
  lda #0
  sta.z gotoxy__7+1
  // [49] gotoxy::$8 = gotoxy::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z gotoxy__7
  asl
  sta.z gotoxy__8
  lda.z gotoxy__7+1
  rol
  sta.z gotoxy__8+1
  asl.z gotoxy__8
  rol.z gotoxy__8+1
  // [50] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z gotoxy__9
  adc.z gotoxy__8
  sta.z gotoxy__9
  lda.z gotoxy__9+1
  adc.z gotoxy__8+1
  sta.z gotoxy__9+1
  // [51] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  // [52] gotoxy::$5 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z gotoxy__5
  lda.z line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z gotoxy__5+1
  // [53] conio_line_text = gotoxy::$5 -- pbuz1=pbuz2 
  lda.z gotoxy__5
  sta.z conio_line_text
  lda.z gotoxy__5+1
  sta.z conio_line_text+1
  // [54] gotoxy::$6 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z gotoxy__6
  clc
  adc #<COLORRAM
  sta.z gotoxy__6
  lda.z gotoxy__6+1
  adc #>COLORRAM
  sta.z gotoxy__6+1
  // [55] conio_line_color = gotoxy::$6 -- pbuz1=pbuz2 
  lda.z gotoxy__6
  sta.z conio_line_color
  lda.z gotoxy__6+1
  sta.z conio_line_color+1
  // gotoxy::@return
  // [56] return 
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

    // [57] conio_line_text = conio_line_text + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [58] conio_line_color = conio_line_color + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [59] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [60] conio_cursor_y = ++ conio_cursor_y -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_y
  // [61] call cscroll
  jsr cscroll
  // cputln::@return
  // [62] return 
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

    // [95] if(conio_cursor_y!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [96] if(0!=conio_scroll_enable#11) goto cscroll::@3 -- 0_neq_vbuz1_then_la1 
  lda.z conio_scroll_enable
  bne __b3
  // [97] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [98] call gotoxy
  // [42] phi from cscroll::@2 to gotoxy [phi:cscroll::@2->gotoxy]
  // [42] phi gotoxy::y#3 = 0 [phi:cscroll::@2->gotoxy#0] -- vbuxx=vbuc1 
  ldx #0
  jsr gotoxy
  // cscroll::@return
__breturn:
  // [99] return 
  rts
  // [100] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [101] call memcpy
  // [138] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [138] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [138] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [102] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [103] call memcpy
  // [138] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [138] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [138] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [104] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [105] call memset
  // [148] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [148] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [148] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [106] memset::c#1 = conio_textcolor#22 -- vbuxx=vbuz1 
  ldx.z conio_textcolor
  // [107] call memset
  // [148] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [148] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [148] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [108] conio_line_text = conio_line_text - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [109] conio_line_color = conio_line_color - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [110] conio_cursor_y = -- conio_cursor_y -- vbuz1=_dec_vbuz1 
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
  // [42] phi from conio_c64_init::@1 to gotoxy [phi:conio_c64_init::@1->gotoxy]
  // [42] phi gotoxy::y#3 = gotoxy::y#2 [phi:conio_c64_init::@1->gotoxy#0] -- register_copy 
  jsr gotoxy
  // conio_c64_init::@return
  // [15] return 
  rts
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(__zp($11) void (*putc)(char), __zp($f) const char *s)
printf_str: {

    // constants

    // variables

  .label putc = $17
  .label s = $19
    // [87] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [87] phi printf_str::s#4 = printf_str::s#5 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [88] printf_str::c#1 = *printf_str::s#4 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [89] printf_str::s#0 = ++ printf_str::s#4 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [90] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [91] return 
  rts
  // printf_str::@2
__b2:
  // [92] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [93] callexecute *printf_str::putc#5  -- call__deref_pprz1 
  jsr icall1
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
icall1:
  jmp (putc)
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
  // [80] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [81] uctoa::value#1 = printf_uchar::uvalue#2
  // [82] call uctoa
// Format number into buffer
  // [111] phi from printf_uchar::@1 to uctoa [phi:printf_uchar::@1->uctoa]
  jsr uctoa
  // printf_uchar::@2
  // [83] printf_number_buffer::buffer_sign#0 = *((char *)&printf_buffer) -- vbuaa=_deref_pbuc1 
  lda printf_buffer
  // [84] call printf_number_buffer
// Print using format
  // [130] phi from printf_uchar::@2 to printf_number_buffer [phi:printf_uchar::@2->printf_number_buffer]
  jsr printf_number_buffer
  // printf_uchar::@return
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
  .label putc = cputc

    // variables

    // printf_number_buffer::@1
  // [131] if(0==printf_number_buffer::buffer_sign#0) goto printf_number_buffer::@2 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b2
  // printf_number_buffer::@3
  // [132] stackpush(char) = printf_number_buffer::buffer_sign#0 -- _stackpushbyte_=vbuaa 
  pha
  // [133] callexecute cputc  -- call_vprc1 
  jsr cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [135] phi from printf_number_buffer::@1 printf_number_buffer::@3 to printf_number_buffer::@2 [phi:printf_number_buffer::@1/printf_number_buffer::@3->printf_number_buffer::@2]
  // printf_number_buffer::@2
__b2:
  // [136] call printf_str
  // [86] phi from printf_number_buffer::@2 to printf_str [phi:printf_number_buffer::@2->printf_str]
  // [86] phi printf_str::putc#5 = printf_number_buffer::putc#0 [phi:printf_number_buffer::@2->printf_str#0] -- pprz1=pprc1 
  lda #<putc
  sta.z printf_str.putc
  lda #>putc
  sta.z printf_str.putc+1
  // [86] phi printf_str::s#5 = printf_number_buffer::buffer_digits#0 [phi:printf_number_buffer::@2->printf_str#1] -- pbuz1=pbuc1 
  lda #<buffer_digits
  sta.z printf_str.s
  lda #>buffer_digits
  sta.z printf_str.s+1
  jsr printf_str
  // printf_number_buffer::@return
  // [137] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = $1d
    // [29] call clrscr
  // [63] phi from main to clrscr [phi:main->clrscr]
  jsr clrscr
  // [30] phi from main to main::@1 [phi:main->main::@1]
  // [30] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // [31] if(main::i#2<5) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #5
  bcc __b2
  // main::@return
  // [32] return 
  rts
  // main::@2
__b2:
  // [33] printf_uchar::uvalue#0 = ((char *)&stars)[main::i#2] -- vbuxx=pbuc1_derefidx_vbuz1 
  ldy.z i
  ldx stars,y
  // [34] call printf_uchar
  // [79] phi from main::@2 to printf_uchar [phi:main::@2->printf_uchar]
  // [79] phi printf_uchar::uvalue#2 = printf_uchar::uvalue#0 [phi:main::@2->printf_uchar#0] -- register_copy 
  jsr printf_uchar
  // [35] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [36] call printf_str
  // [86] phi from main::@3 to printf_str [phi:main::@3->printf_str]
  // [86] phi printf_str::putc#5 = &cputc [phi:main::@3->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [86] phi printf_str::s#5 = main::s [phi:main::@3->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // main::@4
  // [37] printf_uchar::uvalue#1 = ((char *)&stars+OFFSET_STRUCT_STAR_T_STAR_Y)[main::i#2] -- vbuxx=pbuc1_derefidx_vbuz1 
  ldy.z i
  ldx stars+OFFSET_STRUCT_STAR_T_STAR_Y,y
  // [38] call printf_uchar
  // [79] phi from main::@4 to printf_uchar [phi:main::@4->printf_uchar]
  // [79] phi printf_uchar::uvalue#2 = printf_uchar::uvalue#1 [phi:main::@4->printf_uchar#0] -- register_copy 
  jsr printf_uchar
  // [39] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [40] call printf_str
  // [86] phi from main::@5 to printf_str [phi:main::@5->printf_str]
  // [86] phi printf_str::putc#5 = &cputc [phi:main::@5->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [86] phi printf_str::s#5 = main::s1 [phi:main::@5->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // main::@6
  // [41] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [30] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [30] phi main::i#2 = main::i#1 [phi:main::@6->main::@1#0] -- register_copy 
  jmp __b1
.segment Data
  s: .text " "
  .byte 0
.segment Data
  s1: .text @"\n"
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
.segment Data
  stars: .byte $32, $28, $1e, $46, $28, $32, $46, $14, $a, $50, 2, 2, 2, 2, 2, 7, 7, 7, 7, 7

