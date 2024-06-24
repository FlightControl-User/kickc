  // Commodore 64 PRG executable file
.file [name="signed-indexed-subtract.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that signed indexed subtract works as intended
  // Global constants and variables

    // constants
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_line_cursor = 4
    // code segment
.segment Code
  // print_ln
// Print a newline
// void print_ln()
print_ln: {

    // constants

    // variables

    // [40] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [40] phi print_line_cursor#10 = print_line_cursor#21 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [41] print_line_cursor#0 = print_line_cursor#10 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [42] if(print_line_cursor#0<print_char_cursor#12) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [43] return 
  rts
}

    // code segment
.segment Code
  // print_sint
// Print a signed int as HEX
// void print_sint(__zp(6) int w)
print_sint: {

    // constants

    // variables

  .label w = 6
    // [29] if(print_sint::w#1<0) goto print_sint::@1 -- vwsz1_lt_0_then_la1 
  lda.z w+1
  bmi __b1
  // [30] phi from print_sint to print_sint::@3 [phi:print_sint->print_sint::@3]
  // print_sint::@3
  // [31] call print_char
  // [50] phi from print_sint::@3 to print_char [phi:print_sint::@3->print_char]
  // [50] phi print_char_cursor#35 = print_char_cursor#51 [phi:print_sint::@3->print_char#0] -- register_copy 
  // [50] phi print_char::ch#4 = ' ' [phi:print_sint::@3->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [32] phi from print_sint::@3 print_sint::@4 to print_sint::@2 [phi:print_sint::@3/print_sint::@4->print_sint::@2]
  // [32] phi print_sint::w#4 = print_sint::w#1 [phi:print_sint::@3/print_sint::@4->print_sint::@2#0] -- register_copy 
  // print_sint::@2
__b2:
  // [33] print_uint::w#0 = (unsigned int)print_sint::w#4
  // [34] call print_uint
  jsr print_uint
  // print_sint::@return
  // [35] return 
  rts
  // [36] phi from print_sint to print_sint::@1 [phi:print_sint->print_sint::@1]
  // print_sint::@1
__b1:
  // [37] call print_char
  // [50] phi from print_sint::@1 to print_char [phi:print_sint::@1->print_char]
  // [50] phi print_char_cursor#35 = print_char_cursor#51 [phi:print_sint::@1->print_char#0] -- register_copy 
  // [50] phi print_char::ch#4 = '-' [phi:print_sint::@1->print_char#1] -- vbuaa=vbuc1 
  lda #'-'
  jsr print_char
  // print_sint::@4
  // [38] print_sint::w#0 = - print_sint::w#1 -- vwsz1=_neg_vwsz1 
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
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp(6) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = 6
    // [54] print_uchar::b#0 = byte1  print_uint::w#0 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [55] call print_uchar
  // [59] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [59] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_uint->print_uchar#0] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [56] print_uchar::b#1 = byte0  print_uint::w#0 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [57] call print_uchar
  // [59] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [59] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [58] return 
  rts
}

    // code segment
.segment Code
  // print_uchar
// Print a char as HEX
// void print_uchar(__register(X) char b)
print_uchar: {

    // constants

    // variables

    // [60] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [61] print_char::ch#2 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [62] call print_char
// Table of hexadecimal digits
  // [50] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [50] phi print_char_cursor#35 = print_char_cursor#12 [phi:print_uchar->print_char#0] -- register_copy 
  // [50] phi print_char::ch#4 = print_char::ch#2 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [63] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [64] print_char::ch#3 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [65] call print_char
  // [50] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [50] phi print_char_cursor#35 = print_char_cursor#12 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [50] phi print_char::ch#4 = print_char::ch#3 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [66] return 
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

    // [51] *print_char_cursor#35 = print_char::ch#4 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [52] print_char_cursor#12 = ++ print_char_cursor#35 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [53] return 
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

    // [27] call memset
  // [44] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [28] return 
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
    // [45] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [45] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [46] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [47] return 
  rts
  // memset::@2
__b2:
  // [48] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [49] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [45] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [45] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label j = 8
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@6->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] sub::idx#0 = main::i#2 -- vbuaa=vbuyy 
  tya
  // [3] call sub
  // [22] phi from main::@1 to sub [phi:main::@1->sub]
  // [22] phi sub::s#3 = $80 [phi:main::@1->sub#0] -- vbuxx=vbuc1 
  ldx #$80
  // [22] phi sub::idx#3 = sub::idx#0 [phi:main::@1->sub#1] -- register_copy 
  jsr sub
  // main::@4
  // [4] sub::idx#1 = main::i#2 -- vbuaa=vbuyy 
  tya
  // [5] call sub
  // [22] phi from main::@4 to sub [phi:main::@4->sub]
  // [22] phi sub::s#3 = $40 [phi:main::@4->sub#0] -- vbuxx=vbuc1 
  ldx #$40
  // [22] phi sub::idx#3 = sub::idx#1 [phi:main::@4->sub#1] -- register_copy 
  jsr sub
  // main::@5
  // [6] sub::idx#2 = main::i#2 -- vbuaa=vbuyy 
  tya
  // [7] call sub
  // [22] phi from main::@5 to sub [phi:main::@5->sub]
  // [22] phi sub::s#3 = $40 [phi:main::@5->sub#0] -- vbuxx=vbuc1 
  ldx #$40
  // [22] phi sub::idx#3 = sub::idx#2 [phi:main::@5->sub#1] -- register_copy 
  jsr sub
  // main::@6
  // [8] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [9] if(main::i#1!=9) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #9
  bne __b1
  // [10] phi from main::@6 to main::@2 [phi:main::@6->main::@2]
  // main::@2
  // [11] call print_cls
  // [26] phi from main::@2 to print_cls [phi:main::@2->print_cls]
  jsr print_cls
  // [12] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [12] phi print_line_cursor#21 = print_screen#0 [phi:main::@2->main::@3#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [12] phi print_char_cursor#51 = print_screen#0 [phi:main::@2->main::@3#1] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [12] phi main::j#2 = 0 [phi:main::@2->main::@3#2] -- vbuz1=vbuc1 
  lda #0
  sta.z j
  // main::@3
__b3:
  // [13] main::$8 = main::j#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z j
  asl
  // [14] print_sint::w#1 = words[main::$8] -- vwsz1=pwsc1_derefidx_vbuaa 
  tay
  lda words,y
  sta.z print_sint.w
  lda words+1,y
  sta.z print_sint.w+1
  // [15] call print_sint
  jsr print_sint
  // [16] phi from main::@3 to main::@7 [phi:main::@3->main::@7]
  // main::@7
  // [17] call print_ln
  // [39] phi from main::@7 to print_ln [phi:main::@7->print_ln]
  jsr print_ln
  // main::@8
  // [18] main::j#1 = ++ main::j#2 -- vbuz1=_inc_vbuz1 
  inc.z j
  // [19] if(main::j#1!=9) goto main::@9 -- vbuz1_neq_vbuc1_then_la1 
  lda #9
  cmp.z j
  bne __b9
  // main::@return
  // [20] return 
  rts
  // main::@9
__b9:
  // [21] print_char_cursor#63 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [12] phi from main::@9 to main::@3 [phi:main::@9->main::@3]
  // [12] phi print_line_cursor#21 = print_line_cursor#0 [phi:main::@9->main::@3#0] -- register_copy 
  // [12] phi print_char_cursor#51 = print_char_cursor#63 [phi:main::@9->main::@3#1] -- register_copy 
  // [12] phi main::j#2 = main::j#1 [phi:main::@9->main::@3#2] -- register_copy 
  jmp __b3
}

    // code segment
.segment Code
  // sub
// void sub(__register(A) char idx, __register(X) char s)
sub: {

    // constants

    // variables

    // [23] sub::$0 = sub::idx#3 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // [24] words[sub::$0] = words[sub::$0] - sub::s#3 -- pwsc1_derefidx_vbuaa=pwsc1_derefidx_vbuaa_minus_vbuxx 
  stx.z $ff
  tax
  lda words,x
  sec
  sbc.z $ff
  sta words,x
  bcs !+
  dec words+1,x
!:
  // sub::@return
  // [25] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"
.segment Data
  words: .word -$6000, -$600, -$60, -6, 0, 6, $60, $600, $6000

