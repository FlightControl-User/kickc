  // Commodore 64 PRG executable file
.file [name="struct-26.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - member is array, copy assignment
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 3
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

  .label point1 = 2
  .label point2 = 5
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
  // [2] *((char *)&main::point1+OFFSET_STRUCT_POINT_INITIALS) = 'j' -- _deref_pbuc1=vbuc2 
  lda #'j'
  sta.z point1+OFFSET_STRUCT_POINT_INITIALS
  // [3] *((char *)&main::point1+OFFSET_STRUCT_POINT_INITIALS+1) = 'g' -- _deref_pbuc1=vbuc2 
  lda #'g'
  sta.z point1+OFFSET_STRUCT_POINT_INITIALS+1
  // [4] *(&main::point2) = memcpy(*(&main::point1), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda point1-1,y
  sta point2-1,y
  dey
  bne !-
  // [5] *SCREEN = *((char *)&main::point2) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point2
  sta SCREEN
  // [6] *(SCREEN+1) = *((char *)&main::point2+OFFSET_STRUCT_POINT_INITIALS) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point2+OFFSET_STRUCT_POINT_INITIALS
  sta SCREEN+1
  // [7] *(SCREEN+2) = *((char *)&main::point2+OFFSET_STRUCT_POINT_INITIALS+1) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point2+OFFSET_STRUCT_POINT_INITIALS+1
  sta SCREEN+2
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

