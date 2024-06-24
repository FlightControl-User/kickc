  // Commodore 64 PRG executable file
.file [name="struct-ptr-16.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates problem with returning a dereferenced pointer to a struct
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POINT_Y = 1
  .label SCREEN = $400
  .label p0 = $a000
  .label p1 = $b000
  .label p2 = $e000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__1_y = 2
  .label main__1_x = 3
    // [1] call get
  // [21] phi from main to get [phi:main->get]
  // [21] phi get::i#2 = 0 [phi:main->get#0] -- vbuaa=vbuc1 
  lda #0
  jsr get
  // [2] get::return_x#0 = get::return_x#7
  // [3] get::return_y#0 = get::return_y#7
  // main::@2
  // [4] main::$0_x = get::return_x#0
  // [5] main::$0_y = get::return_y#0
  // [6] *((char *)SCREEN) = main::$0_x -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [7] *((char *)SCREEN+OFFSET_STRUCT_POINT_Y) = main::$0_y -- _deref_pbuc1=vbuxx 
  stx SCREEN+OFFSET_STRUCT_POINT_Y
  // [8] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [8] phi main::i#2 = 1 [phi:main::@2->main::@1#0] -- vbuyy=vbuc1 
  ldy #1
  // [8] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [8] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [9] get::i#1 = main::i#2 -- vbuaa=vbuyy 
  tya
  // [10] call get
  // [21] phi from main::@1 to get [phi:main::@1->get]
  // [21] phi get::i#2 = get::i#1 [phi:main::@1->get#0] -- register_copy 
  jsr get
  // [11] get::return_x#1 = get::return_x#7
  // [12] get::return_y#1 = get::return_y#7
  // main::@3
  // [13] main::$1_x = get::return_x#1 -- vbuz1=vbuaa 
  sta.z main__1_x
  // [14] main::$1_y = get::return_y#1 -- vbuz1=vbuxx 
  stx.z main__1_y
  // [15] main::$3 = main::i#2 << 1 -- vbuxx=vbuyy_rol_1 
  tya
  asl
  tax
  // [16] ((char *)SCREEN)[main::$3] = main::$1_x -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z main__1_x
  sta SCREEN,x
  // [17] ((char *)SCREEN+OFFSET_STRUCT_POINT_Y)[main::$3] = main::$1_y -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z main__1_y
  sta SCREEN+OFFSET_STRUCT_POINT_Y,x
  // [18] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [19] if(main::i#1!=3) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #3
  bne __b1
  // main::@return
  // [20] return 
  rts
}

    // code segment
.segment Code
  // get
// struct Point get(__register(A) char i)
get: {

    // constants

    // variables

    // [22] if(get::i#2==0) goto get::@1 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b1
  // get::@3
  // [23] if(get::i#2==1) goto get::@2 -- vbuaa_eq_vbuc1_then_la1 
  cmp #1
  beq __b2
  // get::@4
  // [24] get::return_x#4 = *((char *)p2) -- vbuaa=_deref_pbuc1 
  lda p2
  // [25] get::return_y#4 = *((char *)p2+OFFSET_STRUCT_POINT_Y) -- vbuxx=_deref_pbuc1 
  ldx p2+OFFSET_STRUCT_POINT_Y
  // [26] phi from get::@1 get::@2 get::@4 to get::@return [phi:get::@1/get::@2/get::@4->get::@return]
  // [26] phi get::return_y#7 = get::return_y#2 [phi:get::@1/get::@2/get::@4->get::@return#0] -- register_copy 
  // [26] phi get::return_x#7 = get::return_x#2 [phi:get::@1/get::@2/get::@4->get::@return#1] -- register_copy 
  // get::@return
  // [27] return 
  rts
  // get::@2
__b2:
  // [28] get::return_x#3 = *((char *)p1) -- vbuaa=_deref_pbuc1 
  lda p1
  // [29] get::return_y#3 = *((char *)p1+OFFSET_STRUCT_POINT_Y) -- vbuxx=_deref_pbuc1 
  ldx p1+OFFSET_STRUCT_POINT_Y
  rts
  // get::@1
__b1:
  // [30] get::return_x#2 = *((char *)p0) -- vbuaa=_deref_pbuc1 
  lda p0
  // [31] get::return_y#2 = *((char *)p0+OFFSET_STRUCT_POINT_Y) -- vbuxx=_deref_pbuc1 
  ldx p0+OFFSET_STRUCT_POINT_Y
  rts
}

    // File Data Internal or Ignore

