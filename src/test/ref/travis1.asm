  // Commodore 64 PRG executable file
.file [name="travis1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Adding a missing word-fragment for Travis Fisher
  // Global constants and variables

    // constants
  .label READY_FRAMES = 5
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label print_line_cursor = 4
    // code segment
.segment Code
  // print_str_ln
// Print a zero-terminated string followed by a newline
// void print_str_ln(__zp(4) char *str)
print_str_ln: {

    // constants

    // variables

  .label str = 6
    // [20] print_str::str#0 = print_str_ln::str#2
  // [21] call print_str
  // [25] phi from print_str_ln to print_str [phi:print_str_ln->print_str]
  jsr print_str
  // [22] phi from print_str_ln to print_str_ln::@1 [phi:print_str_ln->print_str_ln::@1]
  // print_str_ln::@1
  // [23] call print_ln
  // [32] phi from print_str_ln::@1 to print_ln [phi:print_str_ln::@1->print_ln]
  jsr print_ln
  // print_str_ln::@return
  // [24] return 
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

  .label str = 6
    // [26] phi from print_str print_str::@3 to print_str::@1 [phi:print_str/print_str::@3->print_str::@1]
  // [26] phi print_char_cursor#21 = print_char_cursor#33 [phi:print_str/print_str::@3->print_str::@1#0] -- register_copy 
  // [26] phi print_str::str#2 = print_str::str#0 [phi:print_str/print_str::@3->print_str::@1#1] -- register_copy 
  // print_str::@1
__b1:
  // [27] if(0!=*print_str::str#2) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [28] return 
  rts
  // print_str::@2
__b2:
  // [29] print_char::ch#0 = *print_str::str#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [30] call print_char
  jsr print_char
  // print_str::@3
  // [31] print_str::str#1 = ++ print_str::str#2 -- pbuz1=_inc_pbuz1 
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

    // [33] phi from print_ln print_ln::@1 to print_ln::@1 [phi:print_ln/print_ln::@1->print_ln::@1]
  // [33] phi print_line_cursor#14 = print_line_cursor#24 [phi:print_ln/print_ln::@1->print_ln::@1#0] -- register_copy 
  // print_ln::@1
__b1:
  // [34] print_line_cursor#15 = print_line_cursor#14 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z print_line_cursor
  sta.z print_line_cursor
  bcc !+
  inc.z print_line_cursor+1
!:
  // [35] if(print_line_cursor#15<print_char_cursor#21) goto print_ln::@1 -- pbuz1_lt_pbuz2_then_la1 
  lda.z print_line_cursor+1
  cmp.z print_char_cursor+1
  bcc __b1
  bne !+
  lda.z print_line_cursor
  cmp.z print_char_cursor
  bcc __b1
!:
  // print_ln::@return
  // [36] return 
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

    // [37] *print_char_cursor#21 = print_char::ch#0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [38] print_char_cursor#25 = ++ print_char_cursor#21 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [39] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 8
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [1] phi action_count#15 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  tax
  // [1] phi print_line_cursor#26 = print_screen#0 [phi:main->main::@1#2] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_line_cursor
  lda #>print_screen
  sta.z print_line_cursor+1
  // [1] phi print_char_cursor#37 = print_screen#0 [phi:main->main::@1#3] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // main::@1
__b1:
  // [2] call game_ready
  jsr game_ready
  // [3] game_ready::return#0 = game_ready::return#1
  // main::@4
  // [4] main::$0 = game_ready::return#0
  // [5] if(main::$0) goto main::@3 -- vboaa_then_la1 
  cmp #0
  bne __b3
  jmp __b2
  // main::@3
__b3:
  // [6] print_char_cursor#47 = print_line_cursor#15 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [7] call print_str_ln
  // [19] phi from main::@3 to print_str_ln [phi:main::@3->print_str_ln]
  // [19] phi print_line_cursor#24 = print_line_cursor#15 [phi:main::@3->print_str_ln#0] -- register_copy 
  // [19] phi print_char_cursor#33 = print_char_cursor#47 [phi:main::@3->print_str_ln#1] -- register_copy 
  // [19] phi print_str_ln::str#2 = main::str [phi:main::@3->print_str_ln#2] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str_ln.str
  lda #>str
  sta.z print_str_ln.str+1
  jsr print_str_ln
  // main::@2
__b2:
  // [8] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [9] if(main::i#1!=6) goto main::@5 -- vbuz1_neq_vbuc1_then_la1 
  lda #6
  cmp.z i
  bne __b5
  // main::@return
  // [10] return 
  rts
  // main::@5
__b5:
  // [11] print_char_cursor#50 = print_line_cursor#15 -- pbuz1=pbuz2 
  lda.z print_line_cursor
  sta.z print_char_cursor
  lda.z print_line_cursor+1
  sta.z print_char_cursor+1
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@5->main::@1#0] -- register_copy 
  // [1] phi action_count#15 = action_count#12 [phi:main::@5->main::@1#1] -- register_copy 
  // [1] phi print_line_cursor#26 = print_line_cursor#15 [phi:main::@5->main::@1#2] -- register_copy 
  // [1] phi print_char_cursor#37 = print_char_cursor#50 [phi:main::@5->main::@1#3] -- register_copy 
  jmp __b1
.segment Data
  str: .text "ready!"
  .byte 0
}

    // code segment
.segment Code
  // game_ready
// __register(A) bool game_ready()
game_ready: {

    // constants

    // variables

    // [12] if(action_count#15!=0) goto game_ready::@3 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // [14] phi from game_ready to game_ready::@1 [phi:game_ready->game_ready::@1]
  // [14] phi action_count#11 = READY_FRAMES [phi:game_ready->game_ready::@1#0] -- vbuxx=vbuc1 
  ldx #READY_FRAMES
  // [13] phi from game_ready to game_ready::@3 [phi:game_ready->game_ready::@3]
  // game_ready::@3
  // [14] phi from game_ready::@3 to game_ready::@1 [phi:game_ready::@3->game_ready::@1]
  // [14] phi action_count#11 = action_count#15 [phi:game_ready::@3->game_ready::@1#0] -- register_copy 
  // game_ready::@1
__b1:
  // [15] call print_str_ln
  // [19] phi from game_ready::@1 to print_str_ln [phi:game_ready::@1->print_str_ln]
  // [19] phi print_line_cursor#24 = print_line_cursor#26 [phi:game_ready::@1->print_str_ln#0] -- register_copy 
  // [19] phi print_char_cursor#33 = print_char_cursor#37 [phi:game_ready::@1->print_str_ln#1] -- register_copy 
  // [19] phi print_str_ln::str#2 = game_ready::str [phi:game_ready::@1->print_str_ln#2] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str_ln.str
  lda #>str
  sta.z print_str_ln.str+1
  jsr print_str_ln
  // game_ready::@2
  // [16] action_count#12 = -- action_count#11 -- vbuxx=_dec_vbuxx 
  dex
  // [17] game_ready::return#1 = action_count#12 == 0 -- vboaa=vbuxx_eq_vbuc1 
  lda #1
  cpx #0
  beq !+
  lda #0
!:
  // game_ready::@return
  // [18] return 
  rts
.segment Data
  str: .text "ready"
  .byte 0
}

    // File Data Internal or Ignore

