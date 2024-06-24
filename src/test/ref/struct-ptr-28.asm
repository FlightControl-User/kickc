  // Commodore 64 PRG executable file
.file [name="struct-ptr-28.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Example of a struct containing an array
// It works on the surface - but illustrates the problem with structs containing arrays treating them like pointers.
// https://gitlab.com/camelot/kickc/issues/314
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_PERSON = $11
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

  .label jesper = 8
  .label henriette = $19
    // [0] *(&main::jesper) = memcpy(*(&$0), struct Person, SIZEOF_STRUCT_PERSON) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PERSON
!:
  lda __0-1,y
  sta jesper-1,y
  dey
  bne !-
  // [1] call print_person
  // [5] phi from main to print_person [phi:main->print_person]
  // [5] phi idx#14 = 0 [phi:main->print_person#0] -- vbuxx=vbuc1 
  ldx #0
  // [5] phi print_person::person#2 = &main::jesper [phi:main->print_person#1] -- pssz1=pssc1 
  lda #<jesper
  sta.z print_person.person
  lda #>jesper
  sta.z print_person.person+1
  jsr print_person
  // main::@1
  // [2] *(&main::henriette) = memcpy(*(&$1), struct Person, SIZEOF_STRUCT_PERSON) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PERSON
!:
  lda __1-1,y
  sta henriette-1,y
  dey
  bne !-
  // [3] call print_person
  // [5] phi from main::@1 to print_person [phi:main::@1->print_person]
  // [5] phi idx#14 = idx#17 [phi:main::@1->print_person#0] -- register_copy 
  // [5] phi print_person::person#2 = &main::henriette [phi:main::@1->print_person#1] -- pssz1=pssc1 
  lda #<henriette
  sta.z print_person.person
  lda #>henriette
  sta.z print_person.person+1
  jsr print_person
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print_person
// void print_person(__zp(6) struct Person *person)
print_person: {

    // constants

    // variables

  .label person = 2
  .label print_person__2 = 4
  .label print_person__1 = 6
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
  // [10] phi print_person::i#2 = 0 [phi:print_person->print_person::@1#1] -- vbuyy=vbuc1 
  ldy #0
  // print_person::@1
__b1:
  // [11] print_person::$1 = (char *)print_person::person#2 + OFFSET_STRUCT_PERSON_NAME -- pbuz1=pbuz2_plus_vbuc1 
  lda #OFFSET_STRUCT_PERSON_NAME
  clc
  adc.z person
  sta.z print_person__1
  lda #0
  adc.z person+1
  sta.z print_person__1+1
  // [12] if(0!=print_person::$1[print_person::i#2]) goto print_person::@2 -- 0_neq_pbuz1_derefidx_vbuyy_then_la1 
  lda (print_person__1),y
  cmp #0
  bne __b2
  // print_person::@3
  // [13] SCREEN[idx#15] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [14] idx#17 = ++ idx#15 -- vbuxx=_inc_vbuxx 
  inx
  // print_person::@return
  // [15] return 
  rts
  // print_person::@2
__b2:
  // [16] print_person::$2 = (char *)print_person::person#2 + OFFSET_STRUCT_PERSON_NAME -- pbuz1=pbuz2_plus_vbuc1 
  lda #OFFSET_STRUCT_PERSON_NAME
  clc
  adc.z person
  sta.z print_person__2
  lda #0
  adc.z person+1
  sta.z print_person__2+1
  // [17] SCREEN[idx#15] = print_person::$2[print_person::i#2] -- pbuc1_derefidx_vbuxx=pbuz1_derefidx_vbuyy 
  lda (print_person__2),y
  sta SCREEN,x
  // [18] idx#5 = ++ idx#15 -- vbuxx=_inc_vbuxx 
  inx
  // [19] print_person::i#1 = ++ print_person::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [10] phi from print_person::@2 to print_person::@1 [phi:print_person::@2->print_person::@1]
  // [10] phi idx#15 = idx#5 [phi:print_person::@2->print_person::@1#0] -- register_copy 
  // [10] phi print_person::i#2 = print_person::i#1 [phi:print_person::@2->print_person::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  DIGIT: .text "0123456789"
  .byte 0
.segment Data
  __0: .byte 4
  .text "jesper"
  .byte 0
  .fill 9, 0
.segment Data
  __1: .byte 7
  .text "henriette"
  .byte 0
  .fill 6, 0

