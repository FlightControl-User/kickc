  // Commodore 64 PRG executable file
.file [name="struct-ptr-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - accessing pointer to struct  in memory in a loop
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 2
  .label OFFSET_STRUCT_POINT_Y = 1
  .label POINTS = $1000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  // Print points
  .label SCREEN = $400

    // variables

  .label i1 = 2
  .label points = 3
  .label points_1 = 5
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::points#4 = POINTS [phi:main->main::@1#1] -- pssz1=pssc1 
  lda #<POINTS
  sta.z points
  lda #>POINTS
  sta.z points+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::points#4 = main::points#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] *((char *)main::points#4) = main::i#2 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (points),y
  // [3] main::$0 = main::i#2 + 5 -- vbuaa=vbuxx_plus_vbuc1 
  txa
  clc
  adc #5
  // [4] ((char *)main::points#4)[OFFSET_STRUCT_POINT_Y] = main::$0 -- pbuz1_derefidx_vbuc1=vbuaa 
  ldy #OFFSET_STRUCT_POINT_Y
  sta (points),y
  // [5] main::points#1 = main::points#4 + SIZEOF_STRUCT_POINT -- pssz1=pssz1_plus_vbuc1 
  lda #SIZEOF_STRUCT_POINT
  clc
  adc.z points
  sta.z points
  bcc !+
  inc.z points+1
!:
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] if(main::i#1!=4) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #4
  bne __b1
  // [8] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [8] phi main::i1#2 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i1
  // [8] phi main::idx#4 = 0 [phi:main::@1->main::@2#1] -- vbuxx=vbuc1 
  tax
  // [8] phi main::points#5 = POINTS [phi:main::@1->main::@2#2] -- pssz1=pssc1 
  lda #<POINTS
  sta.z points_1
  lda #>POINTS
  sta.z points_1+1
  // [8] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [8] phi main::i1#2 = main::i1#1 [phi:main::@2->main::@2#0] -- register_copy 
  // [8] phi main::idx#4 = main::idx#3 [phi:main::@2->main::@2#1] -- register_copy 
  // [8] phi main::points#5 = main::points#3 [phi:main::@2->main::@2#2] -- register_copy 
  // main::@2
__b2:
  // [9] main::SCREEN[main::idx#4] = *((char *)main::points#5) -- pbuc1_derefidx_vbuxx=_deref_pbuz1 
  ldy #0
  lda (points_1),y
  sta SCREEN,x
  // [10] main::idx#1 = ++ main::idx#4 -- vbuxx=_inc_vbuxx 
  inx
  // [11] main::SCREEN[main::idx#1] = ((char *)main::points#5)[OFFSET_STRUCT_POINT_Y] -- pbuc1_derefidx_vbuxx=pbuz1_derefidx_vbuc2 
  ldy #OFFSET_STRUCT_POINT_Y
  lda (points_1),y
  sta SCREEN,x
  // [12] main::idx#2 = ++ main::idx#1 -- vbuxx=_inc_vbuxx 
  inx
  // [13] main::SCREEN[main::idx#2] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [14] main::idx#3 = ++ main::idx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [15] main::points#3 = main::points#5 + SIZEOF_STRUCT_POINT -- pssz1=pssz1_plus_vbuc1 
  lda #SIZEOF_STRUCT_POINT
  clc
  adc.z points_1
  sta.z points_1
  bcc !+
  inc.z points_1+1
!:
  // [16] main::i1#1 = ++ main::i1#2 -- vbuz1=_inc_vbuz1 
  inc.z i1
  // [17] if(main::i1#1!=4) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #4
  cmp.z i1
  bne __b2
  // main::@return
  // [18] return 
  rts
}

    // File Data Internal or Ignore

