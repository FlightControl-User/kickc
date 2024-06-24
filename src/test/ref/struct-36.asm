  // Commodore 64 PRG executable file
.file [name="struct-36.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - global main-mem struct should be initialized in data, not code
  // Global constants and variables

    // constants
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

    // [0] *SCREEN = *((char *)&point1) -- _deref_pbuc1=_deref_pbuc2 
  lda point1
  sta SCREEN
  // [1] *(SCREEN+1) = *((char *)&point1+OFFSET_STRUCT_POINT_INITIALS) -- _deref_pbuc1=_deref_pbuc2 
  lda point1+OFFSET_STRUCT_POINT_INITIALS
  sta SCREEN+1
  // [2] *(SCREEN+2) = *((char *)&point1+OFFSET_STRUCT_POINT_INITIALS+1) -- _deref_pbuc1=_deref_pbuc2 
  lda point1+OFFSET_STRUCT_POINT_INITIALS+1
  sta SCREEN+2
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  point1: .byte 2
  .text "jg"
  .byte 0

