  // Commodore 64 PRG executable file
.file [name="struct-45.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// https://gitlab.com/camelot/kickc/-/issues/590
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_DEVICESLOT = $42
  .label SIZEOF_STRUCT_DEVICESLOTSA = $84
  .label OFFSET_STRUCT_DEVICESLOT_MODE = 1
  .label OUT = $8000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label slotsA = ssA

    // variables

  .label i = 2
    // [0] *(&main::s1) = memcpy(*(&$0), struct deviceslot, SIZEOF_STRUCT_DEVICESLOT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_DEVICESLOT
!:
  lda __0-1,y
  sta s1-1,y
  dey
  bne !-
  // [1] *(&main::s2) = memcpy(*(&$1), struct deviceslot, SIZEOF_STRUCT_DEVICESLOT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_DEVICESLOT
!:
  lda __1-1,y
  sta s2-1,y
  dey
  bne !-
  // [2] *(&main::ssA) = memset(struct deviceslotsA, SIZEOF_STRUCT_DEVICESLOTSA) -- _deref_pssc1=_memset_vbuc2 
  ldy #SIZEOF_STRUCT_DEVICESLOTSA
  lda #0
!:
  dey
  sta ssA,y
  bne !-
  // [3] *((struct deviceslot *)main::slotsA) = memcpy(*(&main::s1), struct deviceslot, SIZEOF_STRUCT_DEVICESLOT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_DEVICESLOT
!:
  lda s1-1,y
  sta slotsA-1,y
  dey
  bne !-
  // [4] *((struct deviceslot *)main::slotsA+1*SIZEOF_STRUCT_DEVICESLOT) = memcpy(*(&main::s2), struct deviceslot, SIZEOF_STRUCT_DEVICESLOT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_DEVICESLOT
!:
  lda s2-1,y
  sta slotsA+1*SIZEOF_STRUCT_DEVICESLOT-1,y
  dey
  bne !-
  // [5] phi from main to main::@1 [phi:main->main::@1]
  // [5] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [5] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [5] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [6] main::$11 = main::i#2 << 5 -- vbuaa=vbuz1_rol_5 
  lda.z i
  asl
  asl
  asl
  asl
  asl
  // [7] main::$12 = main::$11 + main::i#2 -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z i
  // [8] main::$4 = main::$12 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // [9] *(&main::ds) = memcpy(((struct deviceslot *)main::slotsA)[main::$4], struct deviceslot, SIZEOF_STRUCT_DEVICESLOT) -- _deref_pssc1=pssc2_derefidx_vbuaa_memcpy_vbuc3 
  tax
  ldy #0
!:
  lda slotsA,x
  sta ds,y
  inx
  iny
  cpy #SIZEOF_STRUCT_DEVICESLOT
  bne !-
  // [10] OUT[main::i#2] = *((char *)&main::ds+OFFSET_STRUCT_DEVICESLOT_MODE) -- pbuc1_derefidx_vbuz1=_deref_pbuc2 
  lda ds+OFFSET_STRUCT_DEVICESLOT_MODE
  ldy.z i
  sta OUT,y
  // [11] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [12] if(main::i#1!=2) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #2
  cmp.z i
  bne __b1
  // main::@return
  // [13] return 
  rts
.segment Data
  s1: .fill SIZEOF_STRUCT_DEVICESLOT, 0
.segment Data
  s2: .fill SIZEOF_STRUCT_DEVICESLOT, 0
.segment Data
  ssA: .fill SIZEOF_STRUCT_DEVICESLOTSA, 0
.segment Data
  ds: .fill SIZEOF_STRUCT_DEVICESLOT, 0
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 'A', 'R'
  .text "f1"
  .byte 0
  .fill $3d, 0
.segment Data
  __1: .byte 'B', 'W'
  .text "f2"
  .byte 0
  .fill $3d, 0

