  // Commodore 64 PRG executable file
.file [name="c-types.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the different standard C types
  // Global constants and variables

    // constants
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_line_cursor = 4
    // code segment
.segment Code
  // print_str
// Print a zero-terminated string
// void print_str(__zp(4) char *str)
print_str: {

    // constants

    // variables

  .label str = 6
    // [81] phi from print_str print_str::@3 to print_str::@1 [phi:print_str/print_str::@3->print_str::@1]
  // [81] phi print_char_cursor#1 = print_char_cursor#159 [phi:print_str/print_str::@3->print_str::@1#0] -- register_copy 
  // [81] phi print_str::str#5 = print_str::str#8 [phi:print_str/print_str::@3->print_str::@1#1] -- register_copy 
  // print_str::@1
__b1:
  // [82] if(0!=*print_str::str#5) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [83] return 
  rts
  // print_str::@2
__b2:
  // [84] print_char::ch#0 = *print_str::str#5 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [85] call print_char
  // [95] phi from print_str::@2 to print_char [phi:print_str::@2->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#1 [phi:print_str::@2->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = print_char::ch#0 [phi:print_str::@2->print_char#1] -- register_copy 
  jsr print_char
  // print_str::@3
  // [86] print_str::str#0 = ++ print_str::str#5 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // print_ln
// Print a newline
// void print_ln()
print_ln: {

    // constants

    // variables

    // [106] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [106] phi print_line_cursor#21 = print_line_cursor#41 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [107] print_line_cursor#0 = print_line_cursor#21 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [108] if(print_line_cursor#0<print_char_cursor#25) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [109] return 
  rts
}

    // code segment
.segment Code
  // print_sint
// Print a signed int as HEX
// void print_sint(__zp(4) int w)
print_sint: {

    // constants

    // variables

  .label w = 6
    // [117] if(print_sint::w#10<0) goto print_sint::@1 -- vwsz1_lt_0_then_la1 
  lda.z w+1
  bmi __b1
  // [118] phi from print_sint to print_sint::@3 [phi:print_sint->print_sint::@3]
  // print_sint::@3
  // [119] call print_char
  // [95] phi from print_sint::@3 to print_char [phi:print_sint::@3->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:print_sint::@3->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = ' ' [phi:print_sint::@3->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [120] phi from print_sint::@3 print_sint::@4 to print_sint::@2 [phi:print_sint::@3/print_sint::@4->print_sint::@2]
  // [120] phi print_sint::w#7 = print_sint::w#10 [phi:print_sint::@3/print_sint::@4->print_sint::@2#0] -- register_copy 
  // print_sint::@2
__b2:
  // [121] print_uint::w#0 = (unsigned int)print_sint::w#7
  // [122] call print_uint
  // [110] phi from print_sint::@2 to print_uint [phi:print_sint::@2->print_uint]
  // [110] phi print_char_cursor#147 = print_char_cursor#25 [phi:print_sint::@2->print_uint#0] -- register_copy 
  // [110] phi print_uint::w#5 = print_uint::w#0 [phi:print_sint::@2->print_uint#1] -- register_copy 
  jsr print_uint
  // print_sint::@return
  // [123] return 
  rts
  // [124] phi from print_sint to print_sint::@1 [phi:print_sint->print_sint::@1]
  // print_sint::@1
__b1:
  // [125] call print_char
  // [95] phi from print_sint::@1 to print_char [phi:print_sint::@1->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:print_sint::@1->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = '-' [phi:print_sint::@1->print_char#1] -- vbuaa=vbuc1 
  lda #'-'
  jsr print_char
  // print_sint::@4
  // [126] print_sint::w#0 = - print_sint::w#10 -- vwsz1=_neg_vwsz1 
  lda #0
  sec
  sbc.z w
  sta.z w
  lda #0
  sbc.z w+1
  sta.z w+1
  jmp __b2
}

    // code segment
.segment Code
  // print_schar
// Print a signed char as HEX
// void print_schar(signed char b)
print_schar: {

    // constants
  .const b = -testChar.s

    // variables

    // [100] phi from print_schar to print_schar::@1 [phi:print_schar->print_schar::@1]
  // print_schar::@1
  // [101] call print_char
  // [95] phi from print_schar::@1 to print_char [phi:print_schar::@1->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:print_schar::@1->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = '-' [phi:print_schar::@1->print_char#1] -- vbuaa=vbuc1 
  lda #'-'
  jsr print_char
  // [102] phi from print_schar::@1 to print_schar::@2 [phi:print_schar::@1->print_schar::@2]
  // print_schar::@2
  // [103] call print_uchar
  // [87] phi from print_schar::@2 to print_uchar [phi:print_schar::@2->print_uchar]
  // [87] phi print_char_cursor#152 = print_char_cursor#25 [phi:print_schar::@2->print_uchar#0] -- register_copy 
  // [87] phi print_uchar::b#5 = (char)print_schar::b#0 [phi:print_schar::@2->print_uchar#1] -- vbuxx=vbuc1 
  ldx #b
  jsr print_uchar
  // print_schar::@return
  // [104] return 
  rts
}

    // code segment
.segment Code
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp(4) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = 6
    // [111] print_uchar::b#1 = byte1  print_uint::w#5 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [112] call print_uchar
  // [87] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [87] phi print_char_cursor#152 = print_char_cursor#147 [phi:print_uint->print_uchar#0] -- register_copy 
  // [87] phi print_uchar::b#5 = print_uchar::b#1 [phi:print_uint->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [113] print_uchar::b#2 = byte0  print_uint::w#5 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [114] call print_uchar
  // [87] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [87] phi print_char_cursor#152 = print_char_cursor#25 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  // [87] phi print_uchar::b#5 = print_uchar::b#2 [phi:print_uint::@1->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [115] return 
  rts
}

    // code segment
.segment Code
  // print_ulong
// Print a unsigned long as HEX
// void print_ulong(__zp(8) unsigned long dw)
print_ulong: {

    // constants

    // variables

  .label dw = 8
    // [128] print_uint::w#1 = word1  print_ulong::dw#2 -- vwuz1=_word1_vduz2 
  lda.z dw+2
  sta.z print_uint.w
  lda.z dw+3
  sta.z print_uint.w+1
  // [129] call print_uint
  // [110] phi from print_ulong to print_uint [phi:print_ulong->print_uint]
  // [110] phi print_char_cursor#147 = print_char_cursor#148 [phi:print_ulong->print_uint#0] -- register_copy 
  // [110] phi print_uint::w#5 = print_uint::w#1 [phi:print_ulong->print_uint#1] -- register_copy 
  jsr print_uint
  // print_ulong::@1
  // [130] print_uint::w#2 = word0  print_ulong::dw#2 -- vwuz1=_word0_vduz2 
  lda.z dw
  sta.z print_uint.w
  lda.z dw+1
  sta.z print_uint.w+1
  // [131] call print_uint
  // [110] phi from print_ulong::@1 to print_uint [phi:print_ulong::@1->print_uint]
  // [110] phi print_char_cursor#147 = print_char_cursor#25 [phi:print_ulong::@1->print_uint#0] -- register_copy 
  // [110] phi print_uint::w#5 = print_uint::w#2 [phi:print_ulong::@1->print_uint#1] -- register_copy 
  jsr print_uint
  // print_ulong::@return
  // [132] return 
  rts
}

    // code segment
.segment Code
  // print_slong
// Print a signed long as HEX
// void print_slong(__zp(8) long dw)
print_slong: {

    // constants

    // variables

  .label dw = 8
    // [134] if(print_slong::dw#3<0) goto print_slong::@1 -- vdsz1_lt_0_then_la1 
  lda.z dw+3
  bmi __b1
  // [135] phi from print_slong to print_slong::@3 [phi:print_slong->print_slong::@3]
  // print_slong::@3
  // [136] call print_char
  // [95] phi from print_slong::@3 to print_char [phi:print_slong::@3->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:print_slong::@3->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = ' ' [phi:print_slong::@3->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [137] phi from print_slong::@3 print_slong::@4 to print_slong::@2 [phi:print_slong::@3/print_slong::@4->print_slong::@2]
  // [137] phi print_slong::dw#5 = print_slong::dw#3 [phi:print_slong::@3/print_slong::@4->print_slong::@2#0] -- register_copy 
  // print_slong::@2
__b2:
  // [138] print_ulong::dw#0 = (unsigned long)print_slong::dw#5
  // [139] call print_ulong
  // [127] phi from print_slong::@2 to print_ulong [phi:print_slong::@2->print_ulong]
  // [127] phi print_char_cursor#148 = print_char_cursor#25 [phi:print_slong::@2->print_ulong#0] -- register_copy 
  // [127] phi print_ulong::dw#2 = print_ulong::dw#0 [phi:print_slong::@2->print_ulong#1] -- register_copy 
  jsr print_ulong
  // print_slong::@return
  // [140] return 
  rts
  // [141] phi from print_slong to print_slong::@1 [phi:print_slong->print_slong::@1]
  // print_slong::@1
__b1:
  // [142] call print_char
  // [95] phi from print_slong::@1 to print_char [phi:print_slong::@1->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:print_slong::@1->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = '-' [phi:print_slong::@1->print_char#1] -- vbuaa=vbuc1 
  lda #'-'
  jsr print_char
  // print_slong::@4
  // [143] print_slong::dw#0 = - print_slong::dw#3 -- vdsz1=_neg_vdsz1 
  sec
  lda.z dw
  eor #$ff
  adc #0
  sta.z dw
  lda.z dw+1
  eor #$ff
  adc #0
  sta.z dw+1
  lda.z dw+2
  eor #$ff
  adc #0
  sta.z dw+2
  lda.z dw+3
  eor #$ff
  adc #0
  sta.z dw+3
  jmp __b2
}

    // code segment
.segment Code
  // print_uchar
// Print a char as HEX
// void print_uchar(__register(X) char b)
print_uchar: {

    // constants

    // variables

    // [88] print_uchar::$0 = print_uchar::b#5 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [89] print_char::ch#7 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [90] call print_char
// Table of hexadecimal digits
  // [95] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#152 [phi:print_uchar->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = print_char::ch#7 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [91] print_uchar::$2 = print_uchar::b#5 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [92] print_char::ch#8 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [93] call print_char
  // [95] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = print_char::ch#8 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [94] return 
  rts
}

    // code segment
.segment Code
  // print_char
// Print a single char
// void print_char(__register(A) char ch)
print_char: {

    // constants

    // variables

    // [96] *print_char_cursor#95 = print_char::ch#17 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [97] print_char_cursor#25 = ++ print_char_cursor#95 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [98] return 
  rts
}

    // code segment
.segment Code
  // print_cls
// Clear the screen. Also resets current line/char cursor.
// void print_cls()
print_cls: {

    // constants

    // variables

    // [12] call memset
  // [74] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [13] return 
  rts
}

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(void *str, char c, unsigned int num)
memset: {

    // constants
  .const c = ' '
  .const num = $3e8
  .label str = print_screen
  .label end = str+num

    // variables

  .label dst = 6
    // [75] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [75] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [76] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [77] return 
  rts
  // memset::@2
__b2:
  // [78] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [79] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [75] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [75] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print_cls
  // [11] phi from main to print_cls [phi:main->print_cls]
  jsr print_cls
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call testChar
  // [14] phi from main::@1 to testChar [phi:main::@1->testChar]
  jsr testChar
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call testShort
  jsr testShort
  // [6] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [7] call testInt
  jsr testInt
  // [8] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [9] call testLong
  jsr testLong
  // main::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // testChar
// void testChar()
testChar: {

    // constants
  .const u = $e
  .const n = $e
  .label s = -$e

    // variables

    // [15] call print_str
  // [80] phi from testChar to print_str [phi:testChar->print_str]
  // [80] phi print_char_cursor#159 = print_screen#0 [phi:testChar->print_str#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [80] phi print_str::str#8 = testChar::str [phi:testChar->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // [16] phi from testChar to testChar::@1 [phi:testChar->testChar::@1]
  // testChar::@1
  // [17] call print_uchar
  // [87] phi from testChar::@1 to print_uchar [phi:testChar::@1->print_uchar]
  // [87] phi print_char_cursor#152 = print_char_cursor#1 [phi:testChar::@1->print_uchar#0] -- register_copy 
  // [87] phi print_uchar::b#5 = testChar::u [phi:testChar::@1->print_uchar#1] -- vbuxx=vbuc1 
  ldx #u
  jsr print_uchar
  // [18] phi from testChar::@1 to testChar::@2 [phi:testChar::@1->testChar::@2]
  // testChar::@2
  // [19] call print_char
  // [95] phi from testChar::@2 to print_char [phi:testChar::@2->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:testChar::@2->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = ' ' [phi:testChar::@2->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [20] phi from testChar::@2 to testChar::@3 [phi:testChar::@2->testChar::@3]
  // testChar::@3
  // [21] call print_uchar
  // [87] phi from testChar::@3 to print_uchar [phi:testChar::@3->print_uchar]
  // [87] phi print_char_cursor#152 = print_char_cursor#25 [phi:testChar::@3->print_uchar#0] -- register_copy 
  // [87] phi print_uchar::b#5 = testChar::n [phi:testChar::@3->print_uchar#1] -- vbuxx=vbuc1 
  ldx #n
  jsr print_uchar
  // [22] phi from testChar::@3 to testChar::@4 [phi:testChar::@3->testChar::@4]
  // testChar::@4
  // [23] call print_char
  // [95] phi from testChar::@4 to print_char [phi:testChar::@4->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:testChar::@4->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = ' ' [phi:testChar::@4->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [24] phi from testChar::@4 to testChar::@5 [phi:testChar::@4->testChar::@5]
  // testChar::@5
  // [25] call print_schar
  // [99] phi from testChar::@5 to print_schar [phi:testChar::@5->print_schar]
  jsr print_schar
  // [26] phi from testChar::@5 to testChar::@6 [phi:testChar::@5->testChar::@6]
  // testChar::@6
  // [27] call print_ln
  // [105] phi from testChar::@6 to print_ln [phi:testChar::@6->print_ln]
  // [105] phi print_line_cursor#41 = print_screen#0 [phi:testChar::@6->print_ln#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  jsr print_ln
  // testChar::@return
  // [28] return 
  rts
.segment Data
  str: .text "char: "
  .byte 0
}

    // code segment
.segment Code
  // testShort
// void testShort()
testShort: {

    // constants
  .const u = $578
  .const n = -$578
  .const s = -$578

    // variables

    // [29] print_char_cursor#165 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [30] call print_str
  // [80] phi from testShort to print_str [phi:testShort->print_str]
  // [80] phi print_char_cursor#159 = print_char_cursor#165 [phi:testShort->print_str#0] -- register_copy 
  // [80] phi print_str::str#8 = testShort::str [phi:testShort->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // [31] phi from testShort to testShort::@1 [phi:testShort->testShort::@1]
  // testShort::@1
  // [32] call print_uint
  // [110] phi from testShort::@1 to print_uint [phi:testShort::@1->print_uint]
  // [110] phi print_char_cursor#147 = print_char_cursor#1 [phi:testShort::@1->print_uint#0] -- register_copy 
  // [110] phi print_uint::w#5 = testShort::u [phi:testShort::@1->print_uint#1] -- vwuz1=vwuc1 
  lda #<u
  sta.z print_uint.w
  lda #>u
  sta.z print_uint.w+1
  jsr print_uint
  // [33] phi from testShort::@1 to testShort::@2 [phi:testShort::@1->testShort::@2]
  // testShort::@2
  // [34] call print_char
  // [95] phi from testShort::@2 to print_char [phi:testShort::@2->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:testShort::@2->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = ' ' [phi:testShort::@2->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [35] phi from testShort::@2 to testShort::@3 [phi:testShort::@2->testShort::@3]
  // testShort::@3
  // [36] call print_sint
  // [116] phi from testShort::@3 to print_sint [phi:testShort::@3->print_sint]
  // [116] phi print_sint::w#10 = testShort::n [phi:testShort::@3->print_sint#0] -- vwsz1=vwsc1 
  lda #<n
  sta.z print_sint.w
  lda #>n
  sta.z print_sint.w+1
  jsr print_sint
  // [37] phi from testShort::@3 to testShort::@4 [phi:testShort::@3->testShort::@4]
  // testShort::@4
  // [38] call print_char
  // [95] phi from testShort::@4 to print_char [phi:testShort::@4->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:testShort::@4->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = ' ' [phi:testShort::@4->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [39] phi from testShort::@4 to testShort::@5 [phi:testShort::@4->testShort::@5]
  // testShort::@5
  // [40] call print_sint
  // [116] phi from testShort::@5 to print_sint [phi:testShort::@5->print_sint]
  // [116] phi print_sint::w#10 = testShort::s [phi:testShort::@5->print_sint#0] -- vwsz1=vwsc1 
  lda #<s
  sta.z print_sint.w
  lda #>s
  sta.z print_sint.w+1
  jsr print_sint
  // [41] phi from testShort::@5 to testShort::@6 [phi:testShort::@5->testShort::@6]
  // testShort::@6
  // [42] call print_ln
  // [105] phi from testShort::@6 to print_ln [phi:testShort::@6->print_ln]
  // [105] phi print_line_cursor#41 = print_line_cursor#0 [phi:testShort::@6->print_ln#0] -- register_copy 
  jsr print_ln
  // testShort::@return
  // [43] return 
  rts
.segment Data
  str: .text "short: "
  .byte 0
}

    // code segment
.segment Code
  // testInt
// void testInt()
testInt: {

    // constants
  .const u = $578
  .const n = -$578
  .const s = -$578

    // variables

    // [44] print_char_cursor#163 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [45] call print_str
  // [80] phi from testInt to print_str [phi:testInt->print_str]
  // [80] phi print_char_cursor#159 = print_char_cursor#163 [phi:testInt->print_str#0] -- register_copy 
  // [80] phi print_str::str#8 = testInt::str [phi:testInt->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // [46] phi from testInt to testInt::@1 [phi:testInt->testInt::@1]
  // testInt::@1
  // [47] call print_uint
  // [110] phi from testInt::@1 to print_uint [phi:testInt::@1->print_uint]
  // [110] phi print_char_cursor#147 = print_char_cursor#1 [phi:testInt::@1->print_uint#0] -- register_copy 
  // [110] phi print_uint::w#5 = testInt::u [phi:testInt::@1->print_uint#1] -- vwuz1=vwuc1 
  lda #<u
  sta.z print_uint.w
  lda #>u
  sta.z print_uint.w+1
  jsr print_uint
  // [48] phi from testInt::@1 to testInt::@2 [phi:testInt::@1->testInt::@2]
  // testInt::@2
  // [49] call print_char
  // [95] phi from testInt::@2 to print_char [phi:testInt::@2->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:testInt::@2->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = ' ' [phi:testInt::@2->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [50] phi from testInt::@2 to testInt::@3 [phi:testInt::@2->testInt::@3]
  // testInt::@3
  // [51] call print_sint
  // [116] phi from testInt::@3 to print_sint [phi:testInt::@3->print_sint]
  // [116] phi print_sint::w#10 = testInt::n [phi:testInt::@3->print_sint#0] -- vwsz1=vwsc1 
  lda #<n
  sta.z print_sint.w
  lda #>n
  sta.z print_sint.w+1
  jsr print_sint
  // [52] phi from testInt::@3 to testInt::@4 [phi:testInt::@3->testInt::@4]
  // testInt::@4
  // [53] call print_char
  // [95] phi from testInt::@4 to print_char [phi:testInt::@4->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:testInt::@4->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = ' ' [phi:testInt::@4->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [54] phi from testInt::@4 to testInt::@5 [phi:testInt::@4->testInt::@5]
  // testInt::@5
  // [55] call print_sint
  // [116] phi from testInt::@5 to print_sint [phi:testInt::@5->print_sint]
  // [116] phi print_sint::w#10 = testInt::s [phi:testInt::@5->print_sint#0] -- vwsz1=vwsc1 
  lda #<s
  sta.z print_sint.w
  lda #>s
  sta.z print_sint.w+1
  jsr print_sint
  // [56] phi from testInt::@5 to testInt::@6 [phi:testInt::@5->testInt::@6]
  // testInt::@6
  // [57] call print_ln
  // [105] phi from testInt::@6 to print_ln [phi:testInt::@6->print_ln]
  // [105] phi print_line_cursor#41 = print_line_cursor#0 [phi:testInt::@6->print_ln#0] -- register_copy 
  jsr print_ln
  // testInt::@return
  // [58] return 
  rts
.segment Data
  str: .text "int: "
  .byte 0
}

    // code segment
.segment Code
  // testLong
// void testLong()
testLong: {

    // constants
  .const u = $222e0
  .const n = -$222e0
  .const s = -$222e0

    // variables

    // [59] print_char_cursor#164 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [60] call print_str
  // [80] phi from testLong to print_str [phi:testLong->print_str]
  // [80] phi print_char_cursor#159 = print_char_cursor#164 [phi:testLong->print_str#0] -- register_copy 
  // [80] phi print_str::str#8 = testLong::str [phi:testLong->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // [61] phi from testLong to testLong::@1 [phi:testLong->testLong::@1]
  // testLong::@1
  // [62] call print_ulong
  // [127] phi from testLong::@1 to print_ulong [phi:testLong::@1->print_ulong]
  // [127] phi print_char_cursor#148 = print_char_cursor#1 [phi:testLong::@1->print_ulong#0] -- register_copy 
  // [127] phi print_ulong::dw#2 = testLong::u [phi:testLong::@1->print_ulong#1] -- vduz1=vduc1 
  lda #<u
  sta.z print_ulong.dw
  lda #>u
  sta.z print_ulong.dw+1
  lda #<u>>$10
  sta.z print_ulong.dw+2
  lda #>u>>$10
  sta.z print_ulong.dw+3
  jsr print_ulong
  // [63] phi from testLong::@1 to testLong::@2 [phi:testLong::@1->testLong::@2]
  // testLong::@2
  // [64] call print_char
  // [95] phi from testLong::@2 to print_char [phi:testLong::@2->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:testLong::@2->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = ' ' [phi:testLong::@2->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [65] phi from testLong::@2 to testLong::@3 [phi:testLong::@2->testLong::@3]
  // testLong::@3
  // [66] call print_slong
  // [133] phi from testLong::@3 to print_slong [phi:testLong::@3->print_slong]
  // [133] phi print_slong::dw#3 = testLong::n [phi:testLong::@3->print_slong#0] -- vdsz1=vdsc1 
  lda #<n
  sta.z print_slong.dw
  lda #>n
  sta.z print_slong.dw+1
  lda #<n>>$10
  sta.z print_slong.dw+2
  lda #>n>>$10
  sta.z print_slong.dw+3
  jsr print_slong
  // [67] phi from testLong::@3 to testLong::@4 [phi:testLong::@3->testLong::@4]
  // testLong::@4
  // [68] call print_char
  // [95] phi from testLong::@4 to print_char [phi:testLong::@4->print_char]
  // [95] phi print_char_cursor#95 = print_char_cursor#25 [phi:testLong::@4->print_char#0] -- register_copy 
  // [95] phi print_char::ch#17 = ' ' [phi:testLong::@4->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [69] phi from testLong::@4 to testLong::@5 [phi:testLong::@4->testLong::@5]
  // testLong::@5
  // [70] call print_slong
  // [133] phi from testLong::@5 to print_slong [phi:testLong::@5->print_slong]
  // [133] phi print_slong::dw#3 = testLong::s [phi:testLong::@5->print_slong#0] -- vdsz1=vdsc1 
  lda #<s
  sta.z print_slong.dw
  lda #>s
  sta.z print_slong.dw+1
  lda #<s>>$10
  sta.z print_slong.dw+2
  lda #>s>>$10
  sta.z print_slong.dw+3
  jsr print_slong
  // [71] phi from testLong::@5 to testLong::@6 [phi:testLong::@5->testLong::@6]
  // testLong::@6
  // [72] call print_ln
  // [105] phi from testLong::@6 to print_ln [phi:testLong::@6->print_ln]
  // [105] phi print_line_cursor#41 = print_line_cursor#0 [phi:testLong::@6->print_ln#0] -- register_copy 
  jsr print_ln
  // testLong::@return
  // [73] return 
  rts
.segment Data
  str: .text "long: "
  .byte 0
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"

