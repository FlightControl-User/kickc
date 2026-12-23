  // Commodore 64 PRG executable file
.file [name="struct-ptr-32.prg", type="prg", segments="Program"]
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
  .label OFFSET_STRUCT_PERSON_AGE = $e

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

    // [0] *((char *)persons) = 7 -- _deref_pbuc1=vbuc2 
  lda #7
  sta persons
  // [1] *((char *)persons+1*SIZEOF_STRUCT_PERSON) = 9 -- _deref_pbuc1=vbuc2 
  lda #9
  sta persons+1*SIZEOF_STRUCT_PERSON
  // [2] *((char *)persons+OFFSET_STRUCT_PERSON_NAME+8) = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta persons+OFFSET_STRUCT_PERSON_NAME+8
  // [3] *((char *)persons+OFFSET_STRUCT_PERSON_NAME+1*SIZEOF_STRUCT_PERSON+8) = 'b' -- _deref_pbuc1=vbuc2 
  lda #'b'
  sta persons+OFFSET_STRUCT_PERSON_NAME+1*SIZEOF_STRUCT_PERSON+8
  // [4] *((unsigned int *)persons+OFFSET_STRUCT_PERSON_AGE) = $141 -- _deref_pwuc1=vwuc2 
  lda #<$141
  sta persons+OFFSET_STRUCT_PERSON_AGE
  lda #>$141
  sta persons+OFFSET_STRUCT_PERSON_AGE+1
  // [5] *((unsigned int *)persons+1*SIZEOF_STRUCT_PERSON+OFFSET_STRUCT_PERSON_AGE) = $7b -- _deref_pwuc1=vbuc2 
  lda #<$7b
  sta persons+1*SIZEOF_STRUCT_PERSON+OFFSET_STRUCT_PERSON_AGE
  lda #>$7b
  sta persons+1*SIZEOF_STRUCT_PERSON+OFFSET_STRUCT_PERSON_AGE+1
  // [6] *main::SCREEN = *((char *)persons+OFFSET_STRUCT_PERSON_NAME+8) -- _deref_pbuc1=_deref_pbuc2 
  lda persons+OFFSET_STRUCT_PERSON_NAME+8
  sta SCREEN
  // [7] *(main::SCREEN+1) = *((char *)main::person#1+OFFSET_STRUCT_PERSON_NAME+8) -- _deref_pbuc1=_deref_pbuc2 
  lda person+OFFSET_STRUCT_PERSON_NAME+8
  sta SCREEN+1
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  persons: .fill $10*2, 0

