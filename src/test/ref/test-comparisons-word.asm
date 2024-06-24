  // Commodore 64 PRG executable file
.file [name="test-comparisons-word.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  // empty circle
  .label FF = $57
  // filled circle
  .label TT = $51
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
    // [83] phi from print_str print_str::@3 to print_str::@1 [phi:print_str/print_str::@3->print_str::@1]
  // [83] phi print_str::str#2 = print_str::str#1 [phi:print_str/print_str::@3->print_str::@1#0] -- register_copy 
  // print_str::@1
__b1:
  // [84] if(0!=*print_str::str#2) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [85] return 
  rts
  // print_str::@2
__b2:
  // [86] print_char::ch#0 = *print_str::str#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [87] call print_char
  // [89] phi from print_str::@2 to print_char [phi:print_str::@2->print_char]
  // [89] phi print_char_cursor#37 = print_char_cursor#10 [phi:print_str::@2->print_char#0] -- register_copy 
  // [89] phi print_char::ch#5 = print_char::ch#0 [phi:print_str::@2->print_char#1] -- register_copy 
  jsr print_char
  // print_str::@3
  // [88] print_str::str#0 = ++ print_str::str#2 -- pbuz1=_inc_pbuz1 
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

    // [66] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [66] phi print_line_cursor#10 = print_line_cursor#21 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [67] print_line_cursor#0 = print_line_cursor#10 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [68] if(print_line_cursor#0<print_char_cursor#10) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [69] return 
  rts
}

    // code segment
.segment Code
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp(8) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = 8
    // [77] print_uchar::b#0 = byte1  print_uint::w#2 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [78] call print_uchar
  // [93] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [93] phi print_char_cursor#56 = print_char_cursor#55 [phi:print_uint->print_uchar#0] -- register_copy 
  // [93] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_uint->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [79] print_uchar::b#1 = byte0  print_uint::w#2 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [80] call print_uchar
  // [93] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [93] phi print_char_cursor#56 = print_char_cursor#10 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  // [93] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [81] return 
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

    // [94] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [95] print_char::ch#1 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [96] call print_char
// Table of hexadecimal digits
  // [89] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [89] phi print_char_cursor#37 = print_char_cursor#56 [phi:print_uchar->print_char#0] -- register_copy 
  // [89] phi print_char::ch#5 = print_char::ch#1 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [97] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [98] print_char::ch#2 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [99] call print_char
  // [89] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [89] phi print_char_cursor#37 = print_char_cursor#10 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [89] phi print_char::ch#5 = print_char::ch#2 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [100] return 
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

    // [90] *print_char_cursor#37 = print_char::ch#5 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [91] print_char_cursor#10 = ++ print_char_cursor#37 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [92] return 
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
  // [70] phi from print_cls to memset [phi:print_cls->memset]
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
    // [71] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [71] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [72] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [73] return 
  rts
  // memset::@2
__b2:
  // [74] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [75] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [71] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [71] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label op = $d
  .label s = $e
  .label i = $f
  .label w1 = $10
  .label j = $12
  .label w2 = $b
    // [1] call print_cls
  // [26] phi from main to print_cls [phi:main->print_cls]
  jsr print_cls
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi print_line_cursor#30 = print_screen#0 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [2] phi main::s#7 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z s
  // [2] phi print_char_cursor#74 = print_screen#0 [phi:main->main::@1#2] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [2] phi main::i#2 = 0 [phi:main->main::@1#3] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [2] phi from main::@7 to main::@1 [phi:main::@7->main::@1]
  // [2] phi print_line_cursor#30 = print_line_cursor#25 [phi:main::@7->main::@1#0] -- register_copy 
  // [2] phi main::s#7 = main::s#10 [phi:main::@7->main::@1#1] -- register_copy 
  // [2] phi print_char_cursor#74 = print_char_cursor#65 [phi:main::@7->main::@1#2] -- register_copy 
  // [2] phi main::i#2 = main::i#1 [phi:main::@7->main::@1#3] -- register_copy 
  // main::@1
__b1:
  // [3] main::$8 = main::i#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i
  asl
  // [4] main::w1#0 = words[main::$8] -- vwuz1=pwuc1_derefidx_vbuaa 
  tay
  lda words,y
  sta.z w1
  lda words+1,y
  sta.z w1+1
  // [5] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [5] phi print_line_cursor#28 = print_line_cursor#30 [phi:main::@1->main::@2#0] -- register_copy 
  // [5] phi main::s#5 = main::s#7 [phi:main::@1->main::@2#1] -- register_copy 
  // [5] phi print_char_cursor#64 = print_char_cursor#74 [phi:main::@1->main::@2#2] -- register_copy 
  // [5] phi main::j#2 = 0 [phi:main::@1->main::@2#3] -- vbuz1=vbuc1 
  lda #0
  sta.z j
  // [5] phi from main::@6 to main::@2 [phi:main::@6->main::@2]
  // [5] phi print_line_cursor#28 = print_line_cursor#25 [phi:main::@6->main::@2#0] -- register_copy 
  // [5] phi main::s#5 = main::s#10 [phi:main::@6->main::@2#1] -- register_copy 
  // [5] phi print_char_cursor#64 = print_char_cursor#65 [phi:main::@6->main::@2#2] -- register_copy 
  // [5] phi main::j#2 = main::j#1 [phi:main::@6->main::@2#3] -- register_copy 
  // main::@2
__b2:
  // [6] main::$9 = main::j#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z j
  asl
  // [7] main::w2#0 = words[main::$9] -- vwuz1=pwuc1_derefidx_vbuaa 
  tay
  lda words,y
  sta.z w2
  lda words+1,y
  sta.z w2+1
  // [8] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [8] phi print_line_cursor#21 = print_line_cursor#28 [phi:main::@2->main::@3#0] -- register_copy 
  // [8] phi main::s#3 = main::s#5 [phi:main::@2->main::@3#1] -- register_copy 
  // [8] phi print_char_cursor#58 = print_char_cursor#64 [phi:main::@2->main::@3#2] -- register_copy 
  // [8] phi main::op#2 = 0 [phi:main::@2->main::@3#3] -- vbuz1=vbuc1 
  lda #0
  sta.z op
  // [8] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [8] phi print_line_cursor#21 = print_line_cursor#25 [phi:main::@4->main::@3#0] -- register_copy 
  // [8] phi main::s#3 = main::s#10 [phi:main::@4->main::@3#1] -- register_copy 
  // [8] phi print_char_cursor#58 = print_char_cursor#65 [phi:main::@4->main::@3#2] -- register_copy 
  // [8] phi main::op#2 = main::op#1 [phi:main::@4->main::@3#3] -- register_copy 
  // main::@3
__b3:
  // [9] compare::w1#0 = main::w1#0 -- vwuz1=vwuz2 
  lda.z w1
  sta.z compare.w1
  lda.z w1+1
  sta.z compare.w1+1
  // [10] compare::w2#0 = main::w2#0
  // [11] compare::op#0 = main::op#2 -- vbuaa=vbuz1 
  lda.z op
  // [12] call compare
  jsr compare
  // main::@9
  // [13] main::s#1 = ++ main::s#3 -- vbuz1=_inc_vbuz1 
  inc.z s
  // [14] if(main::s#1!=3) goto main::@4 -- vbuz1_neq_vbuc1_then_la1 
  lda #3
  cmp.z s
  bne __b4
  // [15] phi from main::@9 to main::@5 [phi:main::@9->main::@5]
  // main::@5
  // [16] call print_ln
  // [65] phi from main::@5 to print_ln [phi:main::@5->print_ln]
  jsr print_ln
  // main::@10
  // [17] print_char_cursor#108 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [18] phi from main::@10 to main::@4 [phi:main::@10->main::@4]
  // [18] phi print_line_cursor#25 = print_line_cursor#0 [phi:main::@10->main::@4#0] -- register_copy 
  // [18] phi main::s#10 = 0 [phi:main::@10->main::@4#1] -- vbuz1=vbuc1 
  lda #0
  sta.z s
  // [18] phi print_char_cursor#65 = print_char_cursor#108 [phi:main::@10->main::@4#2] -- register_copy 
  // [18] phi from main::@9 to main::@4 [phi:main::@9->main::@4]
  // [18] phi print_line_cursor#25 = print_line_cursor#21 [phi:main::@9->main::@4#0] -- register_copy 
  // [18] phi main::s#10 = main::s#1 [phi:main::@9->main::@4#1] -- register_copy 
  // [18] phi print_char_cursor#65 = print_char_cursor#10 [phi:main::@9->main::@4#2] -- register_copy 
  // main::@4
__b4:
  // [19] main::op#1 = ++ main::op#2 -- vbuz1=_inc_vbuz1 
  inc.z op
  // [20] if(main::op#1!=6) goto main::@3 -- vbuz1_neq_vbuc1_then_la1 
  lda #6
  cmp.z op
  bne __b3
  // main::@6
  // [21] main::j#1 = ++ main::j#2 -- vbuz1=_inc_vbuz1 
  inc.z j
  // [22] if(main::j#1!=3) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #3
  cmp.z j
  bne __b2
  // main::@7
  // [23] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [24] if(main::i#1!=3) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  cmp.z i
  bne __b1
  // [25] phi from main::@7 main::@8 to main::@8 [phi:main::@7/main::@8->main::@8]
__b5:
// loop forever
  // main::@8
  jmp __b5
}

    // code segment
.segment Code
  // compare
// Compare two words using an operator
// void compare(__zp(8) unsigned int w1, __zp($b) unsigned int w2, __register(A) char op)
compare: {

    // constants

    // variables

  .label r = $a
  .label ops = 6
  .label w1 = 8
  .label w2 = $b
    // [29] if(compare::op#0==0) goto compare::@1 -- vbuaa_eq_0_then_la1 
  cmp #0
  bne !__b1+
  jmp __b1
!__b1:
  // compare::@7
  // [30] if(compare::op#0==1) goto compare::@2 -- vbuaa_eq_vbuc1_then_la1 
  cmp #1
  bne !__b2+
  jmp __b2
!__b2:
  // compare::@8
  // [31] if(compare::op#0==2) goto compare::@3 -- vbuaa_eq_vbuc1_then_la1 
  cmp #2
  bne !__b3+
  jmp __b3
!__b3:
  // compare::@9
  // [32] if(compare::op#0==3) goto compare::@4 -- vbuaa_eq_vbuc1_then_la1 
  cmp #3
  beq __b4
  // compare::@10
  // [33] if(compare::op#0==4) goto compare::@5 -- vbuaa_eq_vbuc1_then_la1 
  cmp #4
  beq __b5
  // compare::@11
  // [34] if(compare::op#0!=5) goto compare::@6 -- vbuaa_neq_vbuc1_then_la1 
  cmp #5
  bne __b8
  // compare::@12
  // [35] if(compare::w1#0==compare::w2#0) goto compare::@19 -- vwuz1_eq_vwuz2_then_la1 
  lda.z w1
  cmp.z w2
  bne !+
  lda.z w1+1
  cmp.z w2+1
  beq __b7
!:
  // [36] phi from compare::@12 to compare::@13 [phi:compare::@12->compare::@13]
  // compare::@13
  // [37] phi from compare::@13 to compare::@19 [phi:compare::@13->compare::@19]
  // [37] phi compare::r#12 = TT [phi:compare::@13->compare::@19#0] -- vbuz1=vbuc1 
  lda #TT
  sta.z r
  jmp __b19
  // [37] phi from compare::@12 to compare::@19 [phi:compare::@12->compare::@19]
__b7:
  // [37] phi compare::r#12 = FF [phi:compare::@12->compare::@19#0] -- vbuz1=vbuc1 
  lda #FF
  sta.z r
  // compare::@19
__b19:
  // [38] phi from compare::@19 to compare::@6 [phi:compare::@19->compare::@6]
  // [38] phi compare::r#10 = compare::r#12 [phi:compare::@19->compare::@6#0] -- register_copy 
  // [38] phi compare::ops#7 = compare::ops#1 [phi:compare::@19->compare::@6#1] -- pbuz1=pbuc1 
  lda #<ops_1
  sta.z ops
  lda #>ops_1
  sta.z ops+1
  jmp __b6
  // [38] phi from compare::@11 to compare::@6 [phi:compare::@11->compare::@6]
__b8:
  // [38] phi compare::r#10 = FF [phi:compare::@11->compare::@6#0] -- vbuz1=vbuc1 
  lda #FF
  sta.z r
  // [38] phi compare::ops#7 = (char *) 0 [phi:compare::@11->compare::@6#1] -- pbuz1=pbuc1 
  lda #<0
  sta.z ops
  sta.z ops+1
  // compare::@6
__b6:
  // [39] print_uint::w#0 = compare::w1#0
  // [40] call print_uint
  // [76] phi from compare::@6 to print_uint [phi:compare::@6->print_uint]
  // [76] phi print_char_cursor#55 = print_char_cursor#58 [phi:compare::@6->print_uint#0] -- register_copy 
  // [76] phi print_uint::w#2 = print_uint::w#0 [phi:compare::@6->print_uint#1] -- register_copy 
  jsr print_uint
  // compare::@25
  // [41] print_str::str#1 = compare::ops#7
  // [42] call print_str
  // [82] phi from compare::@25 to print_str [phi:compare::@25->print_str]
  jsr print_str
  // compare::@26
  // [43] print_uint::w#1 = compare::w2#0 -- vwuz1=vwuz2 
  lda.z w2
  sta.z print_uint.w
  lda.z w2+1
  sta.z print_uint.w+1
  // [44] call print_uint
  // [76] phi from compare::@26 to print_uint [phi:compare::@26->print_uint]
  // [76] phi print_char_cursor#55 = print_char_cursor#10 [phi:compare::@26->print_uint#0] -- register_copy 
  // [76] phi print_uint::w#2 = print_uint::w#1 [phi:compare::@26->print_uint#1] -- register_copy 
  jsr print_uint
  // compare::@27
  // [45] print_char::ch#3 = compare::r#10 -- vbuaa=vbuz1 
  lda.z r
  // [46] call print_char
  // [89] phi from compare::@27 to print_char [phi:compare::@27->print_char]
  // [89] phi print_char_cursor#37 = print_char_cursor#10 [phi:compare::@27->print_char#0] -- register_copy 
  // [89] phi print_char::ch#5 = print_char::ch#3 [phi:compare::@27->print_char#1] -- register_copy 
  jsr print_char
  // [47] phi from compare::@27 to compare::@28 [phi:compare::@27->compare::@28]
  // compare::@28
  // [48] call print_char
  // [89] phi from compare::@28 to print_char [phi:compare::@28->print_char]
  // [89] phi print_char_cursor#37 = print_char_cursor#10 [phi:compare::@28->print_char#0] -- register_copy 
  // [89] phi print_char::ch#5 = ' ' [phi:compare::@28->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // compare::@return
  // [49] return 
  rts
  // compare::@5
__b5:
  // [50] if(compare::w1#0!=compare::w2#0) goto compare::@20 -- vwuz1_neq_vwuz2_then_la1 
  lda.z w1+1
  cmp.z w2+1
  bne __b9
  lda.z w1
  cmp.z w2
  bne __b9
  // [51] phi from compare::@5 to compare::@14 [phi:compare::@5->compare::@14]
  // compare::@14
  // [52] phi from compare::@14 to compare::@20 [phi:compare::@14->compare::@20]
  // [52] phi compare::r#13 = TT [phi:compare::@14->compare::@20#0] -- vbuz1=vbuc1 
  lda #TT
  sta.z r
  jmp __b20
  // [52] phi from compare::@5 to compare::@20 [phi:compare::@5->compare::@20]
__b9:
  // [52] phi compare::r#13 = FF [phi:compare::@5->compare::@20#0] -- vbuz1=vbuc1 
  lda #FF
  sta.z r
  // compare::@20
__b20:
  // [38] phi from compare::@20 to compare::@6 [phi:compare::@20->compare::@6]
  // [38] phi compare::r#10 = compare::r#13 [phi:compare::@20->compare::@6#0] -- register_copy 
  // [38] phi compare::ops#7 = compare::ops#2 [phi:compare::@20->compare::@6#1] -- pbuz1=pbuc1 
  lda #<ops_2
  sta.z ops
  lda #>ops_2
  sta.z ops+1
  jmp __b6
  // compare::@4
__b4:
  // [53] if(compare::w1#0<compare::w2#0) goto compare::@21 -- vwuz1_lt_vwuz2_then_la1 
  lda.z w1+1
  cmp.z w2+1
  bcc __b10
  bne !+
  lda.z w1
  cmp.z w2
  bcc __b10
!:
  // [54] phi from compare::@4 to compare::@15 [phi:compare::@4->compare::@15]
  // compare::@15
  // [55] phi from compare::@15 to compare::@21 [phi:compare::@15->compare::@21]
  // [55] phi compare::r#14 = TT [phi:compare::@15->compare::@21#0] -- vbuz1=vbuc1 
  lda #TT
  sta.z r
  jmp __b21
  // [55] phi from compare::@4 to compare::@21 [phi:compare::@4->compare::@21]
__b10:
  // [55] phi compare::r#14 = FF [phi:compare::@4->compare::@21#0] -- vbuz1=vbuc1 
  lda #FF
  sta.z r
  // compare::@21
__b21:
  // [38] phi from compare::@21 to compare::@6 [phi:compare::@21->compare::@6]
  // [38] phi compare::r#10 = compare::r#14 [phi:compare::@21->compare::@6#0] -- register_copy 
  // [38] phi compare::ops#7 = compare::ops#3 [phi:compare::@21->compare::@6#1] -- pbuz1=pbuc1 
  lda #<ops_3
  sta.z ops
  lda #>ops_3
  sta.z ops+1
  jmp __b6
  // compare::@3
__b3:
  // [56] if(compare::w1#0<=compare::w2#0) goto compare::@22 -- vwuz1_le_vwuz2_then_la1 
  lda.z w1+1
  cmp.z w2+1
  bne !+
  lda.z w1
  cmp.z w2
  beq __b11
!:
  bcc __b11
  // [57] phi from compare::@3 to compare::@16 [phi:compare::@3->compare::@16]
  // compare::@16
  // [58] phi from compare::@16 to compare::@22 [phi:compare::@16->compare::@22]
  // [58] phi compare::r#15 = TT [phi:compare::@16->compare::@22#0] -- vbuz1=vbuc1 
  lda #TT
  sta.z r
  jmp __b22
  // [58] phi from compare::@3 to compare::@22 [phi:compare::@3->compare::@22]
__b11:
  // [58] phi compare::r#15 = FF [phi:compare::@3->compare::@22#0] -- vbuz1=vbuc1 
  lda #FF
  sta.z r
  // compare::@22
__b22:
  // [38] phi from compare::@22 to compare::@6 [phi:compare::@22->compare::@6]
  // [38] phi compare::r#10 = compare::r#15 [phi:compare::@22->compare::@6#0] -- register_copy 
  // [38] phi compare::ops#7 = compare::ops#4 [phi:compare::@22->compare::@6#1] -- pbuz1=pbuc1 
  lda #<ops_4
  sta.z ops
  lda #>ops_4
  sta.z ops+1
  jmp __b6
  // compare::@2
__b2:
  // [59] if(compare::w1#0>compare::w2#0) goto compare::@23 -- vwuz1_gt_vwuz2_then_la1 
  lda.z w2+1
  cmp.z w1+1
  bcc __b12
  bne !+
  lda.z w2
  cmp.z w1
  bcc __b12
!:
  // [60] phi from compare::@2 to compare::@17 [phi:compare::@2->compare::@17]
  // compare::@17
  // [61] phi from compare::@17 to compare::@23 [phi:compare::@17->compare::@23]
  // [61] phi compare::r#16 = TT [phi:compare::@17->compare::@23#0] -- vbuz1=vbuc1 
  lda #TT
  sta.z r
  jmp __b23
  // [61] phi from compare::@2 to compare::@23 [phi:compare::@2->compare::@23]
__b12:
  // [61] phi compare::r#16 = FF [phi:compare::@2->compare::@23#0] -- vbuz1=vbuc1 
  lda #FF
  sta.z r
  // compare::@23
__b23:
  // [38] phi from compare::@23 to compare::@6 [phi:compare::@23->compare::@6]
  // [38] phi compare::r#10 = compare::r#16 [phi:compare::@23->compare::@6#0] -- register_copy 
  // [38] phi compare::ops#7 = compare::ops#5 [phi:compare::@23->compare::@6#1] -- pbuz1=pbuc1 
  lda #<ops_5
  sta.z ops
  lda #>ops_5
  sta.z ops+1
  jmp __b6
  // compare::@1
__b1:
  // [62] if(compare::w1#0>=compare::w2#0) goto compare::@24 -- vwuz1_ge_vwuz2_then_la1 
  lda.z w2+1
  cmp.z w1+1
  bne !+
  lda.z w2
  cmp.z w1
  beq __b13
!:
  bcc __b13
  // [63] phi from compare::@1 to compare::@18 [phi:compare::@1->compare::@18]
  // compare::@18
  // [64] phi from compare::@18 to compare::@24 [phi:compare::@18->compare::@24]
  // [64] phi compare::r#17 = TT [phi:compare::@18->compare::@24#0] -- vbuz1=vbuc1 
  lda #TT
  sta.z r
  jmp __b24
  // [64] phi from compare::@1 to compare::@24 [phi:compare::@1->compare::@24]
__b13:
  // [64] phi compare::r#17 = FF [phi:compare::@1->compare::@24#0] -- vbuz1=vbuc1 
  lda #FF
  sta.z r
  // compare::@24
__b24:
  // [38] phi from compare::@24 to compare::@6 [phi:compare::@24->compare::@6]
  // [38] phi compare::r#10 = compare::r#17 [phi:compare::@24->compare::@6#0] -- register_copy 
  // [38] phi compare::ops#7 = compare::ops#6 [phi:compare::@24->compare::@6#1] -- pbuz1=pbuc1 
  lda #<ops_6
  sta.z ops
  lda #>ops_6
  sta.z ops+1
  jmp __b6
.segment Data
  ops_1: .text "!="
  .byte 0
.segment Data
  ops_2: .text "=="
  .byte 0
.segment Data
  ops_3: .text ">="
  .byte 0
.segment Data
  ops_4: .text "> "
  .byte 0
.segment Data
  ops_5: .text "<="
  .byte 0
.segment Data
  ops_6: .text "< "
  .byte 0
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"
.segment Data
  words: .word $12, $3f34, $cfed

