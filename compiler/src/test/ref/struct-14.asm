  // Commodore 64 PRG executable file
.file [name="struct-14.prg", type="prg", segments="Program"]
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
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *)points) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta points
  // [1] *((char *)points+OFFSET_STRUCT_POINT_Y) = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta points+OFFSET_STRUCT_POINT_Y
  // [2] *SCREEN = *((char *)points) -- _deref_pbuc1=_deref_pbuc2 
  lda points
  sta SCREEN
  // [3] *(SCREEN+1) = *((char *)points+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda points+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .fill 2*1, 0

