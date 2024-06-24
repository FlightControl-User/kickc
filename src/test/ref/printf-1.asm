  // Commodore 64 PRG executable file
.file [name="printf-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests printf implementation
// Format a string
  // Global constants and variables

    // constants
  .label LIGHT_BLUE = $e
  .label STACK_BASE = $103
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
    // [144] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [145] memcpy::src#4 = (char *)memcpy::source#2
  // [146] memcpy::dst#4 = (char *)memcpy::destination#2
  // [147] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [147] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [147] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [148] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [149] return 
  rts
  // memcpy::@2
__b2:
  // [150] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [151] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [152] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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
  // [154] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [155] memset::dst#4 = (char *)memset::str#3
  // [156] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [156] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [157] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [158] return 
  rts
  // memset::@3
__b3:
  // [159] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [160] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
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
// __zp($19) unsigned int strlen(__zp(2) char *str)
strlen: {

    // constants

    // variables

  .label str = $14
  .label len = $16
  .label return = $16
    // [121] phi from strlen to strlen::@1 [phi:strlen->strlen::@1]
  // [121] phi strlen::len#2 = 0 [phi:strlen->strlen::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z len
  sta.z len+1
  // [121] phi strlen::str#2 = strlen::str#1 [phi:strlen->strlen::@1#1] -- register_copy 
  // strlen::@1
__b1:
  // [122] if(0!=*strlen::str#2) goto strlen::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // strlen::@return
  // [123] return 
  rts
  // strlen::@2
__b2:
  // [124] strlen::len#1 = ++ strlen::len#2 -- vwuz1=_inc_vwuz1 
  inc.z len
  bne !+
  inc.z len+1
!:
  // [125] strlen::str#0 = ++ strlen::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [121] phi from strlen::@2 to strlen::@1 [phi:strlen::@2->strlen::@1]
  // [121] phi strlen::len#2 = strlen::len#1 [phi:strlen::@2->strlen::@1#0] -- register_copy 
  // [121] phi strlen::str#2 = strlen::str#0 [phi:strlen::@2->strlen::@1#1] -- register_copy 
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

  .label line_cols = $14
  .label line_text = $1b
    // [68] phi from clrscr to clrscr::@1 [phi:clrscr->clrscr::@1]
  // [68] phi clrscr::line_cols#5 = COLORRAM [phi:clrscr->clrscr::@1#0] -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z line_cols
  lda #>COLORRAM
  sta.z line_cols+1
  // [68] phi clrscr::line_text#5 = DEFAULT_SCREEN [phi:clrscr->clrscr::@1#1] -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z line_text
  lda #>DEFAULT_SCREEN
  sta.z line_text+1
  // [68] phi clrscr::l#2 = 0 [phi:clrscr->clrscr::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // clrscr::@1
__b1:
  // [69] if(clrscr::l#2<$19) goto clrscr::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b2
  // clrscr::@2
  // [70] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [71] conio_cursor_y = 0 -- vbuz1=vbuc1 
  sta.z conio_cursor_y
  // [72] conio_line_text = DEFAULT_SCREEN -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [73] conio_line_color = COLORRAM -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z conio_line_color
  lda #>COLORRAM
  sta.z conio_line_color+1
  // clrscr::@return
  // [74] return 
  rts
  // [75] phi from clrscr::@1 to clrscr::@3 [phi:clrscr::@1->clrscr::@3]
__b2:
  // [75] phi clrscr::c#2 = 0 [phi:clrscr::@1->clrscr::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // clrscr::@3
__b3:
  // [76] if(clrscr::c#2<$28) goto clrscr::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b4
  // clrscr::@5
  // [77] clrscr::line_text#1 = clrscr::line_text#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_text
  sta.z line_text
  bcc !+
  inc.z line_text+1
!:
  // [78] clrscr::line_cols#1 = clrscr::line_cols#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_cols
  sta.z line_cols
  bcc !+
  inc.z line_cols+1
!:
  // [79] clrscr::l#1 = ++ clrscr::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [68] phi from clrscr::@5 to clrscr::@1 [phi:clrscr::@5->clrscr::@1]
  // [68] phi clrscr::line_cols#5 = clrscr::line_cols#1 [phi:clrscr::@5->clrscr::@1#0] -- register_copy 
  // [68] phi clrscr::line_text#5 = clrscr::line_text#1 [phi:clrscr::@5->clrscr::@1#1] -- register_copy 
  // [68] phi clrscr::l#2 = clrscr::l#1 [phi:clrscr::@5->clrscr::@1#2] -- register_copy 
  jmp __b1
  // clrscr::@4
__b4:
  // [80] clrscr::line_text#5[clrscr::c#2] = ' ' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #' '
  sta (line_text),y
  // [81] clrscr::line_cols#5[clrscr::c#2] = LIGHT_BLUE -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #LIGHT_BLUE
  sta (line_cols),y
  // [82] clrscr::c#1 = ++ clrscr::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [75] phi from clrscr::@4 to clrscr::@3 [phi:clrscr::@4->clrscr::@3]
  // [75] phi clrscr::c#2 = clrscr::c#1 [phi:clrscr::@4->clrscr::@3#0] -- register_copy 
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
  // [60] phi from cputc::@3 to cputln [phi:cputc::@3->cputln]
  // [60] phi conio_textcolor#21 = conio_textcolor#22 [phi:cputc::@3->cputln#0] -- register_copy 
  // [60] phi conio_scroll_enable#6 = conio_scroll_enable#14 [phi:cputc::@3->cputln#1] -- register_copy 
  jsr cputln
  // cputc::@return
__breturn:
  // [25] return 
  rts
  // [26] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
  // cputc::@1
__b1:
  // [27] call cputln
  // [60] phi from cputc::@1 to cputln [phi:cputc::@1->cputln]
  // [60] phi conio_textcolor#21 = conio_textcolor#22 [phi:cputc::@1->cputln#0] -- register_copy 
  // [60] phi conio_scroll_enable#6 = conio_scroll_enable#14 [phi:cputc::@1->cputln#1] -- register_copy 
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

    // [61] conio_line_text = conio_line_text + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [62] conio_line_color = conio_line_color + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [63] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [64] conio_cursor_y = ++ conio_cursor_y -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_y
  // [65] call cscroll
  jsr cscroll
  // cputln::@return
  // [66] return 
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

    // [104] if(conio_cursor_y!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [105] if(0!=conio_scroll_enable#6) goto cscroll::@3 -- 0_neq_vbuz1_then_la1 
  lda.z conio_scroll_enable
  bne __b3
  // [106] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [107] call gotoxy
  // [45] phi from cscroll::@2 to gotoxy [phi:cscroll::@2->gotoxy]
  // [45] phi gotoxy::y#3 = 0 [phi:cscroll::@2->gotoxy#0] -- vbuxx=vbuc1 
  ldx #0
  jsr gotoxy
  // cscroll::@return
__breturn:
  // [108] return 
  rts
  // [109] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [110] call memcpy
  // [143] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [143] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [143] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [111] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [112] call memcpy
  // [143] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [143] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [143] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [113] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [114] call memset
  // [153] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [153] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [153] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [115] memset::c#1 = conio_textcolor#21 -- vbuxx=vbuz1 
  ldx.z conio_textcolor
  // [116] call memset
  // [153] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [153] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [153] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [117] conio_line_text = conio_line_text - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [118] conio_line_color = conio_line_color - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [119] conio_cursor_y = -- conio_cursor_y -- vbuz1=_dec_vbuz1 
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
// void printf_str(void (*putc)(char), __zp($17) const char *s)
printf_str: {

    // constants

    // variables

  .label s = $1b
    // [135] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [135] phi printf_str::s#2 = printf_str::s#1 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [136] printf_str::c#1 = *printf_str::s#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [137] printf_str::s#0 = ++ printf_str::s#2 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [138] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [139] return 
  rts
  // printf_str::@2
__b2:
  // [140] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [141] callexecute cputc  -- call_vprc1 
  jsr cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
}

    // code segment
.segment Code
  // printf_padding
// Print a padding char a number of times
// void printf_padding(void (*putc)(char), __zp($1c) char pad, __zp($1b) char length)
printf_padding: {

    // constants

    // variables

  .label pad = $18
  .label length = $19
  .label i = $1a
    // [127] phi from printf_padding to printf_padding::@1 [phi:printf_padding->printf_padding::@1]
  // [127] phi printf_padding::i#2 = 0 [phi:printf_padding->printf_padding::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // printf_padding::@1
__b1:
  // [128] if(printf_padding::i#2<printf_padding::length#3) goto printf_padding::@2 -- vbuz1_lt_vbuz2_then_la1 
  lda.z i
  cmp.z length
  bcc __b2
  // printf_padding::@return
  // [129] return 
  rts
  // printf_padding::@2
__b2:
  // [130] stackpush(char) = printf_padding::pad#4 -- _stackpushbyte_=vbuz1 
  lda.z pad
  pha
  // [131] callexecute cputc  -- call_vprc1 
  jsr cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_padding::@3
  // [133] printf_padding::i#1 = ++ printf_padding::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [127] phi from printf_padding::@3 to printf_padding::@1 [phi:printf_padding::@3->printf_padding::@1]
  // [127] phi printf_padding::i#2 = printf_padding::i#1 [phi:printf_padding::@3->printf_padding::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // printf_string
// Print a string value using a specific format
// Handles justification and min length 
// void printf_string(void (*putc)(char), __zp($17) char *str, char format_min_length, __zp($1e) char format_justify_left)
printf_string: {

    // constants

    // variables

  .label str = $1b
  .label padding = $1d
  .label printf_string__9 = $16
  .label format_justify_left = $1e
    // printf_string::@3
  // [84] strlen::str#1 = printf_string::str#10 -- pbuz1=pbuz2 
  lda.z str
  sta.z strlen.str
  lda.z str+1
  sta.z strlen.str+1
  // [85] call strlen
  // [120] phi from printf_string::@3 to strlen [phi:printf_string::@3->strlen]
  jsr strlen
  // [86] strlen::return#2 = strlen::len#2
  // printf_string::@6
  // [87] printf_string::$9 = strlen::return#2
  // [88] printf_string::len#0 = (signed char)printf_string::$9 -- vbsaa=_sbyte_vwuz1 
  lda.z printf_string__9
  // [89] printf_string::padding#1 = $a - printf_string::len#0 -- vbsz1=vbsc1_minus_vbsaa 
  eor #$ff
  sec
  adc #$a
  sta.z padding
  // [90] if(printf_string::padding#1>=0) goto printf_string::@10 -- vbsz1_ge_0_then_la1 
  cmp #0
  bpl __b1
  // [92] phi from printf_string::@6 to printf_string::@1 [phi:printf_string::@6->printf_string::@1]
  // [92] phi printf_string::padding#3 = 0 [phi:printf_string::@6->printf_string::@1#0] -- vbsz1=vbsc1 
  lda #0
  sta.z padding
  // [91] phi from printf_string::@6 to printf_string::@10 [phi:printf_string::@6->printf_string::@10]
  // printf_string::@10
  // [92] phi from printf_string::@10 to printf_string::@1 [phi:printf_string::@10->printf_string::@1]
  // [92] phi printf_string::padding#3 = printf_string::padding#1 [phi:printf_string::@10->printf_string::@1#0] -- register_copy 
  // printf_string::@1
__b1:
  // [93] if(0!=printf_string::format_justify_left#10) goto printf_string::@2 -- 0_neq_vbuz1_then_la1 
  lda.z format_justify_left
  bne __b2
  // printf_string::@8
  // [94] if(0!=printf_string::padding#3) goto printf_string::@4 -- 0_neq_vbsz1_then_la1 
  lda.z padding
  cmp #0
  bne __b4
  jmp __b2
  // printf_string::@4
__b4:
  // [95] printf_padding::length#0 = (char)printf_string::padding#3 -- vbuz1=vbuz2 
  lda.z padding
  sta.z printf_padding.length
  // [96] call printf_padding
  // [126] phi from printf_string::@4 to printf_padding [phi:printf_string::@4->printf_padding]
  // [126] phi printf_padding::pad#4 = ' ' [phi:printf_string::@4->printf_padding#0] -- vbuz1=vbuc1 
  lda #' '
  sta.z printf_padding.pad
  // [126] phi printf_padding::length#3 = printf_padding::length#0 [phi:printf_string::@4->printf_padding#1] -- register_copy 
  jsr printf_padding
  // printf_string::@2
__b2:
  // [97] printf_str::s#1 = printf_string::str#10
  // [98] call printf_str
  // [134] phi from printf_string::@2 to printf_str [phi:printf_string::@2->printf_str]
  jsr printf_str
  // printf_string::@7
  // [99] if(0==printf_string::format_justify_left#10) goto printf_string::@return -- 0_eq_vbuz1_then_la1 
  lda.z format_justify_left
  beq __breturn
  // printf_string::@9
  // [100] if(0!=printf_string::padding#3) goto printf_string::@5 -- 0_neq_vbsz1_then_la1 
  lda.z padding
  cmp #0
  bne __b5
  rts
  // printf_string::@5
__b5:
  // [101] printf_padding::length#1 = (char)printf_string::padding#3 -- vbuz1=vbuz2 
  lda.z padding
  sta.z printf_padding.length
  // [102] call printf_padding
  // [126] phi from printf_string::@5 to printf_padding [phi:printf_string::@5->printf_padding]
  // [126] phi printf_padding::pad#4 = ' ' [phi:printf_string::@5->printf_padding#0] -- vbuz1=vbuc1 
  lda #' '
  sta.z printf_padding.pad
  // [126] phi printf_padding::length#3 = printf_padding::length#1 [phi:printf_string::@5->printf_padding#1] -- register_copy 
  jsr printf_padding
  // printf_string::@return
__breturn:
  // [103] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [29] call clrscr
  // [67] phi from main to clrscr [phi:main->clrscr]
  jsr clrscr
  // [30] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [31] call printf_string
  // [83] phi from main::@1 to printf_string [phi:main::@1->printf_string]
  // [83] phi printf_string::str#10 = main::str [phi:main::@1->printf_string#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z printf_string.str
  lda #>str
  sta.z printf_string.str+1
  // [83] phi printf_string::format_justify_left#10 = 0 [phi:main::@1->printf_string#1] -- vbuz1=vbuc1 
  lda #0
  sta.z printf_string.format_justify_left
  jsr printf_string
  // [32] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [33] call cputln
  // [60] phi from main::@2 to cputln [phi:main::@2->cputln]
  // [60] phi conio_textcolor#21 = LIGHT_BLUE [phi:main::@2->cputln#0] -- vbuz1=vbuc1 
  lda #LIGHT_BLUE
  sta.z conio_textcolor
  // [60] phi conio_scroll_enable#6 = 1 [phi:main::@2->cputln#1] -- vbuz1=vbuc1 
  lda #1
  sta.z conio_scroll_enable
  jsr cputln
  // [34] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [35] call printf_string
  // [83] phi from main::@3 to printf_string [phi:main::@3->printf_string]
  // [83] phi printf_string::str#10 = main::str1 [phi:main::@3->printf_string#0] -- pbuz1=pbuc1 
  lda #<str1
  sta.z printf_string.str
  lda #>str1
  sta.z printf_string.str+1
  // [83] phi printf_string::format_justify_left#10 = 0 [phi:main::@3->printf_string#1] -- vbuz1=vbuc1 
  lda #0
  sta.z printf_string.format_justify_left
  jsr printf_string
  // [36] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [37] call cputln
  // [60] phi from main::@4 to cputln [phi:main::@4->cputln]
  // [60] phi conio_textcolor#21 = LIGHT_BLUE [phi:main::@4->cputln#0] -- vbuz1=vbuc1 
  lda #LIGHT_BLUE
  sta.z conio_textcolor
  // [60] phi conio_scroll_enable#6 = 1 [phi:main::@4->cputln#1] -- vbuz1=vbuc1 
  lda #1
  sta.z conio_scroll_enable
  jsr cputln
  // [38] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [39] call printf_string
  // [83] phi from main::@5 to printf_string [phi:main::@5->printf_string]
  // [83] phi printf_string::str#10 = main::str [phi:main::@5->printf_string#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z printf_string.str
  lda #>str
  sta.z printf_string.str+1
  // [83] phi printf_string::format_justify_left#10 = 1 [phi:main::@5->printf_string#1] -- vbuz1=vbuc1 
  lda #1
  sta.z printf_string.format_justify_left
  jsr printf_string
  // [40] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [41] call cputln
  // [60] phi from main::@6 to cputln [phi:main::@6->cputln]
  // [60] phi conio_textcolor#21 = LIGHT_BLUE [phi:main::@6->cputln#0] -- vbuz1=vbuc1 
  lda #LIGHT_BLUE
  sta.z conio_textcolor
  // [60] phi conio_scroll_enable#6 = 1 [phi:main::@6->cputln#1] -- vbuz1=vbuc1 
  lda #1
  sta.z conio_scroll_enable
  jsr cputln
  // [42] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [43] call printf_string
  // [83] phi from main::@7 to printf_string [phi:main::@7->printf_string]
  // [83] phi printf_string::str#10 = main::str1 [phi:main::@7->printf_string#0] -- pbuz1=pbuc1 
  lda #<str1
  sta.z printf_string.str
  lda #>str1
  sta.z printf_string.str+1
  // [83] phi printf_string::format_justify_left#10 = 1 [phi:main::@7->printf_string#1] -- vbuz1=vbuc1 
  lda #1
  sta.z printf_string.format_justify_left
  jsr printf_string
  // main::@return
  // [44] return 
  rts
.segment Data
  str: .text "cml"
  .byte 0
.segment Data
  str1: .text "rules"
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

