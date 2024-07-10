  // Commodore 64 PRG executable file
.file [name="struct-ptr-13.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - modifying pointer to struct in memory using arrow operator
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POINT_Y = 1
  .label points = $1000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [0] *((char *)points) = *((char *)points) + 5 -- _deref_pbuc1=_deref_pbuc1_plus_vbuc2 
  lax points
  axs #-[5]
  stx points
  // [1] *((char *)points+OFFSET_STRUCT_POINT_Y) = *((char *)points+OFFSET_STRUCT_POINT_Y) + 5 -- _deref_pbuc1=_deref_pbuc1_plus_vbuc2 
  lax points+OFFSET_STRUCT_POINT_Y
  axs #-[5]
  stx points+OFFSET_STRUCT_POINT_Y
  // [2] *main::SCREEN = *((char *)points) -- _deref_pbuc1=_deref_pbuc2 
  lda points
  sta SCREEN
  // [3] *(main::SCREEN+1) = *((char *)points+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  txa
  sta SCREEN+1
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

