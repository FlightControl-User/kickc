  // Commodore 64 PRG executable file
.file [name="struct-ptr-7.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - direct (constant) array access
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

    // variables

    // [0] *((char *)points) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta points
  // [1] *((char *)points+OFFSET_STRUCT_POINT_Y) = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta points+OFFSET_STRUCT_POINT_Y
  // [2] *((char *)points+1*SIZEOF_STRUCT_POINT) = 5 -- _deref_pbuc1=vbuc2 
  lda #5
  sta points+1*SIZEOF_STRUCT_POINT
  // [3] *((char *)points+1*SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y) = 6 -- _deref_pbuc1=vbuc2 
  lda #6
  sta points+1*SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y
  // [4] *main::SCREEN = *((char *)points) -- _deref_pbuc1=_deref_pbuc2 
  lda points
  sta SCREEN
  // [5] *(main::SCREEN+1) = *((char *)points+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda points+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // [6] *(main::SCREEN+3) = *((char *)points+1*SIZEOF_STRUCT_POINT) -- _deref_pbuc1=_deref_pbuc2 
  lda points+1*SIZEOF_STRUCT_POINT
  sta SCREEN+3
  // [7] *(main::SCREEN+4) = *((char *)points+1*SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda points+1*SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y
  sta SCREEN+4
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .fill 2*2, 0

