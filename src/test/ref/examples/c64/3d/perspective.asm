  // Commodore 64 PRG executable file
.file [name="perspective.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// 3D Rotation using a Rotation Matrix
// Based on: 
// - C= Hacking Magazine Issue 8. http://www.ffd2.com/fridge/chacking/c=hacking8.txt
// - Codebase64 Article http://codebase64.org/doku.php?id=base:3d_rotation  
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_line_cursor = 4
  .label psp1 = 6
  .label psp2 = 8
  .label xr = $a
  .label yr = $b
  .label zr = $c
    // code segment
.segment Code
  // print_str
// Print a zero-terminated string
// void print_str(__zp(6) char *str)
print_str: {

    // constants

    // variables

  .label str = $f
    // [72] phi from print_str print_str::@3 to print_str::@1 [phi:print_str/print_str::@3->print_str::@1]
  // [72] phi print_char_cursor#1 = print_char_cursor#77 [phi:print_str/print_str::@3->print_str::@1#0] -- register_copy 
  // [72] phi print_str::str#7 = print_str::str#10 [phi:print_str/print_str::@3->print_str::@1#1] -- register_copy 
  // print_str::@1
__b1:
  // [73] if(0!=*print_str::str#7) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [74] return 
  rts
  // print_str::@2
__b2:
  // [75] print_char::ch#0 = *print_str::str#7 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [76] call print_char
  // [107] phi from print_str::@2 to print_char [phi:print_str::@2->print_char]
  // [107] phi print_char_cursor#45 = print_char_cursor#1 [phi:print_str::@2->print_char#0] -- register_copy 
  // [107] phi print_char::ch#5 = print_char::ch#0 [phi:print_str::@2->print_char#1] -- register_copy 
  jsr print_char
  // print_str::@3
  // [77] print_str::str#0 = ++ print_str::str#7 -- pbuz1=_inc_pbuz1 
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

    // [103] phi from print_ln to print_ln::@1 [phi:print_ln->print_ln::@1]
  // [103] phi print_line_cursor#12 = print_screen#0 [phi:print_ln->print_ln::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [103] phi from print_ln::@1 to print_ln::@1 [phi:print_ln::@1->print_ln::@1]
  // [103] phi print_line_cursor#12 = print_line_cursor#0 [phi:print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [104] print_line_cursor#0 = print_line_cursor#12 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [105] if(print_line_cursor#0<print_char_cursor#1) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [106] return 
  rts
}

    // code segment
.segment Code
  // print_schar
// Print a signed char as HEX
// void print_schar(__register(X) signed char b)
print_schar: {

    // constants

    // variables

    // [79] if(print_schar::b#4<0) goto print_schar::@1 -- vbsxx_lt_0_then_la1 
  cpx #0
  bmi __b1
  // [80] phi from print_schar to print_schar::@3 [phi:print_schar->print_schar::@3]
  // print_schar::@3
  // [81] call print_char
  // [107] phi from print_schar::@3 to print_char [phi:print_schar::@3->print_char]
  // [107] phi print_char_cursor#45 = print_char_cursor#1 [phi:print_schar::@3->print_char#0] -- register_copy 
  // [107] phi print_char::ch#5 = ' ' [phi:print_schar::@3->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [82] phi from print_schar::@3 print_schar::@4 to print_schar::@2 [phi:print_schar::@3/print_schar::@4->print_schar::@2]
  // [82] phi print_schar::b#6 = print_schar::b#4 [phi:print_schar::@3/print_schar::@4->print_schar::@2#0] -- register_copy 
  // print_schar::@2
__b2:
  // [83] print_uchar::b#0 = (char)print_schar::b#6
  // [84] call print_uchar
  // [94] phi from print_schar::@2 to print_uchar [phi:print_schar::@2->print_uchar]
  // [94] phi print_char_cursor#72 = print_char_cursor#11 [phi:print_schar::@2->print_uchar#0] -- register_copy 
  // [94] phi print_uchar::b#3 = print_uchar::b#0 [phi:print_schar::@2->print_uchar#1] -- register_copy 
  jsr print_uchar
  // print_schar::@return
  // [85] return 
  rts
  // [86] phi from print_schar to print_schar::@1 [phi:print_schar->print_schar::@1]
  // print_schar::@1
__b1:
  // [87] call print_char
  // [107] phi from print_schar::@1 to print_char [phi:print_schar::@1->print_char]
  // [107] phi print_char_cursor#45 = print_char_cursor#1 [phi:print_schar::@1->print_char#0] -- register_copy 
  // [107] phi print_char::ch#5 = '-' [phi:print_schar::@1->print_char#1] -- vbuaa=vbuc1 
  lda #'-'
  jsr print_char
  // print_schar::@4
  // [88] print_schar::b#0 = - print_schar::b#4 -- vbsxx=_neg_vbsxx 
  txa
  eor #$ff
  clc
  adc #1
  tax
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

    // [95] print_uchar::$0 = print_uchar::b#3 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [96] print_char::ch#3 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [97] call print_char
// Table of hexadecimal digits
  // [107] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [107] phi print_char_cursor#45 = print_char_cursor#72 [phi:print_uchar->print_char#0] -- register_copy 
  // [107] phi print_char::ch#5 = print_char::ch#3 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [98] print_uchar::$2 = print_uchar::b#3 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [99] print_char::ch#4 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [100] call print_char
  // [107] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [107] phi print_char_cursor#45 = print_char_cursor#11 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [107] phi print_char::ch#5 = print_char::ch#4 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [101] return 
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

    // [108] *print_char_cursor#45 = print_char::ch#5 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [109] print_char_cursor#11 = ++ print_char_cursor#45 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [110] return 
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

    // [36] call memset
  // [65] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [37] return 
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

  .label dst = $d
    // [66] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [66] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [67] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [68] return 
  rts
  // memset::@2
__b2:
  // [69] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [70] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [66] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [66] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  sei
  // [10] call mulf_init
  // [17] phi from main to mulf_init [phi:main->mulf_init]
  jsr mulf_init
  // main::@1
  // [11] psp1 = (unsigned int)mulf_sqr1 -- vwuz1=vwuc1 
  lda #<mulf_sqr1
  sta.z psp1
  lda #>mulf_sqr1
  sta.z psp1+1
  // [12] psp2 = (unsigned int)mulf_sqr2 -- vwuz1=vwuc1 
  lda #<mulf_sqr2
  sta.z psp2
  lda #>mulf_sqr2
  sta.z psp2+1
  // [13] call print_cls
  // [35] phi from main::@1 to print_cls [phi:main::@1->print_cls]
  jsr print_cls
  // [14] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [15] call do_perspective
  // [38] phi from main::@2 to do_perspective [phi:main::@2->do_perspective]
  jsr do_perspective
  // main::@return
  // [16] return 
  rts
}

    // code segment
.segment Code
  // do_perspective
// void do_perspective(signed char x, signed char y, signed char z)
do_perspective: {

    // constants
  .label x = $39
  .label y = -$47
  .label z = $36

    // variables

    // [39] call print_str
  // [71] phi from do_perspective to print_str [phi:do_perspective->print_str]
  // [71] phi print_char_cursor#77 = print_screen#0 [phi:do_perspective->print_str#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [71] phi print_str::str#10 = do_perspective::str [phi:do_perspective->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // [40] phi from do_perspective to do_perspective::@1 [phi:do_perspective->do_perspective::@1]
  // do_perspective::@1
  // [41] call print_schar
  // [78] phi from do_perspective::@1 to print_schar [phi:do_perspective::@1->print_schar]
  // [78] phi print_schar::b#4 = do_perspective::x#0 [phi:do_perspective::@1->print_schar#0] -- vbsxx=vbsc1 
  ldx #x
  jsr print_schar
  // [42] phi from do_perspective::@1 to do_perspective::@2 [phi:do_perspective::@1->do_perspective::@2]
  // do_perspective::@2
  // [43] call print_str
  // [71] phi from do_perspective::@2 to print_str [phi:do_perspective::@2->print_str]
  // [71] phi print_char_cursor#77 = print_char_cursor#11 [phi:do_perspective::@2->print_str#0] -- register_copy 
  // [71] phi print_str::str#10 = do_perspective::str1 [phi:do_perspective::@2->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // [44] phi from do_perspective::@2 to do_perspective::@3 [phi:do_perspective::@2->do_perspective::@3]
  // do_perspective::@3
  // [45] call print_schar
  // [78] phi from do_perspective::@3 to print_schar [phi:do_perspective::@3->print_schar]
  // [78] phi print_schar::b#4 = do_perspective::y#0 [phi:do_perspective::@3->print_schar#0] -- vbsxx=vbsc1 
  ldx #y
  jsr print_schar
  // [46] phi from do_perspective::@3 to do_perspective::@4 [phi:do_perspective::@3->do_perspective::@4]
  // do_perspective::@4
  // [47] call print_str
  // [71] phi from do_perspective::@4 to print_str [phi:do_perspective::@4->print_str]
  // [71] phi print_char_cursor#77 = print_char_cursor#11 [phi:do_perspective::@4->print_str#0] -- register_copy 
  // [71] phi print_str::str#10 = do_perspective::str1 [phi:do_perspective::@4->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // [48] phi from do_perspective::@4 to do_perspective::@5 [phi:do_perspective::@4->do_perspective::@5]
  // do_perspective::@5
  // [49] call print_schar
  // [78] phi from do_perspective::@5 to print_schar [phi:do_perspective::@5->print_schar]
  // [78] phi print_schar::b#4 = do_perspective::z#0 [phi:do_perspective::@5->print_schar#0] -- vbsxx=vbsc1 
  ldx #z
  jsr print_schar
  // [50] phi from do_perspective::@5 to do_perspective::@6 [phi:do_perspective::@5->do_perspective::@6]
  // do_perspective::@6
  // [51] call print_str
  // [71] phi from do_perspective::@6 to print_str [phi:do_perspective::@6->print_str]
  // [71] phi print_char_cursor#77 = print_char_cursor#11 [phi:do_perspective::@6->print_str#0] -- register_copy 
  // [71] phi print_str::str#10 = do_perspective::str3 [phi:do_perspective::@6->print_str#1] -- pbuz1=pbuc1 
  lda #<str3
  sta.z print_str.str
  lda #>str3
  sta.z print_str.str+1
  jsr print_str
  // [52] phi from do_perspective::@6 to do_perspective::@7 [phi:do_perspective::@6->do_perspective::@7]
  // do_perspective::@7
  // [53] call perspective
  jsr perspective
  // do_perspective::@8
  // [54] print_uchar::b#1 = (char)xr -- vbuxx=vbuz1 
  ldx.z xr
  // [55] call print_uchar
  // [94] phi from do_perspective::@8 to print_uchar [phi:do_perspective::@8->print_uchar]
  // [94] phi print_char_cursor#72 = print_char_cursor#1 [phi:do_perspective::@8->print_uchar#0] -- register_copy 
  // [94] phi print_uchar::b#3 = print_uchar::b#1 [phi:do_perspective::@8->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [56] phi from do_perspective::@8 to do_perspective::@9 [phi:do_perspective::@8->do_perspective::@9]
  // do_perspective::@9
  // [57] call print_str
  // [71] phi from do_perspective::@9 to print_str [phi:do_perspective::@9->print_str]
  // [71] phi print_char_cursor#77 = print_char_cursor#11 [phi:do_perspective::@9->print_str#0] -- register_copy 
  // [71] phi print_str::str#10 = do_perspective::str1 [phi:do_perspective::@9->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // do_perspective::@10
  // [58] print_uchar::b#2 = (char)yr -- vbuxx=vbuz1 
  ldx.z yr
  // [59] call print_uchar
  // [94] phi from do_perspective::@10 to print_uchar [phi:do_perspective::@10->print_uchar]
  // [94] phi print_char_cursor#72 = print_char_cursor#1 [phi:do_perspective::@10->print_uchar#0] -- register_copy 
  // [94] phi print_uchar::b#3 = print_uchar::b#2 [phi:do_perspective::@10->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [60] phi from do_perspective::@10 to do_perspective::@11 [phi:do_perspective::@10->do_perspective::@11]
  // do_perspective::@11
  // [61] call print_str
  // [71] phi from do_perspective::@11 to print_str [phi:do_perspective::@11->print_str]
  // [71] phi print_char_cursor#77 = print_char_cursor#11 [phi:do_perspective::@11->print_str#0] -- register_copy 
  // [71] phi print_str::str#10 = do_perspective::str5 [phi:do_perspective::@11->print_str#1] -- pbuz1=pbuc1 
  lda #<str5
  sta.z print_str.str
  lda #>str5
  sta.z print_str.str+1
  jsr print_str
  // [62] phi from do_perspective::@11 to do_perspective::@12 [phi:do_perspective::@11->do_perspective::@12]
  // do_perspective::@12
  // [63] call print_ln
  // [102] phi from do_perspective::@12 to print_ln [phi:do_perspective::@12->print_ln]
  jsr print_ln
  // do_perspective::@return
  // [64] return 
  rts
.segment Data
  str: .text "("
  .byte 0
.segment Data
  str1: .text ","
  .byte 0
.segment Data
  str3: .text ") -> ("
  .byte 0
.segment Data
  str5: .text ")"
  .byte 0
}

    // code segment
.segment Code
  // perspective
// Apply perspective to a 3d-point. Result is returned in (*xr,*yr) 
// Implemented in assembler to utilize seriously fast multiplication 
// void perspective(signed char x, signed char y, signed char z)
perspective: {

    // constants

    // variables

    // [89] xr = do_perspective::x#0 -- vbsz1=vbsc1 
  lda #do_perspective.x
  sta.z xr
  // [90] yr = do_perspective::y#0 -- vbsz1=vbsc1 
  lda #do_perspective.y
  sta.z yr
  // [91] zr = do_perspective::z#0 -- vbsz1=vbsc1 
  lda #do_perspective.z
  sta.z zr
  // asm { ldazr staPP+1 PP: ldaPERSP_Z stapsp1 eor#$ff stapsp2 clc ldyyr lda(psp1),y sbc(psp2),y adc#$80 stayr clc ldyxr lda(psp1),y sbc(psp2),y adc#$80 staxr  }
  sta PP+1
PP:
  lda PERSP_Z
  sta psp1
  eor #$ff
  sta psp2
  clc
  ldy yr
  lda (psp1),y
  sbc (psp2),y
  adc #$80
  sta yr
  clc
  ldy xr
  lda (psp1),y
  sbc (psp2),y
  adc #$80
  sta xr
  // perspective::@return
  // [93] return 
  rts
}

    // code segment
.segment Code
  // mulf_init
// Initialize the mulf_sqr multiplication tables with f(x)=int(x*x) and g(x) = f(1-x) 
// void mulf_init()
mulf_init: {

    // constants

    // variables

  .label add = $f
  .label sqr = $d
  .label val = $11
    // [18] phi from mulf_init to mulf_init::@1 [phi:mulf_init->mulf_init::@1]
  // [18] phi mulf_init::add#2 = 1 [phi:mulf_init->mulf_init::@1#0] -- vwsz1=vwsc1 
  lda #<1
  sta.z add
  lda #>1
  sta.z add+1
  // [18] phi mulf_init::i#2 = 0 [phi:mulf_init->mulf_init::@1#1] -- vbuyy=vbuc1 
  tay
  // [18] phi mulf_init::sqr#2 = 0 [phi:mulf_init->mulf_init::@1#2] -- vwsz1=vwsc1 
  sta.z sqr
  sta.z sqr+1
  // [18] phi from mulf_init::@1 to mulf_init::@1 [phi:mulf_init::@1->mulf_init::@1]
  // [18] phi mulf_init::add#2 = mulf_init::add#1 [phi:mulf_init::@1->mulf_init::@1#0] -- register_copy 
  // [18] phi mulf_init::i#2 = mulf_init::i#1 [phi:mulf_init::@1->mulf_init::@1#1] -- register_copy 
  // [18] phi mulf_init::sqr#2 = mulf_init::sqr#1 [phi:mulf_init::@1->mulf_init::@1#2] -- register_copy 
  // mulf_init::@1
__b1:
  // [19] mulf_init::val#0 = byte1  mulf_init::sqr#2 -- vbuz1=_byte1_vwsz2 
  lda.z sqr+1
  sta.z val
  // [20] mulf_sqr1[mulf_init::i#2] = mulf_init::val#0 -- pbuc1_derefidx_vbuyy=vbuz1 
  sta mulf_sqr1,y
  // [21] (mulf_sqr1+$100)[mulf_init::i#2] = mulf_init::val#0 -- pbuc1_derefidx_vbuyy=vbuz1 
  sta mulf_sqr1+$100,y
  // [22] mulf_init::$2 = - mulf_init::i#2 -- vbuxx=_neg_vbuyy 
  tya
  eor #$ff
  tax
  inx
  // [23] mulf_sqr1[mulf_init::$2] = mulf_init::val#0 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z val
  sta mulf_sqr1,x
  // [24] (mulf_sqr1+$100)[mulf_init::$2] = mulf_init::val#0 -- pbuc1_derefidx_vbuxx=vbuz1 
  sta mulf_sqr1+$100,x
  // [25] (mulf_sqr2+1)[mulf_init::i#2] = mulf_init::val#0 -- pbuc1_derefidx_vbuyy=vbuz1 
  sta mulf_sqr2+1,y
  // [26] (mulf_sqr2+$100+1)[mulf_init::i#2] = mulf_init::val#0 -- pbuc1_derefidx_vbuyy=vbuz1 
  sta mulf_sqr2+$100+1,y
  // [27] mulf_init::$6 = 1 - mulf_init::i#2 -- vbuxx=vbuc1_minus_vbuyy 
  tya
  eor #$ff
  tax
  axs #-1-1
  // [28] mulf_sqr2[mulf_init::$6] = mulf_init::val#0 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z val
  sta mulf_sqr2,x
  // [29] (mulf_sqr2+$100)[mulf_init::$6] = mulf_init::val#0 -- pbuc1_derefidx_vbuxx=vbuz1 
  sta mulf_sqr2+$100,x
  // [30] mulf_init::sqr#1 = mulf_init::sqr#2 + mulf_init::add#2 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z sqr
  adc.z add
  sta.z sqr
  lda.z sqr+1
  adc.z add+1
  sta.z sqr+1
  // [31] mulf_init::add#1 = mulf_init::add#2 + 2 -- vwsz1=vwsz1_plus_vbsc1 
  lda.z add
  clc
  adc #<2
  sta.z add
  lda.z add+1
  adc #>2
  sta.z add+1
  // [32] mulf_init::i#1 = ++ mulf_init::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [33] if(mulf_init::i#1!=$81) goto mulf_init::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$81
  bne __b1
  // mulf_init::@return
  // [34] return 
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
  // [1] xr = 0 -- vbsz1=vbsc1 
  lda #0
  sta.z xr
  // [2] yr = 0 -- vbsz1=vbsc1 
  sta.z yr
  // [3] zr = 0 -- vbsz1=vbsc1 
  sta.z zr
  // [4] psp1 = 0 -- vwuz1=vwuc1 
  sta.z psp1
  sta.z psp1+1
  // [5] psp2 = 0 -- vwuz1=vwuc1 
  sta.z psp2
  sta.z psp2+1
  // [6] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [7] call main
  jsr main
  // __start::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"
.segment Data
  // Multiplication tables for seriously fast multiplication. 
  // This version is optimized for speed over accuracy
  // - It can multiply signed numbers with no extra code - but only for numbers in [-$3f;$3f]  
  // - It throws away the low part of the 32-bit result
  // - It return >a*b*4 to maximize precision (when passed maximal input values $3f*$3f the result is $3e) 
  // See the following for information about the method
  // - http://codebase64.org/doku.php?id=base:seriously_fast_multiplication 
  // - http://codebase64.org/doku.php?id=magazines:chacking16
  // mulf_sqr tables will contain f(x)=int(x*x) and g(x) = f(1-x).
  // f(x) = >(( x * x ))
  .align $100
  mulf_sqr1: .fill $200, 0
.segment Data
  // g(x) =  >((( 1 - x ) * ( 1 - x )))
  .align $100
  mulf_sqr2: .fill $200, 0
.segment Data
  // Perspective multiplication table containing (d/(z0-z)[z] for each z-value   
  .align $100
PERSP_Z:
{
    .var d = 256.0	
    .var z0 = 5.0	
    .for(var z=0;z<$100;z++) {
    	.if(z>127) {
    		.byte round(d / (z0 - ((z - 256) / 64.0)));
    	} else {
    		.byte round(d / (z0 - (z / 64.0)));
    	}
    }
	}


