  // Commodore 64 PRG executable file
.file [name="tod-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Time of Day / RTOS test using the 6526 CIA on C64
/// @file
/// Provides provide console input/output
///
/// Implements similar functions as conio.h from CC65 for compatibility
/// See https://github.com/cc65/cc65/blob/master/include/conio.h
//
/// Currently CX16/C64/PLUS4/VIC20 platforms are supported
  // Global constants and variables

    // constants
  .label LIGHT_BLUE = $e
  .label OFFSET_STRUCT_TIME_OF_DAY_SEC = 1
  .label OFFSET_STRUCT_TIME_OF_DAY_MIN = 2
  .label OFFSET_STRUCT_TIME_OF_DAY_HOURS = 3
  .label OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL = $e
  .label OFFSET_STRUCT_MOS6526_CIA_TIMER_B_CONTROL = $f
  .label OFFSET_STRUCT_MOS6526_CIA_TOD_HOURS = $b
  .label OFFSET_STRUCT_MOS6526_CIA_TOD_MIN = $a
  .label OFFSET_STRUCT_MOS6526_CIA_TOD_SEC = 9
  .label OFFSET_STRUCT_MOS6526_CIA_TOD_10THS = 8
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400
  /// The CIA#1: keyboard matrix, joystick #1/#2
  .label CIA1 = $dc00

    // variables

  .label conio_cursor_y = 2
  .label conio_line_text = 3
  .label conio_line_color = 5
    // code segment
.segment Code
  // gotoxy
// Set the cursor to the specified position
// void gotoxy(char x, __register(A) char y)
gotoxy: {

    // constants

    // variables

  .label gotoxy__7 = $d
  .label line_offset = $d
  .label gotoxy__9 = $d
  .label gotoxy__8 = $f
    // [34] if(gotoxy::y#4<$19+1) goto gotoxy::@3 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$19+1
  bcc __b2
  // [36] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [36] phi gotoxy::y#5 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuaa=vbuc1 
  lda #0
  // [35] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [36] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [36] phi gotoxy::y#5 = gotoxy::y#4 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
  // gotoxy::@2
__b2:
  // [37] conio_cursor_y#0 = gotoxy::y#5 -- vbuz1=vbuaa 
  sta.z conio_cursor_y
  // [38] gotoxy::$7 = (unsigned int)gotoxy::y#5 -- vwuz1=_word_vbuaa 
  sta.z gotoxy__7
  lda #0
  sta.z gotoxy__7+1
  // [39] gotoxy::$8 = gotoxy::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z gotoxy__7
  asl
  sta.z gotoxy__8
  lda.z gotoxy__7+1
  rol
  sta.z gotoxy__8+1
  asl.z gotoxy__8
  rol.z gotoxy__8+1
  // [40] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z gotoxy__9
  adc.z gotoxy__8
  sta.z gotoxy__9
  lda.z gotoxy__9+1
  adc.z gotoxy__8+1
  sta.z gotoxy__9+1
  // [41] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  // [42] conio_line_text#0 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda.z line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [43] conio_line_color#0 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<COLORRAM
  sta.z conio_line_color
  lda.z line_offset+1
  adc #>COLORRAM
  sta.z conio_line_color+1
  // gotoxy::@return
  // [44] return 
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

    // variables

    // [90] if(cputc::c#0==' ') goto cputc::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #'\n'
  beq __b1
  // cputc::@2
  // [91] conio_line_text#31[conio_cursor_x#10] = cputc::c#0 -- pbuz1_derefidx_vbuxx=vbuaa 
  stx.z $ff
  ldy.z $ff
  sta (conio_line_text),y
  // [92] conio_line_color#31[conio_cursor_x#10] = LIGHT_BLUE -- pbuz1_derefidx_vbuxx=vbuc1 
  txa
  tay
  lda #LIGHT_BLUE
  sta (conio_line_color),y
  // [93] conio_cursor_x#3 = ++ conio_cursor_x#10 -- vbuxx=_inc_vbuxx 
  inx
  // [94] if(conio_cursor_x#3!=$28) goto cputc::@return -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28
  bne __breturn
  // [95] phi from cputc::@2 to cputc::@3 [phi:cputc::@2->cputc::@3]
  // cputc::@3
  // [96] call cputln
  jsr cputln
  // [97] phi from cputc::@1 cputc::@3 to cputc::@return [phi:cputc::@1/cputc::@3->cputc::@return]
__b2:
  // [97] phi conio_cursor_y#25 = conio_cursor_y#12 [phi:cputc::@1/cputc::@3->cputc::@return#0] -- register_copy 
  // [97] phi conio_cursor_x#26 = 0 [phi:cputc::@1/cputc::@3->cputc::@return#1] -- vbuxx=vbuc1 
  ldx #0
  // [97] phi conio_line_color#26 = conio_line_color#12 [phi:cputc::@1/cputc::@3->cputc::@return#2] -- register_copy 
  // [97] phi conio_line_text#26 = conio_line_text#12 [phi:cputc::@1/cputc::@3->cputc::@return#3] -- register_copy 
  rts
  // [97] phi from cputc::@2 to cputc::@return [phi:cputc::@2->cputc::@return]
  // [97] phi conio_cursor_y#25 = conio_cursor_y#30 [phi:cputc::@2->cputc::@return#0] -- register_copy 
  // [97] phi conio_cursor_x#26 = conio_cursor_x#3 [phi:cputc::@2->cputc::@return#1] -- register_copy 
  // [97] phi conio_line_color#26 = conio_line_color#31 [phi:cputc::@2->cputc::@return#2] -- register_copy 
  // [97] phi conio_line_text#26 = conio_line_text#31 [phi:cputc::@2->cputc::@return#3] -- register_copy 
  // cputc::@return
__breturn:
  // [98] return 
  rts
  // [99] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
  // cputc::@1
__b1:
  // [100] call cputln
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

    // [101] conio_line_text#5 = conio_line_text#31 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [102] conio_line_color#5 = conio_line_color#31 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [103] conio_cursor_y#5 = ++ conio_cursor_y#30 -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_y
  // [104] call cscroll
  jsr cscroll
  // cputln::@return
  // [105] return 
  rts
}

    // code segment
.segment Code
  // cputs
// Output a NUL-terminated string at the current cursor position
// void cputs(__zp($d) const char *s)
cputs: {

    // constants

    // variables

  .label s = $14
    // [83] phi from cputs to cputs::@1 [phi:cputs->cputs::@1]
  // [83] phi conio_cursor_y#30 = conio_cursor_y#0 [phi:cputs->cputs::@1#0] -- register_copy 
  // [83] phi conio_cursor_x#10 = 0 [phi:cputs->cputs::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [83] phi conio_line_color#31 = conio_line_color#0 [phi:cputs->cputs::@1#2] -- register_copy 
  // [83] phi conio_line_text#31 = conio_line_text#0 [phi:cputs->cputs::@1#3] -- register_copy 
  // [83] phi cputs::s#2 = tod_buffer [phi:cputs->cputs::@1#4] -- pbuz1=pbuc1 
  lda #<tod_buffer
  sta.z s
  lda #>tod_buffer
  sta.z s+1
  // cputs::@1
__b1:
  // [84] cputs::c#1 = *cputs::s#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [85] cputs::s#0 = ++ cputs::s#2 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [86] if(0!=cputs::c#1) goto cputs::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // cputs::@return
  // [87] return 
  rts
  // cputs::@2
__b2:
  // [88] cputc::c#0 = cputs::c#1
  // [89] call cputc
  jsr cputc
  // [83] phi from cputs::@2 to cputs::@1 [phi:cputs::@2->cputs::@1]
  // [83] phi conio_cursor_y#30 = conio_cursor_y#25 [phi:cputs::@2->cputs::@1#0] -- register_copy 
  // [83] phi conio_cursor_x#10 = conio_cursor_x#26 [phi:cputs::@2->cputs::@1#1] -- register_copy 
  // [83] phi conio_line_color#31 = conio_line_color#26 [phi:cputs::@2->cputs::@1#2] -- register_copy 
  // [83] phi conio_line_text#31 = conio_line_text#26 [phi:cputs::@2->cputs::@1#3] -- register_copy 
  // [83] phi cputs::s#2 = cputs::s#0 [phi:cputs::@2->cputs::@1#4] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp(4) void *destination, __zp(2) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label src_end = 7
  .label dst = 9
  .label src = $b
  .label destination = 9
  .label source = $b
    // [121] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [122] memcpy::src#4 = (char *)memcpy::source#2
  // [123] memcpy::dst#4 = (char *)memcpy::destination#2
  // [124] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [124] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [124] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [125] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [126] return 
  rts
  // memcpy::@2
__b2:
  // [127] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [128] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [129] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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

  .label str = $b
  .label dst = $b
  .label end = 9
    // memset::@1
  // [131] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [132] memset::dst#4 = (char *)memset::str#3
  // [133] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [133] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [134] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [135] return 
  rts
  // memset::@3
__b3:
  // [136] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [137] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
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

    // [106] if(conio_cursor_y#5!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z conio_cursor_y
  bne __breturn
  // [107] phi from cscroll to cscroll::@1 [phi:cscroll->cscroll::@1]
  // cscroll::@1
  // [108] call memcpy
  // [120] phi from cscroll::@1 to memcpy [phi:cscroll::@1->memcpy]
  // [120] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@1->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [120] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@1->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [109] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [110] call memcpy
  // [120] phi from cscroll::@2 to memcpy [phi:cscroll::@2->memcpy]
  // [120] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@2->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [120] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@2->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [111] phi from cscroll::@2 to cscroll::@3 [phi:cscroll::@2->cscroll::@3]
  // cscroll::@3
  // [112] call memset
  // [130] phi from cscroll::@3 to memset [phi:cscroll::@3->memset]
  // [130] phi memset::c#4 = ' ' [phi:cscroll::@3->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [130] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@3->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // [113] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [114] call memset
  // [130] phi from cscroll::@4 to memset [phi:cscroll::@4->memset]
  // [130] phi memset::c#4 = LIGHT_BLUE [phi:cscroll::@4->memset#0] -- vbuxx=vbuc1 
  ldx #LIGHT_BLUE
  // [130] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@4->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@5
  // [115] conio_line_text#10 = conio_line_text#5 - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [116] conio_line_color#10 = conio_line_color#5 - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [117] conio_cursor_y#10 = -- conio_cursor_y#5 -- vbuz1=_dec_vbuz1 
  dec.z conio_cursor_y
  // [118] phi from cscroll cscroll::@5 to cscroll::@return [phi:cscroll/cscroll::@5->cscroll::@return]
  // [118] phi conio_cursor_y#12 = conio_cursor_y#5 [phi:cscroll/cscroll::@5->cscroll::@return#0] -- register_copy 
  // [118] phi conio_line_color#12 = conio_line_color#5 [phi:cscroll/cscroll::@5->cscroll::@return#1] -- register_copy 
  // [118] phi conio_line_text#12 = conio_line_text#5 [phi:cscroll/cscroll::@5->cscroll::@return#2] -- register_copy 
  // cscroll::@return
__breturn:
  // [119] return 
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

    // [6] conio_c64_init::line#0 = *conio_c64_init::BASIC_CURSOR_LINE -- vbuaa=_deref_pbuc1 
  lda.z BASIC_CURSOR_LINE
  // [7] if(conio_c64_init::line#0<$19) goto conio_c64_init::@2 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$19
  bcc __b1
  // [9] phi from conio_c64_init to conio_c64_init::@1 [phi:conio_c64_init->conio_c64_init::@1]
  // [9] phi conio_c64_init::line#2 = $19-1 [phi:conio_c64_init->conio_c64_init::@1#0] -- vbuaa=vbuc1 
  lda #$19-1
  // [8] phi from conio_c64_init to conio_c64_init::@2 [phi:conio_c64_init->conio_c64_init::@2]
  // conio_c64_init::@2
  // [9] phi from conio_c64_init::@2 to conio_c64_init::@1 [phi:conio_c64_init::@2->conio_c64_init::@1]
  // [9] phi conio_c64_init::line#2 = conio_c64_init::line#0 [phi:conio_c64_init::@2->conio_c64_init::@1#0] -- register_copy 
  // conio_c64_init::@1
__b1:
  // [10] gotoxy::y#2 = conio_c64_init::line#2
  // [11] call gotoxy
  // [33] phi from conio_c64_init::@1 to gotoxy [phi:conio_c64_init::@1->gotoxy]
  // [33] phi gotoxy::y#4 = gotoxy::y#2 [phi:conio_c64_init::@1->gotoxy#0] -- register_copy 
  jsr gotoxy
  // conio_c64_init::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // tod_init
// Initialize time-of-day clock
// This uses the MOS6526 CIA#1
// void tod_init(__zp($15) char tod_TENTHS, __zp($14) char tod_SEC, __register(X) char tod_MIN, __register(Y) char tod_HOURS)
tod_init: {

    // constants

    // variables

  .label tod_SEC = $11
  .label tod_TENTHS = $12
    // [45] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL) = *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL) | $80 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Set 50hz (this assumes PAL!) (bit7=1)
  lda #$80
  ora CIA1+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL
  sta CIA1+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL
  // [46] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TIMER_B_CONTROL) = *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TIMER_B_CONTROL) & $7f -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
  // Writing TOD clock (bit7=0)
  lda #$7f
  and CIA1+OFFSET_STRUCT_MOS6526_CIA_TIMER_B_CONTROL
  sta CIA1+OFFSET_STRUCT_MOS6526_CIA_TIMER_B_CONTROL
  // [47] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_HOURS) = tod_init::tod_HOURS#0 -- _deref_pbuc1=vbuyy 
  // Reset TOD clock
  // Writing sequence is important. TOD stops when hours is written and starts when 10ths is written.
  sty CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_HOURS
  // [48] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_MIN) = tod_init::tod_MIN#0 -- _deref_pbuc1=vbuxx 
  stx CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_MIN
  // [49] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_SEC) = tod_init::tod_SEC#0 -- _deref_pbuc1=vbuz1 
  lda.z tod_SEC
  sta CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_SEC
  // [50] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_10THS) = tod_init::tod_TENTHS#0 -- _deref_pbuc1=vbuz1 
  lda.z tod_TENTHS
  sta CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_10THS
  // tod_init::@return
  // [51] return 
  rts
}

    // code segment
.segment Code
  // tod_read
// Read time of day
// struct TIME_OF_DAY tod_read()
tod_read: {

    // constants

    // variables

  .label return_MIN = $12
  .label return_HOURS = $13
    // [52] tod_read::return_HOURS#0 = *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_HOURS) -- vbuz1=_deref_pbuc1 
  // Reading sequence is important. TOD latches on reading hours until 10ths is read.
  lda CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_HOURS
  sta.z return_HOURS
  // [53] tod_read::return_MIN#0 = *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_MIN) -- vbuaa=_deref_pbuc1 
  lda CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_MIN
  // [54] tod_read::return_SEC#0 = *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_SEC) -- vbuxx=_deref_pbuc1 
  ldx CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_SEC
  // [55] tod_read::return_TENTHS#0 = *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_10THS) -- vbuyy=_deref_pbuc1 
  ldy CIA1+OFFSET_STRUCT_MOS6526_CIA_TOD_10THS
  // tod_read::@return
  // [56] return 
  rts
}

    // code segment
.segment Code
  // tod_str
// Convert time of day to a human-readable string "hh:mm:ss:10"
// char * tod_str(__zp($14) char tod_TENTHS, __zp($13) char tod_SEC, __register(Y) char tod_MIN, __register(X) char tod_HOURS)
tod_str: {

    // constants

    // variables

  .label tod_SEC = $13
  .label tod_TENTHS = $11
    // [57] tod_str::$0 = tod_str::tod_HOURS#0 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [58] tod_str::$1 = '0' + tod_str::$0 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #'0'
  // [59] *tod_buffer = tod_str::$1 -- _deref_pbuc1=vbuaa 
  sta tod_buffer
  // [60] tod_str::$2 = tod_str::tod_HOURS#0 & $f -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #$f
  // [61] tod_str::$3 = '0' + tod_str::$2 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #'0'
  // [62] *(tod_buffer+1) = tod_str::$3 -- _deref_pbuc1=vbuaa 
  sta tod_buffer+1
  // [63] tod_str::$4 = tod_str::tod_MIN#0 >> 4 -- vbuaa=vbuyy_ror_4 
  tya
  lsr
  lsr
  lsr
  lsr
  // [64] tod_str::$5 = '0' + tod_str::$4 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #'0'
  // [65] *(tod_buffer+3) = tod_str::$5 -- _deref_pbuc1=vbuaa 
  sta tod_buffer+3
  // [66] tod_str::$6 = tod_str::tod_MIN#0 & $f -- vbuaa=vbuyy_band_vbuc1 
  tya
  and #$f
  // [67] tod_str::$7 = '0' + tod_str::$6 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #'0'
  // [68] *(tod_buffer+4) = tod_str::$7 -- _deref_pbuc1=vbuaa 
  sta tod_buffer+4
  // [69] tod_str::$8 = tod_str::tod_SEC#0 >> 4 -- vbuaa=vbuz1_ror_4 
  lda.z tod_SEC
  lsr
  lsr
  lsr
  lsr
  // [70] tod_str::$9 = '0' + tod_str::$8 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #'0'
  // [71] *(tod_buffer+6) = tod_str::$9 -- _deref_pbuc1=vbuaa 
  sta tod_buffer+6
  // [72] tod_str::$10 = tod_str::tod_SEC#0 & $f -- vbuaa=vbuz1_band_vbuc1 
  lda #$f
  and.z tod_SEC
  // [73] tod_str::$11 = '0' + tod_str::$10 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #'0'
  // [74] *(tod_buffer+7) = tod_str::$11 -- _deref_pbuc1=vbuaa 
  sta tod_buffer+7
  // [75] tod_str::$12 = tod_str::tod_TENTHS#0 >> 4 -- vbuaa=vbuz1_ror_4 
  lda.z tod_TENTHS
  lsr
  lsr
  lsr
  lsr
  // [76] tod_str::$13 = '0' + tod_str::$12 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #'0'
  // [77] *(tod_buffer+9) = tod_str::$13 -- _deref_pbuc1=vbuaa 
  sta tod_buffer+9
  // [78] tod_str::$14 = tod_str::tod_TENTHS#0 & $f -- vbuaa=vbuz1_band_vbuc1 
  lda #$f
  and.z tod_TENTHS
  // [79] tod_str::$15 = '0' + tod_str::$14 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #'0'
  // [80] *(tod_buffer+$a) = tod_str::$15 -- _deref_pbuc1=vbuaa 
  sta tod_buffer+$a
  // tod_str::@return
  // [81] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [13] tod_init::tod_TENTHS#0 = *((char *)&TOD_ZERO) -- vbuz1=_deref_pbuc1 
  lda TOD_ZERO
  sta.z tod_init.tod_TENTHS
  // [14] tod_init::tod_SEC#0 = *((char *)&TOD_ZERO+OFFSET_STRUCT_TIME_OF_DAY_SEC) -- vbuz1=_deref_pbuc1 
  lda TOD_ZERO+OFFSET_STRUCT_TIME_OF_DAY_SEC
  sta.z tod_init.tod_SEC
  // [15] tod_init::tod_MIN#0 = *((char *)&TOD_ZERO+OFFSET_STRUCT_TIME_OF_DAY_MIN) -- vbuxx=_deref_pbuc1 
  ldx TOD_ZERO+OFFSET_STRUCT_TIME_OF_DAY_MIN
  // [16] tod_init::tod_HOURS#0 = *((char *)&TOD_ZERO+OFFSET_STRUCT_TIME_OF_DAY_HOURS) -- vbuyy=_deref_pbuc1 
  ldy TOD_ZERO+OFFSET_STRUCT_TIME_OF_DAY_HOURS
  // [17] call tod_init
  jsr tod_init
  // [18] phi from main main::@4 to main::@1 [phi:main/main::@4->main::@1]
  // main::@1
__b1:
  // [19] call gotoxy
  // [33] phi from main::@1 to gotoxy [phi:main::@1->gotoxy]
  // [33] phi gotoxy::y#4 = 0 [phi:main::@1->gotoxy#0] -- vbuaa=vbuc1 
  lda #0
  jsr gotoxy
  // [20] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [21] call tod_read
  jsr tod_read
  // [22] tod_read::return_TENTHS#1 = tod_read::return_TENTHS#0
  // [23] tod_read::return_SEC#1 = tod_read::return_SEC#0
  // [24] tod_read::return_MIN#1 = tod_read::return_MIN#0 -- vbuz1=vbuaa 
  sta.z tod_read.return_MIN
  // [25] tod_read::return_HOURS#1 = tod_read::return_HOURS#0 -- vbuaa=vbuz1 
  lda.z tod_read.return_HOURS
  // main::@3
  // [26] tod_str::tod_TENTHS#0 = tod_read::return_TENTHS#1 -- vbuz1=vbuyy 
  sty.z tod_str.tod_TENTHS
  // [27] tod_str::tod_SEC#0 = tod_read::return_SEC#1 -- vbuz1=vbuxx 
  stx.z tod_str.tod_SEC
  // [28] tod_str::tod_MIN#0 = tod_read::return_MIN#1 -- vbuyy=vbuz1 
  ldy.z tod_read.return_MIN
  // [29] tod_str::tod_HOURS#0 = tod_read::return_HOURS#1 -- vbuxx=vbuaa 
  tax
  // [30] call tod_str
  jsr tod_str
  // [31] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [32] call cputs
  // [82] phi from main::@4 to cputs [phi:main::@4->cputs]
  jsr cputs
  jmp __b1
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
  // [2] call conio_c64_init
  jsr conio_c64_init
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call main
  jsr main
  // __start::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // The buffer used by tod_str()
  tod_buffer: .text "00:00:00:00"
  .byte 0
.segment Data
  /// Time of Day 00:00:00:00
  TOD_ZERO: .byte 0, 0, 0, 0

