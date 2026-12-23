  // Commodore 64 PRG executable file
.file [name="struct-ptr-19.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates problem with passing struct pointer deref as parameter to call
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 2
  .label OFFSET_STRUCT_POINT_Y = 1
  .label SCREEN = $400

    // variables

  .label idx = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label ptr = point

    // variables

  .label point = 3
    // [0] *(&main::point) = memcpy(*(&$0), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __0-1,y
  sta point-1,y
  dey
  bne !-
  // [1] print::p_x#0 = *((char *)&main::point) -- vbuyy=_deref_pbuc1 
  ldy.z point
  // [2] print::p_y#0 = *((char *)&main::point+OFFSET_STRUCT_POINT_Y) -- vbuxx=_deref_pbuc1 
  ldx.z point+OFFSET_STRUCT_POINT_Y
  // [3] call print
  // [8] phi from main to print [phi:main->print]
  // [8] phi print::p_y#2 = print::p_y#0 [phi:main->print#0] -- register_copy 
  // [8] phi idx#12 = 0 [phi:main->print#1] -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [8] phi print::p_x#2 = print::p_x#0 [phi:main->print#2] -- register_copy 
  jsr print
  // main::@1
  // [4] print::p_x#1 = *((char *)main::ptr) -- vbuyy=_deref_pbuc1 
  ldy.z ptr
  // [5] print::p_y#1 = *((char *)main::ptr+OFFSET_STRUCT_POINT_Y) -- vbuxx=_deref_pbuc1 
  ldx.z ptr+OFFSET_STRUCT_POINT_Y
  // [6] call print
  // [8] phi from main::@1 to print [phi:main::@1->print]
  // [8] phi print::p_y#2 = print::p_y#1 [phi:main::@1->print#0] -- register_copy 
  // [8] phi idx#12 = idx#13 [phi:main::@1->print#1] -- register_copy 
  // [8] phi print::p_x#2 = print::p_x#1 [phi:main::@1->print#2] -- register_copy 
  jsr print
  // main::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__register(Y) char p_x, __register(X) char p_y)
print: {

    // constants

    // variables

    // [9] SCREEN[idx#12] = print::p_x#2 -- pbuc1_derefidx_vbuz1=vbuyy 
  tya
  ldy.z idx
  sta SCREEN,y
  // [10] idx#3 = ++ idx#12 -- vbuyy=_inc_vbuz1 
  iny
  // [11] SCREEN[idx#3] = print::p_y#2 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta SCREEN,y
  // [12] idx#13 = ++ idx#3 -- vbuz1=_inc_vbuyy 
  iny
  sty.z idx
  // print::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 1, 2

