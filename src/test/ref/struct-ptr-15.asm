  // Commodore 64 PRG executable file
.file [name="struct-ptr-15.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct -  using pointers to nested structs
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_CIRCLE = 3
  .label OFFSET_STRUCT_CIRCLE_CENTER = 1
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
  .label main__28 = 3
  .label ptr = 5
  .label x = 7
    // [0] *((char *)(struct Point *)circles+OFFSET_STRUCT_CIRCLE_CENTER) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta circles+OFFSET_STRUCT_CIRCLE_CENTER
  // [1] *((char *)(struct Point *)circles+OFFSET_STRUCT_POINT_Y+OFFSET_STRUCT_CIRCLE_CENTER) = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta circles+OFFSET_STRUCT_POINT_Y+OFFSET_STRUCT_CIRCLE_CENTER
  // [2] *((char *)circles) = 5 -- _deref_pbuc1=vbuc2 
  lda #5
  sta circles
  // [3] *((char *)(struct Point *)circles+1*SIZEOF_STRUCT_CIRCLE+OFFSET_STRUCT_CIRCLE_CENTER) = 8 -- _deref_pbuc1=vbuc2 
  lda #8
  sta circles+1*SIZEOF_STRUCT_CIRCLE+OFFSET_STRUCT_CIRCLE_CENTER
  // [4] *((char *)(struct Point *)circles+1*SIZEOF_STRUCT_CIRCLE+OFFSET_STRUCT_POINT_Y+OFFSET_STRUCT_CIRCLE_CENTER) = 9 -- _deref_pbuc1=vbuc2 
  lda #9
  sta circles+1*SIZEOF_STRUCT_CIRCLE+OFFSET_STRUCT_POINT_Y+OFFSET_STRUCT_CIRCLE_CENTER
  // [5] *((char *)circles+1*SIZEOF_STRUCT_CIRCLE) = $f -- _deref_pbuc1=vbuc2 
  lda #$f
  sta circles+1*SIZEOF_STRUCT_CIRCLE
  // [6] phi from main to main::@1 [phi:main->main::@1]
  // [6] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [6] phi main::idx#3 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  tax
  // [6] phi main::ptr#2 = circles [phi:main->main::@1#2] -- pssz1=pssc1 
  lda #<circles
  sta.z ptr
  lda #>circles
  sta.z ptr+1
  // [6] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [6] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [6] phi main::idx#3 = main::idx#2 [phi:main::@1->main::@1#1] -- register_copy 
  // [6] phi main::ptr#2 = main::ptr#1 [phi:main::@1->main::@1#2] -- register_copy 
  // main::@1
__b1:
  // [7] main::x#0 = ((char *)(struct Point *)main::ptr#2)[OFFSET_STRUCT_CIRCLE_CENTER] -- vbuz1=pbuz2_derefidx_vbuc1 
  ldy #OFFSET_STRUCT_CIRCLE_CENTER
  lda (ptr),y
  sta.z x
  // [8] main::$28 = (struct Point *)main::ptr#2 + OFFSET_STRUCT_CIRCLE_CENTER -- pssz1=pssz2_plus_vbuc1 
  tya
  clc
  adc.z ptr
  sta.z main__28
  lda #0
  adc.z ptr+1
  sta.z main__28+1
  // [9] main::y#0 = ((char *)main::$28)[OFFSET_STRUCT_POINT_Y] -- vbuyy=pbuz1_derefidx_vbuc1 
  ldy #OFFSET_STRUCT_POINT_Y
  lda (main__28),y
  tay
  // [10] main::SCREEN[main::idx#3] = main::x#0 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z x
  sta SCREEN,x
  // [11] main::idx#1 = ++ main::idx#3 -- vbuxx=_inc_vbuxx 
  inx
  // [12] main::SCREEN[main::idx#1] = main::y#0 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta SCREEN,x
  // [13] main::idx#2 = ++ main::idx#1 -- vbuxx=_inc_vbuxx 
  inx
  // [14] main::ptr#1 = main::ptr#2 + SIZEOF_STRUCT_CIRCLE -- pssz1=pssz1_plus_vbuc1 
  lda #SIZEOF_STRUCT_CIRCLE
  clc
  adc.z ptr
  sta.z ptr
  bcc !+
  inc.z ptr+1
!:
  // [15] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [16] if(main::i#1!=2) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #2
  cmp.z i
  bne __b1
  // main::@return
  // [17] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  circles: .fill 3*2, 0

