  // Commodore 64 PRG executable file
.file [name="struct-13.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - declaration, instantiation and usage
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POINT_Y = 1
  .label SIZEOF_STRUCT_POINT = 2
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *)&point) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta point
  // [1] *((char *)&point+OFFSET_STRUCT_POINT_Y) = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta point+OFFSET_STRUCT_POINT_Y
  // [2] *SCREEN = *((char *)&point) -- _deref_pbuc1=_deref_pbuc2 
  lda point
  sta SCREEN
  // [3] *(SCREEN+1) = *((char *)&point+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda point+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  point: .fill SIZEOF_STRUCT_POINT, 0

