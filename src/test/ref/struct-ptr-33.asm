  // Commodore 64 PRG executable file
.file [name="struct-ptr-33.prg", type="prg", segments="Program"]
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
  .label SIZEOF_STRUCT_PERSON = $10
  .label OFFSET_STRUCT_PERSON_NAME = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400
  .label person = persons+SIZEOF_STRUCT_PERSON

    // variables

    // [0] *main::SCREEN = *((char *)persons+OFFSET_STRUCT_PERSON_NAME+2) -- _deref_pbuc1=_deref_pbuc2 
  lda persons+OFFSET_STRUCT_PERSON_NAME+2
  sta SCREEN
  // [1] *(main::SCREEN+1) = *((char *)main::person#1+OFFSET_STRUCT_PERSON_NAME+2) -- _deref_pbuc1=_deref_pbuc2 
  lda person+OFFSET_STRUCT_PERSON_NAME+2
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  persons: .byte 7
  .text "jesper"
  .byte 0
  .fill 6, 0
  .word $141
  .byte 9
  .text "henry"
  .byte 0
  .fill 7, 0
  .word $7b

