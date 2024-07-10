  // Commodore 64 PRG executable file
.file [name="string-const-consolidation-root.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that multiple different identical strings are consolidated to a root variable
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

    // [1] call print1
  // [5] phi from main to print1 [phi:main->print1]
  jsr print1
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print2
  // [12] phi from main::@1 to print2 [phi:main::@1->print2]
  jsr print2
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print1
// void print1()
print1: {

    // constants

    // variables

    // [6] call print
  // [19] phi from print1 to print [phi:print1->print]
  // [19] phi screen#36 = (char *) 1024 [phi:print1->print#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [19] phi print::s#9 = string_0 [phi:print1->print#1] -- pbuz1=pbuc1 
  lda #<string_0
  sta.z print.s
  lda #>string_0
  sta.z print.s+1
  jsr print
  // [7] phi from print1 to print1::@1 [phi:print1->print1::@1]
  // print1::@1
  // [8] call print
  // [19] phi from print1::@1 to print [phi:print1::@1->print]
  // [19] phi screen#36 = screen#12 [phi:print1::@1->print#0] -- register_copy 
  // [19] phi print::s#9 = string_1 [phi:print1::@1->print#1] -- pbuz1=pbuc1 
  lda #<string_1
  sta.z print.s
  lda #>string_1
  sta.z print.s+1
  jsr print
  // [9] phi from print1::@1 to print1::@2 [phi:print1::@1->print1::@2]
  // print1::@2
  // [10] call print
  // [19] phi from print1::@2 to print [phi:print1::@2->print]
  // [19] phi screen#36 = screen#12 [phi:print1::@2->print#0] -- register_copy 
  // [19] phi print::s#9 = s [phi:print1::@2->print#1] -- pbuz1=pbuc1 
  lda #<s
  sta.z print.s
  lda #>s
  sta.z print.s+1
  jsr print
  // print1::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // print2
// void print2()
print2: {

    // constants

    // variables

    // [13] call print
  // [19] phi from print2 to print [phi:print2->print]
  // [19] phi screen#36 = screen#12 [phi:print2->print#0] -- register_copy 
  // [19] phi print::s#9 = string_0 [phi:print2->print#1] -- pbuz1=pbuc1 
  lda #<string_0
  sta.z print.s
  lda #>string_0
  sta.z print.s+1
  jsr print
  // [14] phi from print2 to print2::@1 [phi:print2->print2::@1]
  // print2::@1
  // [15] call print
  // [19] phi from print2::@1 to print [phi:print2::@1->print]
  // [19] phi screen#36 = screen#12 [phi:print2::@1->print#0] -- register_copy 
  // [19] phi print::s#9 = string_1 [phi:print2::@1->print#1] -- pbuz1=pbuc1 
  lda #<string_1
  sta.z print.s
  lda #>string_1
  sta.z print.s+1
  jsr print
  // [16] phi from print2::@1 to print2::@2 [phi:print2::@1->print2::@2]
  // print2::@2
  // [17] call print
  // [19] phi from print2::@2 to print [phi:print2::@2->print]
  // [19] phi screen#36 = screen#12 [phi:print2::@2->print#0] -- register_copy 
  // [19] phi print::s#9 = s1 [phi:print2::@2->print#1] -- pbuz1=pbuc1 
  lda #<s1
  sta.z print.s
  lda #>s1
  sta.z print.s+1
  jsr print
  // print2::@return
  // [18] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(2) char *s)
print: {

    // constants

    // variables

  .label s = 4
    // [20] phi from print print::@2 to print::@1 [phi:print/print::@2->print::@1]
  // [20] phi screen#12 = screen#36 [phi:print/print::@2->print::@1#0] -- register_copy 
  // [20] phi print::s#7 = print::s#9 [phi:print/print::@2->print::@1#1] -- register_copy 
  // print::@1
__b1:
  // [21] if(0!=*print::s#7) goto print::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (s),y
  cmp #0
  bne __b2
  // print::@return
  // [22] return 
  rts
  // print::@2
__b2:
  // [23] *screen#12 = *print::s#7 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (s),y
  sta (screen),y
  // [24] screen#11 = ++ screen#12 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [25] print::s#6 = ++ print::s#7 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  s: .text "string3"
  .byte 0
.segment Data
  s1: .text "string4"
  .byte 0
.segment Data
  string_0: .text "string1"
  .byte 0
.segment Data
  string_1: .text "string2"
  .byte 0

