  // Commodore 64 PRG executable file
.file [name="struct-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - two instances being used.
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POINT_Y = 1
  .label SIZEOF_STRUCT_POINT = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [0] *((char *)&point1) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta point1
  // [1] *((char *)&point1+OFFSET_STRUCT_POINT_Y) = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta point1+OFFSET_STRUCT_POINT_Y
  // [2] *((char *)&point2) = *((char *)&point1+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  sta point2
  // [3] *((char *)&point2+OFFSET_STRUCT_POINT_Y) = *((char *)&point1) -- _deref_pbuc1=_deref_pbuc2 
  lda point1
  sta point2+OFFSET_STRUCT_POINT_Y
  // [4] *main::SCREEN = *((char *)&point2) -- _deref_pbuc1=_deref_pbuc2 
  lda point2
  sta SCREEN
  // [5] *(main::SCREEN+1) = *((char *)&point2+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda point2+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  point1: .fill SIZEOF_STRUCT_POINT, 0
.segment Data
  point2: .fill SIZEOF_STRUCT_POINT, 0

