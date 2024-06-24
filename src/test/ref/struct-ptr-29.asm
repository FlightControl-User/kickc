  // Commodore 64 PRG executable file
.file [name="struct-ptr-29.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Example of a struct containing a pointer
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_PERSON = 3
  .label OFFSET_STRUCT_PERSON_NAME = 1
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
  // [5] phi idx#14 = 0 [phi:main->print_person#0] -- vbuxx=vbuc1 
  ldx #0
  // [5] phi print_person::person#2 = persons [phi:main->print_person#1] -- pssz1=pssc1 
  lda #<persons
  sta.z print_person.person
  lda #>persons
  sta.z print_person.person+1
  jsr print_person
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print_person
  // [5] phi from main::@1 to print_person [phi:main::@1->print_person]
  // [5] phi idx#14 = idx#17 [phi:main::@1->print_person#0] -- register_copy 
  // [5] phi print_person::person#2 = persons+1*SIZEOF_STRUCT_PERSON [phi:main::@1->print_person#1] -- pssz1=pssc1 
  lda #<persons+1*SIZEOF_STRUCT_PERSON
  sta.z print_person.person
  lda #>persons+1*SIZEOF_STRUCT_PERSON
  sta.z print_person.person+1
  jsr print_person
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print_person
// void print_person(__zp(3) struct Person *person)
print_person: {

    // constants

    // variables

  .label person = 2
  .label i = 4
    // [6] SCREEN[idx#14] = DIGIT[*((char *)print_person::person#2)] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_(_deref_pbuz1) 
  ldy #0
  lda (person),y
  tay
  lda DIGIT,y
  sta SCREEN,x
  // [7] idx#3 = ++ idx#14 -- vbuxx=_inc_vbuxx 
  inx
  // [8] SCREEN[idx#3] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [9] idx#4 = ++ idx#3 -- vbuxx=_inc_vbuxx 
  inx
  // [10] phi from print_person to print_person::@1 [phi:print_person->print_person::@1]
  // [10] phi idx#15 = idx#4 [phi:print_person->print_person::@1#0] -- register_copy 
  // [10] phi print_person::i#2 = 0 [phi:print_person->print_person::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // print_person::@1
__b1:
  // [11] if(0!=(((char **)print_person::person#2)[OFFSET_STRUCT_PERSON_NAME])[print_person::i#2]) goto print_person::@2 -- 0_neq_(qbuz1_derefidx_vbuc1)_derefidx_vbuz2_then_la1 
  ldy #OFFSET_STRUCT_PERSON_NAME
  lda (person),y
  sta.z $fe
  iny
  lda (person),y
  sta.z $ff
  ldy.z i
  lda ($fe),y
  bne __b2
  // print_person::@3
  // [12] SCREEN[idx#15] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [13] idx#17 = ++ idx#15 -- vbuxx=_inc_vbuxx 
  inx
  // print_person::@return
  // [14] return 
  rts
  // print_person::@2
__b2:
  // [15] SCREEN[idx#15] = (((char **)print_person::person#2)[OFFSET_STRUCT_PERSON_NAME])[print_person::i#2] -- pbuc1_derefidx_vbuxx=(qbuz1_derefidx_vbuc2)_derefidx_vbuz2 
  ldy #OFFSET_STRUCT_PERSON_NAME
  lda (person),y
  sta.z $fe
  iny
  lda (person),y
  sta.z $ff
  ldy.z i
  lda ($fe),y
  sta SCREEN,x
  // [16] idx#5 = ++ idx#15 -- vbuxx=_inc_vbuxx 
  inx
  // [17] print_person::i#1 = ++ print_person::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [10] phi from print_person::@2 to print_person::@1 [phi:print_person::@2->print_person::@1]
  // [10] phi idx#15 = idx#5 [phi:print_person::@2->print_person::@1#0] -- register_copy 
  // [10] phi print_person::i#2 = print_person::i#1 [phi:print_person::@2->print_person::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  persons: .byte 4
  .word person_name
  .byte 7
  .word person_name1
.segment Data
  DIGIT: .text "0123456789"
  .byte 0
.segment Data
  person_name: .text "jesper"
  .byte 0
.segment Data
  person_name1: .text "repsej"
  .byte 0

