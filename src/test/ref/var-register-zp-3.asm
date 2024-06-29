  // Commodore 64 PRG executable file
.file [name="var-register-zp-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaring a variable as register on a specific ZP address
  // Global constants and variables

    // constants
  .label screen = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print2
  // [5] phi from main to print2 [phi:main->print2]
  // [5] phi print2::at#4 = screen [phi:main->print2#0] -- pbuz1=pbuc1 
  lda #<screen
  sta.z print2.at
  lda #>screen
  sta.z print2.at+1
  // [5] phi print2::msg#4 = main::msg [phi:main->print2#1] -- pbuz1=pbuc1 
  lda #<msg
  sta.z print2.msg
  lda #>msg
  sta.z print2.msg+1
  jsr print2
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print2
  // [5] phi from main::@1 to print2 [phi:main::@1->print2]
  // [5] phi print2::at#4 = screen+$50 [phi:main::@1->print2#0] -- pbuz1=pbuc1 
  lda #<screen+$50
  sta.z print2.at
  lda #>screen+$50
  sta.z print2.at+1
  // [5] phi print2::msg#4 = main::msg1 [phi:main::@1->print2#1] -- pbuz1=pbuc1 
  lda #<msg1
  sta.z print2.msg
  lda #>msg1
  sta.z print2.msg+1
  jsr print2
  // main::@return
  // [4] return 
  rts
.segment Data
  msg: .text "hello"
  .byte 0
.segment Data
  msg1: .text "world"
  .byte 0
}

    // code segment
.segment Code
  // print2
// void print2(__zp(2) char *at, __zp(5) char *msg)
print2: {

    // constants

    // variables

  .label at = 2
  .label i = 4
  .label msg = 5
    // [6] phi from print2 to print2::@1 [phi:print2->print2::@1]
  // [6] phi print2::j#2 = 0 [phi:print2->print2::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [6] phi print2::i#2 = 0 [phi:print2->print2::@1#1] -- vbuz1=vbuc1 
  txa
  sta.z i
  // print2::@1
__b1:
  // [7] if(0!=print2::msg#4[print2::i#2]) goto print2::@2 -- 0_neq_pbuz1_derefidx_vbuz2_then_la1 
  ldy.z i
  lda (msg),y
  cmp #0
  bne __b2
  // print2::@return
  // [8] return 
  rts
  // print2::@2
__b2:
  // [9] print_char::at#0 = print2::at#4
  // [10] print_char::idx#0 = print2::j#2
  // [11] print_char::ch#0 = print2::msg#4[print2::i#2] -- vbuaa=pbuz1_derefidx_vbuz2 
  ldy.z i
  lda (msg),y
  // [12] call print_char
  jsr print_char
  // print2::@3
  // [13] print2::j#1 = print2::j#2 + 2 -- vbuxx=vbuxx_plus_2 
  inx
  inx
  // [14] print2::i#1 = ++ print2::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [6] phi from print2::@3 to print2::@1 [phi:print2::@3->print2::@1]
  // [6] phi print2::j#2 = print2::j#1 [phi:print2::@3->print2::@1#0] -- register_copy 
  // [6] phi print2::i#2 = print2::i#1 [phi:print2::@3->print2::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // print_char
// void print_char(__zp(2) char *at, __register(X) char idx, __register(A) char ch)
print_char: {

    // constants

    // variables

  .label at = 2
    // [15] print_char::at#0[print_char::idx#0] = print_char::ch#0 -- pbuz1_derefidx_vbuxx=vbuaa 
  stx.z $ff
  ldy.z $ff
  sta (at),y
  // print_char::@return
  // [16] return 
  rts
}

    // File Data Internal or Ignore

