  // Commodore 64 PRG executable file
.file [name="struct-11b.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Example of a struct containing an array
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print_person
  // [5] phi from main to print_person [phi:main->print_person]
  // [5] phi idx#20 = 0 [phi:main->print_person#0] -- vbuxx=vbuc1 
  ldx #0
  // [5] phi print_person::person_initials#4 = jesper_initials [phi:main->print_person#1] -- pbuz1=pbuc1 
  lda #<jesper_initials
  sta.z print_person.person_initials
  lda #>jesper_initials
  sta.z print_person.person_initials+1
  jsr print_person
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print_person
  // [5] phi from main::@1 to print_person [phi:main::@1->print_person]
  // [5] phi idx#20 = idx#14 [phi:main::@1->print_person#0] -- register_copy 
  // [5] phi print_person::person_initials#4 = henry_initials [phi:main::@1->print_person#1] -- pbuz1=pbuc1 
  lda #<henry_initials
  sta.z print_person.person_initials
  lda #>henry_initials
  sta.z print_person.person_initials+1
  jsr print_person
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print_person
// void print_person(unsigned long person_id, __zp(2) char *person_initials)
print_person: {

    // constants

    // variables

  .label person_initials = 2
    // [6] phi from print_person to print_person::@1 [phi:print_person->print_person::@1]
  // [6] phi idx#12 = idx#20 [phi:print_person->print_person::@1#0] -- register_copy 
  // [6] phi print_person::i#2 = 0 [phi:print_person->print_person::@1#1] -- vbuyy=vbuc1 
  ldy #0
  // print_person::@1
__b1:
  // [7] if(0!=print_person::person_initials#4[print_person::i#2]) goto print_person::@2 -- 0_neq_pbuz1_derefidx_vbuyy_then_la1 
  lda (person_initials),y
  cmp #0
  bne __b2
  // print_person::@3
  // [8] SCREEN[idx#12] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [9] idx#14 = ++ idx#12 -- vbuxx=_inc_vbuxx 
  inx
  // print_person::@return
  // [10] return 
  rts
  // print_person::@2
__b2:
  // [11] SCREEN[idx#12] = print_person::person_initials#4[print_person::i#2] -- pbuc1_derefidx_vbuxx=pbuz1_derefidx_vbuyy 
  lda (person_initials),y
  sta SCREEN,x
  // [12] idx#3 = ++ idx#12 -- vbuxx=_inc_vbuxx 
  inx
  // [13] print_person::i#1 = ++ print_person::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [6] phi from print_person::@2 to print_person::@1 [phi:print_person::@2->print_person::@1]
  // [6] phi idx#12 = idx#3 [phi:print_person::@2->print_person::@1#0] -- register_copy 
  // [6] phi print_person::i#2 = print_person::i#1 [phi:print_person::@2->print_person::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  jesper_initials: .text "jg"
  .byte 0
  .fill $3d, 0
.segment Data
  henry_initials: .text "hg"
  .byte 0
  .fill $3d, 0

