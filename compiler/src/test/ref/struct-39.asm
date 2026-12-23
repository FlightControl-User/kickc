  // Commodore 64 PRG executable file
.file [name="struct-39.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Complex C-struct - copying a sub-struct with 2-byte members from C-standard layout to C-standard layout (expecting a memcpy)
  // Global constants and variables

    // constants
  .label MOVE_TO = 0
  .label SPLINE_TO = 1
  .label OFFSET_STRUCT_SEGMENT_TO = 1
  .label SIZEOF_STRUCT_VECTOR = 4
  .label OFFSET_STRUCT_VECTOR_Y = 2
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 2
  .label j = 3
  .label to = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::j#3 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z j
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  sta.z i
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::j#3 = main::j#2 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::$4 = main::i#2 << 3 -- vbuaa=vbuz1_rol_3 
  lda.z i
  asl
  asl
  asl
  // [3] main::$1 = main::$4 + main::i#2 -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z i
  // [4] *(&main::to) = memcpy(((struct Vector *)letter_c+OFFSET_STRUCT_SEGMENT_TO)[main::$1], struct Vector, SIZEOF_STRUCT_VECTOR) -- _deref_pssc1=pssc2_derefidx_vbuaa_memcpy_vbuc3 
  tax
  ldy #0
!:
  lda letter_c+OFFSET_STRUCT_SEGMENT_TO,x
  sta to,y
  inx
  iny
  cpy #SIZEOF_STRUCT_VECTOR
  bne !-
  // [5] main::$2 = main::j#3 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z j
  asl
  // [6] SCREEN[main::$2] = *((int *)&main::to) -- pwsc1_derefidx_vbuaa=_deref_pwsc2 
  tay
  lda.z to
  sta SCREEN,y
  lda.z to+1
  sta SCREEN+1,y
  // [7] main::j#1 = ++ main::j#3 -- vbuxx=_inc_vbuz1 
  ldx.z j
  inx
  // [8] main::$3 = main::j#1 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [9] SCREEN[main::$3] = *((int *)&main::to+OFFSET_STRUCT_VECTOR_Y) -- pwsc1_derefidx_vbuaa=_deref_pwsc2 
  tay
  lda.z to+OFFSET_STRUCT_VECTOR_Y
  sta SCREEN,y
  lda.z to+OFFSET_STRUCT_VECTOR_Y+1
  sta SCREEN+1,y
  // [10] main::j#2 = ++ main::j#1 -- vbuz1=_inc_vbuxx 
  inx
  stx.z j
  // [11] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [12] if(main::i#1!=3) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #3
  cmp.z i
  bne __b1
  // main::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // True type letter c
  letter_c: .byte MOVE_TO
  .word 'a', 'b', 0, 0
  .byte SPLINE_TO
  .word 'c', 'd', $67, $a9
  .byte SPLINE_TO
  .word 'e', 'f', $4b, $c3

