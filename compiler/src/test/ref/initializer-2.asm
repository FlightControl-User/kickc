  // Commodore 64 PRG executable file
.file [name="initializer-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates initializing an array of structs
// Array of structs containing chars
  // Global constants and variables

    // constants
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

  .label i = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::idx#3 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  tya
  sta.z i
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::idx#3 = main::idx#2 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::$2 = main::i#2 << 1 -- vbuxx=vbuz1_rol_1 
  lda.z i
  asl
  tax
  // [3] main::SCREEN[main::idx#3] = ((char *)points)[main::$2] -- pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuxx 
  lda points,x
  sta SCREEN,y
  // [4] main::idx#1 = ++ main::idx#3 -- vbuyy=_inc_vbuyy 
  iny
  // [5] main::SCREEN[main::idx#1] = ((char *)points+OFFSET_STRUCT_POINT_Y)[main::$2] -- pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuxx 
  lda points+OFFSET_STRUCT_POINT_Y,x
  sta SCREEN,y
  // [6] main::idx#2 = ++ main::idx#1 -- vbuyy=_inc_vbuyy 
  iny
  // [7] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [8] if(main::i#1!=3) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #3
  cmp.z i
  bne __b1
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .byte 1, 2, 3, 4, 5, 6

