  // Commodore 64 PRG executable file
.file [name="struct-12.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Example of a struct containing an array
// Works because the struct is only handled as a value
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label idx = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const jesper_id = 4
  .const henriette_id = 7

    // variables

    // [0] *main::jesper_name = memcpy(*(&$0), char, $40) -- _deref_pbuc1=_deref_qbuc2_memcpy_vbuc3 
  ldy #$40
!:
  lda __0-1,y
  sta jesper_name-1,y
  dey
  bne !-
  // [1] call print_person
  // [5] phi from main to print_person [phi:main->print_person]
  // [5] phi print_person::person_name#4 = main::jesper_name [phi:main->print_person#0] -- pbuz1=pbuc1 
  lda #<jesper_name
  sta.z print_person.person_name
  lda #>jesper_name
  sta.z print_person.person_name+1
  // [5] phi idx#14 = 0 [phi:main->print_person#1] -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [5] phi print_person::person_id#2 = main::jesper_id [phi:main->print_person#2] -- vbuxx=vbuc1 
  ldx #jesper_id
  jsr print_person
  // main::@1
  // [2] *main::henriette_name = memcpy(*(&$1), char, $40) -- _deref_pbuc1=_deref_qbuc2_memcpy_vbuc3 
  ldy #$40
!:
  lda __1-1,y
  sta henriette_name-1,y
  dey
  bne !-
  // [3] call print_person
  // [5] phi from main::@1 to print_person [phi:main::@1->print_person]
  // [5] phi print_person::person_name#4 = main::henriette_name [phi:main::@1->print_person#0] -- pbuz1=pbuc1 
  lda #<henriette_name
  sta.z print_person.person_name
  lda #>henriette_name
  sta.z print_person.person_name+1
  // [5] phi idx#14 = idx#17 [phi:main::@1->print_person#1] -- register_copy 
  // [5] phi print_person::person_id#2 = main::henriette_id [phi:main::@1->print_person#2] -- vbuxx=vbuc1 
  ldx #henriette_id
  jsr print_person
  // main::@return
  // [4] return 
  rts
.segment Data
  jesper_name: .fill $40, 0
.segment Data
  henriette_name: .fill $40, 0
}

    // code segment
.segment Code
  // print_person
// void print_person(__register(X) char person_id, __zp(2) char *person_name)
print_person: {

    // constants

    // variables

  .label person_name = 3
    // [6] SCREEN[idx#14] = DIGIT[print_person::person_id#2] -- pbuc1_derefidx_vbuz1=pbuc2_derefidx_vbuxx 
  lda DIGIT,x
  ldy.z idx
  sta SCREEN,y
  // [7] idx#3 = ++ idx#14 -- vbuxx=_inc_vbuz1 
  ldx.z idx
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
  // [13] idx#17 = ++ idx#15 -- vbuz1=_inc_vbuxx 
  inx
  stx.z idx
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
  __0: .text "jesper"
  .byte 0
  .fill $39, 0
.segment Data
  __1: .text "henriette"
  .byte 0
  .fill $36, 0

