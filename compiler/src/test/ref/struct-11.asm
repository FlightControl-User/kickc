  // Commodore 64 PRG executable file
.file [name="struct-11.prg", type="prg", segments="Program"]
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

    // [0] print_person::person_id#0 = *((char *)&jesper) -- vbuxx=_deref_pbuc1 
  ldx jesper
  // [1] call print_person
  // [5] phi from main to print_person [phi:main->print_person]
  // [5] phi print_person::person_name#4 = (char *)&jesper+OFFSET_STRUCT_PERSON_NAME [phi:main->print_person#0] -- pbuz1=pbuc1 
  lda #<jesper+OFFSET_STRUCT_PERSON_NAME
  sta.z print_person.person_name
  lda #>jesper+OFFSET_STRUCT_PERSON_NAME
  sta.z print_person.person_name+1
  // [5] phi idx#14 = 0 [phi:main->print_person#1] -- vbuyy=vbuc1 
  ldy #0
  // [5] phi print_person::person_id#2 = print_person::person_id#0 [phi:main->print_person#2] -- register_copy 
  jsr print_person
  // main::@1
  // [2] print_person::person_id#1 = *((char *)&henriette) -- vbuxx=_deref_pbuc1 
  ldx henriette
  // [3] call print_person
  // [5] phi from main::@1 to print_person [phi:main::@1->print_person]
  // [5] phi print_person::person_name#4 = (char *)&henriette+OFFSET_STRUCT_PERSON_NAME [phi:main::@1->print_person#0] -- pbuz1=pbuc1 
  lda #<henriette+OFFSET_STRUCT_PERSON_NAME
  sta.z print_person.person_name
  lda #>henriette+OFFSET_STRUCT_PERSON_NAME
  sta.z print_person.person_name+1
  // [5] phi idx#14 = idx#17 [phi:main::@1->print_person#1] -- register_copy 
  // [5] phi print_person::person_id#2 = print_person::person_id#1 [phi:main::@1->print_person#2] -- register_copy 
  jsr print_person
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print_person
// void print_person(__register(X) char person_id, __zp(2) char *person_name)
print_person: {

    // constants

    // variables

  .label person_name = 2
    // [6] SCREEN[idx#14] = DIGIT[print_person::person_id#2] -- pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuxx 
  lda DIGIT,x
  sta SCREEN,y
  // [7] idx#3 = ++ idx#14 -- vbuxx=_inc_vbuyy 
  tya
  tax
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
  // [11] if(0!=print_person::person_name#4[print_person::i#2]) goto print_person::@2 -- 0_neq_pbuz1_derefidx_vbuyy_then_la1 
  lda (person_name),y
  cmp #0
  bne __b2
  // print_person::@3
  // [12] SCREEN[idx#15] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [13] idx#17 = ++ idx#15 -- vbuyy=_inc_vbuxx 
  txa
  tay
  iny
  // print_person::@return
  // [14] return 
  rts
  // print_person::@2
__b2:
  // [15] SCREEN[idx#15] = print_person::person_name#4[print_person::i#2] -- pbuc1_derefidx_vbuxx=pbuz1_derefidx_vbuyy 
  lda (person_name),y
  sta SCREEN,x
  // [16] idx#5 = ++ idx#15 -- vbuxx=_inc_vbuxx 
  inx
  // [17] print_person::i#1 = ++ print_person::i#2 -- vbuyy=_inc_vbuyy 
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
  jesper: .byte 4
  .text "jesper"
  .byte 0
  .fill $39, 0
.segment Data
  henriette: .byte 7
  .text "henriette"
  .byte 0
  .fill $36, 0

