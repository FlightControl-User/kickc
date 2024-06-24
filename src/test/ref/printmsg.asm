  // Commodore 64 PRG executable file
.file [name="printmsg.prg", type="prg", segments="Program"]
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
    // [14] phi from print_str print_str::@3 to print_str::@1 [phi:print_str/print_str::@3->print_str::@1]
  // [14] phi print_char_cursor#1 = print_char_cursor#36 [phi:print_str/print_str::@3->print_str::@1#0] -- register_copy 
  // [14] phi print_str::str#4 = print_str::str#7 [phi:print_str/print_str::@3->print_str::@1#1] -- register_copy 
  // print_str::@1
__b1:
  // [15] if(0!=*print_str::str#4) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [16] return 
  rts
  // print_str::@2
__b2:
  // [17] print_char::ch#0 = *print_str::str#4 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [18] call print_char
  jsr print_char
  // print_str::@3
  // [19] print_str::str#0 = ++ print_str::str#4 -- pbuz1=_inc_pbuz1 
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

    // [21] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [21] phi print_line_cursor#9 = print_line_cursor#18 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [22] print_line_cursor#0 = print_line_cursor#9 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [23] if(print_line_cursor#0<print_char_cursor#1) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [24] return 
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

    // [25] *print_char_cursor#1 = print_char::ch#0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [26] print_char_cursor#21 = ++ print_char_cursor#1 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [27] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print_str
  // [13] phi from main to print_str [phi:main->print_str]
  // [13] phi print_char_cursor#36 = print_screen#0 [phi:main->print_str#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [13] phi print_str::str#7 = msg [phi:main->print_str#1] -- pbuz1=pbuc1 
  lda #<msg
  sta.z print_str.str
  lda #>msg
  sta.z print_str.str+1
  jsr print_str
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print_ln
  // [20] phi from main::@1 to print_ln [phi:main::@1->print_ln]
  // [20] phi print_line_cursor#18 = print_screen#0 [phi:main::@1->print_ln#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  jsr print_ln
  // main::@2
  // [4] print_char_cursor#37 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [5] call print_str
  // [13] phi from main::@2 to print_str [phi:main::@2->print_str]
  // [13] phi print_char_cursor#36 = print_char_cursor#37 [phi:main::@2->print_str#0] -- register_copy 
  // [13] phi print_str::str#7 = msg2 [phi:main::@2->print_str#1] -- pbuz1=pbuc1 
  lda #<msg2
  sta.z print_str.str
  lda #>msg2
  sta.z print_str.str+1
  jsr print_str
  // [6] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [7] call print_ln
  // [20] phi from main::@3 to print_ln [phi:main::@3->print_ln]
  // [20] phi print_line_cursor#18 = print_line_cursor#0 [phi:main::@3->print_ln#0] -- register_copy 
  jsr print_ln
  // main::@4
  // [8] print_char_cursor#38 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [9] call print_str
  // [13] phi from main::@4 to print_str [phi:main::@4->print_str]
  // [13] phi print_char_cursor#36 = print_char_cursor#38 [phi:main::@4->print_str#0] -- register_copy 
  // [13] phi print_str::str#7 = msg3 [phi:main::@4->print_str#1] -- pbuz1=pbuc1 
  lda #<msg3
  sta.z print_str.str
  lda #>msg3
  sta.z print_str.str+1
  jsr print_str
  // [10] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [11] call print_ln
  // [20] phi from main::@5 to print_ln [phi:main::@5->print_ln]
  // [20] phi print_line_cursor#18 = print_line_cursor#0 [phi:main::@5->print_ln#0] -- register_copy 
  jsr print_ln
  // main::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  msg: .text "hello world! "
  .byte 0
.segment Data
  msg2: .text "hello c64! "
  .byte 0
.segment Data
  msg3: .text "hello 2017! "
  .byte 0

