  // Commodore 64 PRG executable file
.file [name="struct-44.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates nested struct/enum definitions.
  // Global constants and variables

    // constants
  .label COL_WHITE = 1
  .label COL_RED = 2
  .label OFFSET_STRUCT_CIRCLE_CENTER = 2
  .label OFFSET_STRUCT_CIRCLE_COLOR = 6
  .label OFFSET_STRUCT_POINT_Y = 2

    // variables

  .label screen_line = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] print_circle::c_radius#0 = *((unsigned int *)&circle) -- vwuz1=_deref_pwuc1 
  lda circle
  sta.z print_circle.c_radius
  lda circle+1
  sta.z print_circle.c_radius+1
  // [1] print_circle::c_center_x#0 = *((unsigned int *)(struct Point *)&circle+OFFSET_STRUCT_CIRCLE_CENTER) -- vwuz1=_deref_pwuc1 
  lda circle+OFFSET_STRUCT_CIRCLE_CENTER
  sta.z print_circle.c_center_x
  lda circle+OFFSET_STRUCT_CIRCLE_CENTER+1
  sta.z print_circle.c_center_x+1
  // [2] print_circle::c_center_y#0 = *((unsigned int *)(struct Point *)&circle+OFFSET_STRUCT_CIRCLE_CENTER+OFFSET_STRUCT_POINT_Y) -- vwuz1=_deref_pwuc1 
  lda circle+OFFSET_STRUCT_CIRCLE_CENTER+OFFSET_STRUCT_POINT_Y
  sta.z print_circle.c_center_y
  lda circle+OFFSET_STRUCT_CIRCLE_CENTER+OFFSET_STRUCT_POINT_Y+1
  sta.z print_circle.c_center_y+1
  // [3] print_circle::c_color#0 = *((char *)&circle+OFFSET_STRUCT_CIRCLE_COLOR) -- vbuz1=_deref_pbuc1 
  lda circle+OFFSET_STRUCT_CIRCLE_COLOR
  sta.z print_circle.c_color
  // [4] call print_circle
  // [13] phi from main to print_circle [phi:main->print_circle]
  // [13] phi print_circle::c_color#2 = print_circle::c_color#0 [phi:main->print_circle#0] -- register_copy 
  // [13] phi print_circle::c_center_y#2 = print_circle::c_center_y#0 [phi:main->print_circle#1] -- register_copy 
  // [13] phi print_circle::c_center_x#2 = print_circle::c_center_x#0 [phi:main->print_circle#2] -- register_copy 
  // [13] phi print_circle::c_radius#2 = print_circle::c_radius#0 [phi:main->print_circle#3] -- register_copy 
  // [13] phi screen_line#61 = (char *) 1024+(unsigned int)$28*$a [phi:main->print_circle#4] -- pbuz1=pbuc1 
  lda #<$400+$28*$a
  sta.z screen_line
  lda #>$400+$28*$a
  sta.z screen_line+1
  jsr print_circle
  // [5] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [6] call print_ln
  // [30] phi from main::@1 to print_ln [phi:main::@1->print_ln]
  // [30] phi screen_line#56 = screen_line#24 [phi:main::@1->print_ln#0] -- register_copy 
  jsr print_ln
  // main::@2
  // [7] print_circle::c_radius#1 = *((unsigned int *)&c2) -- vwuz1=_deref_pwuc1 
  lda c2
  sta.z print_circle.c_radius
  lda c2+1
  sta.z print_circle.c_radius+1
  // [8] print_circle::c_center_x#1 = *((unsigned int *)(struct Point *)&c2+OFFSET_STRUCT_CIRCLE_CENTER) -- vwuz1=_deref_pwuc1 
  lda c2+OFFSET_STRUCT_CIRCLE_CENTER
  sta.z print_circle.c_center_x
  lda c2+OFFSET_STRUCT_CIRCLE_CENTER+1
  sta.z print_circle.c_center_x+1
  // [9] print_circle::c_center_y#1 = *((unsigned int *)(struct Point *)&c2+OFFSET_STRUCT_CIRCLE_CENTER+OFFSET_STRUCT_POINT_Y) -- vwuz1=_deref_pwuc1 
  lda c2+OFFSET_STRUCT_CIRCLE_CENTER+OFFSET_STRUCT_POINT_Y
  sta.z print_circle.c_center_y
  lda c2+OFFSET_STRUCT_CIRCLE_CENTER+OFFSET_STRUCT_POINT_Y+1
  sta.z print_circle.c_center_y+1
  // [10] print_circle::c_color#1 = *((char *)&c2+OFFSET_STRUCT_CIRCLE_COLOR) -- vbuz1=_deref_pbuc1 
  lda c2+OFFSET_STRUCT_CIRCLE_COLOR
  sta.z print_circle.c_color
  // [11] call print_circle
  // [13] phi from main::@2 to print_circle [phi:main::@2->print_circle]
  // [13] phi print_circle::c_color#2 = print_circle::c_color#1 [phi:main::@2->print_circle#0] -- register_copy 
  // [13] phi print_circle::c_center_y#2 = print_circle::c_center_y#1 [phi:main::@2->print_circle#1] -- register_copy 
  // [13] phi print_circle::c_center_x#2 = print_circle::c_center_x#1 [phi:main::@2->print_circle#2] -- register_copy 
  // [13] phi print_circle::c_radius#2 = print_circle::c_radius#1 [phi:main::@2->print_circle#3] -- register_copy 
  // [13] phi screen_line#61 = screen_line#25 [phi:main::@2->print_circle#4] -- register_copy 
  jsr print_circle
  // main::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // print_circle
// void print_circle(__zp(6) unsigned int c_radius, __zp($b) unsigned int c_center_x, __zp(9) unsigned int c_center_y, __zp(8) char c_color)
print_circle: {

    // constants

    // variables

  .label c_center_x = 9
  .label c_center_y = $b
  .label c_color = 8
  .label c_radius = 6
    // [14] call print_str
  // [33] phi from print_circle to print_str [phi:print_circle->print_str]
  // [33] phi screen_line#68 = screen_line#61 [phi:print_circle->print_str#0] -- register_copy 
  // [33] phi screen_idx#68 = 0 [phi:print_circle->print_str#1] -- vbuxx=vbuc1 
  ldx #0
  // [33] phi print_str::str#8 = print_circle::str [phi:print_circle->print_str#2] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // print_circle::@1
  // [15] print_uint::i#0 = print_circle::c_radius#2
  // [16] call print_uint
  // [40] phi from print_circle::@1 to print_uint [phi:print_circle::@1->print_uint]
  // [40] phi print_uint::i#3 = print_uint::i#0 [phi:print_circle::@1->print_uint#0] -- register_copy 
  jsr print_uint
  // [17] phi from print_circle::@1 to print_circle::@2 [phi:print_circle::@1->print_circle::@2]
  // print_circle::@2
  // [18] call print_str
  // [33] phi from print_circle::@2 to print_str [phi:print_circle::@2->print_str]
  // [33] phi screen_line#68 = screen_line#24 [phi:print_circle::@2->print_str#0] -- register_copy 
  // [33] phi screen_idx#68 = screen_idx#25 [phi:print_circle::@2->print_str#1] -- register_copy 
  // [33] phi print_str::str#8 = print_circle::str1 [phi:print_circle::@2->print_str#2] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // print_circle::@3
  // [19] print_uint::i#1 = print_circle::c_center_x#2 -- vwuz1=vwuz2 
  lda.z c_center_x
  sta.z print_uint.i
  lda.z c_center_x+1
  sta.z print_uint.i+1
  // [20] call print_uint
  // [40] phi from print_circle::@3 to print_uint [phi:print_circle::@3->print_uint]
  // [40] phi print_uint::i#3 = print_uint::i#1 [phi:print_circle::@3->print_uint#0] -- register_copy 
  jsr print_uint
  // [21] phi from print_circle::@3 to print_circle::@4 [phi:print_circle::@3->print_circle::@4]
  // print_circle::@4
  // [22] call print_str
  // [33] phi from print_circle::@4 to print_str [phi:print_circle::@4->print_str]
  // [33] phi screen_line#68 = screen_line#24 [phi:print_circle::@4->print_str#0] -- register_copy 
  // [33] phi screen_idx#68 = screen_idx#25 [phi:print_circle::@4->print_str#1] -- register_copy 
  // [33] phi print_str::str#8 = print_circle::str2 [phi:print_circle::@4->print_str#2] -- pbuz1=pbuc1 
  lda #<str2
  sta.z print_str.str
  lda #>str2
  sta.z print_str.str+1
  jsr print_str
  // print_circle::@5
  // [23] print_uint::i#2 = print_circle::c_center_y#2 -- vwuz1=vwuz2 
  lda.z c_center_y
  sta.z print_uint.i
  lda.z c_center_y+1
  sta.z print_uint.i+1
  // [24] call print_uint
  // [40] phi from print_circle::@5 to print_uint [phi:print_circle::@5->print_uint]
  // [40] phi print_uint::i#3 = print_uint::i#2 [phi:print_circle::@5->print_uint#0] -- register_copy 
  jsr print_uint
  // [25] phi from print_circle::@5 to print_circle::@6 [phi:print_circle::@5->print_circle::@6]
  // print_circle::@6
  // [26] call print_str
  // [33] phi from print_circle::@6 to print_str [phi:print_circle::@6->print_str]
  // [33] phi screen_line#68 = screen_line#24 [phi:print_circle::@6->print_str#0] -- register_copy 
  // [33] phi screen_idx#68 = screen_idx#25 [phi:print_circle::@6->print_str#1] -- register_copy 
  // [33] phi print_str::str#8 = print_circle::str3 [phi:print_circle::@6->print_str#2] -- pbuz1=pbuc1 
  lda #<str3
  sta.z print_str.str
  lda #>str3
  sta.z print_str.str+1
  jsr print_str
  // print_circle::@7
  // [27] print_uchar::c#0 = print_circle::c_color#2
  // [28] call print_uchar
  jsr print_uchar
  // print_circle::@return
  // [29] return 
  rts
.segment Data
  str: .text "r:"
  .byte 0
.segment Data
  str1: .text " c:("
  .byte 0
.segment Data
  str2: .text ","
  .byte 0
.segment Data
  str3: .text ") "
  .byte 0
}

    // code segment
.segment Code
  // print_uint
// void print_uint(__zp(6) unsigned int i)
print_uint: {

    // constants

    // variables

  .label i = 6
    // [41] print_uint::$0 = byte1  print_uint::i#3 -- vbuaa=_byte1_vwuz1 
  lda.z i+1
  // [42] print_uint::$1 = print_uint::$0 >> 4 -- vbuaa=vbuaa_ror_4 
  lsr
  lsr
  lsr
  lsr
  // [43] print_char::c#0 = HEX[print_uint::$1] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  // [44] call print_char
  // [65] phi from print_uint to print_char [phi:print_uint->print_char]
  // [65] phi screen_idx#54 = screen_idx#22 [phi:print_uint->print_char#0] -- register_copy 
  // [65] phi screen_line#53 = screen_line#22 [phi:print_uint->print_char#1] -- register_copy 
  // [65] phi print_char::c#7 = print_char::c#0 [phi:print_uint->print_char#2] -- register_copy 
  jsr print_char
  // print_uint::@1
  // [45] print_uint::$3 = byte1  print_uint::i#3 -- vbuaa=_byte1_vwuz1 
  lda.z i+1
  // [46] print_uint::$4 = print_uint::$3 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [47] print_char::c#1 = HEX[print_uint::$4] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  // [48] call print_char
  // [65] phi from print_uint::@1 to print_char [phi:print_uint::@1->print_char]
  // [65] phi screen_idx#54 = screen_idx#25 [phi:print_uint::@1->print_char#0] -- register_copy 
  // [65] phi screen_line#53 = screen_line#24 [phi:print_uint::@1->print_char#1] -- register_copy 
  // [65] phi print_char::c#7 = print_char::c#1 [phi:print_uint::@1->print_char#2] -- register_copy 
  jsr print_char
  // print_uint::@2
  // [49] print_uint::$6 = byte0  print_uint::i#3 -- vbuaa=_byte0_vwuz1 
  lda.z i
  // [50] print_uint::$7 = print_uint::$6 >> 4 -- vbuaa=vbuaa_ror_4 
  lsr
  lsr
  lsr
  lsr
  // [51] print_char::c#2 = HEX[print_uint::$7] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  // [52] call print_char
  // [65] phi from print_uint::@2 to print_char [phi:print_uint::@2->print_char]
  // [65] phi screen_idx#54 = screen_idx#25 [phi:print_uint::@2->print_char#0] -- register_copy 
  // [65] phi screen_line#53 = screen_line#24 [phi:print_uint::@2->print_char#1] -- register_copy 
  // [65] phi print_char::c#7 = print_char::c#2 [phi:print_uint::@2->print_char#2] -- register_copy 
  jsr print_char
  // print_uint::@3
  // [53] print_uint::$9 = byte0  print_uint::i#3 -- vbuaa=_byte0_vwuz1 
  lda.z i
  // [54] print_uint::$10 = print_uint::$9 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [55] print_char::c#3 = HEX[print_uint::$10] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  // [56] call print_char
  // [65] phi from print_uint::@3 to print_char [phi:print_uint::@3->print_char]
  // [65] phi screen_idx#54 = screen_idx#25 [phi:print_uint::@3->print_char#0] -- register_copy 
  // [65] phi screen_line#53 = screen_line#24 [phi:print_uint::@3->print_char#1] -- register_copy 
  // [65] phi print_char::c#7 = print_char::c#3 [phi:print_uint::@3->print_char#2] -- register_copy 
  jsr print_char
  // print_uint::@return
  // [57] return 
  rts
}

    // code segment
.segment Code
  // print_uchar
// void print_uchar(__zp(8) char c)
print_uchar: {

    // constants

    // variables

  .label c = 8
    // [58] print_uchar::$0 = print_uchar::c#0 >> 4 -- vbuaa=vbuz1_ror_4 
  lda.z c
  lsr
  lsr
  lsr
  lsr
  // [59] print_char::c#4 = HEX[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  // [60] call print_char
  // [65] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [65] phi screen_idx#54 = screen_idx#22 [phi:print_uchar->print_char#0] -- register_copy 
  // [65] phi screen_line#53 = screen_line#22 [phi:print_uchar->print_char#1] -- register_copy 
  // [65] phi print_char::c#7 = print_char::c#4 [phi:print_uchar->print_char#2] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [61] print_uchar::$2 = print_uchar::c#0 & $f -- vbuaa=vbuz1_band_vbuc1 
  lda #$f
  and.z c
  // [62] print_char::c#5 = HEX[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  // [63] call print_char
  // [65] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [65] phi screen_idx#54 = screen_idx#25 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [65] phi screen_line#53 = screen_line#24 [phi:print_uchar::@1->print_char#1] -- register_copy 
  // [65] phi print_char::c#7 = print_char::c#5 [phi:print_uchar::@1->print_char#2] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [64] return 
  rts
}

    // code segment
.segment Code
  // print_str
// void print_str(__zp(4) char *str)
print_str: {

    // constants

    // variables

  .label str = 4
    // [34] phi from print_str print_str::@3 to print_str::@1 [phi:print_str/print_str::@3->print_str::@1]
  // [34] phi screen_line#22 = screen_line#68 [phi:print_str/print_str::@3->print_str::@1#0] -- register_copy 
  // [34] phi screen_idx#22 = screen_idx#68 [phi:print_str/print_str::@3->print_str::@1#1] -- register_copy 
  // [34] phi print_str::str#5 = print_str::str#8 [phi:print_str/print_str::@3->print_str::@1#2] -- register_copy 
  // print_str::@1
__b1:
  // [35] if(0!=*print_str::str#5) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [36] return 
  rts
  // print_str::@2
__b2:
  // [37] print_char::c#6 = *print_str::str#5 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [38] call print_char
  // [65] phi from print_str::@2 to print_char [phi:print_str::@2->print_char]
  // [65] phi screen_idx#54 = screen_idx#22 [phi:print_str::@2->print_char#0] -- register_copy 
  // [65] phi screen_line#53 = screen_line#22 [phi:print_str::@2->print_char#1] -- register_copy 
  // [65] phi print_char::c#7 = print_char::c#6 [phi:print_str::@2->print_char#2] -- register_copy 
  jsr print_char
  // print_str::@3
  // [39] print_str::str#4 = ++ print_str::str#5 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // print_char
// void print_char(__register(A) char c)
print_char: {

    // constants

    // variables

    // [66] screen_line#53[screen_idx#54] = print_char::c#7 -- pbuz1_derefidx_vbuxx=vbuaa 
  stx.z $ff
  ldy.z $ff
  sta (screen_line),y
  // [67] screen_idx#23 = ++ screen_idx#54 -- vbuxx=_inc_vbuxx 
  inx
  // [68] if(screen_idx#23!=$28) goto print_char::@return -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28
  bne __breturn
  // [69] phi from print_char to print_char::@1 [phi:print_char->print_char::@1]
  // print_char::@1
  // [70] call print_ln
  // [30] phi from print_char::@1 to print_ln [phi:print_char::@1->print_ln]
  // [30] phi screen_line#56 = screen_line#53 [phi:print_char::@1->print_ln#0] -- register_copy 
  jsr print_ln
  // [71] phi from print_char::@1 to print_char::@return [phi:print_char::@1->print_char::@return]
  // [71] phi screen_line#24 = screen_line#25 [phi:print_char::@1->print_char::@return#0] -- register_copy 
  // [71] phi screen_idx#25 = 0 [phi:print_char::@1->print_char::@return#1] -- vbuxx=vbuc1 
  ldx #0
  rts
  // [71] phi from print_char to print_char::@return [phi:print_char->print_char::@return]
  // [71] phi screen_line#24 = screen_line#53 [phi:print_char->print_char::@return#0] -- register_copy 
  // [71] phi screen_idx#25 = screen_idx#23 [phi:print_char->print_char::@return#1] -- register_copy 
  // print_char::@return
__breturn:
  // [72] return 
  rts
}

    // code segment
.segment Code
  // print_ln
// void print_ln()
print_ln: {

    // constants

    // variables

    // [31] screen_line#25 = screen_line#56 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z screen_line
  sta.z screen_line
  bcc !+
  inc.z screen_line+1
!:
  // print_ln::@return
  // [32] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  HEX: .text "0123456789abcdef"
  .byte 0
.segment Data
  circle: .word $64, $c8, $12c
  .byte COL_RED
.segment Data
  c2: .word $32, $96, $15e
  .byte COL_WHITE

