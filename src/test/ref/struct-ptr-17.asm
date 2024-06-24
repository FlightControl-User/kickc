  // Commodore 64 PRG executable file
.file [name="struct-ptr-17.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates problem with returning a struct into a dereferenced pointer to a struct
  // Global constants and variables

    // constants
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

  .label main__1_x = 2
    // [1] call get
  // [17] phi from main to get [phi:main->get]
  // [17] phi get::return_x#2 = 0 [phi:main->get#0] -- vbuaa=vbuc1 
  lda #0
  jsr get
  // [2] get::return_x#0 = get::return_x#2
  // main::@2
  // [3] main::$0_x = get::return_x#0
  // [4] *((char *)SCREEN) = main::$0_x -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [5] *((char *)SCREEN+OFFSET_STRUCT_POINT_Y) = get::p_y -- _deref_pbuc1=vbuc2 
  lda #get.p_y
  sta SCREEN+OFFSET_STRUCT_POINT_Y
  // [6] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [6] phi main::i#2 = 1 [phi:main::@2->main::@1#0] -- vbuyy=vbuc1 
  ldy #1
  // [6] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [6] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [7] get::i#1 = main::i#2 -- vbuaa=vbuyy 
  tya
  // [8] call get
  // [17] phi from main::@1 to get [phi:main::@1->get]
  // [17] phi get::return_x#2 = get::i#1 [phi:main::@1->get#0] -- register_copy 
  jsr get
  // [9] get::return_x#1 = get::return_x#2
  // main::@3
  // [10] main::$1_x = get::return_x#1 -- vbuz1=vbuaa 
  sta.z main__1_x
  // [11] main::$3 = main::i#2 << 1 -- vbuxx=vbuyy_rol_1 
  tya
  asl
  tax
  // [12] ((char *)SCREEN)[main::$3] = main::$1_x -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z main__1_x
  sta SCREEN,x
  // [13] ((char *)SCREEN+OFFSET_STRUCT_POINT_Y)[main::$3] = get::p_y -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #get.p_y
  sta SCREEN+OFFSET_STRUCT_POINT_Y,x
  // [14] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [15] if(main::i#1!=3) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #3
  bne __b1
  // main::@return
  // [16] return 
  rts
}

    // code segment
.segment Code
  // get
// struct Point get(__register(A) char i)
get: {

    // constants
  .label p_y = 7

    // variables

    // get::@return
  // [18] return 
  rts
}

    // File Data Internal or Ignore

