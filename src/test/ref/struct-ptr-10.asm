  // Commodore 64 PRG executable file
.file [name="struct-ptr-10.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct -  array with 256+ structs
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

  .label main__2 = 2
  .label main__3 = 4
  .label main__5 = 2
  .label main__6 = 6
  .label main__7 = 4
  .label i1 = 8
  .label i = $a
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$2 = main::i#2 << 1 -- vwuz1=vwuz2_rol_1 
  lda.z i
  asl
  sta.z main__2
  lda.z i+1
  rol
  sta.z main__2+1
  // [3] main::$5 = (char *)points + main::$2 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z main__5
  clc
  adc #<points
  sta.z main__5
  lda.z main__5+1
  adc #>points
  sta.z main__5+1
  // [4] *main::$5 = 2 -- _deref_pbuz1=vbuc1 
  lda #2
  ldy #0
  sta (main__5),y
  // [5] main::$5[OFFSET_STRUCT_POINT_Y] = (char)main::i#2 -- pbuz1_derefidx_vbuc1=_byte_vwuz2 
  ldy #OFFSET_STRUCT_POINT_Y
  lda.z i
  sta (main__5),y
  // [6] main::i#1 = ++ main::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [7] if(main::i#1!=$1f4) goto main::@1 -- vwuz1_neq_vwuc1_then_la1 
  lda.z i+1
  cmp #>$1f4
  bne __b1
  lda.z i
  cmp #<$1f4
  bne __b1
  // [8] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [8] phi main::i1#2 = 0 [phi:main::@1->main::@2#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i1
  sta.z i1+1
  // [8] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [8] phi main::i1#2 = main::i1#1 [phi:main::@2->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [9] main::$3 = main::i1#2 << 1 -- vwuz1=vwuz2_rol_1 
  lda.z i1
  asl
  sta.z main__3
  lda.z i1+1
  rol
  sta.z main__3+1
  // [10] main::$6 = points + main::$3 -- pssz1=pssc1_plus_vwuz2 
  lda.z main__3
  clc
  adc #<points
  sta.z main__6
  lda.z main__3+1
  adc #>points
  sta.z main__6+1
  // [11] main::$7 = main::SCREEN + main::$3 -- pssz1=pssc1_plus_vwuz1 
  lda.z main__7
  clc
  adc #<SCREEN
  sta.z main__7
  lda.z main__7+1
  adc #>SCREEN
  sta.z main__7+1
  // [12] *main::$7 = memcpy(*main::$6, struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssz1=_deref_pssz2_memcpy_vbuc1 
  ldy #0
!:
  lda (main__6),y
  sta (main__7),y
  iny
  cpy #SIZEOF_STRUCT_POINT
  bne !-
  // [13] main::i1#1 = ++ main::i1#2 -- vwuz1=_inc_vwuz1 
  inc.z i1
  bne !+
  inc.z i1+1
!:
  // [14] if(main::i1#1!=$1f4) goto main::@2 -- vwuz1_neq_vwuc1_then_la1 
  lda.z i1+1
  cmp #>$1f4
  bne __b2
  lda.z i1
  cmp #<$1f4
  bne __b2
  // main::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .fill 2*$1f4, 0

