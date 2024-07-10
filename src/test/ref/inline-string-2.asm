  // Commodore 64 PRG executable file
.file [name="inline-string-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Inline Strings in assignments
  // Global constants and variables

    // constants

    // variables

  .label screen = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print_msg
  // [5] phi from main to print_msg [phi:main->print_msg]
  // [5] phi screen#20 = (char *) 1024 [phi:main->print_msg#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [5] phi print_msg::idx#2 = 1 [phi:main->print_msg#1] -- vbuxx=vbuc1 
  ldx #1
  jsr print_msg
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print_msg
  // [5] phi from main::@1 to print_msg [phi:main::@1->print_msg]
  // [5] phi screen#20 = screen#15 [phi:main::@1->print_msg#0] -- register_copy 
  // [5] phi print_msg::idx#2 = 2 [phi:main::@1->print_msg#1] -- vbuxx=vbuc1 
  ldx #2
  jsr print_msg
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print_msg
// void print_msg(__register(X) char idx)
print_msg: {

    // constants

    // variables

  .label msg = 4
    // [6] if(print_msg::idx#2==1) goto print_msg::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #1
  beq __b1
  // [8] phi from print_msg to print_msg::@2 [phi:print_msg->print_msg::@2]
  // [8] phi print_msg::msg#3 = print_msg::msg#2 [phi:print_msg->print_msg::@2#0] -- pbuz1=pbuc1 
  lda #<msg_2
  sta.z msg
  lda #>msg_2
  sta.z msg+1
  jmp __b2
  // [7] phi from print_msg to print_msg::@1 [phi:print_msg->print_msg::@1]
  // print_msg::@1
__b1:
  // [8] phi from print_msg::@1 to print_msg::@2 [phi:print_msg::@1->print_msg::@2]
  // [8] phi print_msg::msg#3 = print_msg::msg#1 [phi:print_msg::@1->print_msg::@2#0] -- pbuz1=pbuc1 
  lda #<msg_1
  sta.z msg
  lda #>msg_1
  sta.z msg+1
  // print_msg::@2
__b2:
  // [9] print::msg#0 = print_msg::msg#3
  // [10] call print
  // [12] phi from print_msg::@2 to print [phi:print_msg::@2->print]
  jsr print
  // print_msg::@return
  // [11] return 
  rts
.segment Data
  msg_1: .text "Hello "
  .byte 0
.segment Data
  msg_2: .text "World!"
  .byte 0
}

    // code segment
.segment Code
  // print
// void print(__zp(2) char *msg)
print: {

    // constants

    // variables

  .label msg = 4
    // [13] phi from print print::@2 to print::@1 [phi:print/print::@2->print::@1]
  // [13] phi screen#15 = screen#20 [phi:print/print::@2->print::@1#0] -- register_copy 
  // [13] phi print::msg#2 = print::msg#0 [phi:print/print::@2->print::@1#1] -- register_copy 
  // print::@1
__b1:
  // [14] if(0!=*print::msg#2) goto print::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (msg),y
  cmp #0
  bne __b2
  // print::@return
  // [15] return 
  rts
  // print::@2
__b2:
  // [16] *screen#15 = *print::msg#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (msg),y
  sta (screen),y
  // [17] screen#5 = ++ screen#15 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [18] print::msg#1 = ++ print::msg#2 -- pbuz1=_inc_pbuz1 
  inc.z msg
  bne !+
  inc.z msg+1
!:
  jmp __b1
}

    // File Data Internal or Ignore

