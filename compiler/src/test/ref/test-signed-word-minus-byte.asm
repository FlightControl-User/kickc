  // Commodore 64 PRG executable file
.file [name="test-signed-word-minus-byte.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests subtracting bytes from signed words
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

    // [36] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [36] phi print_line_cursor#10 = print_line_cursor#21 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [37] print_line_cursor#0 = print_line_cursor#10 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [38] if(print_line_cursor#0<print_char_cursor#12) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [39] return 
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
    // [21] if(print_sint::w#3<0) goto print_sint::@1 -- vwsz1_lt_0_then_la1 
  lda.z w+1
  bmi __b1
  // [22] phi from print_sint to print_sint::@3 [phi:print_sint->print_sint::@3]
  // print_sint::@3
  // [23] call print_char
  // [31] phi from print_sint::@3 to print_char [phi:print_sint::@3->print_char]
  // [31] phi print_char_cursor#37 = print_char_cursor#49 [phi:print_sint::@3->print_char#0] -- register_copy 
  // [31] phi print_char::ch#5 = ' ' [phi:print_sint::@3->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [24] phi from print_sint::@3 print_sint::@4 to print_sint::@2 [phi:print_sint::@3/print_sint::@4->print_sint::@2]
  // [24] phi print_sint::w#5 = print_sint::w#3 [phi:print_sint::@3/print_sint::@4->print_sint::@2#0] -- register_copy 
  // print_sint::@2
__b2:
  // [25] print_uint::w#0 = (unsigned int)print_sint::w#5
  // [26] call print_uint
  jsr print_uint
  // print_sint::@return
  // [27] return 
  rts
  // [28] phi from print_sint to print_sint::@1 [phi:print_sint->print_sint::@1]
  // print_sint::@1
__b1:
  // [29] call print_char
  // [31] phi from print_sint::@1 to print_char [phi:print_sint::@1->print_char]
  // [31] phi print_char_cursor#37 = print_char_cursor#49 [phi:print_sint::@1->print_char#0] -- register_copy 
  // [31] phi print_char::ch#5 = '-' [phi:print_sint::@1->print_char#1] -- vbuaa=vbuc1 
  lda #'-'
  jsr print_char
  // print_sint::@4
  // [30] print_sint::w#0 = - print_sint::w#3 -- vwsz1=_neg_vwsz1 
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
    // [46] print_uchar::b#0 = byte1  print_uint::w#0 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [47] call print_uchar
  // [51] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [51] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_uint->print_uchar#0] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [48] print_uchar::b#1 = byte0  print_uint::w#0 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [49] call print_uchar
  // [51] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [51] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [50] return 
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

    // [52] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [53] print_char::ch#2 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [54] call print_char
// Table of hexadecimal digits
  // [31] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [31] phi print_char_cursor#37 = print_char_cursor#12 [phi:print_uchar->print_char#0] -- register_copy 
  // [31] phi print_char::ch#5 = print_char::ch#2 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [55] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [56] print_char::ch#3 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [57] call print_char
  // [31] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [31] phi print_char_cursor#37 = print_char_cursor#12 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [31] phi print_char::ch#5 = print_char::ch#3 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [58] return 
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

    // [32] *print_char_cursor#37 = print_char::ch#5 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [33] print_char_cursor#12 = ++ print_char_cursor#37 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [34] return 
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

    // [18] call memset
  // [40] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [19] return 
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
    // [41] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [41] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [42] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [43] return 
  rts
  // memset::@2
__b2:
  // [44] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [45] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [41] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [41] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 8
  .label w1 = 9
  .label w2 = $b
    // [1] call print_cls
  // [17] phi from main to print_cls [phi:main->print_cls]
  jsr print_cls
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [2] phi print_line_cursor#21 = print_screen#0 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [2] phi print_char_cursor#55 = print_screen#0 [phi:main->main::@1#2] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [2] phi main::w1#2 = $4d2 [phi:main->main::@1#3] -- vwsz1=vwsc1 
  lda #<$4d2
  sta.z w1
  lda #>$4d2
  sta.z w1+1
  // main::@1
__b1:
  // [3] main::w2#0 = main::w1#2 - $5b -- vwsz1=vwsz2_minus_vbsc1 
  lda.z w1
  sec
  sbc #$5b
  sta.z w2
  lda.z w1+1
  sbc #>$5b
  sta.z w2+1
  // [4] main::w1#1 = main::w2#0 - $29 -- vwsz1=vwsz2_minus_vbsc1 
  lda.z w2
  sec
  sbc #$29
  sta.z w1
  lda.z w2+1
  sbc #>$29
  sta.z w1+1
  // [5] print_sint::w#1 = main::w1#1 -- vwsz1=vwsz2 
  lda.z w1
  sta.z print_sint.w
  lda.z w1+1
  sta.z print_sint.w+1
  // [6] call print_sint
  // [20] phi from main::@1 to print_sint [phi:main::@1->print_sint]
  // [20] phi print_char_cursor#49 = print_char_cursor#55 [phi:main::@1->print_sint#0] -- register_copy 
  // [20] phi print_sint::w#3 = print_sint::w#1 [phi:main::@1->print_sint#1] -- register_copy 
  jsr print_sint
  // [7] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [8] call print_char
  // [31] phi from main::@2 to print_char [phi:main::@2->print_char]
  // [31] phi print_char_cursor#37 = print_char_cursor#12 [phi:main::@2->print_char#0] -- register_copy 
  // [31] phi print_char::ch#5 = ' ' [phi:main::@2->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // main::@3
  // [9] print_sint::w#2 = main::w2#0 -- vwsz1=vwsz2 
  lda.z w2
  sta.z print_sint.w
  lda.z w2+1
  sta.z print_sint.w+1
  // [10] call print_sint
  // [20] phi from main::@3 to print_sint [phi:main::@3->print_sint]
  // [20] phi print_char_cursor#49 = print_char_cursor#12 [phi:main::@3->print_sint#0] -- register_copy 
  // [20] phi print_sint::w#3 = print_sint::w#2 [phi:main::@3->print_sint#1] -- register_copy 
  jsr print_sint
  // [11] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [12] call print_ln
  // [35] phi from main::@4 to print_ln [phi:main::@4->print_ln]
  jsr print_ln
  // main::@5
  // [13] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [14] if(main::i#1!=$b) goto main::@6 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z i
  bne __b6
  // main::@return
  // [15] return 
  rts
  // main::@6
__b6:
  // [16] print_char_cursor#65 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [2] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [2] phi main::i#2 = main::i#1 [phi:main::@6->main::@1#0] -- register_copy 
  // [2] phi print_line_cursor#21 = print_line_cursor#0 [phi:main::@6->main::@1#1] -- register_copy 
  // [2] phi print_char_cursor#55 = print_char_cursor#65 [phi:main::@6->main::@1#2] -- register_copy 
  // [2] phi main::w1#2 = main::w1#1 [phi:main::@6->main::@1#3] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"

