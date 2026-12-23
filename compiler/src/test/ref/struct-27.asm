  // Commodore 64 PRG executable file
.file [name="struct-27.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - member is array, copy assignment
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 4
  .label OFFSET_STRUCT_POINT_INITIALS = 1
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label point1 = 2
    // [0] *(&main::point1) = memcpy(*(&$0), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __0-1,y
  sta point1-1,y
  dey
  bne !-
  // [1] *SCREEN = *((char *)&main::point1) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point1
  sta SCREEN
  // [2] *(SCREEN+1) = *((char *)&main::point1+OFFSET_STRUCT_POINT_INITIALS) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point1+OFFSET_STRUCT_POINT_INITIALS
  sta SCREEN+1
  // [3] *(SCREEN+2) = *((char *)&main::point1+OFFSET_STRUCT_POINT_INITIALS+1) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point1+OFFSET_STRUCT_POINT_INITIALS+1
  sta SCREEN+2
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 2
  .text "jg"
  .byte 0

