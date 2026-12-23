  // Commodore 64 PRG executable file
.file [name="global-label-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates problems with local labels overwriting global labels
// This should produce "abca" - but produces "abcc" because the local variable containing "c" overrides the global variable containing "a"
  // Global constants and variables

    // constants
  // Screen pointer and index
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print
  // [7] phi from main to print [phi:main->print]
  // [7] phi idx#27 = 0 [phi:main->print#0] -- vbuxx=vbuc1 
  ldx #0
  // [7] phi print::msg#7 = msg [phi:main->print#1] -- pbuz1=pbuc1 
  lda #<msg
  sta.z print.msg
  lda #>msg
  sta.z print.msg+1
  jsr print
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print
  // [7] phi from main::@1 to print [phi:main::@1->print]
  // [7] phi idx#27 = idx#19 [phi:main::@1->print#0] -- register_copy 
  // [7] phi print::msg#7 = main::msg1 [phi:main::@1->print#1] -- pbuz1=pbuc1 
  lda #<msg1
  sta.z print.msg
  lda #>msg1
  sta.z print.msg+1
  jsr print
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call print1
  // [14] phi from main::@2 to print1 [phi:main::@2->print1]
  jsr print1
  // main::@return
  // [6] return 
  rts
.segment Data
  msg1: .text "b"
  .byte 0
}

    // code segment
.segment Code
  // print1
// void print1()
print1: {

    // constants

    // variables

    // [15] call print
  // [7] phi from print1 to print [phi:print1->print]
  // [7] phi idx#27 = idx#19 [phi:print1->print#0] -- register_copy 
  // [7] phi print::msg#7 = print1::msg [phi:print1->print#1] -- pbuz1=pbuc1 
  lda #<msg
  sta.z print.msg
  lda #>msg
  sta.z print.msg+1
  jsr print
  // [16] phi from print1 to print1::@1 [phi:print1->print1::@1]
  // print1::@1
  // [17] call print
  // [7] phi from print1::@1 to print [phi:print1::@1->print]
  // [7] phi idx#27 = idx#19 [phi:print1::@1->print#0] -- register_copy 
  // [7] phi print::msg#7 = msg [phi:print1::@1->print#1] -- pbuz1=pbuc1 
  lda #<@msg
  sta.z print.msg
  lda #>@msg
  sta.z print.msg+1
  jsr print
  // print1::@return
  // [18] return 
  rts
.segment Data
  msg: .text "c"
  .byte 0
}

    // code segment
.segment Code
  // print
// void print(__zp(2) char *msg)
print: {

    // constants

    // variables

  .label msg = 2
    // [8] phi from print print::@2 to print::@1 [phi:print/print::@2->print::@1]
  // [8] phi idx#19 = idx#27 [phi:print/print::@2->print::@1#0] -- register_copy 
  // [8] phi print::msg#5 = print::msg#7 [phi:print/print::@2->print::@1#1] -- register_copy 
  // print::@1
__b1:
  // [9] if(0!=*print::msg#5) goto print::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (msg),y
  cmp #0
  bne __b2
  // print::@return
  // [10] return 
  rts
  // print::@2
__b2:
  // [11] SCREEN[idx#19] = *print::msg#5 -- pbuc1_derefidx_vbuxx=_deref_pbuz1 
  ldy #0
  lda (msg),y
  sta SCREEN,x
  // [12] idx#7 = ++ idx#19 -- vbuxx=_inc_vbuxx 
  inx
  // [13] print::msg#4 = ++ print::msg#5 -- pbuz1=_inc_pbuz1 
  inc.z msg
  bne !+
  inc.z msg+1
!:
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  msg: .text "a"
  .byte 0

