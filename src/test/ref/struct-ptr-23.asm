  // Commodore 64 PRG executable file
.file [name="struct-ptr-23.prg", type="prg", segments="Program"]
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
  .label SIZEOF_STRUCT_PERSON = 5
  .label OFFSET_STRUCT_PERSON_INITIALS = 1
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label person = persons+SIZEOF_STRUCT_PERSON

    // variables

    // [1] call print_person
  // [5] phi from main to print_person [phi:main->print_person]
  // [5] phi idx#16 = 0 [phi:main->print_person#0] -- vbuxx=vbuc1 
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
  // [5] phi idx#16 = idx#17 [phi:main::@1->print_person#0] -- register_copy 
  // [5] phi print_person::person#2 = main::person#1 [phi:main::@1->print_person#1] -- pssz1=pssc1 
  lda #<person
  sta.z print_person.person
  lda #>person
  sta.z print_person.person+1
  jsr print_person
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print_person
// void print_person(__zp(2) struct Person *person)
print_person: {

    // constants

    // variables

  .label person = 2
  .label print_person__3 = 4
  .label print_person__4 = 2
    // [6] print_person::$0 = '0' + *((char *)print_person::person#2) -- vbuaa=vbuc1_plus__deref_pbuz1 
  lda #'0'
  clc
  ldy #0
  adc (person),y
  // [7] SCREEN[idx#16] = print_person::$0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [8] idx#3 = ++ idx#16 -- vbuxx=_inc_vbuxx 
  inx
  // [9] SCREEN[idx#3] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [10] idx#4 = ++ idx#3 -- vbuxx=_inc_vbuxx 
  inx
  // [11] SCREEN[idx#4] = ((char *)print_person::person#2)[OFFSET_STRUCT_PERSON_INITIALS] -- pbuc1_derefidx_vbuxx=pbuz1_derefidx_vbuc2 
  ldy #OFFSET_STRUCT_PERSON_INITIALS
  lda (person),y
  sta SCREEN,x
  // [12] idx#5 = ++ idx#4 -- vbuxx=_inc_vbuxx 
  inx
  // [13] print_person::$3 = (char *)print_person::person#2 + OFFSET_STRUCT_PERSON_INITIALS -- pbuz1=pbuz2_plus_vbuc1 
  tya
  clc
  adc.z person
  sta.z print_person__3
  lda #0
  adc.z person+1
  sta.z print_person__3+1
  // [14] SCREEN[idx#5] = print_person::$3[1] -- pbuc1_derefidx_vbuxx=pbuz1_derefidx_vbuc2 
  ldy #1
  lda (print_person__3),y
  sta SCREEN,x
  // [15] idx#6 = ++ idx#5 -- vbuxx=_inc_vbuxx 
  inx
  // [16] print_person::$4 = (char *)print_person::person#2 + OFFSET_STRUCT_PERSON_INITIALS -- pbuz1=pbuz1_plus_vbuc1 
  lda #OFFSET_STRUCT_PERSON_INITIALS
  clc
  adc.z print_person__4
  sta.z print_person__4
  bcc !+
  inc.z print_person__4+1
!:
  // [17] SCREEN[idx#6] = print_person::$4[2] -- pbuc1_derefidx_vbuxx=pbuz1_derefidx_vbuc2 
  ldy #2
  lda (print_person__4),y
  sta SCREEN,x
  // [18] idx#7 = ++ idx#6 -- vbuxx=_inc_vbuxx 
  inx
  // [19] SCREEN[idx#7] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [20] idx#17 = ++ idx#7 -- vbuxx=_inc_vbuxx 
  inx
  // print_person::@return
  // [21] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  persons: .byte 1
  .text "jgr"
  .byte 0, 8
  .text "hbg"
  .byte 0

