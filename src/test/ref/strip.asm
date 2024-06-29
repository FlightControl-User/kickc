  // Commodore 64 PRG executable file
.file [name="strip.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests of strip() function from https://news.ycombinator.com/item?id=12080871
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

    // [1] call strip
  // [9] phi from main to strip [phi:main->strip]
  // [9] phi strip::c#3 = ' ' [phi:main->strip#0] -- vbuxx=vbuc1 
  ldx #' '
  // [9] phi strip::dest#0 = msg1 [phi:main->strip#1] -- pbuz1=pbuc1 
  lda #<msg1
  sta.z strip.dest
  lda #>msg1
  sta.z strip.dest+1
  jsr strip
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print
  // [20] phi from main::@1 to print [phi:main::@1->print]
  // [20] phi screen#17 = (char *) 1024 [phi:main::@1->print#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [20] phi print::msg#4 = msg1 [phi:main::@1->print#1] -- pbuz1=pbuc1 
  lda #<msg1
  sta.z print.msg
  lda #>msg1
  sta.z print.msg+1
  jsr print
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call strip
  // [9] phi from main::@2 to strip [phi:main::@2->strip]
  // [9] phi strip::c#3 = 'y' [phi:main::@2->strip#0] -- vbuxx=vbuc1 
  ldx #'y'
  // [9] phi strip::dest#0 = msg2 [phi:main::@2->strip#1] -- pbuz1=pbuc1 
  lda #<msg2
  sta.z strip.dest
  lda #>msg2
  sta.z strip.dest+1
  jsr strip
  // [6] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [7] call print
  // [20] phi from main::@3 to print [phi:main::@3->print]
  // [20] phi screen#17 = screen#12 [phi:main::@3->print#0] -- register_copy 
  // [20] phi print::msg#4 = msg2 [phi:main::@3->print#1] -- pbuz1=pbuc1 
  lda #<msg2
  sta.z print.msg
  lda #>msg2
  sta.z print.msg+1
  jsr print
  // main::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // strip
// void strip(__zp(8) char *p, __register(X) char c)
strip: {

    // constants

    // variables

  .label dest = 4
  .label p = 6
  .label p_1 = 8
    // [10] strip::p#7 = strip::dest#0 -- pbuz1=pbuz2 
  lda.z dest
  sta.z p_1
  lda.z dest+1
  sta.z p_1+1
  // [11] phi from strip strip::@4 to strip::@1 [phi:strip/strip::@4->strip::@1]
  // [11] phi strip::dest#2 = strip::dest#0 [phi:strip/strip::@4->strip::@1#0] -- register_copy 
  // [11] phi strip::p#4 = strip::p#7 [phi:strip/strip::@4->strip::@1#1] -- register_copy 
  // strip::@1
__b1:
  // [12] if(*strip::p#4==strip::c#3) goto strip::@2 -- _deref_pbuz1_eq_vbuxx_then_la1 
  txa
  ldy #0
  cmp (p_1),y
  beq __b2
  // strip::@3
  // [13] *strip::dest#2 = *strip::p#4 -- _deref_pbuz1=_deref_pbuz2 
  lda (p_1),y
  sta (dest),y
  // [14] strip::dest#1 = ++ strip::dest#2 -- pbuz1=_inc_pbuz1 
  inc.z dest
  bne !+
  inc.z dest+1
!:
  // [15] phi from strip::@1 strip::@3 to strip::@2 [phi:strip::@1/strip::@3->strip::@2]
  // [15] phi strip::dest#4 = strip::dest#2 [phi:strip::@1/strip::@3->strip::@2#0] -- register_copy 
  // strip::@2
__b2:
  // [16] strip::p#2 = ++ strip::p#4 -- pbuz1=_inc_pbuz2 
  clc
  lda.z p_1
  adc #1
  sta.z p
  lda.z p_1+1
  adc #0
  sta.z p+1
  // [17] if(*strip::p#4!=0) goto strip::@4 -- _deref_pbuz1_neq_0_then_la1 
  ldy #0
  lda (p_1),y
  cmp #0
  bne __b4
  // strip::@return
  // [18] return 
  rts
  // strip::@4
__b4:
  // [19] strip::p#8 = strip::p#2 -- pbuz1=pbuz2 
  lda.z p
  sta.z p_1
  lda.z p+1
  sta.z p_1+1
  jmp __b1
}

    // code segment
.segment Code
  // print
// void print(__zp(2) char *msg)
print: {

    // constants

    // variables

  .label msg = 8
    // [21] phi from print print::@1 to print::@1 [phi:print/print::@1->print::@1]
  // [21] phi screen#11 = screen#17 [phi:print/print::@1->print::@1#0] -- register_copy 
  // [21] phi print::msg#3 = print::msg#4 [phi:print/print::@1->print::@1#1] -- register_copy 
  // print::@1
__b1:
  // [22] *screen#11 = *print::msg#3 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (msg),y
  sta (screen),y
  // [23] screen#12 = ++ screen#11 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [24] print::msg#2 = ++ print::msg#3 -- pbuz1=_inc_pbuz1 
  inc.z msg
  bne !+
  inc.z msg+1
!:
  // [25] if(*print::msg#2!=0) goto print::@1 -- _deref_pbuz1_neq_0_then_la1 
  ldy #0
  lda (msg),y
  cmp #0
  bne __b1
  // print::@return
  // [26] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  msg1: .text "hello world!"
  .byte 0
.segment Data
  msg2: .text "goodbye blue sky!"
  .byte 0

