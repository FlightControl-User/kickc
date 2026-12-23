  // Commodore 64 PRG executable file
.file [name="struct-32.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - copy assignment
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

    // variables

  .label point1 = 2
  .label point2 = 4
    // [0] *(&main::point1) = memset(struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_memset_vbuc2 
  ldy #SIZEOF_STRUCT_POINT
  lda #0
!:
  dey
  sta point1,y
  bne !-
  // [1] *((char *)&main::point1) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta.z point1
  // [2] *((char *)&main::point1+OFFSET_STRUCT_POINT_Y) = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta.z point1+OFFSET_STRUCT_POINT_Y
  // [3] *(&main::point2) = memcpy(*(&main::point1), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda point1-1,y
  sta point2-1,y
  dey
  bne !-
  // [4] *SCREEN = *((char *)&main::point2) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point2
  sta SCREEN
  // [5] *(SCREEN+1) = *((char *)&main::point2+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point2+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

