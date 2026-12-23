  // Commodore 64 PRG executable file
.file [name="struct-24.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - member array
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
  // [4] *SCREEN = *((char *)&main::point1) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point1
  sta SCREEN
  // [5] *(SCREEN+1) = *((char *)&main::point1+OFFSET_STRUCT_POINT_INITIALS) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point1+OFFSET_STRUCT_POINT_INITIALS
  sta SCREEN+1
  // [6] *(SCREEN+2) = *((char *)&main::point1+OFFSET_STRUCT_POINT_INITIALS+1) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point1+OFFSET_STRUCT_POINT_INITIALS+1
  sta SCREEN+2
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

