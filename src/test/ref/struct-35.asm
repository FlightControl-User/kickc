  // Commodore 64 PRG executable file
.file [name="struct-35.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - copy assignment through struct pointer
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
  .label p2 = point2

    // variables

    // [0] *main::p2 = memcpy(*(&point1), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda point1-1,y
  sta p2-1,y
  dey
  bne !-
  // [1] *SCREEN = *((char *)&point2) -- _deref_pbuc1=_deref_pbuc2 
  lda point2
  sta SCREEN
  // [2] *(SCREEN+1) = *((char *)&point2+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda point2+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  point1: .byte 2, 3
.segment Data
  point2: .fill SIZEOF_STRUCT_POINT, 0

