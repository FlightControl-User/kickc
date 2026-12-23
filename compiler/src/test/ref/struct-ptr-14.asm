  // Commodore 64 PRG executable file
.file [name="struct-ptr-14.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct -  using address-of and passing it to a function
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 2
  .label OFFSET_STRUCT_POINT_Y = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400
  .label q = p

    // variables

  .label p = 2
    // [0] *(&main::p) = memcpy(*(&$0), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __0-1,y
  sta p-1,y
  dey
  bne !-
  // [1] call set
  jsr set
  // main::@1
  // [2] *main::SCREEN = *((char *)main::q) -- _deref_pbuc1=_deref_pbuc2 
  lda.z q
  sta SCREEN
  // [3] *(main::SCREEN+1) = *((char *)main::q+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z q+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // set
// void set(struct Point *ptr)
set: {

    // constants

    // variables

    // [5] *((char *)main::q) = 4 -- _deref_pbuc1=vbuc2 
  lda #4
  sta.z main.q
  // [6] *((char *)main::q+OFFSET_STRUCT_POINT_Y) = 5 -- _deref_pbuc1=vbuc2 
  lda #5
  sta.z main.q+OFFSET_STRUCT_POINT_Y
  // set::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 2, 3

