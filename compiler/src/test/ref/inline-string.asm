  // Commodore 64 PRG executable file
.file [name="inline-string.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Inline Strings in method calls are automatically converted to local constant variables byte st[] = "..."; - generating an ASM .text).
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

    // [1] call print
  // [7] phi from main to print [phi:main->print]
  // [7] phi screen#20 = (char *) 1024 [phi:main->print#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [7] phi print::msg#6 = msg1 [phi:main->print#1] -- pbuz1=pbuc1 
  lda #<msg1
  sta.z print.msg
  lda #>msg1
  sta.z print.msg+1
  jsr print
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print
  // [7] phi from main::@1 to print [phi:main::@1->print]
  // [7] phi screen#20 = screen#13 [phi:main::@1->print#0] -- register_copy 
  // [7] phi print::msg#6 = main::msg2 [phi:main::@1->print#1] -- pbuz1=pbuc1 
  lda #<msg2
  sta.z print.msg
  lda #>msg2
  sta.z print.msg+1
  jsr print
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call print
  // [7] phi from main::@2 to print [phi:main::@2->print]
  // [7] phi screen#20 = screen#13 [phi:main::@2->print#0] -- register_copy 
  // [7] phi print::msg#6 = main::msg [phi:main::@2->print#1] -- pbuz1=pbuc1 
  lda #<msg
  sta.z print.msg
  lda #>msg
  sta.z print.msg+1
  jsr print
  // main::@return
  // [6] return 
  rts
.segment Data
  msg2: .text "message 2 "
  .byte 0
.segment Data
  msg: .text "message 3 "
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
    // [8] phi from print print::@2 to print::@1 [phi:print/print::@2->print::@1]
  // [8] phi screen#13 = screen#20 [phi:print/print::@2->print::@1#0] -- register_copy 
  // [8] phi print::msg#4 = print::msg#6 [phi:print/print::@2->print::@1#1] -- register_copy 
  // print::@1
__b1:
  // [9] if(0!=*print::msg#4) goto print::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (msg),y
  cmp #0
  bne __b2
  // print::@return
  // [10] return 
  rts
  // print::@2
__b2:
  // [11] *screen#13 = *print::msg#4 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (msg),y
  sta (screen),y
  // [12] screen#4 = ++ screen#13 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [13] print::msg#3 = ++ print::msg#4 -- pbuz1=_inc_pbuz1 
  inc.z msg
  bne !+
  inc.z msg+1
!:
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  msg1: .text "message 1 "
  .byte 0

