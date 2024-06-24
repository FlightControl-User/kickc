  // Commodore 64 PRG executable file
.file [name="linegen.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Linear table generator
// Work in progress towards a sine generator
/// @file
/// Simple binary division implementation
///
/// Follows the C99 standard by truncating toward zero on negative results.
/// See http://www.open-std.org/jtc1/sc22/wg14/www/docs/n1124.pdf section 6.5.5
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_line_cursor = 4
  .label rem16u = 6
    // code segment
.segment Code
  // divr16u
// Performs division on two 16 bit unsigned ints and an initial remainder
// Returns the quotient dividend/divisor.
// The final remainder will be set into the global variable rem16u
// Implemented using simple binary division
// __zp(2) unsigned int divr16u(__zp(4) unsigned int dividend, unsigned int divisor, __zp(8) unsigned int rem)
divr16u: {

    // constants

    // variables

  .label quotient = 8
  .label dividend = $a
  .label rem = $c
  .label return = 8
    // [108] phi from divr16u to divr16u::@1 [phi:divr16u->divr16u::@1]
  // [108] phi divr16u::i#2 = 0 [phi:divr16u->divr16u::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [108] phi divr16u::quotient#3 = 0 [phi:divr16u->divr16u::@1#1] -- vwuz1=vwuc1 
  txa
  sta.z quotient
  sta.z quotient+1
  // [108] phi divr16u::dividend#3 = divr16u::dividend#5 [phi:divr16u->divr16u::@1#2] -- register_copy 
  // [108] phi divr16u::rem#5 = divr16u::rem#10 [phi:divr16u->divr16u::@1#3] -- register_copy 
  // [108] phi from divr16u::@3 to divr16u::@1 [phi:divr16u::@3->divr16u::@1]
  // [108] phi divr16u::i#2 = divr16u::i#1 [phi:divr16u::@3->divr16u::@1#0] -- register_copy 
  // [108] phi divr16u::quotient#3 = divr16u::return#0 [phi:divr16u::@3->divr16u::@1#1] -- register_copy 
  // [108] phi divr16u::dividend#3 = divr16u::dividend#0 [phi:divr16u::@3->divr16u::@1#2] -- register_copy 
  // [108] phi divr16u::rem#5 = divr16u::rem#11 [phi:divr16u::@3->divr16u::@1#3] -- register_copy 
  // divr16u::@1
__b1:
  // [109] divr16u::rem#0 = divr16u::rem#5 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z rem
  rol.z rem+1
  // [110] divr16u::$1 = byte1  divr16u::dividend#3 -- vbuaa=_byte1_vwuz1 
  lda.z dividend+1
  // [111] divr16u::$2 = divr16u::$1 & $80 -- vbuaa=vbuaa_band_vbuc1 
  and #$80
  // [112] if(divr16u::$2==0) goto divr16u::@2 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b2
  // divr16u::@4
  // [113] divr16u::rem#1 = divr16u::rem#0 | 1 -- vwuz1=vwuz1_bor_vbuc1 
  lda #1
  ora.z rem
  sta.z rem
  // [114] phi from divr16u::@1 divr16u::@4 to divr16u::@2 [phi:divr16u::@1/divr16u::@4->divr16u::@2]
  // [114] phi divr16u::rem#6 = divr16u::rem#0 [phi:divr16u::@1/divr16u::@4->divr16u::@2#0] -- register_copy 
  // divr16u::@2
__b2:
  // [115] divr16u::dividend#0 = divr16u::dividend#3 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z dividend
  rol.z dividend+1
  // [116] divr16u::quotient#1 = divr16u::quotient#3 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z quotient
  rol.z quotient+1
  // [117] if(divr16u::rem#6<$14-1) goto divr16u::@3 -- vwuz1_lt_vbuc1_then_la1 
  lda.z rem+1
  bne !+
  lda.z rem
  cmp #$14-1
  bcc __b3
!:
  // divr16u::@5
  // [118] divr16u::quotient#2 = ++ divr16u::quotient#1 -- vwuz1=_inc_vwuz1 
  inc.z quotient
  bne !+
  inc.z quotient+1
!:
  // [119] divr16u::rem#2 = divr16u::rem#6 - $14-1 -- vwuz1=vwuz1_minus_vbuc1 
  sec
  lda.z rem
  sbc #$14-1
  sta.z rem
  lda.z rem+1
  sbc #0
  sta.z rem+1
  // [120] phi from divr16u::@2 divr16u::@5 to divr16u::@3 [phi:divr16u::@2/divr16u::@5->divr16u::@3]
  // [120] phi divr16u::return#0 = divr16u::quotient#1 [phi:divr16u::@2/divr16u::@5->divr16u::@3#0] -- register_copy 
  // [120] phi divr16u::rem#11 = divr16u::rem#6 [phi:divr16u::@2/divr16u::@5->divr16u::@3#1] -- register_copy 
  // divr16u::@3
__b3:
  // [121] divr16u::i#1 = ++ divr16u::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [122] if(divr16u::i#1!=$10) goto divr16u::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$10
  bne __b1
  // divr16u::@6
  // [123] rem16u#0 = divr16u::rem#11
  // divr16u::@return
  // [124] return 
  rts
}

    // code segment
.segment Code
  // print_str
// Print a zero-terminated string
// void print_str(__zp(4) char *str)
print_str: {

    // constants

    // variables

  .label str = $a
    // [82] phi from print_str print_str::@3 to print_str::@1 [phi:print_str/print_str::@3->print_str::@1]
  // [82] phi print_char_cursor#1 = print_char_cursor#89 [phi:print_str/print_str::@3->print_str::@1#0] -- register_copy 
  // [82] phi print_str::str#10 = print_str::str#13 [phi:print_str/print_str::@3->print_str::@1#1] -- register_copy 
  // print_str::@1
__b1:
  // [83] if(0!=*print_str::str#10) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [84] return 
  rts
  // print_str::@2
__b2:
  // [85] print_char::ch#0 = *print_str::str#10 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [86] call print_char
  // [131] phi from print_str::@2 to print_char [phi:print_str::@2->print_char]
  // [131] phi print_char_cursor#51 = print_char_cursor#1 [phi:print_str::@2->print_char#0] -- register_copy 
  // [131] phi print_char::ch#3 = print_char::ch#0 [phi:print_str::@2->print_char#1] -- register_copy 
  jsr print_char
  // print_str::@3
  // [87] print_str::str#0 = ++ print_str::str#10 -- pbuz1=_inc_pbuz1 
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

    // [95] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [95] phi print_line_cursor#12 = print_line_cursor#23 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [96] print_line_cursor#0 = print_line_cursor#12 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [97] if(print_line_cursor#0<print_char_cursor#10) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [98] return 
  rts
}

    // code segment
.segment Code
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp($10) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = $14
    // [89] print_uchar::b#0 = byte1  print_uint::w#10 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [90] call print_uchar
  // [99] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [99] phi print_char_cursor#84 = print_char_cursor#1 [phi:print_uint->print_uchar#0] -- register_copy 
  // [99] phi print_uchar::b#3 = print_uchar::b#0 [phi:print_uint->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [91] print_uchar::b#1 = byte0  print_uint::w#10 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [92] call print_uchar
  // [99] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [99] phi print_char_cursor#84 = print_char_cursor#10 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  // [99] phi print_uchar::b#3 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [93] return 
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

    // [100] print_uchar::$0 = print_uchar::b#3 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [101] print_char::ch#1 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [102] call print_char
// Table of hexadecimal digits
  // [131] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [131] phi print_char_cursor#51 = print_char_cursor#84 [phi:print_uchar->print_char#0] -- register_copy 
  // [131] phi print_char::ch#3 = print_char::ch#1 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [103] print_uchar::$2 = print_uchar::b#3 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [104] print_char::ch#2 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [105] call print_char
  // [131] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [131] phi print_char_cursor#51 = print_char_cursor#10 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [131] phi print_char::ch#3 = print_char::ch#2 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [106] return 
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

    // [132] *print_char_cursor#51 = print_char::ch#3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [133] print_char_cursor#10 = ++ print_char_cursor#51 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [134] return 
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

    // [79] call memset
  // [125] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [80] return 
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

  .label dst = $e
    // [126] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [126] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [127] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [128] return 
  rts
  // memset::@2
__b2:
  // [129] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [130] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [126] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [126] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = $1e
  .label main__28 = $1f
    // [1] call lin16u_gen
  // [58] phi from main to lin16u_gen [phi:main->lin16u_gen]
  // [58] phi lin16u_gen::lintab#6 = main::lintab1 [phi:main->lin16u_gen#0] -- pwuz1=pwuc1 
  lda #<lintab1
  sta.z lin16u_gen.lintab
  lda #>lintab1
  sta.z lin16u_gen.lintab+1
  // [58] phi lin16u_gen::min#3 = $22d [phi:main->lin16u_gen#1] -- vwuz1=vwuc1 
  lda #<$22d
  sta.z lin16u_gen.min
  lda #>$22d
  sta.z lin16u_gen.min+1
  // [58] phi lin16u_gen::max#3 = $7461 [phi:main->lin16u_gen#2] -- vwuz1=vwuc1 
  lda #<$7461
  sta.z lin16u_gen.max
  lda #>$7461
  sta.z lin16u_gen.max+1
  jsr lin16u_gen
  // [2] phi from main to main::@4 [phi:main->main::@4]
  // main::@4
  // [3] call lin16u_gen
  // [58] phi from main::@4 to lin16u_gen [phi:main::@4->lin16u_gen]
  // [58] phi lin16u_gen::lintab#6 = main::lintab2 [phi:main::@4->lin16u_gen#0] -- pwuz1=pwuc1 
  lda #<lintab2
  sta.z lin16u_gen.lintab
  lda #>lintab2
  sta.z lin16u_gen.lintab+1
  // [58] phi lin16u_gen::min#3 = $79cb [phi:main::@4->lin16u_gen#1] -- vwuz1=vwuc1 
  lda #<$79cb
  sta.z lin16u_gen.min
  lda #>$79cb
  sta.z lin16u_gen.min+1
  // [58] phi lin16u_gen::max#3 = $f781 [phi:main::@4->lin16u_gen#2] -- vwuz1=vwuc1 
  lda #<$f781
  sta.z lin16u_gen.max
  lda #>$f781
  sta.z lin16u_gen.max+1
  jsr lin16u_gen
  // [4] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [5] call lin16u_gen
  // [58] phi from main::@5 to lin16u_gen [phi:main::@5->lin16u_gen]
  // [58] phi lin16u_gen::lintab#6 = main::lintab3 [phi:main::@5->lin16u_gen#0] -- pwuz1=pwuc1 
  lda #<lintab3
  sta.z lin16u_gen.lintab
  lda #>lintab3
  sta.z lin16u_gen.lintab+1
  // [58] phi lin16u_gen::min#3 = 0 [phi:main::@5->lin16u_gen#1] -- vwuz1=vbuc1 
  lda #<0
  sta.z lin16u_gen.min
  sta.z lin16u_gen.min+1
  // [58] phi lin16u_gen::max#3 = $6488 [phi:main::@5->lin16u_gen#2] -- vwuz1=vwuc1 
  lda #<$6488
  sta.z lin16u_gen.max
  lda #>$6488
  sta.z lin16u_gen.max+1
  jsr lin16u_gen
  // [6] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [7] call print_cls
  // [78] phi from main::@6 to print_cls [phi:main::@6->print_cls]
  jsr print_cls
  // [8] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [9] call print_str
  // [81] phi from main::@7 to print_str [phi:main::@7->print_str]
  // [81] phi print_char_cursor#89 = print_screen#0 [phi:main::@7->print_str#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [81] phi print_str::str#13 = main::str [phi:main::@7->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // [10] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [11] call print_uint
  // [88] phi from main::@8 to print_uint [phi:main::@8->print_uint]
  // [88] phi print_uint::w#10 = $22d [phi:main::@8->print_uint#0] -- vwuz1=vwuc1 
  lda #<$22d
  sta.z print_uint.w
  lda #>$22d
  sta.z print_uint.w+1
  jsr print_uint
  // [12] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [13] call print_str
  // [81] phi from main::@9 to print_str [phi:main::@9->print_str]
  // [81] phi print_char_cursor#89 = print_char_cursor#10 [phi:main::@9->print_str#0] -- register_copy 
  // [81] phi print_str::str#13 = main::str1 [phi:main::@9->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // [14] phi from main::@9 to main::@10 [phi:main::@9->main::@10]
  // main::@10
  // [15] call print_uint
  // [88] phi from main::@10 to print_uint [phi:main::@10->print_uint]
  // [88] phi print_uint::w#10 = $79cb [phi:main::@10->print_uint#0] -- vwuz1=vwuc1 
  lda #<$79cb
  sta.z print_uint.w
  lda #>$79cb
  sta.z print_uint.w+1
  jsr print_uint
  // [16] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [17] call print_str
  // [81] phi from main::@11 to print_str [phi:main::@11->print_str]
  // [81] phi print_char_cursor#89 = print_char_cursor#10 [phi:main::@11->print_str#0] -- register_copy 
  // [81] phi print_str::str#13 = main::str1 [phi:main::@11->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // [18] phi from main::@11 to main::@12 [phi:main::@11->main::@12]
  // main::@12
  // [19] call print_uint
  // [88] phi from main::@12 to print_uint [phi:main::@12->print_uint]
  // [88] phi print_uint::w#10 = 0 [phi:main::@12->print_uint#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z print_uint.w
  sta.z print_uint.w+1
  jsr print_uint
  // [20] phi from main::@12 to main::@13 [phi:main::@12->main::@13]
  // main::@13
  // [21] call print_ln
  // [94] phi from main::@13 to print_ln [phi:main::@13->print_ln]
  // [94] phi print_line_cursor#23 = print_screen#0 [phi:main::@13->print_ln#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  jsr print_ln
  // [22] phi from main::@13 to main::@1 [phi:main::@13->main::@1]
  // [22] phi main::i#10 = 0 [phi:main::@13->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // [23] if(main::i#10<$14) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #$14
  bcc __b2
  // main::@3
  // [24] print_char_cursor#100 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [25] call print_str
  // [81] phi from main::@3 to print_str [phi:main::@3->print_str]
  // [81] phi print_char_cursor#89 = print_char_cursor#100 [phi:main::@3->print_str#0] -- register_copy 
  // [81] phi print_str::str#13 = main::str [phi:main::@3->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // [26] phi from main::@3 to main::@22 [phi:main::@3->main::@22]
  // main::@22
  // [27] call print_uint
  // [88] phi from main::@22 to print_uint [phi:main::@22->print_uint]
  // [88] phi print_uint::w#10 = $7461 [phi:main::@22->print_uint#0] -- vwuz1=vwuc1 
  lda #<$7461
  sta.z print_uint.w
  lda #>$7461
  sta.z print_uint.w+1
  jsr print_uint
  // [28] phi from main::@22 to main::@23 [phi:main::@22->main::@23]
  // main::@23
  // [29] call print_str
  // [81] phi from main::@23 to print_str [phi:main::@23->print_str]
  // [81] phi print_char_cursor#89 = print_char_cursor#10 [phi:main::@23->print_str#0] -- register_copy 
  // [81] phi print_str::str#13 = main::str1 [phi:main::@23->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // [30] phi from main::@23 to main::@24 [phi:main::@23->main::@24]
  // main::@24
  // [31] call print_uint
  // [88] phi from main::@24 to print_uint [phi:main::@24->print_uint]
  // [88] phi print_uint::w#10 = $f781 [phi:main::@24->print_uint#0] -- vwuz1=vwuc1 
  lda #<$f781
  sta.z print_uint.w
  lda #>$f781
  sta.z print_uint.w+1
  jsr print_uint
  // [32] phi from main::@24 to main::@25 [phi:main::@24->main::@25]
  // main::@25
  // [33] call print_str
  // [81] phi from main::@25 to print_str [phi:main::@25->print_str]
  // [81] phi print_char_cursor#89 = print_char_cursor#10 [phi:main::@25->print_str#0] -- register_copy 
  // [81] phi print_str::str#13 = main::str1 [phi:main::@25->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // [34] phi from main::@25 to main::@26 [phi:main::@25->main::@26]
  // main::@26
  // [35] call print_uint
  // [88] phi from main::@26 to print_uint [phi:main::@26->print_uint]
  // [88] phi print_uint::w#10 = $6488 [phi:main::@26->print_uint#0] -- vwuz1=vwuc1 
  lda #<$6488
  sta.z print_uint.w
  lda #>$6488
  sta.z print_uint.w+1
  jsr print_uint
  // [36] phi from main::@26 to main::@27 [phi:main::@26->main::@27]
  // main::@27
  // [37] call print_ln
  // [94] phi from main::@27 to print_ln [phi:main::@27->print_ln]
  // [94] phi print_line_cursor#23 = print_line_cursor#0 [phi:main::@27->print_ln#0] -- register_copy 
  jsr print_ln
  // main::@return
  // [38] return 
  rts
  // main::@2
__b2:
  // [39] print_uchar::b#2 = main::i#10 -- vbuxx=vbuz1 
  ldx.z i
  // [40] print_char_cursor#104 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [41] call print_uchar
  // [99] phi from main::@2 to print_uchar [phi:main::@2->print_uchar]
  // [99] phi print_char_cursor#84 = print_char_cursor#104 [phi:main::@2->print_uchar#0] -- register_copy 
  // [99] phi print_uchar::b#3 = print_uchar::b#2 [phi:main::@2->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [42] phi from main::@2 to main::@14 [phi:main::@2->main::@14]
  // main::@14
  // [43] call print_str
  // [81] phi from main::@14 to print_str [phi:main::@14->print_str]
  // [81] phi print_char_cursor#89 = print_char_cursor#10 [phi:main::@14->print_str#0] -- register_copy 
  // [81] phi print_str::str#13 = main::str1 [phi:main::@14->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // main::@15
  // [44] main::$28 = main::i#10 << 1 -- vbuz1=vbuz2_rol_1 
  lda.z i
  asl
  sta.z main__28
  // [45] print_uint::w#3 = main::lintab1[main::$28] -- vwuz1=pwuc1_derefidx_vbuz2 
  tay
  lda lintab1,y
  sta.z print_uint.w
  lda lintab1+1,y
  sta.z print_uint.w+1
  // [46] call print_uint
  // [88] phi from main::@15 to print_uint [phi:main::@15->print_uint]
  // [88] phi print_uint::w#10 = print_uint::w#3 [phi:main::@15->print_uint#0] -- register_copy 
  jsr print_uint
  // [47] phi from main::@15 to main::@16 [phi:main::@15->main::@16]
  // main::@16
  // [48] call print_str
  // [81] phi from main::@16 to print_str [phi:main::@16->print_str]
  // [81] phi print_char_cursor#89 = print_char_cursor#10 [phi:main::@16->print_str#0] -- register_copy 
  // [81] phi print_str::str#13 = main::str1 [phi:main::@16->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // main::@17
  // [49] print_uint::w#4 = main::lintab2[main::$28] -- vwuz1=pwuc1_derefidx_vbuz2 
  ldy.z main__28
  lda lintab2,y
  sta.z print_uint.w
  lda lintab2+1,y
  sta.z print_uint.w+1
  // [50] call print_uint
  // [88] phi from main::@17 to print_uint [phi:main::@17->print_uint]
  // [88] phi print_uint::w#10 = print_uint::w#4 [phi:main::@17->print_uint#0] -- register_copy 
  jsr print_uint
  // [51] phi from main::@17 to main::@18 [phi:main::@17->main::@18]
  // main::@18
  // [52] call print_str
  // [81] phi from main::@18 to print_str [phi:main::@18->print_str]
  // [81] phi print_char_cursor#89 = print_char_cursor#10 [phi:main::@18->print_str#0] -- register_copy 
  // [81] phi print_str::str#13 = main::str1 [phi:main::@18->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // main::@19
  // [53] print_uint::w#5 = main::lintab3[main::$28] -- vwuz1=pwuc1_derefidx_vbuz2 
  ldy.z main__28
  lda lintab3,y
  sta.z print_uint.w
  lda lintab3+1,y
  sta.z print_uint.w+1
  // [54] call print_uint
  // [88] phi from main::@19 to print_uint [phi:main::@19->print_uint]
  // [88] phi print_uint::w#10 = print_uint::w#5 [phi:main::@19->print_uint#0] -- register_copy 
  jsr print_uint
  // [55] phi from main::@19 to main::@20 [phi:main::@19->main::@20]
  // main::@20
  // [56] call print_ln
  // [94] phi from main::@20 to print_ln [phi:main::@20->print_ln]
  // [94] phi print_line_cursor#23 = print_line_cursor#0 [phi:main::@20->print_ln#0] -- register_copy 
  jsr print_ln
  // main::@21
  // [57] main::i#1 = ++ main::i#10 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [22] phi from main::@21 to main::@1 [phi:main::@21->main::@1]
  // [22] phi main::i#10 = main::i#1 [phi:main::@21->main::@1#0] -- register_copy 
  jmp __b1
.segment Data
  lintab1: .fill 2*$14, 0
.segment Data
  lintab2: .fill 2*$14, 0
.segment Data
  lintab3: .fill 2*$14, 0
.segment Data
  str: .text "   "
  .byte 0
.segment Data
  str1: .text " "
  .byte 0
}

    // code segment
.segment Code
  // lin16u_gen
// Generate word linear table
// lintab - the table to generate into
// length - the number of points in a total sine wavelength (the size of the table)
// void lin16u_gen(__zp($10) unsigned int min, __zp(4) unsigned int max, __zp($a) unsigned int *lintab, unsigned int length)
lin16u_gen: {

    // constants

    // variables

  .label stepf = 8
  .label val = $10
  .label lintab = $e
  .label min = $14
  .label ampl = $a
  .label max = $a
  .label stepi = $16
  .label i = $18
  .label step = $1a
  .label lin16u_gen__8 = $c
    // [59] lin16u_gen::ampl#0 = lin16u_gen::max#3 - lin16u_gen::min#3 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z ampl
  sec
  sbc.z min
  sta.z ampl
  lda.z ampl+1
  sbc.z min+1
  sta.z ampl+1
  // [60] divr16u::dividend#1 = lin16u_gen::ampl#0
  // [61] call divr16u
  // [107] phi from lin16u_gen to divr16u [phi:lin16u_gen->divr16u]
  // [107] phi divr16u::dividend#5 = divr16u::dividend#1 [phi:lin16u_gen->divr16u#0] -- register_copy 
  // [107] phi divr16u::rem#10 = 0 [phi:lin16u_gen->divr16u#1] -- vwuz1=vbuc1 
  lda #<0
  sta.z divr16u.rem
  sta.z divr16u.rem+1
  jsr divr16u
  // [62] divr16u::return#2 = divr16u::return#0
  // lin16u_gen::@3
  // [63] lin16u_gen::stepi#0 = divr16u::return#2 -- vwuz1=vwuz2 
  lda.z divr16u.return
  sta.z stepi
  lda.z divr16u.return+1
  sta.z stepi+1
  // [64] divr16u::rem#4 = rem16u#0
  // [65] call divr16u
  // [107] phi from lin16u_gen::@3 to divr16u [phi:lin16u_gen::@3->divr16u]
  // [107] phi divr16u::dividend#5 = 0 [phi:lin16u_gen::@3->divr16u#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z divr16u.dividend
  sta.z divr16u.dividend+1
  // [107] phi divr16u::rem#10 = divr16u::rem#4 [phi:lin16u_gen::@3->divr16u#1] -- register_copy 
  jsr divr16u
  // [66] divr16u::return#3 = divr16u::return#0
  // lin16u_gen::@4
  // [67] lin16u_gen::stepf#0 = divr16u::return#3
  // [68] lin16u_gen::step#0 = lin16u_gen::stepi#0 dw= lin16u_gen::stepf#0 -- vduz1=vwuz2_dword_vwuz3 
  lda.z stepi
  sta.z step+2
  lda.z stepi+1
  sta.z step+3
  lda.z stepf
  sta.z step
  lda.z stepf+1
  sta.z step+1
  // [69] lin16u_gen::val#0 = lin16u_gen::min#3 dw= 0 -- vduz1=vwuz2_dword_vbuc1 
  lda.z min
  sta.z val+2
  lda.z min+1
  sta.z val+3
  lda #0
  sta.z val
  sta.z val+1
  // [70] phi from lin16u_gen::@4 to lin16u_gen::@1 [phi:lin16u_gen::@4->lin16u_gen::@1]
  // [70] phi lin16u_gen::lintab#4 = lin16u_gen::lintab#6 [phi:lin16u_gen::@4->lin16u_gen::@1#0] -- register_copy 
  // [70] phi lin16u_gen::val#2 = lin16u_gen::val#0 [phi:lin16u_gen::@4->lin16u_gen::@1#1] -- register_copy 
  // [70] phi lin16u_gen::i#2 = 0 [phi:lin16u_gen::@4->lin16u_gen::@1#2] -- vwuz1=vwuc1 
  sta.z i
  sta.z i+1
  // lin16u_gen::@1
__b1:
  // [71] if(lin16u_gen::i#2<$14) goto lin16u_gen::@2 -- vwuz1_lt_vbuc1_then_la1 
  lda.z i+1
  bne !+
  lda.z i
  cmp #$14
  bcc __b2
!:
  // lin16u_gen::@return
  // [72] return 
  rts
  // lin16u_gen::@2
__b2:
  // [73] lin16u_gen::$8 = word1  lin16u_gen::val#2 -- vwuz1=_word1_vduz2 
  lda.z val+2
  sta.z lin16u_gen__8
  lda.z val+3
  sta.z lin16u_gen__8+1
  // [74] *lin16u_gen::lintab#4 = lin16u_gen::$8 -- _deref_pwuz1=vwuz2 
  ldy #0
  lda.z lin16u_gen__8
  sta (lintab),y
  iny
  lda.z lin16u_gen__8+1
  sta (lintab),y
  // [75] lin16u_gen::val#1 = lin16u_gen::val#2 + lin16u_gen::step#0 -- vduz1=vduz1_plus_vduz2 
  clc
  lda.z val
  adc.z step
  sta.z val
  lda.z val+1
  adc.z step+1
  sta.z val+1
  lda.z val+2
  adc.z step+2
  sta.z val+2
  lda.z val+3
  adc.z step+3
  sta.z val+3
  // [76] lin16u_gen::lintab#3 = lin16u_gen::lintab#4 + SIZEOF_UNSIGNED_INT -- pwuz1=pwuz1_plus_vbuc1 
  lda #SIZEOF_UNSIGNED_INT
  clc
  adc.z lintab
  sta.z lintab
  bcc !+
  inc.z lintab+1
!:
  // [77] lin16u_gen::i#1 = ++ lin16u_gen::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [70] phi from lin16u_gen::@2 to lin16u_gen::@1 [phi:lin16u_gen::@2->lin16u_gen::@1]
  // [70] phi lin16u_gen::lintab#4 = lin16u_gen::lintab#3 [phi:lin16u_gen::@2->lin16u_gen::@1#0] -- register_copy 
  // [70] phi lin16u_gen::val#2 = lin16u_gen::val#1 [phi:lin16u_gen::@2->lin16u_gen::@1#1] -- register_copy 
  // [70] phi lin16u_gen::i#2 = lin16u_gen::i#1 [phi:lin16u_gen::@2->lin16u_gen::@1#2] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"

