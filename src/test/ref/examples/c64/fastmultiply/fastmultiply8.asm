  // Commodore 64 PRG executable file
.file [name="fastmultiply8.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Seriously fast multiply 8-bit version (8bit*8bit=8bit)
// Multiplies two signed 8-bit numbers and results in an 8-bit number
// C=A*B, A in [-64;64], B in [-96;95], C in [-96;95] - 64 acts a 1 (X*64=X)
// Uses the formula a*b = (a+b)^2/4 - (a-b)^2/4
// See the following for information about the method
// - http://codebase64.org/doku.php?id=base:seriously_fast_multiplication 
// - http://codebase64.org/doku.php?id=magazines:chacking16
  // Global constants and variables

    // constants
  .label print_screen = $400

    // variables

    // code segment
.segment Code
  // print_schar_at
// Print a signed char as hex at a specific screen position
// void print_schar_at(__zp(6) signed char b, __zp(2) char *at)
print_schar_at: {

    // constants

    // variables

  .label at = 4
  .label b = 6
    // [46] if(print_schar_at::b#4<0) goto print_schar_at::@1 -- vbsz1_lt_0_then_la1 
  lda.z b
  bmi __b1
  // print_schar_at::@3
  // [47] print_char_at::at#1 = print_schar_at::at#3
  // [48] call print_char_at
  // [65] phi from print_schar_at::@3 to print_char_at [phi:print_schar_at::@3->print_char_at]
  // [65] phi print_char_at::at#4 = print_char_at::at#1 [phi:print_schar_at::@3->print_char_at#0] -- register_copy 
  // [65] phi print_char_at::ch#4 = ' ' [phi:print_schar_at::@3->print_char_at#1] -- vbuxx=vbuc1 
  ldx #' '
  jsr print_char_at
  // [49] phi from print_schar_at::@3 print_schar_at::@4 to print_schar_at::@2 [phi:print_schar_at::@3/print_schar_at::@4->print_schar_at::@2]
  // [49] phi print_schar_at::b#6 = print_schar_at::b#4 [phi:print_schar_at::@3/print_schar_at::@4->print_schar_at::@2#0] -- register_copy 
  // print_schar_at::@2
__b2:
  // [50] print_uchar_at::at#0 = print_schar_at::at#3 + 1 -- pbuz1=pbuz1_plus_1 
  inc.z print_uchar_at.at
  bne !+
  inc.z print_uchar_at.at+1
!:
  // [51] print_uchar_at::b#0 = (char)print_schar_at::b#6
  // [52] call print_uchar_at
  jsr print_uchar_at
  // print_schar_at::@return
  // [53] return 
  rts
  // print_schar_at::@1
__b1:
  // [54] print_char_at::at#0 = print_schar_at::at#3
  // [55] call print_char_at
  // [65] phi from print_schar_at::@1 to print_char_at [phi:print_schar_at::@1->print_char_at]
  // [65] phi print_char_at::at#4 = print_char_at::at#0 [phi:print_schar_at::@1->print_char_at#0] -- register_copy 
  // [65] phi print_char_at::ch#4 = '-' [phi:print_schar_at::@1->print_char_at#1] -- vbuxx=vbuc1 
  ldx #'-'
  jsr print_char_at
  // print_schar_at::@4
  // [56] print_schar_at::b#0 = - print_schar_at::b#4 -- vbsz1=_neg_vbsz1 
  lda.z b
  eor #$ff
  clc
  adc #1
  sta.z b
  jmp __b2
}

    // code segment
.segment Code
  // print_uchar_at
// Print a char as HEX at a specific position
// void print_uchar_at(__zp(6) char b, __zp(2) char *at)
print_uchar_at: {

    // constants

    // variables

  .label at = 4
  .label b = 6
    // [68] print_uchar_at::$0 = print_uchar_at::b#0 >> 4 -- vbuaa=vbuz1_ror_4 
  lda.z b
  lsr
  lsr
  lsr
  lsr
  // [69] print_char_at::ch#2 = print_hextab[print_uchar_at::$0] -- vbuxx=pbuc1_derefidx_vbuaa 
  tay
  ldx print_hextab,y
  // [70] print_char_at::at#2 = print_uchar_at::at#0
  // [71] call print_char_at
// Table of hexadecimal digits
  // [65] phi from print_uchar_at to print_char_at [phi:print_uchar_at->print_char_at]
  // [65] phi print_char_at::at#4 = print_char_at::at#2 [phi:print_uchar_at->print_char_at#0] -- register_copy 
  // [65] phi print_char_at::ch#4 = print_char_at::ch#2 [phi:print_uchar_at->print_char_at#1] -- register_copy 
  jsr print_char_at
  // print_uchar_at::@1
  // [72] print_uchar_at::$2 = print_uchar_at::b#0 & $f -- vbuyy=vbuz1_band_vbuc1 
  lda #$f
  and.z b
  tay
  // [73] print_char_at::at#3 = print_uchar_at::at#0 + 1 -- pbuz1=pbuz1_plus_1 
  inc.z print_char_at.at
  bne !+
  inc.z print_char_at.at+1
!:
  // [74] print_char_at::ch#3 = print_hextab[print_uchar_at::$2] -- vbuxx=pbuc1_derefidx_vbuyy 
  ldx print_hextab,y
  // [75] call print_char_at
  // [65] phi from print_uchar_at::@1 to print_char_at [phi:print_uchar_at::@1->print_char_at]
  // [65] phi print_char_at::at#4 = print_char_at::at#3 [phi:print_uchar_at::@1->print_char_at#0] -- register_copy 
  // [65] phi print_char_at::ch#4 = print_char_at::ch#3 [phi:print_uchar_at::@1->print_char_at#1] -- register_copy 
  jsr print_char_at
  // print_uchar_at::@return
  // [76] return 
  rts
}

    // code segment
.segment Code
  // print_char_at
// Print a single char
// void print_char_at(__register(X) char ch, __zp(2) char *at)
print_char_at: {

    // constants

    // variables

  .label at = 4
    // [66] *print_char_at::at#4 = print_char_at::ch#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (at),y
  // print_char_at::@return
  // [67] return 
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

    // [63] call memset
  // [77] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [64] return 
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

  .label dst = 2
    // [78] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [78] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [79] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [80] return 
  rts
  // memset::@2
__b2:
  // [81] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [82] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [78] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [78] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label at = $a
  .label at_1 = $c
  .label at_2 = $e
  .label at_line = $c
  .label i = $10
  .label j = $11
  .label k = $12
    // [1] call init_screen
  // [30] phi from main to init_screen [phi:main->init_screen]
  jsr init_screen
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::at#4 = (char *) 1024+4 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400+4
  sta.z at
  lda #>$400+4
  sta.z at+1
  // [2] phi main::k#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z k
  // [2] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [2] phi main::at#4 = main::at#1 [phi:main::@5->main::@1#0] -- register_copy 
  // [2] phi main::k#2 = main::k#1 [phi:main::@5->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [3] print_schar_at::b#1 = vals[main::k#2] -- vbsz1=pbsc1_derefidx_vbuz2 
  ldy.z k
  lda vals,y
  sta.z print_schar_at.b
  // [4] print_schar_at::at#0 = main::at#4 -- pbuz1=pbuz2 
  lda.z at
  sta.z print_schar_at.at
  lda.z at+1
  sta.z print_schar_at.at+1
  // [5] call print_schar_at
  // [45] phi from main::@1 to print_schar_at [phi:main::@1->print_schar_at]
  // [45] phi print_schar_at::at#3 = print_schar_at::at#0 [phi:main::@1->print_schar_at#0] -- register_copy 
  // [45] phi print_schar_at::b#4 = print_schar_at::b#1 [phi:main::@1->print_schar_at#1] -- register_copy 
  jsr print_schar_at
  // main::@5
  // [6] main::at#1 = main::at#4 + 4 -- pbuz1=pbuz1_plus_vbuc1 
  lda #4
  clc
  adc.z at
  sta.z at
  bcc !+
  inc.z at+1
!:
  // [7] main::k#1 = ++ main::k#2 -- vbuz1=_inc_vbuz1 
  inc.z k
  // [8] if(main::k#1!=9) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #9
  cmp.z k
  bne __b1
  // [9] phi from main::@5 to main::@2 [phi:main::@5->main::@2]
  // [9] phi main::i#2 = 0 [phi:main::@5->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [9] phi main::at_line#2 = (char *) 1024 [phi:main::@5->main::@2#1] -- pbuz1=pbuc1 
  lda #<$400
  sta.z at_line
  lda #>$400
  sta.z at_line+1
  // [9] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [9] phi main::i#2 = main::i#1 [phi:main::@4->main::@2#0] -- register_copy 
  // [9] phi main::at_line#2 = main::at#2 [phi:main::@4->main::@2#1] -- register_copy 
  // main::@2
__b2:
  // [10] main::at#2 = main::at_line#2 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z at_1
  sta.z at_1
  bcc !+
  inc.z at_1+1
!:
  // [11] print_schar_at::b#2 = vals[main::i#2] -- vbsz1=pbsc1_derefidx_vbuz2 
  ldy.z i
  lda vals,y
  sta.z print_schar_at.b
  // [12] print_schar_at::at#1 = main::at#2 -- pbuz1=pbuz2 
  lda.z at_1
  sta.z print_schar_at.at
  lda.z at_1+1
  sta.z print_schar_at.at+1
  // [13] call print_schar_at
  // [45] phi from main::@2 to print_schar_at [phi:main::@2->print_schar_at]
  // [45] phi print_schar_at::at#3 = print_schar_at::at#1 [phi:main::@2->print_schar_at#0] -- register_copy 
  // [45] phi print_schar_at::b#4 = print_schar_at::b#2 [phi:main::@2->print_schar_at#1] -- register_copy 
  jsr print_schar_at
  // main::@6
  // [14] main::at#12 = main::at#2 -- pbuz1=pbuz2 
  lda.z at_1
  sta.z at_2
  lda.z at_1+1
  sta.z at_2+1
  // [15] phi from main::@6 to main::@3 [phi:main::@6->main::@3]
  // [15] phi main::j#2 = 0 [phi:main::@6->main::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z j
  // [15] phi main::at#6 = main::at#12 [phi:main::@6->main::@3#1] -- register_copy 
  // [15] phi from main::@8 to main::@3 [phi:main::@8->main::@3]
  // [15] phi main::j#2 = main::j#1 [phi:main::@8->main::@3#0] -- register_copy 
  // [15] phi main::at#6 = main::at#3 [phi:main::@8->main::@3#1] -- register_copy 
  // main::@3
__b3:
  // [16] main::at#3 = main::at#6 + 4 -- pbuz1=pbuz1_plus_vbuc1 
  lda #4
  clc
  adc.z at_2
  sta.z at_2
  bcc !+
  inc.z at_2+1
!:
  // [17] fmul8::aa = vals[main::i#2] -- vbsz1=pbsc1_derefidx_vbuz2 
  ldy.z i
  lda vals,y
  sta.z fmul8.aa
  // [18] fmul8::bb = vals[main::j#2] -- vbsz1=pbsc1_derefidx_vbuz2 
  ldy.z j
  lda vals,y
  sta.z fmul8.bb
  // [19] call fmul8
  jsr fmul8
  // [20] fmul8::return#0 = fmul8::return#2
  // main::@7
  // [21] main::r#0 = fmul8::return#0
  // [22] print_schar_at::b#3 = main::r#0 -- vbsz1=vbsaa 
  sta.z print_schar_at.b
  // [23] print_schar_at::at#2 = main::at#3 -- pbuz1=pbuz2 
  lda.z at_2
  sta.z print_schar_at.at
  lda.z at_2+1
  sta.z print_schar_at.at+1
  // [24] call print_schar_at
  // [45] phi from main::@7 to print_schar_at [phi:main::@7->print_schar_at]
  // [45] phi print_schar_at::at#3 = print_schar_at::at#2 [phi:main::@7->print_schar_at#0] -- register_copy 
  // [45] phi print_schar_at::b#4 = print_schar_at::b#3 [phi:main::@7->print_schar_at#1] -- register_copy 
  jsr print_schar_at
  // main::@8
  // [25] main::j#1 = ++ main::j#2 -- vbuz1=_inc_vbuz1 
  inc.z j
  // [26] if(main::j#1!=9) goto main::@3 -- vbuz1_neq_vbuc1_then_la1 
  lda #9
  cmp.z j
  bne __b3
  // main::@4
  // [27] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [28] if(main::i#1!=9) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  cmp.z i
  bne __b2
  // main::@return
  // [29] return 
  rts
}

    // code segment
.segment Code
  // init_screen
// void init_screen()
init_screen: {

    // constants
  .const WHITE = 1

    // variables

  .label COLS = 4
    // [31] call print_cls
  // [62] phi from init_screen to print_cls [phi:init_screen->print_cls]
  jsr print_cls
  // [32] phi from init_screen to init_screen::@1 [phi:init_screen->init_screen::@1]
  // [32] phi init_screen::l#2 = 0 [phi:init_screen->init_screen::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [32] phi from init_screen::@1 to init_screen::@1 [phi:init_screen::@1->init_screen::@1]
  // [32] phi init_screen::l#2 = init_screen::l#1 [phi:init_screen::@1->init_screen::@1#0] -- register_copy 
  // init_screen::@1
__b1:
  // [33] ((char *) 55296)[init_screen::l#2] = init_screen::WHITE -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #WHITE
  sta $d800,x
  // [34] init_screen::l#1 = ++ init_screen::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [35] if(init_screen::l#1!=$28) goto init_screen::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28
  bne __b1
  // [36] phi from init_screen::@1 to init_screen::@2 [phi:init_screen::@1->init_screen::@2]
  // [36] phi init_screen::m#2 = 0 [phi:init_screen::@1->init_screen::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [36] phi init_screen::COLS#3 = (char *) 55296 [phi:init_screen::@1->init_screen::@2#1] -- pbuz1=pbuc1 
  lda #<$d800
  sta.z COLS
  lda #>$d800
  sta.z COLS+1
  // [36] phi from init_screen::@2 to init_screen::@2 [phi:init_screen::@2->init_screen::@2]
  // [36] phi init_screen::m#2 = init_screen::m#1 [phi:init_screen::@2->init_screen::@2#0] -- register_copy 
  // [36] phi init_screen::COLS#3 = init_screen::COLS#1 [phi:init_screen::@2->init_screen::@2#1] -- register_copy 
  // init_screen::@2
__b2:
  // [37] *init_screen::COLS#3 = init_screen::WHITE -- _deref_pbuz1=vbuc1 
  lda #WHITE
  ldy #0
  sta (COLS),y
  // [38] init_screen::COLS#3[1] = init_screen::WHITE -- pbuz1_derefidx_vbuc1=vbuc2 
  ldy #1
  sta (COLS),y
  // [39] init_screen::COLS#3[2] = init_screen::WHITE -- pbuz1_derefidx_vbuc1=vbuc2 
  ldy #2
  sta (COLS),y
  // [40] init_screen::COLS#3[3] = init_screen::WHITE -- pbuz1_derefidx_vbuc1=vbuc2 
  ldy #3
  sta (COLS),y
  // [41] init_screen::COLS#1 = init_screen::COLS#3 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z COLS
  sta.z COLS
  bcc !+
  inc.z COLS+1
!:
  // [42] init_screen::m#1 = ++ init_screen::m#2 -- vbuxx=_inc_vbuxx 
  inx
  // [43] if(init_screen::m#1!=$19) goto init_screen::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$19
  bne __b2
  // init_screen::@return
  // [44] return 
  rts
}

    // code segment
.segment Code
  // fmul8
// __register(A) signed char fmul8(__zp($c) volatile signed char aa, __zp($b) volatile signed char bb)
fmul8: {

    // constants

    // variables

  .label aa = 7
  .label bb = 8
  .label cc = 9
    // [57] fmul8::cc = 0 -- vbsz1=vbsc1 
  lda #0
  sta.z cc
  // asm { ldaaa staA1+1 eor#$ff staA2+1 ldxbb sec A1: ldamulf_sqr1,x A2: sbcmulf_sqr2,x stacc  }
  lda aa
  sta A1+1
  eor #$ff
  sta A2+1
  ldx bb
  sec
A1:
  lda mulf_sqr1,x
A2:
  sbc mulf_sqr2,x
  sta cc
  // [59] fmul8::return#1 = fmul8::cc -- vbsaa=vbsz1 
  // fmul8::@return
  // [60] fmul8::return#2 = fmul8::return#1
  // [61] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"
.segment Data
  vals: .byte -$5f, -$40, -$20, -$10, 0, $10, $20, $40, $5f
.segment Data
  // mulf_sqr tables will contain f(x)=int(x*x) and g(x) = f(1-x).
  // f(x) = >(( x * x ))
  .align $100
mulf_sqr1:
.for(var i=0;i<$200;i++) {
    	.if(i<=159) { .byte round((i*i)/256) }
    	.if(i>159 && i<=351 ) { .byte round(((i-256)*(i-256))/256) }
    	.if(i>351) { .byte round(((512-i)*(512-i))/256) }
    }

.segment Data
  // g(x) =  >((( 1 - x ) * ( 1 - x )))
  .align $100
mulf_sqr2:
.for(var i=0;i<$200;i++) {
    	.if(i<=159) { .byte round((-i-1)*(-i-1)/256) }
    	.if(i>159 && i<=351 ) { .byte round(((255-i)*(255-i))/256) }
    	.if(i>351) { .byte round(((i-511)*(i-511))/256) }  
    }


