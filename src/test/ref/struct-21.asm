  // Commodore 64 PRG executable file
.file [name="struct-21.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - address-of
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 2
  .label OFFSET_STRUCT_POINT_Y = 1
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label ptr = point1

    // variables

  .label point1 = 2
    // [0] *(&main::point1) = memcpy(*(&$0), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __0-1,y
  sta point1-1,y
  dey
  bne !-
  // [1] *SCREEN = *((char *)main::ptr) -- _deref_pbuc1=_deref_pbuc2 
  lda.z ptr
  sta SCREEN
  // [2] *(SCREEN+1) = *((char *)main::ptr+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z ptr+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 2, 3

