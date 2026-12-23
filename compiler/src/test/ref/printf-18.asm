  // Commodore 64 PRG executable file
.file [name="printf-18.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests snprintf function call rewriting
// Test snprintf() and printf() in the same file
  // Global constants and variables

    // constants
  .label STACK_BASE = $103
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400

    // variables

  .label __snprintf_buffer = 2
  .label conio_cursor_x = 4
  .label conio_cursor_y = 5
  .label conio_line_color = 6
  .label conio_line_text = 8
  .label conio_scroll_enable = $a
  .label conio_textcolor = $b
    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp(6) void *destination, __zp(2) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label destination = 6
  .label dst = 6
  .label source = 2
  .label src = 2
  .label src_end = $e
    // [123] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [124] memcpy::src#4 = (char *)memcpy::source#2
  // [125] memcpy::dst#4 = (char *)memcpy::destination#2
  // [126] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [126] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [126] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [127] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [128] return 
  rts
  // memcpy::@2
__b2:
  // [129] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [130] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [131] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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

  .label dst = 2
  .label end = 6
  .label str = 2
    // memset::@1
  // [133] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [134] memset::dst#4 = (char *)memset::str#3
  // [135] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [135] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [136] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [137] return 
  rts
  // memset::@3
__b3:
  // [138] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [139] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // gotoxy
// Set the cursor to the specified position
// void gotoxy(char x, __register(X) char y)
gotoxy: {

    // constants

    // variables

  .label gotoxy__5 = $10
  .label gotoxy__6 = $12
  .label gotoxy__7 = $12
  .label gotoxy__8 = $14
  .label gotoxy__9 = $12
  .label line_offset = $12
    // [67] if(gotoxy::y#3<$19+1) goto gotoxy::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19+1
  bcc __b2
  // [69] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [69] phi gotoxy::y#4 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [68] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [69] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [69] phi gotoxy::y#4 = gotoxy::y#3 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
  // gotoxy::@2
__b2:
  // [70] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [71] conio_cursor_y = gotoxy::y#4 -- vbuz1=vbuxx 
  stx.z conio_cursor_y
  // [72] gotoxy::$7 = (unsigned int)gotoxy::y#4 -- vwuz1=_word_vbuxx 
  txa
  sta.z gotoxy__7
  lda #0
  sta.z gotoxy__7+1
  // [73] gotoxy::$8 = gotoxy::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z gotoxy__7
  asl
  sta.z gotoxy__8
  lda.z gotoxy__7+1
  rol
  sta.z gotoxy__8+1
  asl.z gotoxy__8
  rol.z gotoxy__8+1
  // [74] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z gotoxy__9
  adc.z gotoxy__8
  sta.z gotoxy__9
  lda.z gotoxy__9+1
  adc.z gotoxy__8+1
  sta.z gotoxy__9+1
  // [75] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  // [76] gotoxy::$5 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z gotoxy__5
  lda.z line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z gotoxy__5+1
  // [77] conio_line_text = gotoxy::$5 -- pbuz1=pbuz2 
  lda.z gotoxy__5
  sta.z conio_line_text
  lda.z gotoxy__5+1
  sta.z conio_line_text+1
  // [78] gotoxy::$6 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z gotoxy__6
  clc
  adc #<COLORRAM
  sta.z gotoxy__6
  lda.z gotoxy__6+1
  adc #>COLORRAM
  sta.z gotoxy__6+1
  // [79] conio_line_color = gotoxy::$6 -- pbuz1=pbuz2 
  lda.z gotoxy__6
  sta.z conio_line_color
  lda.z gotoxy__6+1
  sta.z conio_line_color+1
  // gotoxy::@return
  // [80] return 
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

    // [27] cputc::c#0 = stackidx(char,cputc::OFFSET_STACK_C) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  // [28] if(cputc::c#0==' ') goto cputc::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #'\n'
  beq __b1
  // cputc::@2
  // [29] conio_line_text[conio_cursor_x] = cputc::c#0 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldy.z conio_cursor_x
  sta (conio_line_text),y
  // [30] conio_line_color[conio_cursor_x] = conio_textcolor#15 -- pbuz1_derefidx_vbuz2=vbuz3 
  lda.z conio_textcolor
  sta (conio_line_color),y
  // [31] conio_cursor_x = ++ conio_cursor_x -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_x
  // [32] if(conio_cursor_x!=$28) goto cputc::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$28
  cmp.z conio_cursor_x
  bne __breturn
  // [33] phi from cputc::@2 to cputc::@3 [phi:cputc::@2->cputc::@3]
  // cputc::@3
  // [34] call cputln
  jsr cputln
  // cputc::@return
__breturn:
  // [35] return 
  rts
  // [36] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
  // cputc::@1
__b1:
  // [37] call cputln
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

    // [81] conio_line_text = conio_line_text + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [82] conio_line_color = conio_line_color + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [83] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [84] conio_cursor_y = ++ conio_cursor_y -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_y
  // [85] call cscroll
  jsr cscroll
  // cputln::@return
  // [86] return 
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

    // [106] if(conio_cursor_y!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [107] if(0!=conio_scroll_enable#11) goto cscroll::@3 -- 0_neq_vbuz1_then_la1 
  lda.z conio_scroll_enable
  bne __b3
  // [108] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [109] call gotoxy
  // [66] phi from cscroll::@2 to gotoxy [phi:cscroll::@2->gotoxy]
  // [66] phi gotoxy::y#3 = 0 [phi:cscroll::@2->gotoxy#0] -- vbuxx=vbuc1 
  ldx #0
  jsr gotoxy
  // cscroll::@return
__breturn:
  // [110] return 
  rts
  // [111] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [112] call memcpy
  // [122] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [122] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [122] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [113] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [114] call memcpy
  // [122] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [122] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [122] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [115] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [116] call memset
  // [132] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [132] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [132] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [117] memset::c#1 = conio_textcolor#15 -- vbuxx=vbuz1 
  ldx.z conio_textcolor
  // [118] call memset
  // [132] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [132] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [132] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [119] conio_line_text = conio_line_text - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [120] conio_line_color = conio_line_color - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [121] conio_cursor_y = -- conio_cursor_y -- vbuz1=_dec_vbuz1 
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

    // [19] conio_c64_init::line#0 = *conio_c64_init::BASIC_CURSOR_LINE -- vbuxx=_deref_pbuc1 
  ldx.z BASIC_CURSOR_LINE
  // [20] if(conio_c64_init::line#0<$19) goto conio_c64_init::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b1
  // [22] phi from conio_c64_init to conio_c64_init::@1 [phi:conio_c64_init->conio_c64_init::@1]
  // [22] phi conio_c64_init::line#2 = $19-1 [phi:conio_c64_init->conio_c64_init::@1#0] -- vbuxx=vbuc1 
  ldx #$19-1
  // [21] phi from conio_c64_init to conio_c64_init::@2 [phi:conio_c64_init->conio_c64_init::@2]
  // conio_c64_init::@2
  // [22] phi from conio_c64_init::@2 to conio_c64_init::@1 [phi:conio_c64_init::@2->conio_c64_init::@1]
  // [22] phi conio_c64_init::line#2 = conio_c64_init::line#0 [phi:conio_c64_init::@2->conio_c64_init::@1#0] -- register_copy 
  // conio_c64_init::@1
__b1:
  // [23] gotoxy::y#2 = conio_c64_init::line#2
  // [24] call gotoxy
  // [66] phi from conio_c64_init::@1 to gotoxy [phi:conio_c64_init::@1->gotoxy]
  // [66] phi gotoxy::y#3 = gotoxy::y#2 [phi:conio_c64_init::@1->gotoxy#0] -- register_copy 
  jsr gotoxy
  // conio_c64_init::@return
  // [25] return 
  rts
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(__zp($10) void (*putc)(char), __zp(4) const char *s)
printf_str: {

    // constants

    // variables

  .label putc = $c
  .label s = $e
    // [93] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [93] phi printf_str::s#7 = printf_str::s#8 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [94] printf_str::c#1 = *printf_str::s#7 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [95] printf_str::s#0 = ++ printf_str::s#7 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [96] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [97] return 
  rts
  // printf_str::@2
__b2:
  // [98] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [99] callexecute *printf_str::putc#8  -- call__deref_pprz1 
  jsr icall4
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
icall4:
  jmp (putc)
}

    // code segment
.segment Code
  // printf_string
// Print a string value using a specific format
// Handles justification and min length 
// void printf_string(__zp($10) void (*putc)(char), __zp(4) char *str, char format_min_length, char format_justify_left)
printf_string: {

    // constants

    // variables

  .label putc = $c
  .label str = $e
    // printf_string::@1
  // [102] printf_str::putc#0 = printf_string::putc#10
  // [103] printf_str::s#1 = printf_string::str#10
  // [104] call printf_str
  // [92] phi from printf_string::@1 to printf_str [phi:printf_string::@1->printf_str]
  // [92] phi printf_str::putc#8 = printf_str::putc#0 [phi:printf_string::@1->printf_str#0] -- register_copy 
  // [92] phi printf_str::s#8 = printf_str::s#1 [phi:printf_string::@1->printf_str#1] -- register_copy 
  jsr printf_str
  // printf_string::@return
  // [105] return 
  rts
}

    // code segment
.segment Code
  // snprintf_init
/// Initialize the snprintf() state
// void snprintf_init(__zp($10) char *s, unsigned int n)
snprintf_init: {

    // constants

    // variables

  .label s = $c
    // [88] __snprintf_capacity = $14 -- vwum1=vbuc1 
  lda #<$14
  sta __snprintf_capacity
  lda #>$14
  sta __snprintf_capacity+1
  // [89] __snprintf_size = 0 -- vwum1=vbuc1 
  lda #<0
  sta __snprintf_size
  sta __snprintf_size+1
  // [90] __snprintf_buffer = snprintf_init::s#2 -- pbuz1=pbuz2 
  lda.z s
  sta.z __snprintf_buffer
  lda.z s+1
  sta.z __snprintf_buffer+1
  // snprintf_init::@return
  // [91] return 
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

    // [10] snputc::c#0 = stackidx(char,snputc::OFFSET_STACK_C) -- vbuxx=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  tax
  // [11] __snprintf_size = ++ __snprintf_size -- vwum1=_inc_vwum1 
  inc __snprintf_size
  bne !+
  inc __snprintf_size+1
!:
  // [12] if(__snprintf_size<=__snprintf_capacity) goto snputc::@1 -- vwum1_le_vwum2_then_la1 
  lda __snprintf_size+1
  cmp __snprintf_capacity+1
  bne !+
  lda __snprintf_size
  cmp __snprintf_capacity
  beq __b1
!:
  bcc __b1
  // snputc::@return
  // [13] return 
  rts
  // snputc::@1
__b1:
  // [14] if(__snprintf_size!=__snprintf_capacity) goto snputc::@3 -- vwum1_neq_vwum2_then_la1 
  lda __snprintf_size+1
  cmp __snprintf_capacity+1
  bne __b2
  lda __snprintf_size
  cmp __snprintf_capacity
  bne __b2
  // [16] phi from snputc::@1 to snputc::@2 [phi:snputc::@1->snputc::@2]
  // [16] phi snputc::c#2 = 0 [phi:snputc::@1->snputc::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [15] phi from snputc::@1 to snputc::@3 [phi:snputc::@1->snputc::@3]
  // snputc::@3
  // [16] phi from snputc::@3 to snputc::@2 [phi:snputc::@3->snputc::@2]
  // [16] phi snputc::c#2 = snputc::c#0 [phi:snputc::@3->snputc::@2#0] -- register_copy 
  // snputc::@2
__b2:
  // [17] *__snprintf_buffer = snputc::c#2 -- _deref_pbuz1=vbuxx 
  // Append char
  txa
  ldy #0
  sta (__snprintf_buffer),y
  // [18] __snprintf_buffer = ++ __snprintf_buffer -- pbuz1=_inc_pbuz1 
  inc.z __snprintf_buffer
  bne !+
  inc.z __snprintf_buffer+1
!:
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [39] call snprintf_init
  // [87] phi from main to snprintf_init [phi:main->snprintf_init]
  // [87] phi snprintf_init::s#2 = BUF1 [phi:main->snprintf_init#0] -- pbuz1=pbuc1 
  lda #<BUF1
  sta.z snprintf_init.s
  lda #>BUF1
  sta.z snprintf_init.s+1
  jsr snprintf_init
  // [40] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [41] call printf_str
  // [92] phi from main::@1 to printf_str [phi:main::@1->printf_str]
  // [92] phi printf_str::putc#8 = &snputc [phi:main::@1->printf_str#0] -- pprz1=pprc1 
  lda #<snputc
  sta.z printf_str.putc
  lda #>snputc
  sta.z printf_str.putc+1
  // [92] phi printf_str::s#8 = main::s [phi:main::@1->printf_str#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // main::@2
  // [42] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [43] callexecute snputc  -- call_vprc1 
  jsr snputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [45] call snprintf_init
  // [87] phi from main::@2 to snprintf_init [phi:main::@2->snprintf_init]
  // [87] phi snprintf_init::s#2 = BUF2 [phi:main::@2->snprintf_init#0] -- pbuz1=pbuc1 
  lda #<BUF2
  sta.z snprintf_init.s
  lda #>BUF2
  sta.z snprintf_init.s+1
  jsr snprintf_init
  // [46] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [47] call printf_str
  // [92] phi from main::@3 to printf_str [phi:main::@3->printf_str]
  // [92] phi printf_str::putc#8 = &snputc [phi:main::@3->printf_str#0] -- pprz1=pprc1 
  lda #<snputc
  sta.z printf_str.putc
  lda #>snputc
  sta.z printf_str.putc+1
  // [92] phi printf_str::s#8 = main::s1 [phi:main::@3->printf_str#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_str.s
  lda #>s1
  sta.z printf_str.s+1
  jsr printf_str
  // [48] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [49] call printf_string
  // [101] phi from main::@4 to printf_string [phi:main::@4->printf_string]
  // [101] phi printf_string::putc#10 = &snputc [phi:main::@4->printf_string#0] -- pprz1=pprc1 
  lda #<snputc
  sta.z printf_string.putc
  lda #>snputc
  sta.z printf_string.putc+1
  // [101] phi printf_string::str#10 = main::str [phi:main::@4->printf_string#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z printf_string.str
  lda #>str
  sta.z printf_string.str+1
  jsr printf_string
  // main::@5
  // [50] stackpush(char) = '!' -- _stackpushbyte_=vbuc1 
  lda #'!'
  pha
  // [51] callexecute snputc  -- call_vprc1 
  jsr snputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [53] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [54] callexecute snputc  -- call_vprc1 
  jsr snputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [56] call printf_str
  // [92] phi from main::@5 to printf_str [phi:main::@5->printf_str]
  // [92] phi printf_str::putc#8 = &cputc [phi:main::@5->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [92] phi printf_str::s#8 = main::s2 [phi:main::@5->printf_str#1] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // [57] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [58] call printf_string
  // [101] phi from main::@6 to printf_string [phi:main::@6->printf_string]
  // [101] phi printf_string::putc#10 = &cputc [phi:main::@6->printf_string#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_string.putc
  lda #>cputc
  sta.z printf_string.putc+1
  // [101] phi printf_string::str#10 = BUF1 [phi:main::@6->printf_string#1] -- pbuz1=pbuc1 
  lda #<BUF1
  sta.z printf_string.str
  lda #>BUF1
  sta.z printf_string.str+1
  jsr printf_string
  // [59] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [60] call printf_str
  // [92] phi from main::@7 to printf_str [phi:main::@7->printf_str]
  // [92] phi printf_str::putc#8 = &cputc [phi:main::@7->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [92] phi printf_str::s#8 = main::s3 [phi:main::@7->printf_str#1] -- pbuz1=pbuc1 
  lda #<s3
  sta.z printf_str.s
  lda #>s3
  sta.z printf_str.s+1
  jsr printf_str
  // [61] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [62] call printf_string
  // [101] phi from main::@8 to printf_string [phi:main::@8->printf_string]
  // [101] phi printf_string::putc#10 = &cputc [phi:main::@8->printf_string#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_string.putc
  lda #>cputc
  sta.z printf_string.putc+1
  // [101] phi printf_string::str#10 = BUF2 [phi:main::@8->printf_string#1] -- pbuz1=pbuc1 
  lda #<BUF2
  sta.z printf_string.str
  lda #>BUF2
  sta.z printf_string.str+1
  jsr printf_string
  // [63] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [64] call printf_str
  // [92] phi from main::@9 to printf_str [phi:main::@9->printf_str]
  // [92] phi printf_str::putc#8 = &cputc [phi:main::@9->printf_str#0] -- pprz1=pprc1 
  lda #<cputc
  sta.z printf_str.putc
  lda #>cputc
  sta.z printf_str.putc+1
  // [92] phi printf_str::s#8 = main::s2 [phi:main::@9->printf_str#1] -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_str.s
  lda #>s2
  sta.z printf_str.s+1
  jsr printf_str
  // main::@return
  // [65] return 
  rts
.segment Data
  s: .text "hello world!"
  .byte 0
.segment Data
  s1: .text "hello "
  .byte 0
.segment Data
  str: .text "world"
  .byte 0
.segment Data
  s2: .text "-"
  .byte 0
.segment Data
  s3: .text "- -"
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
  // [5] __snprintf_buffer = (char *) 0 -- pbuz1=pbuc1 
  lda #<0
  sta.z __snprintf_buffer
  sta.z __snprintf_buffer+1
  // [6] call conio_c64_init
  jsr conio_c64_init
  // [7] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [8] call main
  // [38] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  //#define __STDIO_ERROR
  BUF1: .fill $14, 0
.segment Data
  BUF2: .fill $14, 0
.segment Data
  /// The capacity of the buffer (n passed to snprintf())
  /// Used to hold state while printing
  __snprintf_capacity: .word 0
.segment Data
  // The number of chars that would have been filled when printing without capacity. Grows even after size>capacity.
  /// Used to hold state while printing
  __snprintf_size: .word 0

