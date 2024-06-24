  // Commodore 64 PRG executable file
.file [name="constants.prg", type="prg", segments="Program"]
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
  .label GREEN = 5
  .label RED = 2
  .label BG_COLOR = $d021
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
    // [62] phi from print_str print_str::@3 to print_str::@1 [phi:print_str/print_str::@3->print_str::@1]
  // [62] phi print_char_cursor#1 = print_char_cursor#87 [phi:print_str/print_str::@3->print_str::@1#0] -- register_copy 
  // [62] phi print_str::str#10 = print_str::str#12 [phi:print_str/print_str::@3->print_str::@1#1] -- register_copy 
  // print_str::@1
__b1:
  // [63] if(0!=*print_str::str#10) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [64] return 
  rts
  // print_str::@2
__b2:
  // [65] print_char::ch#0 = *print_str::str#10 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [66] call print_char
  jsr print_char
  // print_str::@3
  // [67] print_str::str#0 = ++ print_str::str#10 -- pbuz1=_inc_pbuz1 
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

    // [69] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [69] phi print_line_cursor#25 = print_line_cursor#49 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [70] print_line_cursor#0 = print_line_cursor#25 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [71] if(print_line_cursor#0<print_char_cursor#1) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [72] return 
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

    // [73] *print_char_cursor#1 = print_char::ch#0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [74] print_char_cursor#4 = ++ print_char_cursor#1 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [75] return 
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

    // [8] call memset
  // [28] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [9] return 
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
    // [29] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [29] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [30] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [31] return 
  rts
  // memset::@2
__b2:
  // [32] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [33] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [29] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [29] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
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
  // [7] phi from main to print_cls [phi:main->print_cls]
  jsr print_cls
  // main::@1
  // [2] *BG_COLOR = GREEN -- _deref_pbuc1=vbuc2 
  lda #GREEN
  sta BG_COLOR
  // [3] call test_bytes
  // [10] phi from main::@1 to test_bytes [phi:main::@1->test_bytes]
  jsr test_bytes
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call test_sbytes
  // [17] phi from main::@2 to test_sbytes [phi:main::@2->test_sbytes]
  jsr test_sbytes
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // test_bytes
// Test different byte constants
// void test_bytes()
test_bytes: {

    // constants
  .const bb = 0
  .const bc = 2
  .const bd = bc-4

    // variables

    // [11] call assert_byte
  // [34] phi from test_bytes to assert_byte [phi:test_bytes->assert_byte]
  // [34] phi print_line_cursor#52 = print_screen#0 [phi:test_bytes->assert_byte#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [34] phi assert_byte::c#3 = 0 [phi:test_bytes->assert_byte#1] -- vbuz1=vbuc1 
  lda #0
  sta.z assert_byte.c
  // [34] phi assert_byte::b#3 = test_bytes::bb [phi:test_bytes->assert_byte#2] -- vbuxx=vbuc1 
  ldx #bb
  // [34] phi print_char_cursor#77 = print_screen#0 [phi:test_bytes->assert_byte#3] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [34] phi assert_byte::msg#3 = msg [phi:test_bytes->assert_byte#4] -- pbuz1=pbuc1 
  lda #<msg
  sta.z assert_byte.msg
  lda #>msg
  sta.z assert_byte.msg+1
  jsr assert_byte
  // test_bytes::@1
  // [12] print_char_cursor#98 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [13] call assert_byte
  // [34] phi from test_bytes::@1 to assert_byte [phi:test_bytes::@1->assert_byte]
  // [34] phi print_line_cursor#52 = print_line_cursor#0 [phi:test_bytes::@1->assert_byte#0] -- register_copy 
  // [34] phi assert_byte::c#3 = 2 [phi:test_bytes::@1->assert_byte#1] -- vbuz1=vbuc1 
  lda #2
  sta.z assert_byte.c
  // [34] phi assert_byte::b#3 = test_bytes::bc#0 [phi:test_bytes::@1->assert_byte#2] -- vbuxx=vbuc1 
  ldx #bc
  // [34] phi print_char_cursor#77 = print_char_cursor#98 [phi:test_bytes::@1->assert_byte#3] -- register_copy 
  // [34] phi assert_byte::msg#3 = msg1 [phi:test_bytes::@1->assert_byte#4] -- pbuz1=pbuc1 
  lda #<msg1
  sta.z assert_byte.msg
  lda #>msg1
  sta.z assert_byte.msg+1
  jsr assert_byte
  // test_bytes::@2
  // [14] print_char_cursor#99 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [15] call assert_byte
  // [34] phi from test_bytes::@2 to assert_byte [phi:test_bytes::@2->assert_byte]
  // [34] phi print_line_cursor#52 = print_line_cursor#0 [phi:test_bytes::@2->assert_byte#0] -- register_copy 
  // [34] phi assert_byte::c#3 = $fe [phi:test_bytes::@2->assert_byte#1] -- vbuz1=vbuc1 
  lda #$fe
  sta.z assert_byte.c
  // [34] phi assert_byte::b#3 = test_bytes::bd#0 [phi:test_bytes::@2->assert_byte#2] -- vbuxx=vbuc1 
  ldx #bd
  // [34] phi print_char_cursor#77 = print_char_cursor#99 [phi:test_bytes::@2->assert_byte#3] -- register_copy 
  // [34] phi assert_byte::msg#3 = test_bytes::msg2 [phi:test_bytes::@2->assert_byte#4] -- pbuz1=pbuc1 
  lda #<msg2
  sta.z assert_byte.msg
  lda #>msg2
  sta.z assert_byte.msg+1
  jsr assert_byte
  // test_bytes::@return
  // [16] return 
  rts
.segment Data
  msg2: .text "0+2-4=254"
  .byte 0
}

    // code segment
.segment Code
  // assert_byte
// void assert_byte(__zp(4) char *msg, __register(X) char b, __zp(8) char c)
assert_byte: {

    // constants

    // variables

  .label msg = 6
  .label c = 8
    // [35] print_str::str#1 = assert_byte::msg#3
  // [36] call print_str
  // [61] phi from assert_byte to print_str [phi:assert_byte->print_str]
  // [61] phi print_char_cursor#87 = print_char_cursor#77 [phi:assert_byte->print_str#0] -- register_copy 
  // [61] phi print_str::str#12 = print_str::str#1 [phi:assert_byte->print_str#1] -- register_copy 
  jsr print_str
  // [37] phi from assert_byte to assert_byte::@4 [phi:assert_byte->assert_byte::@4]
  // assert_byte::@4
  // [38] call print_str
  // [61] phi from assert_byte::@4 to print_str [phi:assert_byte::@4->print_str]
  // [61] phi print_char_cursor#87 = print_char_cursor#1 [phi:assert_byte::@4->print_str#0] -- register_copy 
  // [61] phi print_str::str#12 = str [phi:assert_byte::@4->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // assert_byte::@5
  // [39] if(assert_byte::b#3!=assert_byte::c#3) goto assert_byte::@1 -- vbuxx_neq_vbuz1_then_la1 
  cpx.z c
  bne __b1
  // [40] phi from assert_byte::@5 to assert_byte::@3 [phi:assert_byte::@5->assert_byte::@3]
  // assert_byte::@3
  // [41] call print_str
  // [61] phi from assert_byte::@3 to print_str [phi:assert_byte::@3->print_str]
  // [61] phi print_char_cursor#87 = print_char_cursor#1 [phi:assert_byte::@3->print_str#0] -- register_copy 
  // [61] phi print_str::str#12 = str2 [phi:assert_byte::@3->print_str#1] -- pbuz1=pbuc1 
  lda #<str2
  sta.z print_str.str
  lda #>str2
  sta.z print_str.str+1
  jsr print_str
  // [42] phi from assert_byte::@1 assert_byte::@3 to assert_byte::@2 [phi:assert_byte::@1/assert_byte::@3->assert_byte::@2]
  // assert_byte::@2
__b2:
  // [43] call print_ln
  // [68] phi from assert_byte::@2 to print_ln [phi:assert_byte::@2->print_ln]
  // [68] phi print_line_cursor#49 = print_line_cursor#52 [phi:assert_byte::@2->print_ln#0] -- register_copy 
  jsr print_ln
  // assert_byte::@return
  // [44] return 
  rts
  // assert_byte::@1
__b1:
  // [45] *BG_COLOR = RED -- _deref_pbuc1=vbuc2 
  lda #RED
  sta BG_COLOR
  // [46] call print_str
  // [61] phi from assert_byte::@1 to print_str [phi:assert_byte::@1->print_str]
  // [61] phi print_char_cursor#87 = print_char_cursor#1 [phi:assert_byte::@1->print_str#0] -- register_copy 
  // [61] phi print_str::str#12 = str1 [phi:assert_byte::@1->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  jmp __b2
}

    // code segment
.segment Code
  // test_sbytes
// Test different signed byte constants
// void test_sbytes()
test_sbytes: {

    // constants
  .const bb = 0
  .const bf = -$7f-$7f
  .const bc = 2
  .const bd = bc-4
  .const be = -bd

    // variables

    // [18] call assert_sbyte
  // [47] phi from test_sbytes to assert_sbyte [phi:test_sbytes->assert_sbyte]
  // [47] phi assert_sbyte::c#5 = 0 [phi:test_sbytes->assert_sbyte#0] -- vbsz1=vbsc1 
  lda #0
  sta.z assert_sbyte.c
  // [47] phi assert_sbyte::b#5 = test_sbytes::bb [phi:test_sbytes->assert_sbyte#1] -- vbsxx=vbsc1 
  ldx #bb
  // [47] phi assert_sbyte::msg#5 = msg [phi:test_sbytes->assert_sbyte#2] -- pbuz1=pbuc1 
  lda #<msg
  sta.z assert_sbyte.msg
  lda #>msg
  sta.z assert_sbyte.msg+1
  jsr assert_sbyte
  // [19] phi from test_sbytes to test_sbytes::@1 [phi:test_sbytes->test_sbytes::@1]
  // test_sbytes::@1
  // [20] call assert_sbyte
  // [47] phi from test_sbytes::@1 to assert_sbyte [phi:test_sbytes::@1->assert_sbyte]
  // [47] phi assert_sbyte::c#5 = 2 [phi:test_sbytes::@1->assert_sbyte#0] -- vbsz1=vbsc1 
  lda #2
  sta.z assert_sbyte.c
  // [47] phi assert_sbyte::b#5 = test_sbytes::bc#0 [phi:test_sbytes::@1->assert_sbyte#1] -- vbsxx=vbsc1 
  ldx #bc
  // [47] phi assert_sbyte::msg#5 = msg1 [phi:test_sbytes::@1->assert_sbyte#2] -- pbuz1=pbuc1 
  lda #<msg1
  sta.z assert_sbyte.msg
  lda #>msg1
  sta.z assert_sbyte.msg+1
  jsr assert_sbyte
  // [21] phi from test_sbytes::@1 to test_sbytes::@2 [phi:test_sbytes::@1->test_sbytes::@2]
  // test_sbytes::@2
  // [22] call assert_sbyte
  // [47] phi from test_sbytes::@2 to assert_sbyte [phi:test_sbytes::@2->assert_sbyte]
  // [47] phi assert_sbyte::c#5 = -2 [phi:test_sbytes::@2->assert_sbyte#0] -- vbsz1=vbsc1 
  lda #-2
  sta.z assert_sbyte.c
  // [47] phi assert_sbyte::b#5 = test_sbytes::bd#0 [phi:test_sbytes::@2->assert_sbyte#1] -- vbsxx=vbsc1 
  ldx #bd
  // [47] phi assert_sbyte::msg#5 = test_sbytes::msg2 [phi:test_sbytes::@2->assert_sbyte#2] -- pbuz1=pbuc1 
  lda #<msg2
  sta.z assert_sbyte.msg
  lda #>msg2
  sta.z assert_sbyte.msg+1
  jsr assert_sbyte
  // [23] phi from test_sbytes::@2 to test_sbytes::@3 [phi:test_sbytes::@2->test_sbytes::@3]
  // test_sbytes::@3
  // [24] call assert_sbyte
  // [47] phi from test_sbytes::@3 to assert_sbyte [phi:test_sbytes::@3->assert_sbyte]
  // [47] phi assert_sbyte::c#5 = 2 [phi:test_sbytes::@3->assert_sbyte#0] -- vbsz1=vbsc1 
  lda #2
  sta.z assert_sbyte.c
  // [47] phi assert_sbyte::b#5 = test_sbytes::be#0 [phi:test_sbytes::@3->assert_sbyte#1] -- vbsxx=vbsc1 
  ldx #be
  // [47] phi assert_sbyte::msg#5 = test_sbytes::msg3 [phi:test_sbytes::@3->assert_sbyte#2] -- pbuz1=pbuc1 
  lda #<msg3
  sta.z assert_sbyte.msg
  lda #>msg3
  sta.z assert_sbyte.msg+1
  jsr assert_sbyte
  // [25] phi from test_sbytes::@3 to test_sbytes::@4 [phi:test_sbytes::@3->test_sbytes::@4]
  // test_sbytes::@4
  // [26] call assert_sbyte
  // [47] phi from test_sbytes::@4 to assert_sbyte [phi:test_sbytes::@4->assert_sbyte]
  // [47] phi assert_sbyte::c#5 = 2 [phi:test_sbytes::@4->assert_sbyte#0] -- vbsz1=vbsc1 
  lda #2
  sta.z assert_sbyte.c
  // [47] phi assert_sbyte::b#5 = test_sbytes::bf [phi:test_sbytes::@4->assert_sbyte#1] -- vbsxx=vbsc1 
  ldx #bf
  // [47] phi assert_sbyte::msg#5 = test_sbytes::msg4 [phi:test_sbytes::@4->assert_sbyte#2] -- pbuz1=pbuc1 
  lda #<msg4
  sta.z assert_sbyte.msg
  lda #>msg4
  sta.z assert_sbyte.msg+1
  jsr assert_sbyte
  // test_sbytes::@return
  // [27] return 
  rts
.segment Data
  msg2: .text "0+2-4=-2"
  .byte 0
.segment Data
  msg3: .text "-(0+2-4)=2"
  .byte 0
.segment Data
  msg4: .text "-127-127=2"
  .byte 0
}

    // code segment
.segment Code
  // assert_sbyte
// void assert_sbyte(__zp(4) char *msg, __register(X) signed char b, __zp(8) signed char c)
assert_sbyte: {

    // constants

    // variables

  .label msg = 6
  .label c = 8
    // [48] print_str::str#5 = assert_sbyte::msg#5
  // [49] print_char_cursor#92 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [50] call print_str
  // [61] phi from assert_sbyte to print_str [phi:assert_sbyte->print_str]
  // [61] phi print_char_cursor#87 = print_char_cursor#92 [phi:assert_sbyte->print_str#0] -- register_copy 
  // [61] phi print_str::str#12 = print_str::str#5 [phi:assert_sbyte->print_str#1] -- register_copy 
  jsr print_str
  // [51] phi from assert_sbyte to assert_sbyte::@4 [phi:assert_sbyte->assert_sbyte::@4]
  // assert_sbyte::@4
  // [52] call print_str
  // [61] phi from assert_sbyte::@4 to print_str [phi:assert_sbyte::@4->print_str]
  // [61] phi print_char_cursor#87 = print_char_cursor#1 [phi:assert_sbyte::@4->print_str#0] -- register_copy 
  // [61] phi print_str::str#12 = str [phi:assert_sbyte::@4->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // assert_sbyte::@5
  // [53] if(assert_sbyte::b#5!=assert_sbyte::c#5) goto assert_sbyte::@1 -- vbsxx_neq_vbsz1_then_la1 
  cpx.z c
  bne __b1
  // [54] phi from assert_sbyte::@5 to assert_sbyte::@3 [phi:assert_sbyte::@5->assert_sbyte::@3]
  // assert_sbyte::@3
  // [55] call print_str
  // [61] phi from assert_sbyte::@3 to print_str [phi:assert_sbyte::@3->print_str]
  // [61] phi print_char_cursor#87 = print_char_cursor#1 [phi:assert_sbyte::@3->print_str#0] -- register_copy 
  // [61] phi print_str::str#12 = str2 [phi:assert_sbyte::@3->print_str#1] -- pbuz1=pbuc1 
  lda #<str2
  sta.z print_str.str
  lda #>str2
  sta.z print_str.str+1
  jsr print_str
  // [56] phi from assert_sbyte::@1 assert_sbyte::@3 to assert_sbyte::@2 [phi:assert_sbyte::@1/assert_sbyte::@3->assert_sbyte::@2]
  // assert_sbyte::@2
__b2:
  // [57] call print_ln
  // [68] phi from assert_sbyte::@2 to print_ln [phi:assert_sbyte::@2->print_ln]
  // [68] phi print_line_cursor#49 = print_line_cursor#0 [phi:assert_sbyte::@2->print_ln#0] -- register_copy 
  jsr print_ln
  // assert_sbyte::@return
  // [58] return 
  rts
  // assert_sbyte::@1
__b1:
  // [59] *BG_COLOR = RED -- _deref_pbuc1=vbuc2 
  lda #RED
  sta BG_COLOR
  // [60] call print_str
  // [61] phi from assert_sbyte::@1 to print_str [phi:assert_sbyte::@1->print_str]
  // [61] phi print_char_cursor#87 = print_char_cursor#1 [phi:assert_sbyte::@1->print_str#0] -- register_copy 
  // [61] phi print_str::str#12 = str1 [phi:assert_sbyte::@1->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  jmp __b2
}

    // File Data Internal or Ignore
.segment Data
  msg: .text "0=0"
  .byte 0
.segment Data
  msg1: .text "0+2=2"
  .byte 0
.segment Data
  str: .text " "
  .byte 0
.segment Data
  str1: .text "fail!"
  .byte 0
.segment Data
  str2: .text "ok"
  .byte 0

