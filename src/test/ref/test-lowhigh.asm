  // Commodore 64 PRG executable file
.file [name="test-lowhigh.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// A lightweight library for printing on the C64.
///
/// Printing with this library is done by calling print_ function for each element
  // Global constants and variables

    // constants
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_char_cursor_1 = 4
  .label print_line_cursor = 6
  .label print_line_cursor_1 = 8
    // code segment
.segment Code
  // print_ln
// Print a newline
// void print_ln()
print_ln: {

    // constants

    // variables

    // [69] phi from print_ln print_ln::@2 to print_ln::@1 [phi:print_ln/print_ln::@2->print_ln::@1]
  // [69] phi print_line_cursor#10 = print_line_cursor#16 [phi:print_ln/print_ln::@2->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [70] print_line_cursor#0 = print_line_cursor#10 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor_1
  sta.z print_line_cursor
  lda #0
  adc.z print_line_cursor_1+1
  sta.z print_line_cursor+1
  // [71] if(print_line_cursor#0<print_char_cursor#11) goto print_ln::@2 -- pbuz1_lt_pbuz2_then_la1 
  cmp.z print_char_cursor+1
  bcc __b2
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b2
!:
  // print_ln::@return
  // [72] return 
  rts
  // print_ln::@2
__b2:
  // [73] print_line_cursor#38 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_line_cursor_1
  lda.z print_line_cursor+1
  sta.z print_line_cursor_1+1
  jmp __b1
}

    // code segment
.segment Code
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp(8) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = $c
    // [55] print_uchar::b#0 = byte1  print_uint::w#4 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [56] call print_uchar
  // [60] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [60] phi print_char_cursor#69 = print_char_cursor#67 [phi:print_uint->print_uchar#0] -- register_copy 
  // [60] phi print_uchar::b#6 = print_uchar::b#0 [phi:print_uint->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [57] print_uchar::b#1 = byte0  print_uint::w#4 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [58] call print_uchar
  // [60] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [60] phi print_char_cursor#69 = print_char_cursor#11 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  // [60] phi print_uchar::b#6 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [59] return 
  rts
}

    // code segment
.segment Code
  // print_ulong
// Print a unsigned long as HEX
// void print_ulong(__zp($a) unsigned long dw)
print_ulong: {

    // constants

    // variables

  .label dw = $e
    // [44] print_uint::w#0 = word1  print_ulong::dw#0 -- vwuz1=_word1_vduz2 
  lda.z dw+2
  sta.z print_uint.w
  lda.z dw+3
  sta.z print_uint.w+1
  // [45] print_char_cursor#76 = print_char_cursor#30 -- pbuz1=pbuz2 
  lda.z print_char_cursor_1
  sta.z print_char_cursor
  lda.z print_char_cursor_1+1
  sta.z print_char_cursor+1
  // [46] call print_uint
  // [54] phi from print_ulong to print_uint [phi:print_ulong->print_uint]
  // [54] phi print_char_cursor#67 = print_char_cursor#76 [phi:print_ulong->print_uint#0] -- register_copy 
  // [54] phi print_uint::w#4 = print_uint::w#0 [phi:print_ulong->print_uint#1] -- register_copy 
  jsr print_uint
  // print_ulong::@1
  // [47] print_uint::w#1 = word0  print_ulong::dw#0 -- vwuz1=_word0_vduz2 
  lda.z dw
  sta.z print_uint.w
  lda.z dw+1
  sta.z print_uint.w+1
  // [48] call print_uint
  // [54] phi from print_ulong::@1 to print_uint [phi:print_ulong::@1->print_uint]
  // [54] phi print_char_cursor#67 = print_char_cursor#11 [phi:print_ulong::@1->print_uint#0] -- register_copy 
  // [54] phi print_uint::w#4 = print_uint::w#1 [phi:print_ulong::@1->print_uint#1] -- register_copy 
  jsr print_uint
  // print_ulong::@return
  // [49] return 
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

    // [61] print_uchar::$0 = print_uchar::b#6 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [62] print_char::ch#0 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [63] call print_char
// Table of hexadecimal digits
  // [50] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [50] phi print_char_cursor#45 = print_char_cursor#69 [phi:print_uchar->print_char#0] -- register_copy 
  // [50] phi print_char::ch#8 = print_char::ch#0 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [64] print_uchar::$2 = print_uchar::b#6 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [65] print_char::ch#1 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [66] call print_char
  // [50] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [50] phi print_char_cursor#45 = print_char_cursor#11 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [50] phi print_char::ch#8 = print_char::ch#1 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [67] return 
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

    // [51] *print_char_cursor#45 = print_char::ch#8 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [52] print_char_cursor#11 = ++ print_char_cursor#45 -- pbuz1=_inc_pbuz1 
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

    // [42] call memset
  // [74] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [43] return 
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

  .label dst = $a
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

  .label dw = $12
  .label dw2 = $e
  .label main__28 = $c
  .label main__29 = $16
  .label main__3 = $c
  .label main__6 = $16
    // [1] call print_cls
  // [41] phi from main to print_cls [phi:main->print_cls]
  jsr print_cls
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi print_char_cursor#30 = print_screen#0 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor_1
  lda #>print_screen
  sta.z print_char_cursor_1+1
  // [2] phi print_line_cursor#16 = print_screen#0 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor_1
  lda #>print_screen
  sta.z print_line_cursor_1+1
  // [2] phi main::dw#10 = $12345678 [phi:main->main::@1#2] -- vduz1=vduc1 
  lda #<$12345678
  sta.z dw
  lda #>$12345678
  sta.z dw+1
  lda #<$12345678>>$10
  sta.z dw+2
  lda #>$12345678>>$10
  sta.z dw+3
  // main::@1
__b1:
  // [3] if(main::dw#10!=$12345690) goto main::@2 -- vduz1_neq_vduc1_then_la1 
  lda.z dw+3
  cmp #>$12345690>>$10
  bne __b2
  lda.z dw+2
  cmp #<$12345690>>$10
  bne __b2
  lda.z dw+1
  cmp #>$12345690
  bne __b2
  lda.z dw
  cmp #<$12345690
  bne __b2
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] main::$3 = word1  main::dw#10 -- vwuz1=_word1_vduz2 
  lda.z dw+2
  sta.z main__3
  lda.z dw+3
  sta.z main__3+1
  // [6] main::$28 = main::$3 + $1111 -- vwuz1=vwuz1_plus_vwuc1 
  lda.z main__28
  clc
  adc #<$1111
  sta.z main__28
  lda.z main__28+1
  adc #>$1111
  sta.z main__28+1
  // [7] main::dw2#1 = main::dw#10 word1= main::$28 -- vduz1=vduz2_setword1_vwuz3 
  lda.z dw
  sta.z dw2
  lda.z dw+1
  sta.z dw2+1
  lda.z main__28
  sta.z dw2+2
  lda.z main__28+1
  sta.z dw2+3
  // [8] main::$6 = word0  main::dw#10 -- vwuz1=_word0_vduz2 
  lda.z dw
  sta.z main__6
  lda.z dw+1
  sta.z main__6+1
  // [9] main::$29 = main::$6 + $1111 -- vwuz1=vwuz1_plus_vwuc1 
  lda.z main__29
  clc
  adc #<$1111
  sta.z main__29
  lda.z main__29+1
  adc #>$1111
  sta.z main__29+1
  // [10] main::dw2#10 = main::dw2#1 word0= main::$29 -- vduz1=vduz1_setword0_vwuz2 
  lda.z main__29
  sta.z dw2
  lda.z main__29+1
  sta.z dw2+1
  // [11] print_ulong::dw#0 = main::dw2#10
  // [12] call print_ulong
  // Test set/get low word of dword
  jsr print_ulong
  // [13] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [14] call print_char
  // [50] phi from main::@3 to print_char [phi:main::@3->print_char]
  // [50] phi print_char_cursor#45 = print_char_cursor#11 [phi:main::@3->print_char#0] -- register_copy 
  // [50] phi print_char::ch#8 = ' ' [phi:main::@3->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // main::@4
  // [15] print_uint::w#2 = word1  main::dw2#10 -- vwuz1=_word1_vduz2 
  lda.z dw2+2
  sta.z print_uint.w
  lda.z dw2+3
  sta.z print_uint.w+1
  // [16] call print_uint
  // [54] phi from main::@4 to print_uint [phi:main::@4->print_uint]
  // [54] phi print_char_cursor#67 = print_char_cursor#11 [phi:main::@4->print_uint#0] -- register_copy 
  // [54] phi print_uint::w#4 = print_uint::w#2 [phi:main::@4->print_uint#1] -- register_copy 
  jsr print_uint
  // [17] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [18] call print_char
// Test get high word of dword
  // [50] phi from main::@5 to print_char [phi:main::@5->print_char]
  // [50] phi print_char_cursor#45 = print_char_cursor#11 [phi:main::@5->print_char#0] -- register_copy 
  // [50] phi print_char::ch#8 = ' ' [phi:main::@5->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // main::@6
  // [19] print_uint::w#3 = word0  main::dw2#10 -- vwuz1=_word0_vduz2 
  lda.z dw2
  sta.z print_uint.w
  lda.z dw2+1
  sta.z print_uint.w+1
  // [20] call print_uint
  // [54] phi from main::@6 to print_uint [phi:main::@6->print_uint]
  // [54] phi print_char_cursor#67 = print_char_cursor#11 [phi:main::@6->print_uint#0] -- register_copy 
  // [54] phi print_uint::w#4 = print_uint::w#3 [phi:main::@6->print_uint#1] -- register_copy 
  jsr print_uint
  // [21] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [22] call print_char
// Test get low word of dword
  // [50] phi from main::@7 to print_char [phi:main::@7->print_char]
  // [50] phi print_char_cursor#45 = print_char_cursor#11 [phi:main::@7->print_char#0] -- register_copy 
  // [50] phi print_char::ch#8 = ' ' [phi:main::@7->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // main::@8
  // [23] print_uchar::b#2 = byte3  main::dw2#10 -- vbuxx=_byte3_vduz1 
  ldx.z dw2+3
  // [24] call print_uchar
  // [60] phi from main::@8 to print_uchar [phi:main::@8->print_uchar]
  // [60] phi print_char_cursor#69 = print_char_cursor#11 [phi:main::@8->print_uchar#0] -- register_copy 
  // [60] phi print_uchar::b#6 = print_uchar::b#2 [phi:main::@8->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [25] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [26] call print_char
// Test get high high byte of dword
  // [50] phi from main::@9 to print_char [phi:main::@9->print_char]
  // [50] phi print_char_cursor#45 = print_char_cursor#11 [phi:main::@9->print_char#0] -- register_copy 
  // [50] phi print_char::ch#8 = ' ' [phi:main::@9->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // main::@10
  // [27] print_uchar::b#3 = byte2  main::dw2#10 -- vbuxx=_byte2_vduz1 
  ldx.z dw2+2
  // [28] call print_uchar
  // [60] phi from main::@10 to print_uchar [phi:main::@10->print_uchar]
  // [60] phi print_char_cursor#69 = print_char_cursor#11 [phi:main::@10->print_uchar#0] -- register_copy 
  // [60] phi print_uchar::b#6 = print_uchar::b#3 [phi:main::@10->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [29] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [30] call print_char
// Test get low high byte of dword
  // [50] phi from main::@11 to print_char [phi:main::@11->print_char]
  // [50] phi print_char_cursor#45 = print_char_cursor#11 [phi:main::@11->print_char#0] -- register_copy 
  // [50] phi print_char::ch#8 = ' ' [phi:main::@11->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // main::@12
  // [31] print_uchar::b#4 = byte1  main::dw2#10 -- vbuxx=_byte1_vduz1 
  ldx.z dw2+1
  // [32] call print_uchar
  // [60] phi from main::@12 to print_uchar [phi:main::@12->print_uchar]
  // [60] phi print_char_cursor#69 = print_char_cursor#11 [phi:main::@12->print_uchar#0] -- register_copy 
  // [60] phi print_uchar::b#6 = print_uchar::b#4 [phi:main::@12->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [33] phi from main::@12 to main::@13 [phi:main::@12->main::@13]
  // main::@13
  // [34] call print_char
// Test get high low byte of dword
  // [50] phi from main::@13 to print_char [phi:main::@13->print_char]
  // [50] phi print_char_cursor#45 = print_char_cursor#11 [phi:main::@13->print_char#0] -- register_copy 
  // [50] phi print_char::ch#8 = ' ' [phi:main::@13->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // main::@14
  // [35] print_uchar::b#5 = byte0  main::dw2#10 -- vbuxx=_byte0_vduz1 
  ldx.z dw2
  // [36] call print_uchar
  // [60] phi from main::@14 to print_uchar [phi:main::@14->print_uchar]
  // [60] phi print_char_cursor#69 = print_char_cursor#11 [phi:main::@14->print_uchar#0] -- register_copy 
  // [60] phi print_uchar::b#6 = print_uchar::b#5 [phi:main::@14->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [37] phi from main::@14 to main::@15 [phi:main::@14->main::@15]
  // main::@15
  // [38] call print_ln
// Test get low low byte of dword
  // [68] phi from main::@15 to print_ln [phi:main::@15->print_ln]
  jsr print_ln
  // main::@16
  // [39] main::dw#1 = ++ main::dw#10 -- vduz1=_inc_vduz1 
  inc.z dw
  bne !+
  inc.z dw+1
  bne !+
  inc.z dw+2
  bne !+
  inc.z dw+3
!:
  // [40] print_line_cursor#39 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_line_cursor_1
  lda.z print_line_cursor+1
  sta.z print_line_cursor_1+1
  // [2] phi from main::@16 to main::@1 [phi:main::@16->main::@1]
  // [2] phi print_char_cursor#30 = print_line_cursor#0 [phi:main::@16->main::@1#0] -- register_copy 
  // [2] phi print_line_cursor#16 = print_line_cursor#39 [phi:main::@16->main::@1#1] -- register_copy 
  // [2] phi main::dw#10 = main::dw#1 [phi:main::@16->main::@1#2] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"

