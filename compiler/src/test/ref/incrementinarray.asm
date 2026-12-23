  // Commodore 64 PRG executable file
.file [name="incrementinarray.prg", type="prg", segments="Program"]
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
    // [15] phi from print_str to print_str::@1 [phi:print_str->print_str::@1]
  // [15] phi print_char_cursor#1 = print_char_cursor#32 [phi:print_str->print_str::@1#0] -- register_copy 
  // [15] phi print_str::str#2 = txt [phi:print_str->print_str::@1#1] -- pbuz1=pbuc1 
  lda #<txt
  sta.z str
  lda #>txt
  sta.z str+1
  // print_str::@1
__b1:
  // [16] if(0!=*print_str::str#2) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [17] return 
  rts
  // print_str::@2
__b2:
  // [18] print_char::ch#0 = *print_str::str#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [19] call print_char
  jsr print_char
  // print_str::@3
  // [20] print_str::str#0 = ++ print_str::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [15] phi from print_str::@3 to print_str::@1 [phi:print_str::@3->print_str::@1]
  // [15] phi print_char_cursor#1 = print_char_cursor#20 [phi:print_str::@3->print_str::@1#0] -- register_copy 
  // [15] phi print_str::str#2 = print_str::str#0 [phi:print_str::@3->print_str::@1#1] -- register_copy 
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

    // [22] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [22] phi print_line_cursor#10 = print_line_cursor#21 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [23] print_line_cursor#0 = print_line_cursor#10 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [24] if(print_line_cursor#0<print_char_cursor#1) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [25] return 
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

    // [32] *print_char_cursor#1 = print_char::ch#0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [33] print_char_cursor#20 = ++ print_char_cursor#1 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [34] return 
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

    // [12] call memset
  // [26] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [13] return 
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
    // [27] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [27] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [28] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [29] return 
  rts
  // memset::@2
__b2:
  // [30] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [31] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [27] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [27] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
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
  // [11] phi from main to print_cls [phi:main->print_cls]
  jsr print_cls
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [2] phi print_line_cursor#21 = print_screen#0 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [2] phi print_char_cursor#32 = print_screen#0 [phi:main->main::@1#2] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // main::@1
__b1:
  // [3] call print_str
  // [14] phi from main::@1 to print_str [phi:main::@1->print_str]
  jsr print_str
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call print_ln
  // [21] phi from main::@2 to print_ln [phi:main::@2->print_ln]
  jsr print_ln
  // main::@3
  // [6] *(txt+1) = ++ *(txt+1) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc txt+1
  // [7] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [8] if(main::i#1!=$b) goto main::@4 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b4
  // main::@return
  // [9] return 
  rts
  // main::@4
__b4:
  // [10] print_char_cursor#37 = print_line_cursor#0 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [2] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [2] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  // [2] phi print_line_cursor#21 = print_line_cursor#0 [phi:main::@4->main::@1#1] -- register_copy 
  // [2] phi print_char_cursor#32 = print_char_cursor#37 [phi:main::@4->main::@1#2] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  txt: .text "camelot"
  .byte 0

