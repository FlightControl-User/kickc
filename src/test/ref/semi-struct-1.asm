  // Commodore 64 PRG executable file
.file [name="semi-struct-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Implementing a semi-struct without the struct keyword by using pointer math and inline functions
//
// struct Point {
//    byte xpos; // The x-position
//    byte ypos; // The y-position
// };
// Point points[NUM_POINTS];
  // Global constants and variables

    // constants
  // The size of a point
  .label SIZEOF_POINT = 2
  // The number of points
  .label NUM_POINTS = 4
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
    // [49] phi from print_str to print_str::@1 [phi:print_str->print_str::@1]
  // [49] phi print_str::str#2 = print_points::str [phi:print_str->print_str::@1#0] -- pbuz1=pbuc1 
  lda #<print_points.str
  sta.z str
  lda #>print_points.str
  sta.z str+1
  // print_str::@1
__b1:
  // [50] if(0!=*print_str::str#2) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [51] return 
  rts
  // print_str::@2
__b2:
  // [52] print_char::ch#0 = *print_str::str#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [53] call print_char
  // [66] phi from print_str::@2 to print_char [phi:print_str::@2->print_char]
  // [66] phi print_char_cursor#29 = print_char_cursor#30 [phi:print_str::@2->print_char#0] -- register_copy 
  // [66] phi print_char::ch#3 = print_char::ch#0 [phi:print_str::@2->print_char#1] -- register_copy 
  jsr print_char
  // print_str::@3
  // [54] print_str::str#0 = ++ print_str::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [49] phi from print_str::@3 to print_str::@1 [phi:print_str::@3->print_str::@1]
  // [49] phi print_str::str#2 = print_str::str#0 [phi:print_str::@3->print_str::@1#0] -- register_copy 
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

    // [56] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [56] phi print_line_cursor#12 = print_line_cursor#26 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [57] print_line_cursor#0 = print_line_cursor#12 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [58] if(print_line_cursor#0<print_char_cursor#30) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [59] return 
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

    // [41] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [42] print_char::ch#1 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [43] call print_char
// Table of hexadecimal digits
  // [66] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [66] phi print_char_cursor#29 = print_char_cursor#45 [phi:print_uchar->print_char#0] -- register_copy 
  // [66] phi print_char::ch#3 = print_char::ch#1 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [44] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [45] print_char::ch#2 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [46] call print_char
  // [66] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [66] phi print_char_cursor#29 = print_char_cursor#30 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [66] phi print_char::ch#3 = print_char::ch#2 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [47] return 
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

    // [67] *print_char_cursor#29 = print_char::ch#3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [68] print_char_cursor#30 = ++ print_char_cursor#29 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [69] return 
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

    // [38] call memset
  // [60] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [39] return 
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
    // [61] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [61] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [62] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [63] return 
  rts
  // memset::@2
__b2:
  // [64] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [65] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [61] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [61] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// Initialize some points and print them
// void main()
main: {

    // constants

    // variables

    // [1] call init_points
  // [5] phi from main to init_points [phi:main->init_points]
  jsr init_points
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print_points
  // [18] phi from main::@1 to print_points [phi:main::@1->print_points]
  jsr print_points
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // init_points
// Initialize points
// void init_points()
init_points: {

    // constants

    // variables

  .label getPoint1_return = 8
  .label pos = $a
    // [6] phi from init_points to init_points::@1 [phi:init_points->init_points::@1]
  // [6] phi init_points::pos#10 = $a [phi:init_points->init_points::@1#0] -- vbuz1=vbuc1 
  lda #$a
  sta.z pos
  // [6] phi init_points::i#10 = 0 [phi:init_points->init_points::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [6] phi from init_points::@3 to init_points::@1 [phi:init_points::@3->init_points::@1]
  // [6] phi init_points::pos#10 = init_points::pos#2 [phi:init_points::@3->init_points::@1#0] -- register_copy 
  // [6] phi init_points::i#10 = init_points::i#1 [phi:init_points::@3->init_points::@1#1] -- register_copy 
  // init_points::@1
__b1:
  // init_points::getPoint1
  // [7] init_points::getPoint1_$0 = init_points::i#10 << 1 -- vbuyy=vbuxx_rol_1 
  txa
  asl
  tay
  // [8] init_points::getPoint1_return#0 = points + init_points::getPoint1_$0 -- pbuz1=pbuc1_plus_vbuyy 
  tya
  clc
  adc #<points
  sta.z getPoint1_return
  lda #>points
  adc #0
  sta.z getPoint1_return+1
  // [9] phi from init_points::getPoint1 to init_points::pointXpos1 [phi:init_points::getPoint1->init_points::pointXpos1]
  // init_points::pointXpos1
  // init_points::@2
  // [10] points[init_points::getPoint1_$0] = init_points::pos#10 -- pbuc1_derefidx_vbuyy=vbuz1 
  lda.z pos
  sta points,y
  // [11] init_points::pos#1 = init_points::pos#10 + $a -- vbuaa=vbuz1_plus_vbuc1 
  lda #$a
  clc
  adc.z pos
  // [12] phi from init_points::@2 to init_points::pointYpos1 [phi:init_points::@2->init_points::pointYpos1]
  // init_points::pointYpos1
  // init_points::@3
  // [13] init_points::getPoint1_return#0[1] = init_points::pos#1 -- pbuz1_derefidx_vbuc1=vbuaa 
  ldy #1
  sta (getPoint1_return),y
  // [14] init_points::pos#2 = init_points::pos#1 + $a -- vbuz1=vbuaa_plus_vbuc1 
  clc
  adc #$a
  sta.z pos
  // [15] init_points::i#1 = ++ init_points::i#10 -- vbuxx=_inc_vbuxx 
  inx
  // [16] if(init_points::i#1!=NUM_POINTS-1+1) goto init_points::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #NUM_POINTS-1+1
  bne __b1
  // init_points::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // print_points
// Print points
// void print_points()
print_points: {

    // constants

    // variables

  .label i = $a
  .label point = $b
    // [19] call print_cls
  // [37] phi from print_points to print_cls [phi:print_points->print_cls]
  jsr print_cls
  // [20] phi from print_points to print_points::@1 [phi:print_points->print_points::@1]
  // [20] phi print_line_cursor#26 = print_screen#0 [phi:print_points->print_points::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [20] phi print_char_cursor#48 = print_screen#0 [phi:print_points->print_points::@1#1] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [20] phi print_points::i#10 = 0 [phi:print_points->print_points::@1#2] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // print_points::@1
__b1:
  // print_points::getPoint1
  // [21] print_points::getPoint1_$0 = print_points::i#10 << 1 -- vbuyy=vbuz1_rol_1 
  lda.z i
  asl
  tay
  // [22] print_points::point#0 = points + print_points::getPoint1_$0 -- pbuz1=pbuc1_plus_vbuyy 
  tya
  clc
  adc #<points
  sta.z point
  lda #>points
  adc #0
  sta.z point+1
  // [23] phi from print_points::getPoint1 to print_points::pointXpos1 [phi:print_points::getPoint1->print_points::pointXpos1]
  // print_points::pointXpos1
  // print_points::@2
  // [24] print_uchar::b#0 = points[print_points::getPoint1_$0] -- vbuxx=pbuc1_derefidx_vbuyy 
  ldx points,y
  // [25] call print_uchar
  // [40] phi from print_points::@2 to print_uchar [phi:print_points::@2->print_uchar]
  // [40] phi print_char_cursor#45 = print_char_cursor#48 [phi:print_points::@2->print_uchar#0] -- register_copy 
  // [40] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_points::@2->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [26] phi from print_points::@2 to print_points::@4 [phi:print_points::@2->print_points::@4]
  // print_points::@4
  // [27] call print_str
  // [48] phi from print_points::@4 to print_str [phi:print_points::@4->print_str]
  jsr print_str
  // [28] phi from print_points::@4 to print_points::pointYpos1 [phi:print_points::@4->print_points::pointYpos1]
  // print_points::pointYpos1
  // print_points::@3
  // [29] print_uchar::b#1 = print_points::point#0[1] -- vbuxx=pbuz1_derefidx_vbuc1 
  ldy #1
  lda (point),y
  tax
  // [30] call print_uchar
  // [40] phi from print_points::@3 to print_uchar [phi:print_points::@3->print_uchar]
  // [40] phi print_char_cursor#45 = print_char_cursor#30 [phi:print_points::@3->print_uchar#0] -- register_copy 
  // [40] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_points::@3->print_uchar#1] -- register_copy 
  jsr print_uchar
  // [31] phi from print_points::@3 to print_points::@5 [phi:print_points::@3->print_points::@5]
  // print_points::@5
  // [32] call print_ln
  // [55] phi from print_points::@5 to print_ln [phi:print_points::@5->print_ln]
  jsr print_ln
  // print_points::@6
  // [33] print_points::i#1 = ++ print_points::i#10 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [34] if(print_points::i#1!=NUM_POINTS-1+1) goto print_points::@7 -- vbuz1_neq_vbuc1_then_la1 
  lda #NUM_POINTS-1+1
  cmp.z i
  bne __b7
  // print_points::@return
  // [35] return 
  rts
  // print_points::@7
__b7:
  // [36] print_char_cursor#66 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [20] phi from print_points::@7 to print_points::@1 [phi:print_points::@7->print_points::@1]
  // [20] phi print_line_cursor#26 = print_line_cursor#0 [phi:print_points::@7->print_points::@1#0] -- register_copy 
  // [20] phi print_char_cursor#48 = print_char_cursor#66 [phi:print_points::@7->print_points::@1#1] -- register_copy 
  // [20] phi print_points::i#10 = print_points::i#1 [phi:print_points::@7->print_points::@1#2] -- register_copy 
  jmp __b1
.segment Data
  str: .text " "
  .byte 0
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"
.segment Data
  // All points
  points: .fill NUM_POINTS*SIZEOF_POINT, 0

