  // Commodore 64 PRG executable file
.file [name="toupper-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test toupper()
  // Global constants and variables

    // constants
  .label LIGHT_BLUE = $e
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400

    // variables

  .label conio_cursor_y = 2
  .label conio_line_text = 3
  .label conio_line_color = 5
    // code segment
.segment Code
  // clrscr
// clears the screen and moves the cursor to the upper left-hand corner of the screen.
// void clrscr()
clrscr: {

    // constants

    // variables

  .label line_cols = 9
  .label line_text = $b
    // [45] phi from clrscr to clrscr::@1 [phi:clrscr->clrscr::@1]
  // [45] phi clrscr::line_cols#5 = COLORRAM [phi:clrscr->clrscr::@1#0] -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z line_cols
  lda #>COLORRAM
  sta.z line_cols+1
  // [45] phi clrscr::line_text#5 = DEFAULT_SCREEN [phi:clrscr->clrscr::@1#1] -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z line_text
  lda #>DEFAULT_SCREEN
  sta.z line_text+1
  // [45] phi clrscr::l#2 = 0 [phi:clrscr->clrscr::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // clrscr::@1
__b1:
  // [46] if(clrscr::l#2<$19) goto clrscr::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b4
  // clrscr::@return
  // [47] return 
  rts
  // [48] phi from clrscr::@1 to clrscr::@2 [phi:clrscr::@1->clrscr::@2]
__b4:
  // [48] phi clrscr::c#2 = 0 [phi:clrscr::@1->clrscr::@2#0] -- vbuyy=vbuc1 
  ldy #0
  // clrscr::@2
__b2:
  // [49] if(clrscr::c#2<$28) goto clrscr::@3 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b3
  // clrscr::@4
  // [50] clrscr::line_text#1 = clrscr::line_text#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_text
  sta.z line_text
  bcc !+
  inc.z line_text+1
!:
  // [51] clrscr::line_cols#1 = clrscr::line_cols#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_cols
  sta.z line_cols
  bcc !+
  inc.z line_cols+1
!:
  // [52] clrscr::l#1 = ++ clrscr::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [45] phi from clrscr::@4 to clrscr::@1 [phi:clrscr::@4->clrscr::@1]
  // [45] phi clrscr::line_cols#5 = clrscr::line_cols#1 [phi:clrscr::@4->clrscr::@1#0] -- register_copy 
  // [45] phi clrscr::line_text#5 = clrscr::line_text#1 [phi:clrscr::@4->clrscr::@1#1] -- register_copy 
  // [45] phi clrscr::l#2 = clrscr::l#1 [phi:clrscr::@4->clrscr::@1#2] -- register_copy 
  jmp __b1
  // clrscr::@3
__b3:
  // [53] clrscr::line_text#5[clrscr::c#2] = ' ' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #' '
  sta (line_text),y
  // [54] clrscr::line_cols#5[clrscr::c#2] = LIGHT_BLUE -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #LIGHT_BLUE
  sta (line_cols),y
  // [55] clrscr::c#1 = ++ clrscr::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [48] phi from clrscr::@3 to clrscr::@2 [phi:clrscr::@3->clrscr::@2]
  // [48] phi clrscr::c#2 = clrscr::c#1 [phi:clrscr::@3->clrscr::@2#0] -- register_copy 
  jmp __b2
}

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
    // [33] if(gotoxy::y#4<$19+1) goto gotoxy::@3 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$19+1
  bcc __b2
  // [35] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [35] phi gotoxy::y#5 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuaa=vbuc1 
  lda #0
  // [34] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [35] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [35] phi gotoxy::y#5 = gotoxy::y#4 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
  // gotoxy::@2
__b2:
  // [36] conio_cursor_y#2 = gotoxy::y#5 -- vbuz1=vbuaa 
  sta.z conio_cursor_y
  // [37] gotoxy::$7 = (unsigned int)gotoxy::y#5 -- vwuz1=_word_vbuaa 
  sta.z gotoxy__7
  lda #0
  sta.z gotoxy__7+1
  // [38] gotoxy::$8 = gotoxy::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z gotoxy__7
  asl
  sta.z gotoxy__8
  lda.z gotoxy__7+1
  rol
  sta.z gotoxy__8+1
  asl.z gotoxy__8
  rol.z gotoxy__8+1
  // [39] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z gotoxy__9
  adc.z gotoxy__8
  sta.z gotoxy__9
  lda.z gotoxy__9+1
  adc.z gotoxy__8+1
  sta.z gotoxy__9+1
  // [40] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  // [41] conio_line_text#2 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda.z line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [42] conio_line_color#2 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<COLORRAM
  sta.z conio_line_color
  lda.z line_offset+1
  adc #>COLORRAM
  sta.z conio_line_color+1
  // gotoxy::@return
  // [43] return 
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

    // [57] if(cputc::c#2==' ') goto cputc::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #'\n'
  beq __b1
  // cputc::@2
  // [58] conio_line_text#27[conio_cursor_x#27] = cputc::c#2 -- pbuz1_derefidx_vbuyy=vbuaa 
  sta (conio_line_text),y
  // [59] conio_line_color#27[conio_cursor_x#27] = LIGHT_BLUE -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #LIGHT_BLUE
  sta (conio_line_color),y
  // [60] conio_cursor_x#46 = ++ conio_cursor_x#27 -- vbuyy=_inc_vbuyy 
  iny
  // [61] if(conio_cursor_x#46!=$28) goto cputc::@return -- vbuyy_neq_vbuc1_then_la1 
  cpy #$28
  bne __breturn
  // [62] phi from cputc::@2 to cputc::@3 [phi:cputc::@2->cputc::@3]
  // cputc::@3
  // [63] call cputln
  jsr cputln
  // [64] phi from cputc::@1 cputc::@3 to cputc::@return [phi:cputc::@1/cputc::@3->cputc::@return]
__b2:
  // [64] phi conio_cursor_y#28 = conio_cursor_y#12 [phi:cputc::@1/cputc::@3->cputc::@return#0] -- register_copy 
  // [64] phi conio_cursor_x#29 = 0 [phi:cputc::@1/cputc::@3->cputc::@return#1] -- vbuyy=vbuc1 
  ldy #0
  // [64] phi conio_line_color#29 = conio_line_color#12 [phi:cputc::@1/cputc::@3->cputc::@return#2] -- register_copy 
  // [64] phi conio_line_text#29 = conio_line_text#12 [phi:cputc::@1/cputc::@3->cputc::@return#3] -- register_copy 
  rts
  // [64] phi from cputc::@2 to cputc::@return [phi:cputc::@2->cputc::@return]
  // [64] phi conio_cursor_y#28 = conio_cursor_y#47 [phi:cputc::@2->cputc::@return#0] -- register_copy 
  // [64] phi conio_cursor_x#29 = conio_cursor_x#46 [phi:cputc::@2->cputc::@return#1] -- register_copy 
  // [64] phi conio_line_color#29 = conio_line_color#27 [phi:cputc::@2->cputc::@return#2] -- register_copy 
  // [64] phi conio_line_text#29 = conio_line_text#27 [phi:cputc::@2->cputc::@return#3] -- register_copy 
  // cputc::@return
__breturn:
  // [65] return 
  rts
  // [66] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
  // cputc::@1
__b1:
  // [67] call cputln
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

    // [73] conio_line_text#7 = conio_line_text#27 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [74] conio_line_color#7 = conio_line_color#27 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [75] conio_cursor_y#7 = ++ conio_cursor_y#47 -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_y
  // [76] call cscroll
  jsr cscroll
  // cputln::@return
  // [77] return 
  rts
}

    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp(6) void *destination, __zp(4) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label src_end = 7
  .label dst = 9
  .label src = $b
  .label destination = 9
  .label source = $b
    // [93] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [94] memcpy::src#4 = (char *)memcpy::source#2
  // [95] memcpy::dst#4 = (char *)memcpy::destination#2
  // [96] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [96] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [96] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [97] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [98] return 
  rts
  // memcpy::@2
__b2:
  // [99] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [100] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [101] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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

  .label str = 7
  .label dst = 7
  .label end = $b
    // memset::@1
  // [103] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [104] memset::dst#4 = (char *)memset::str#3
  // [105] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [105] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [106] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [107] return 
  rts
  // memset::@3
__b3:
  // [108] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [109] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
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

    // [68] if(toupper::ch#0<'a') goto toupper::@return -- vbuaa_lt_vbuc1_then_la1 
  cmp #'a'
  bcc __breturn
  // toupper::@2
  // [69] if(toupper::ch#0<='z') goto toupper::@1 -- vbuaa_le_vbuc1_then_la1 
  cmp #'z'
  bcc __b1
  beq __b1
  // [71] phi from toupper toupper::@1 toupper::@2 to toupper::@return [phi:toupper/toupper::@1/toupper::@2->toupper::@return]
  // [71] phi toupper::return#2 = toupper::ch#0 [phi:toupper/toupper::@1/toupper::@2->toupper::@return#0] -- register_copy 
  rts
  // toupper::@1
__b1:
  // [70] toupper::return#0 = toupper::ch#0 + 'A'-'a' -- vbuaa=vbuaa_plus_vbuc1 
  clc
  adc #'A'-'a'
  // toupper::@return
__breturn:
  // [72] return 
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

    // [78] if(conio_cursor_y#7!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z conio_cursor_y
  bne __breturn
  // [79] phi from cscroll to cscroll::@1 [phi:cscroll->cscroll::@1]
  // cscroll::@1
  // [80] call memcpy
  // [92] phi from cscroll::@1 to memcpy [phi:cscroll::@1->memcpy]
  // [92] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@1->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [92] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@1->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [81] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [82] call memcpy
  // [92] phi from cscroll::@2 to memcpy [phi:cscroll::@2->memcpy]
  // [92] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@2->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [92] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@2->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [83] phi from cscroll::@2 to cscroll::@3 [phi:cscroll::@2->cscroll::@3]
  // cscroll::@3
  // [84] call memset
  // [102] phi from cscroll::@3 to memset [phi:cscroll::@3->memset]
  // [102] phi memset::c#4 = ' ' [phi:cscroll::@3->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [102] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@3->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // [85] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [86] call memset
  // [102] phi from cscroll::@4 to memset [phi:cscroll::@4->memset]
  // [102] phi memset::c#4 = LIGHT_BLUE [phi:cscroll::@4->memset#0] -- vbuxx=vbuc1 
  ldx #LIGHT_BLUE
  // [102] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@4->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@5
  // [87] conio_line_text#10 = conio_line_text#7 - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [88] conio_line_color#10 = conio_line_color#7 - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [89] conio_cursor_y#10 = -- conio_cursor_y#7 -- vbuz1=_dec_vbuz1 
  dec.z conio_cursor_y
  // [90] phi from cscroll cscroll::@5 to cscroll::@return [phi:cscroll/cscroll::@5->cscroll::@return]
  // [90] phi conio_cursor_y#12 = conio_cursor_y#7 [phi:cscroll/cscroll::@5->cscroll::@return#0] -- register_copy 
  // [90] phi conio_line_color#12 = conio_line_color#7 [phi:cscroll/cscroll::@5->cscroll::@return#1] -- register_copy 
  // [90] phi conio_line_text#12 = conio_line_text#7 [phi:cscroll/cscroll::@5->cscroll::@return#2] -- register_copy 
  // cscroll::@return
__breturn:
  // [91] return 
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
  // [32] phi from conio_c64_init::@1 to gotoxy [phi:conio_c64_init::@1->gotoxy]
  // [32] phi gotoxy::y#4 = gotoxy::y#2 [phi:conio_c64_init::@1->gotoxy#0] -- register_copy 
  jsr gotoxy
  // conio_c64_init::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label c = $11
  .label c1 = $12
    // [13] *((char *) 53272) = $17 -- _deref_pbuc1=vbuc2 
  // Show mixed chars on screen
  lda #$17
  sta $d018
  // [14] call clrscr
// Clear screen
  // [44] phi from main to clrscr [phi:main->clrscr]
  jsr clrscr
  // [15] phi from main to main::@1 [phi:main->main::@1]
  // [15] phi conio_cursor_y#54 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_y
  // [15] phi conio_cursor_x#52 = 0 [phi:main->main::@1#1] -- vbuyy=vbuc1 
  tay
  // [15] phi conio_line_color#54 = COLORRAM [phi:main->main::@1#2] -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z conio_line_color
  lda #>COLORRAM
  sta.z conio_line_color+1
  // [15] phi conio_line_text#54 = DEFAULT_SCREEN [phi:main->main::@1#3] -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [15] phi main::c#2 = 0 [phi:main->main::@1#4] -- vbuz1=vbuc1 
  tya
  sta.z c
// Output un-modified chars
  // [15] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [15] phi conio_cursor_y#54 = conio_cursor_y#28 [phi:main::@4->main::@1#0] -- register_copy 
  // [15] phi conio_cursor_x#52 = conio_cursor_x#29 [phi:main::@4->main::@1#1] -- register_copy 
  // [15] phi conio_line_color#54 = conio_line_color#29 [phi:main::@4->main::@1#2] -- register_copy 
  // [15] phi conio_line_text#54 = conio_line_text#29 [phi:main::@4->main::@1#3] -- register_copy 
  // [15] phi main::c#2 = main::c#1 [phi:main::@4->main::@1#4] -- register_copy 
  // main::@1
__b1:
  // [16] cputc::c#0 = main::c#2 -- vbuaa=vbuz1 
  lda.z c
  // [17] call cputc
  // [56] phi from main::@1 to cputc [phi:main::@1->cputc]
  // [56] phi conio_cursor_y#47 = conio_cursor_y#54 [phi:main::@1->cputc#0] -- register_copy 
  // [56] phi conio_line_color#27 = conio_line_color#54 [phi:main::@1->cputc#1] -- register_copy 
  // [56] phi conio_cursor_x#27 = conio_cursor_x#52 [phi:main::@1->cputc#2] -- register_copy 
  // [56] phi conio_line_text#27 = conio_line_text#54 [phi:main::@1->cputc#3] -- register_copy 
  // [56] phi cputc::c#2 = cputc::c#0 [phi:main::@1->cputc#4] -- register_copy 
  jsr cputc
  // main::@4
  // [18] main::c#1 = ++ main::c#2 -- vbuz1=_inc_vbuz1 
  inc.z c
  // [19] if(main::c#1!=0) goto main::@1 -- vbuz1_neq_0_then_la1 
  lda.z c
  bne __b1
  // main::wherey1
  // [20] main::wherey1_return#0 = conio_cursor_y#28 -- vbuaa=vbuz1 
  lda.z conio_cursor_y
  // main::@3
  // [21] gotoxy::y#3 = main::wherey1_return#0 + 2 -- vbuaa=vbuaa_plus_2 
  clc
  adc #2
  // [22] call gotoxy
  // [32] phi from main::@3 to gotoxy [phi:main::@3->gotoxy]
  // [32] phi gotoxy::y#4 = gotoxy::y#3 [phi:main::@3->gotoxy#0] -- register_copy 
  jsr gotoxy
  // [23] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [23] phi conio_cursor_y#56 = conio_cursor_y#2 [phi:main::@3->main::@2#0] -- register_copy 
  // [23] phi conio_cursor_x#54 = 0 [phi:main::@3->main::@2#1] -- vbuyy=vbuc1 
  ldy #0
  // [23] phi conio_line_color#56 = conio_line_color#2 [phi:main::@3->main::@2#2] -- register_copy 
  // [23] phi conio_line_text#56 = conio_line_text#2 [phi:main::@3->main::@2#3] -- register_copy 
  // [23] phi main::c1#2 = 0 [phi:main::@3->main::@2#4] -- vbuz1=vbuc1 
  tya
  sta.z c1
// Output toupper-chars chars
  // [23] phi from main::@6 to main::@2 [phi:main::@6->main::@2]
  // [23] phi conio_cursor_y#56 = conio_cursor_y#28 [phi:main::@6->main::@2#0] -- register_copy 
  // [23] phi conio_cursor_x#54 = conio_cursor_x#29 [phi:main::@6->main::@2#1] -- register_copy 
  // [23] phi conio_line_color#56 = conio_line_color#29 [phi:main::@6->main::@2#2] -- register_copy 
  // [23] phi conio_line_text#56 = conio_line_text#29 [phi:main::@6->main::@2#3] -- register_copy 
  // [23] phi main::c1#2 = main::c1#1 [phi:main::@6->main::@2#4] -- register_copy 
  // main::@2
__b2:
  // [24] toupper::ch#0 = main::c1#2 -- vbuaa=vbuz1 
  lda.z c1
  // [25] call toupper
  jsr toupper
  // [26] toupper::return#3 = toupper::return#2
  // main::@5
  // [27] cputc::c#1 = toupper::return#3
  // [28] call cputc
  // [56] phi from main::@5 to cputc [phi:main::@5->cputc]
  // [56] phi conio_cursor_y#47 = conio_cursor_y#56 [phi:main::@5->cputc#0] -- register_copy 
  // [56] phi conio_line_color#27 = conio_line_color#56 [phi:main::@5->cputc#1] -- register_copy 
  // [56] phi conio_cursor_x#27 = conio_cursor_x#54 [phi:main::@5->cputc#2] -- register_copy 
  // [56] phi conio_line_text#27 = conio_line_text#56 [phi:main::@5->cputc#3] -- register_copy 
  // [56] phi cputc::c#2 = cputc::c#1 [phi:main::@5->cputc#4] -- register_copy 
  jsr cputc
  // main::@6
  // [29] main::c1#1 = ++ main::c1#2 -- vbuz1=_inc_vbuz1 
  inc.z c1
  // [30] if(main::c1#1!=0) goto main::@2 -- vbuz1_neq_0_then_la1 
  lda.z c1
  bne __b2
  // main::@return
  // [31] return 
  rts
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

