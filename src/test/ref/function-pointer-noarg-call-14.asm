  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-14.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests trouble passing a function pointer
  // Global constants and variables

    // constants
  .label STACK_BASE = $103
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
    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp(4) void *destination, __zp(2) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label destination = 4
  .label dst = 4
  .label source = 2
  .label src = 2
  .label src_end = 6
    // [89] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [90] memcpy::src#4 = (char *)memcpy::source#2
  // [91] memcpy::dst#4 = (char *)memcpy::destination#2
  // [92] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [92] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [92] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [93] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [94] return 
  rts
  // memcpy::@2
__b2:
  // [95] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [96] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [97] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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
  .label end = 4
  .label str = 2
    // memset::@1
  // [99] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [100] memset::dst#4 = (char *)memset::str#3
  // [101] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [101] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [102] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [103] return 
  rts
  // memset::@3
__b3:
  // [104] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [105] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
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

  .label gotoxy__5 = $a
  .label gotoxy__6 = $c
  .label gotoxy__7 = $c
  .label gotoxy__8 = $e
  .label gotoxy__9 = $c
  .label line_offset = $c
    // [49] if(gotoxy::y#3<$19+1) goto gotoxy::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19+1
  bcc __b2
  // [51] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [51] phi gotoxy::y#4 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [50] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [51] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [51] phi gotoxy::y#4 = gotoxy::y#3 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
  // gotoxy::@2
__b2:
  // [52] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [53] conio_cursor_y = gotoxy::y#4 -- vbuz1=vbuxx 
  stx.z conio_cursor_y
  // [54] gotoxy::$7 = (unsigned int)gotoxy::y#4 -- vwuz1=_word_vbuxx 
  txa
  sta.z gotoxy__7
  lda #0
  sta.z gotoxy__7+1
  // [55] gotoxy::$8 = gotoxy::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z gotoxy__7
  asl
  sta.z gotoxy__8
  lda.z gotoxy__7+1
  rol
  sta.z gotoxy__8+1
  asl.z gotoxy__8
  rol.z gotoxy__8+1
  // [56] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z gotoxy__9
  adc.z gotoxy__8
  sta.z gotoxy__9
  lda.z gotoxy__9+1
  adc.z gotoxy__8+1
  sta.z gotoxy__9+1
  // [57] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  asl.z line_offset
  rol.z line_offset+1
  // [58] gotoxy::$5 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z gotoxy__5
  lda.z line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z gotoxy__5+1
  // [59] conio_line_text = gotoxy::$5 -- pbuz1=pbuz2 
  lda.z gotoxy__5
  sta.z conio_line_text
  lda.z gotoxy__5+1
  sta.z conio_line_text+1
  // [60] gotoxy::$6 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z gotoxy__6
  clc
  adc #<COLORRAM
  sta.z gotoxy__6
  lda.z gotoxy__6+1
  adc #>COLORRAM
  sta.z gotoxy__6+1
  // [61] conio_line_color = gotoxy::$6 -- pbuz1=pbuz2 
  lda.z gotoxy__6
  sta.z conio_line_color
  lda.z gotoxy__6+1
  sta.z conio_line_color+1
  // gotoxy::@return
  // [62] return 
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

    // [23] cputc::c#0 = stackidx(char,cputc::OFFSET_STACK_C) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  // [24] if(cputc::c#0==' ') goto cputc::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #'\n'
  beq __b1
  // cputc::@2
  // [25] conio_line_text[conio_cursor_x] = cputc::c#0 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldy.z conio_cursor_x
  sta (conio_line_text),y
  // [26] conio_line_color[conio_cursor_x] = conio_textcolor#15 -- pbuz1_derefidx_vbuz2=vbuz3 
  lda.z conio_textcolor
  sta (conio_line_color),y
  // [27] conio_cursor_x = ++ conio_cursor_x -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_x
  // [28] if(conio_cursor_x!=$28) goto cputc::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$28
  cmp.z conio_cursor_x
  bne __breturn
  // [29] phi from cputc::@2 to cputc::@3 [phi:cputc::@2->cputc::@3]
  // cputc::@3
  // [30] call cputln
  jsr cputln
  // cputc::@return
__breturn:
  // [31] return 
  rts
  // [32] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
  // cputc::@1
__b1:
  // [33] call cputln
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

    // [63] conio_line_text = conio_line_text + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [64] conio_line_color = conio_line_color + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [65] conio_cursor_x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z conio_cursor_x
  // [66] conio_cursor_y = ++ conio_cursor_y -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_y
  // [67] call cscroll
  jsr cscroll
  // cputln::@return
  // [68] return 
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

    // [72] if(conio_cursor_y!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [73] if(0!=conio_scroll_enable#11) goto cscroll::@3 -- 0_neq_vbuz1_then_la1 
  lda.z conio_scroll_enable
  bne __b3
  // [74] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [75] call gotoxy
  // [48] phi from cscroll::@2 to gotoxy [phi:cscroll::@2->gotoxy]
  // [48] phi gotoxy::y#3 = 0 [phi:cscroll::@2->gotoxy#0] -- vbuxx=vbuc1 
  ldx #0
  jsr gotoxy
  // cscroll::@return
__breturn:
  // [76] return 
  rts
  // [77] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [78] call memcpy
  // [88] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [88] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [88] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [79] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [80] call memcpy
  // [88] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [88] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [88] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [81] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [82] call memset
  // [98] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [98] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [98] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [83] memset::c#1 = conio_textcolor#15 -- vbuxx=vbuz1 
  ldx.z conio_textcolor
  // [84] call memset
  // [98] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [98] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [98] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [85] conio_line_text = conio_line_text - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [86] conio_line_color = conio_line_color - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [87] conio_cursor_y = -- conio_cursor_y -- vbuz1=_dec_vbuz1 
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

    // [15] conio_c64_init::line#0 = *conio_c64_init::BASIC_CURSOR_LINE -- vbuxx=_deref_pbuc1 
  ldx.z BASIC_CURSOR_LINE
  // [16] if(conio_c64_init::line#0<$19) goto conio_c64_init::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b1
  // [18] phi from conio_c64_init to conio_c64_init::@1 [phi:conio_c64_init->conio_c64_init::@1]
  // [18] phi conio_c64_init::line#2 = $19-1 [phi:conio_c64_init->conio_c64_init::@1#0] -- vbuxx=vbuc1 
  ldx #$19-1
  // [17] phi from conio_c64_init to conio_c64_init::@2 [phi:conio_c64_init->conio_c64_init::@2]
  // conio_c64_init::@2
  // [18] phi from conio_c64_init::@2 to conio_c64_init::@1 [phi:conio_c64_init::@2->conio_c64_init::@1]
  // [18] phi conio_c64_init::line#2 = conio_c64_init::line#0 [phi:conio_c64_init::@2->conio_c64_init::@1#0] -- register_copy 
  // conio_c64_init::@1
__b1:
  // [19] gotoxy::y#2 = conio_c64_init::line#2
  // [20] call gotoxy
  // [48] phi from conio_c64_init::@1 to gotoxy [phi:conio_c64_init::@1->gotoxy]
  // [48] phi gotoxy::y#3 = gotoxy::y#2 [phi:conio_c64_init::@1->gotoxy#0] -- register_copy 
  jsr gotoxy
  // conio_c64_init::@return
  // [21] return 
  rts
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(void (*putc)(char), __zp($16) const char *s)
printf_str: {

    // constants

    // variables

  .label s = $16
    // [40] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [40] phi printf_str::s#3 = printf_str::s#4 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [41] printf_str::c#1 = *printf_str::s#3 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [42] printf_str::s#0 = ++ printf_str::s#3 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [43] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [44] return 
  rts
  // printf_str::@2
__b2:
  // [45] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [46] callexecute cputc  -- call_vprc1 
  jsr cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
}

    // code segment
.segment Code
  // f1
//#define __STDIO_ERROR
// void f1(__zp($18) void (*fn)())
f1: {

    // constants

    // variables

  .label fn = $10
    // [70] callexecute *f1::fn#2  -- call__deref_pprz1 
  jsr icall2
  // f1::@return
  // [71] return 
  rts
icall2:
  jmp (fn)
}

    // code segment
.segment Code
  // hello
// void hello()
hello: {

    // constants

    // variables

    // [13] call printf_str
  // [39] phi from hello to printf_str [phi:hello->printf_str]
  // [39] phi printf_str::s#4 = hello::s [phi:hello->printf_str#0] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // hello::@return
  // [14] return 
  rts
.segment Data
  s: .text "hello "
  .byte 0
}

    // code segment
.segment Code
  // world
// void world()
world: {

    // constants

    // variables

    // [10] call printf_str
  // [39] phi from world to printf_str [phi:world->printf_str]
  // [39] phi printf_str::s#4 = world::s [phi:world->printf_str#0] -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_str.s
  lda #>s
  sta.z printf_str.s+1
  jsr printf_str
  // world::@return
  // [11] return 
  rts
.segment Data
  s: .text "world!"
  .byte 0
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [35] call f1
  // [69] phi from main to f1 [phi:main->f1]
  // [69] phi f1::fn#2 = &hello [phi:main->f1#0] -- pprz1=pprc1 
  lda #<hello
  sta.z f1.fn
  lda #>hello
  sta.z f1.fn+1
  jsr f1
  // [36] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [37] call f1
  // [69] phi from main::@1 to f1 [phi:main::@1->f1]
  // [69] phi f1::fn#2 = &world [phi:main::@1->f1#0] -- pprz1=pprc1 
  lda #<world
  sta.z f1.fn
  lda #>world
  sta.z f1.fn+1
  jsr f1
  // main::@return
  // [38] return 
  rts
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
  // [34] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

