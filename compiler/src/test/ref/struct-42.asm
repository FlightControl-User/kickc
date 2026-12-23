  // Commodore 64 PRG executable file
.file [name="struct-42.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - copying into a struct array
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

    // variables

  .label i = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$1 = main::i#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i
  asl
  // [3] points[main::$1] = memcpy(*(&$0), struct Point, SIZEOF_STRUCT_POINT) -- pssc1_derefidx_vbuaa=_deref_pssc2_memcpy_vbuc3 
  tax
  ldy #0
!:
  lda __0,y
  sta points,x
  inx
  iny
  cpy #SIZEOF_STRUCT_POINT
  bne !-
  // [4] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [5] if(main::i#1!=3) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #3
  cmp.z i
  bne __b1
  // main::@2
  // [6] *SCREEN = *((char *)points+2*SIZEOF_STRUCT_POINT) -- _deref_pbuc1=_deref_pbuc2 
  lda points+2*SIZEOF_STRUCT_POINT
  sta SCREEN
  // [7] *(SCREEN+1) = *((char *)points+2*SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda points+2*SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .fill 2*3, 0
.segment Data
  __0: .byte 2, 3

