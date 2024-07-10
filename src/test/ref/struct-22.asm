  // Commodore 64 PRG executable file
.file [name="struct-22.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - call parameter (not supported yet)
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
    // [0] *(&main::point1) = memcpy(*(&$0), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __0-1,y
  sta point1-1,y
  dey
  bne !-
  // [1] *(&main::point2) = memcpy(*(&$1), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __1-1,y
  sta point2-1,y
  dey
  bne !-
  // [2] print::p_x#0 = *((char *)&main::point1) -- vbuxx=_deref_pbuc1 
  ldx.z point1
  // [3] print::p_y#0 = *((char *)&main::point1+OFFSET_STRUCT_POINT_Y) -- vbuaa=_deref_pbuc1 
  lda.z point1+OFFSET_STRUCT_POINT_Y
  // [4] call print
  // [9] phi from main to print [phi:main->print]
  // [9] phi print::p_y#2 = print::p_y#0 [phi:main->print#0] -- register_copy 
  // [9] phi print::p_x#2 = print::p_x#0 [phi:main->print#1] -- register_copy 
  jsr print
  // main::@1
  // [5] print::p_x#1 = *((char *)&main::point2) -- vbuxx=_deref_pbuc1 
  ldx.z point2
  // [6] print::p_y#1 = *((char *)&main::point2+OFFSET_STRUCT_POINT_Y) -- vbuaa=_deref_pbuc1 
  lda.z point2+OFFSET_STRUCT_POINT_Y
  // [7] call print
  // [9] phi from main::@1 to print [phi:main::@1->print]
  // [9] phi print::p_y#2 = print::p_y#1 [phi:main::@1->print#0] -- register_copy 
  // [9] phi print::p_x#2 = print::p_x#1 [phi:main::@1->print#1] -- register_copy 
  jsr print
  // main::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__register(X) char p_x, __register(A) char p_y)
print: {

    // constants

    // variables

    // [10] *SCREEN = print::p_x#2 -- _deref_pbuc1=vbuxx 
  stx SCREEN
  // [11] *(SCREEN+1) = print::p_y#2 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // print::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 2, 3
.segment Data
  __1: .byte 4, 5

