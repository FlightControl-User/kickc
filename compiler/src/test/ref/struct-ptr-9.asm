  // Commodore 64 PRG executable file
.file [name="struct-ptr-9.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct -  array access with struct value copying (and initializing)
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 2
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

  .label i1 = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$2 = main::i#2 << 1 -- vbuxx=vbuyy_rol_1 
  tya
  asl
  tax
  // [3] ((char *)points)[main::$2] = 2 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #2
  sta points,x
  // [4] ((char *)points+OFFSET_STRUCT_POINT_Y)[main::$2] = main::i#2 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta points+OFFSET_STRUCT_POINT_Y,x
  // [5] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [6] if(main::i#1!=2) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #2
  bne __b1
  // [7] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [7] phi main::i1#2 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i1
  // [7] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [7] phi main::i1#2 = main::i1#1 [phi:main::@2->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [8] main::$3 = main::i1#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i1
  asl
  // [9] main::SCREEN[main::$3] = memcpy(points[main::$3], struct Point, SIZEOF_STRUCT_POINT) -- pssc1_derefidx_vbuaa=pssc2_derefidx_vbuaa_memcpy_vbuc3 
  ldx #SIZEOF_STRUCT_POINT
  tay
!:
  lda points,y
  sta SCREEN,y
  iny
  dex
  bne !-
  // [10] main::i1#1 = ++ main::i1#2 -- vbuz1=_inc_vbuz1 
  inc.z i1
  // [11] if(main::i1#1!=2) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #2
  cmp.z i1
  bne __b2
  // main::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .fill 2*2, 0

