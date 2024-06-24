  // Commodore 64 PRG executable file
.file [name="struct-ptr-22.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates problem with missing parenthesis in double-dereferencing
// https://gitlab.com/camelot/kickc/issues/270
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
// void print_str(__zp(2) char *str)
print_str: {

    // constants

    // variables

  .label str = 6
    // [22] phi from print_str print_str::@3 to print_str::@1 [phi:print_str/print_str::@3->print_str::@1]
  // [22] phi print_char_cursor#1 = print_char_cursor#48 [phi:print_str/print_str::@3->print_str::@1#0] -- register_copy 
  // [22] phi print_str::str#3 = print_str::str#6 [phi:print_str/print_str::@3->print_str::@1#1] -- register_copy 
  // print_str::@1
__b1:
  // [23] if(0!=*print_str::str#3) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [24] return 
  rts
  // print_str::@2
__b2:
  // [25] print_char::ch#0 = *print_str::str#3 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [26] call print_char
  // [47] phi from print_str::@2 to print_char [phi:print_str::@2->print_char]
  // [47] phi print_char_cursor#29 = print_char_cursor#1 [phi:print_str::@2->print_char#0] -- register_copy 
  // [47] phi print_char::ch#3 = print_char::ch#0 [phi:print_str::@2->print_char#1] -- register_copy 
  jsr print_char
  // print_str::@3
  // [27] print_str::str#0 = ++ print_str::str#3 -- pbuz1=_inc_pbuz1 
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

    // [37] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [37] phi print_line_cursor#11 = print_line_cursor#21 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [38] print_line_cursor#0 = print_line_cursor#11 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [39] if(print_line_cursor#0<print_char_cursor#30) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [40] return 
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

    // [29] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [30] print_char::ch#1 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [31] call print_char
// Table of hexadecimal digits
  // [47] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [47] phi print_char_cursor#29 = print_char_cursor#1 [phi:print_uchar->print_char#0] -- register_copy 
  // [47] phi print_char::ch#3 = print_char::ch#1 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [32] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [33] print_char::ch#2 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [34] call print_char
  // [47] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [47] phi print_char_cursor#29 = print_char_cursor#30 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [47] phi print_char::ch#3 = print_char::ch#2 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [35] return 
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

    // [48] *print_char_cursor#29 = print_char::ch#3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [49] print_char_cursor#30 = ++ print_char_cursor#29 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [50] return 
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

    // [19] call memset
  // [41] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [20] return 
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
    // [42] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [42] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [43] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [44] return 
  rts
  // memset::@2
__b2:
  // [45] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [46] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [42] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [42] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// int main()
main: {

    // constants

    // variables

  .label main__13 = 8
    // [0] *((char **)files) = (char *) 16384 -- _deref_qbuc1=pbuc2 
  lda #<$4000
  sta files
  lda #>$4000
  sta files+1
  // [1] (*((char **)files))[3] = $aa -- (_deref_qbuc1)_derefidx_vbuc2=vbuc3 
  lda #$aa
  ldy #3
  ldx files
  stx.z $fe
  ldx files+1
  stx.z $ff
  sta ($fe),y
  // [2] main::$13 = *((char **)files) -- pbuz1=_deref_qbuc1 
  lda files
  sta.z main__13
  lda files+1
  sta.z main__13+1
  // [3] main::$13[4] = $cc -- pbuz1_derefidx_vbuc1=vbuc2 
  // writes address 0x0000 (wrong!)
  lda #$cc
  ldy #4
  sta (main__13),y
  // [4] call print_cls
// writes address 0x4004 (right!)
  // [18] phi from main to print_cls [phi:main->print_cls]
  jsr print_cls
  // [5] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [6] call print_str
  // [21] phi from main::@1 to print_str [phi:main::@1->print_str]
  // [21] phi print_char_cursor#48 = print_screen#0 [phi:main::@1->print_str#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [21] phi print_str::str#6 = main::str [phi:main::@1->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // main::@2
  // [7] print_uchar::b#0 = *((char *) 0) -- vbuxx=_deref_pbuc1 
  ldx.z 0
  // [8] call print_uchar
  // [28] phi from main::@2 to print_uchar [phi:main::@2->print_uchar]
  // [28] phi print_uchar::b#2 = print_uchar::b#0 [phi:main::@2->print_uchar#0] -- register_copy 
  jsr print_uchar
  // [9] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [10] call print_ln
  // [36] phi from main::@3 to print_ln [phi:main::@3->print_ln]
  // [36] phi print_line_cursor#21 = print_screen#0 [phi:main::@3->print_ln#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  jsr print_ln
  // main::@4
  // [11] print_char_cursor#49 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [12] call print_str
  // [21] phi from main::@4 to print_str [phi:main::@4->print_str]
  // [21] phi print_char_cursor#48 = print_char_cursor#49 [phi:main::@4->print_str#0] -- register_copy 
  // [21] phi print_str::str#6 = main::str1 [phi:main::@4->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // main::@5
  // [13] print_uchar::b#1 = *((char *) 16388) -- vbuxx=_deref_pbuc1 
  ldx $4004
  // [14] call print_uchar
  // [28] phi from main::@5 to print_uchar [phi:main::@5->print_uchar]
  // [28] phi print_uchar::b#2 = print_uchar::b#1 [phi:main::@5->print_uchar#0] -- register_copy 
  jsr print_uchar
  // [15] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [16] call print_ln
  // [36] phi from main::@6 to print_ln [phi:main::@6->print_ln]
  // [36] phi print_line_cursor#21 = print_line_cursor#0 [phi:main::@6->print_ln#0] -- register_copy 
  jsr print_ln
  // main::@return
  // [17] return 
  rts
.segment Data
  str: .text "$0000="
  .byte 0
.segment Data
  str1: .text "$4004="
  .byte 0
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"
.segment Data
  files: .fill 2*$a, 0

