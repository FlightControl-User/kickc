  // Commodore 64 PRG executable file
.file [name="struct-unwinding-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test combining unwind structs with classic structs
// Function calls parameter passing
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
  .const p2_x = 3
  .const p2_y = 4

    // variables

  .label p1 = 3
    // [0] *(&main::p1) = memcpy(*(&$0), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __0-1,y
  sta p1-1,y
  dey
  bne !-
  // [1] print1::p_x#0 = *((char *)&main::p1) -- vbuyy=_deref_pbuc1 
  ldy.z p1
  // [2] print1::p_y#0 = *((char *)&main::p1+OFFSET_STRUCT_POINT_Y) -- vbuxx=_deref_pbuc1 
  ldx.z p1+OFFSET_STRUCT_POINT_Y
  // [3] call print1
// Pass classic struct to function taking unwound struct
  // [12] phi from main to print1 [phi:main->print1]
  // [12] phi print1::p_y#2 = print1::p_y#0 [phi:main->print1#0] -- register_copy 
  // [12] phi print1::p_x#2 = print1::p_x#0 [phi:main->print1#1] -- register_copy 
  // [12] phi print1::idx#2 = 0 [phi:main->print1#2] -- vbuaa=vbuc1 
  lda #0
  jsr print1
  // main::@1
  // [4] print2::p_x#0 = *((char *)&main::p1) -- vbuyy=_deref_pbuc1 
  ldy.z p1
  // [5] print2::p_y#0 = *((char *)&main::p1+OFFSET_STRUCT_POINT_Y) -- vbuxx=_deref_pbuc1 
  ldx.z p1+OFFSET_STRUCT_POINT_Y
  // [6] call print2
// Pass classic struct to function taking classic struct
  // [17] phi from main::@1 to print2 [phi:main::@1->print2]
  // [17] phi print2::p_y#2 = print2::p_y#0 [phi:main::@1->print2#0] -- register_copy 
  // [17] phi print2::p_x#2 = print2::p_x#0 [phi:main::@1->print2#1] -- register_copy 
  // [17] phi print2::idx#2 = 2 [phi:main::@1->print2#2] -- vbuaa=vbuc1 
  lda #2
  jsr print2
  // [7] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [8] call print1
// Pass unwound struct to function taking unwound struct
  // [12] phi from main::@2 to print1 [phi:main::@2->print1]
  // [12] phi print1::p_y#2 = main::p2_y [phi:main::@2->print1#0] -- vbuxx=vbuc1 
  ldx #p2_y
  // [12] phi print1::p_x#2 = main::p2_x [phi:main::@2->print1#1] -- vbuyy=vbuc1 
  ldy #p2_x
  // [12] phi print1::idx#2 = 4 [phi:main::@2->print1#2] -- vbuaa=vbuc1 
  lda #4
  jsr print1
  // [9] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [10] call print2
// Pass unwound struct to function taking classic struct
  // [17] phi from main::@3 to print2 [phi:main::@3->print2]
  // [17] phi print2::p_y#2 = main::p2_y [phi:main::@3->print2#0] -- vbuxx=vbuc1 
  ldx #p2_y
  // [17] phi print2::p_x#2 = main::p2_x [phi:main::@3->print2#1] -- vbuyy=vbuc1 
  ldy #p2_x
  // [17] phi print2::idx#2 = 6 [phi:main::@3->print2#2] -- vbuaa=vbuc1 
  lda #6
  jsr print2
  // main::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // print1
// Function taking unwound struct as parameter
// void print1(__register(Y) char p_x, __register(X) char p_y, __register(A) char idx)
print1: {

    // constants

    // variables

  .label print1__0 = 2
    // [13] print1::$0 = print1::idx#2 << 1 -- vbuz1=vbuaa_rol_1 
  asl
  sta.z print1__0
  // [14] ((char *)SCREEN)[print1::$0] = print1::p_x#2 -- pbuc1_derefidx_vbuz1=vbuyy 
  tya
  ldy.z print1__0
  sta SCREEN,y
  // [15] ((char *)SCREEN+OFFSET_STRUCT_POINT_Y)[print1::$0] = print1::p_y#2 -- pbuc1_derefidx_vbuz1=vbuxx 
  txa
  sta SCREEN+OFFSET_STRUCT_POINT_Y,y
  // print1::@return
  // [16] return 
  rts
}

    // code segment
.segment Code
  // print2
// Function taking classic struct as parameter
// void print2(__register(Y) char p_x, __register(X) char p_y, __register(A) char idx)
print2: {

    // constants

    // variables

  .label print2__0 = 2
    // [18] print2::$0 = print2::idx#2 << 1 -- vbuz1=vbuaa_rol_1 
  asl
  sta.z print2__0
  // [19] ((char *)SCREEN)[print2::$0] = print2::p_x#2 -- pbuc1_derefidx_vbuz1=vbuyy 
  tya
  ldy.z print2__0
  sta SCREEN,y
  // [20] ((char *)SCREEN+OFFSET_STRUCT_POINT_Y)[print2::$0] = print2::p_y#2 -- pbuc1_derefidx_vbuz1=vbuxx 
  txa
  sta SCREEN+OFFSET_STRUCT_POINT_Y,y
  // print2::@return
  // [21] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 1, 2

