  // Commodore 64 PRG executable file
.file [name="sizeof-struct.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the sizeof() operator on structs
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 2
  .label SIZEOF_STRUCT_CIRCLE = 3
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  // Struct Arrays
  .const NUM_POINTS = 4
  .const NUM_CIRCLES = NUM_POINTS-1

    // variables

    // [0] *SCREEN = '0'+SIZEOF_STRUCT_POINT -- _deref_pbuc1=vbuc2 
  // Struct Types
  lda #'0'+SIZEOF_STRUCT_POINT
  sta SCREEN
  // [1] *(SCREEN+1) = '0'+SIZEOF_STRUCT_CIRCLE -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_STRUCT_CIRCLE
  sta SCREEN+1
  // [2] *(SCREEN+3) = '0'+SIZEOF_STRUCT_POINT -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_STRUCT_POINT
  sta SCREEN+3
  // [3] *(SCREEN+4) = '0'+SIZEOF_STRUCT_CIRCLE -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_STRUCT_CIRCLE
  sta SCREEN+4
  // [4] *(SCREEN+6) = '0'+main::NUM_POINTS*SIZEOF_STRUCT_POINT -- _deref_pbuc1=vbuc2 
  lda #'0'+NUM_POINTS*SIZEOF_STRUCT_POINT
  sta SCREEN+6
  // [5] *(SCREEN+7) = '0'+main::NUM_POINTS*SIZEOF_STRUCT_POINT/SIZEOF_STRUCT_POINT -- _deref_pbuc1=vbuc2 
  lda #'0'+NUM_POINTS*SIZEOF_STRUCT_POINT/SIZEOF_STRUCT_POINT
  sta SCREEN+7
  // [6] *(SCREEN+8) = '0'+main::NUM_CIRCLES*SIZEOF_STRUCT_CIRCLE -- _deref_pbuc1=vbuc2 
  lda #'0'+NUM_CIRCLES*SIZEOF_STRUCT_CIRCLE
  sta SCREEN+8
  // [7] *(SCREEN+9) = '0'+main::NUM_CIRCLES*SIZEOF_STRUCT_CIRCLE/SIZEOF_STRUCT_CIRCLE -- _deref_pbuc1=vbuc2 
  lda #'0'+NUM_CIRCLES*SIZEOF_STRUCT_CIRCLE/SIZEOF_STRUCT_CIRCLE
  sta SCREEN+9
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

