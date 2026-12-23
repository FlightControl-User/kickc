  // Commodore 64 PRG executable file
.file [name="euclid-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/*
 * Find greatest common denominator using subtraction-based Euclidian algorithm
 * See https://en.wikipedia.org/wiki/Euclidean_algorithm
 * Based on facebook post from
 */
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

    // [62] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [62] phi print_line_cursor#17 = print_line_cursor#35 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [63] print_line_cursor#0 = print_line_cursor#17 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [64] if(print_line_cursor#0<print_char_cursor#33) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [65] return 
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

    // [43] print_uchar::$0 = print_uchar::b#3 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [44] print_char::ch#0 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [45] call print_char
// Table of hexadecimal digits
  // [50] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [50] phi print_char_cursor#32 = print_char_cursor#53 [phi:print_uchar->print_char#0] -- register_copy 
  // [50] phi print_char::ch#4 = print_char::ch#0 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [46] print_uchar::$2 = print_uchar::b#3 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [47] print_char::ch#1 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [48] call print_char
  // [50] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [50] phi print_char_cursor#32 = print_char_cursor#33 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [50] phi print_char::ch#4 = print_char::ch#1 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [49] return 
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

    // [51] *print_char_cursor#32 = print_char::ch#4 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [52] print_char_cursor#33 = ++ print_char_cursor#32 -- pbuz1=_inc_pbuz1 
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

    // [16] call memset
  // [36] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [17] return 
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
    // [37] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [37] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [38] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [39] return 
  rts
  // memset::@2
__b2:
  // [40] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [41] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [37] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [37] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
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
  // [15] phi from main to print_cls [phi:main->print_cls]
  jsr print_cls
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print_euclid
  // [18] phi from main::@1 to print_euclid [phi:main::@1->print_euclid]
  // [18] phi print_line_cursor#35 = print_screen#0 [phi:main::@1->print_euclid#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [18] phi print_euclid::b#10 = 2 [phi:main::@1->print_euclid#1] -- vbuz1=vbuc1 
  lda #2
  sta.z print_euclid.b
  // [18] phi print_char_cursor#55 = print_screen#0 [phi:main::@1->print_euclid#2] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [18] phi print_euclid::a#10 = $80 [phi:main::@1->print_euclid#3] -- vbuz1=vbuc1 
  lda #$80
  sta.z print_euclid.a
  jsr print_euclid
  // main::@2
  // [4] print_char_cursor#65 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [5] call print_euclid
  // [18] phi from main::@2 to print_euclid [phi:main::@2->print_euclid]
  // [18] phi print_line_cursor#35 = print_line_cursor#0 [phi:main::@2->print_euclid#0] -- register_copy 
  // [18] phi print_euclid::b#10 = $45 [phi:main::@2->print_euclid#1] -- vbuz1=vbuc1 
  lda #$45
  sta.z print_euclid.b
  // [18] phi print_char_cursor#55 = print_char_cursor#65 [phi:main::@2->print_euclid#2] -- register_copy 
  // [18] phi print_euclid::a#10 = $a9 [phi:main::@2->print_euclid#3] -- vbuz1=vbuc1 
  lda #$a9
  sta.z print_euclid.a
  jsr print_euclid
  // main::@3
  // [6] print_char_cursor#66 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [7] call print_euclid
  // [18] phi from main::@3 to print_euclid [phi:main::@3->print_euclid]
  // [18] phi print_line_cursor#35 = print_line_cursor#0 [phi:main::@3->print_euclid#0] -- register_copy 
  // [18] phi print_euclid::b#10 = $37 [phi:main::@3->print_euclid#1] -- vbuz1=vbuc1 
  lda #$37
  sta.z print_euclid.b
  // [18] phi print_char_cursor#55 = print_char_cursor#66 [phi:main::@3->print_euclid#2] -- register_copy 
  // [18] phi print_euclid::a#10 = $9b [phi:main::@3->print_euclid#3] -- vbuz1=vbuc1 
  lda #$9b
  sta.z print_euclid.a
  jsr print_euclid
  // main::@4
  // [8] print_char_cursor#67 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [9] call print_euclid
  // [18] phi from main::@4 to print_euclid [phi:main::@4->print_euclid]
  // [18] phi print_line_cursor#35 = print_line_cursor#0 [phi:main::@4->print_euclid#0] -- register_copy 
  // [18] phi print_euclid::b#10 = 3 [phi:main::@4->print_euclid#1] -- vbuz1=vbuc1 
  lda #3
  sta.z print_euclid.b
  // [18] phi print_char_cursor#55 = print_char_cursor#67 [phi:main::@4->print_euclid#2] -- register_copy 
  // [18] phi print_euclid::a#10 = $c7 [phi:main::@4->print_euclid#3] -- vbuz1=vbuc1 
  lda #$c7
  sta.z print_euclid.a
  jsr print_euclid
  // main::@5
  // [10] print_char_cursor#68 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [11] call print_euclid
  // [18] phi from main::@5 to print_euclid [phi:main::@5->print_euclid]
  // [18] phi print_line_cursor#35 = print_line_cursor#0 [phi:main::@5->print_euclid#0] -- register_copy 
  // [18] phi print_euclid::b#10 = $1a [phi:main::@5->print_euclid#1] -- vbuz1=vbuc1 
  lda #$1a
  sta.z print_euclid.b
  // [18] phi print_char_cursor#55 = print_char_cursor#68 [phi:main::@5->print_euclid#2] -- register_copy 
  // [18] phi print_euclid::a#10 = $5b [phi:main::@5->print_euclid#3] -- vbuz1=vbuc1 
  lda #$5b
  sta.z print_euclid.a
  jsr print_euclid
  // main::@6
  // [12] print_char_cursor#69 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [13] call print_euclid
  // [18] phi from main::@6 to print_euclid [phi:main::@6->print_euclid]
  // [18] phi print_line_cursor#35 = print_line_cursor#0 [phi:main::@6->print_euclid#0] -- register_copy 
  // [18] phi print_euclid::b#10 = $bb [phi:main::@6->print_euclid#1] -- vbuz1=vbuc1 
  lda #$bb
  sta.z print_euclid.b
  // [18] phi print_char_cursor#55 = print_char_cursor#69 [phi:main::@6->print_euclid#2] -- register_copy 
  // [18] phi print_euclid::a#10 = $77 [phi:main::@6->print_euclid#3] -- vbuz1=vbuc1 
  lda #$77
  sta.z print_euclid.a
  jsr print_euclid
  // main::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // print_euclid
// void print_euclid(__zp(4) char a, __zp(7) char b)
print_euclid: {

    // constants

    // variables

  .label a = 8
  .label b = 9
    // [19] print_uchar::b#0 = print_euclid::a#10 -- vbuxx=vbuz1 
  ldx.z a
  // [20] call print_uchar
  // [42] phi from print_euclid to print_uchar [phi:print_euclid->print_uchar]
  // [42] phi print_char_cursor#53 = print_char_cursor#55 [phi:print_euclid->print_uchar#0] -- register_copy 
  // [42] phi print_uchar::b#3 = print_uchar::b#0 [phi:print_euclid->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [21] phi from print_euclid to print_euclid::@1 [phi:print_euclid->print_euclid::@1]
  // print_euclid::@1
  // [22] call print_char
  // [50] phi from print_euclid::@1 to print_char [phi:print_euclid::@1->print_char]
  // [50] phi print_char_cursor#32 = print_char_cursor#33 [phi:print_euclid::@1->print_char#0] -- register_copy 
  // [50] phi print_char::ch#4 = ' ' [phi:print_euclid::@1->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // print_euclid::@2
  // [23] print_uchar::b#1 = print_euclid::b#10 -- vbuxx=vbuz1 
  ldx.z b
  // [24] call print_uchar
  // [42] phi from print_euclid::@2 to print_uchar [phi:print_euclid::@2->print_uchar]
  // [42] phi print_char_cursor#53 = print_char_cursor#33 [phi:print_euclid::@2->print_uchar#0] -- register_copy 
  // [42] phi print_uchar::b#3 = print_uchar::b#1 [phi:print_euclid::@2->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [25] phi from print_euclid::@2 to print_euclid::@3 [phi:print_euclid::@2->print_euclid::@3]
  // print_euclid::@3
  // [26] call print_char
  // [50] phi from print_euclid::@3 to print_char [phi:print_euclid::@3->print_char]
  // [50] phi print_char_cursor#32 = print_char_cursor#33 [phi:print_euclid::@3->print_char#0] -- register_copy 
  // [50] phi print_char::ch#4 = ' ' [phi:print_euclid::@3->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // print_euclid::@4
  // [27] euclid::a#0 = print_euclid::a#10
  // [28] euclid::b#0 = print_euclid::b#10 -- vbuxx=vbuz1 
  ldx.z b
  // [29] call euclid
  // [54] phi from print_euclid::@4 to euclid [phi:print_euclid::@4->euclid]
  jsr euclid
  // [30] euclid::return#0 = euclid::a#2 -- vbuaa=vbuz1 
  lda.z euclid.a
  // print_euclid::@5
  // [31] print_uchar::b#2 = euclid::return#0 -- vbuxx=vbuaa 
  tax
  // [32] call print_uchar
  // [42] phi from print_euclid::@5 to print_uchar [phi:print_euclid::@5->print_uchar]
  // [42] phi print_char_cursor#53 = print_char_cursor#33 [phi:print_euclid::@5->print_uchar#0] -- register_copy 
  // [42] phi print_uchar::b#3 = print_uchar::b#2 [phi:print_euclid::@5->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [33] phi from print_euclid::@5 to print_euclid::@6 [phi:print_euclid::@5->print_euclid::@6]
  // print_euclid::@6
  // [34] call print_ln
  // [61] phi from print_euclid::@6 to print_ln [phi:print_euclid::@6->print_ln]
  jsr print_ln
  // print_euclid::@return
  // [35] return 
  rts
}

    // code segment
.segment Code
  // euclid
// __register(A) char euclid(__zp(4) char a, __register(X) char b)
euclid: {

    // constants

    // variables

  .label a = 8
    // [55] phi from euclid euclid::@3 euclid::@4 to euclid::@1 [phi:euclid/euclid::@3/euclid::@4->euclid::@1]
  // [55] phi euclid::b#2 = euclid::b#0 [phi:euclid/euclid::@3/euclid::@4->euclid::@1#0] -- register_copy 
  // [55] phi euclid::a#2 = euclid::a#0 [phi:euclid/euclid::@3/euclid::@4->euclid::@1#1] -- register_copy 
  // euclid::@1
__b1:
  // [56] if(euclid::a#2!=euclid::b#2) goto euclid::@2 -- vbuz1_neq_vbuxx_then_la1 
  cpx.z a
  bne __b2
  // euclid::@return
  // [57] return 
  rts
  // euclid::@2
__b2:
  // [58] if(euclid::a#2>euclid::b#2) goto euclid::@3 -- vbuz1_gt_vbuxx_then_la1 
  cpx.z a
  bcc __b3
  // euclid::@4
  // [59] euclid::b#1 = euclid::b#2 - euclid::a#2 -- vbuxx=vbuxx_minus_vbuz1 
  txa
  sec
  sbc.z a
  tax
  jmp __b1
  // euclid::@3
__b3:
  // [60] euclid::a#1 = euclid::a#2 - euclid::b#2 -- vbuz1=vbuz1_minus_vbuxx 
  txa
  eor #$ff
  sec
  adc.z a
  sta.z a
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"

