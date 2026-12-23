  // Commodore 64 PRG executable file
.file [name="struct-48.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// https://gitlab.com/camelot/kickc/-/issues/590
// This version with +256 bytes struct
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_DEVICESLOT = $102
  .label SIZEOF_STRUCT_DEVICESLOTSA = $204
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
  .label main__0 = 4
  .label main__13 = 6
  .label main__14 = 6
  .label main__15 = 6
  .label main__4 = 6
    // [0] *(&main::s1) = memcpy(*(&$0), struct deviceslot, SIZEOF_STRUCT_DEVICESLOT) -- _deref_pssc1=_deref_pssc2_memcpy_vwuc3 
  lda #<@__0
  sta.z $fc
  lda #>@__0
  sta.z $fd
  lda #<s1
  sta.z $fe
  lda #>s1
  sta.z $ff
  ldy #0
  ldx #0
!n:
  lda ($fc),y
  sta ($fe),y
  iny
  cpy #$ff
  bne !+
  inc.z $fd
  inc.z $ff
  inx
!:
  cpy #<SIZEOF_STRUCT_DEVICESLOT
  bne !n-
  cpx #>SIZEOF_STRUCT_DEVICESLOT
  bne !n-
  // [1] *(&main::s2) = memcpy(*(&$1), struct deviceslot, SIZEOF_STRUCT_DEVICESLOT) -- _deref_pssc1=_deref_pssc2_memcpy_vwuc3 
  lda #<__1
  sta.z $fc
  lda #>__1
  sta.z $fd
  lda #<s2
  sta.z $fe
  lda #>s2
  sta.z $ff
  ldy #0
  ldx #0
!n:
  lda ($fc),y
  sta ($fe),y
  iny
  cpy #$ff
  bne !+
  inc.z $fd
  inc.z $ff
  inx
!:
  cpy #<SIZEOF_STRUCT_DEVICESLOT
  bne !n-
  cpx #>SIZEOF_STRUCT_DEVICESLOT
  bne !n-
  // [2] *(&main::ssA) = memset(struct deviceslotsA, SIZEOF_STRUCT_DEVICESLOTSA) -- _deref_pssc1=_memset_vwuc2 
  lda #<ssA
  sta.z $fe
  lda #>ssA
  sta.z $ff
  lda #0
  tay
  tax
!n:
  sta ($fe),y
  iny
  cpy #$ff
  bne !+
  inc.z $ff
  inx
!:
  cpy #<SIZEOF_STRUCT_DEVICESLOTSA
  bne !n-
  cpx #>SIZEOF_STRUCT_DEVICESLOTSA
  bne !n-
  // [3] *((struct deviceslot *)main::slotsA) = memcpy(*(&main::s1), struct deviceslot, SIZEOF_STRUCT_DEVICESLOT) -- _deref_pssc1=_deref_pssc2_memcpy_vwuc3 
  lda #<s1
  sta.z $fc
  lda #>s1
  sta.z $fd
  lda #<slotsA
  sta.z $fe
  lda #>slotsA
  sta.z $ff
  ldy #0
  ldx #0
!n:
  lda ($fc),y
  sta ($fe),y
  iny
  cpy #$ff
  bne !+
  inc.z $fd
  inc.z $ff
  inx
!:
  cpy #<SIZEOF_STRUCT_DEVICESLOT
  bne !n-
  cpx #>SIZEOF_STRUCT_DEVICESLOT
  bne !n-
  // [4] *((struct deviceslot *)main::slotsA+1*SIZEOF_STRUCT_DEVICESLOT) = memcpy(*(&main::s2), struct deviceslot, SIZEOF_STRUCT_DEVICESLOT) -- _deref_pssc1=_deref_pssc2_memcpy_vwuc3 
  lda #<s2
  sta.z $fc
  lda #>s2
  sta.z $fd
  lda #<slotsA+1*SIZEOF_STRUCT_DEVICESLOT
  sta.z $fe
  lda #>slotsA+1*SIZEOF_STRUCT_DEVICESLOT
  sta.z $ff
  ldy #0
  ldx #0
!n:
  lda ($fc),y
  sta ($fe),y
  iny
  cpy #$ff
  bne !+
  inc.z $fd
  inc.z $ff
  inx
!:
  cpy #<SIZEOF_STRUCT_DEVICESLOT
  bne !n-
  cpx #>SIZEOF_STRUCT_DEVICESLOT
  bne !n-
  // [5] phi from main to main::@1 [phi:main->main::@1]
  // [5] phi main::i#2 = 0 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // [5] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [5] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [6] main::$14 = main::i#2 << 7 -- vwuz1=vwuz2_rol_7 
  lda.z i+1
  lsr
  lda.z i
  ror
  sta.z main__14+1
  lda #0
  ror
  sta.z main__14
  // [7] main::$15 = main::$14 + main::i#2 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z main__15
  adc.z i
  sta.z main__15
  lda.z main__15+1
  adc.z i+1
  sta.z main__15+1
  // [8] main::$4 = main::$15 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z main__4
  rol.z main__4+1
  // [9] main::$13 = (struct deviceslot *)main::slotsA + main::$4 -- pssz1=pssc1_plus_vwuz1 
  lda.z main__13
  clc
  adc #<slotsA
  sta.z main__13
  lda.z main__13+1
  adc #>slotsA
  sta.z main__13+1
  // [10] *(&main::ds) = memcpy(*main::$13, struct deviceslot, SIZEOF_STRUCT_DEVICESLOT) -- _deref_pssc1=_deref_pssz1_memcpy_vwuc2 
  lda.z main__13
  sta.z $fc
  lda.z main__13+1
  sta.z $fd
  lda #<ds
  sta.z $fe
  lda #>ds
  sta.z $ff
  ldy #0
  ldx #0
!n:
  lda ($fc),y
  sta ($fe),y
  iny
  cpy #$ff
  bne !+
  inc.z $fd
  inc.z $ff
  inx
!:
  cpy #<SIZEOF_STRUCT_DEVICESLOT
  bne !n-
  cpx #>SIZEOF_STRUCT_DEVICESLOT
  bne !n-
  // [11] main::$0 = OUT + main::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<OUT
  sta.z main__0
  lda.z i+1
  adc #>OUT
  sta.z main__0+1
  // [12] *main::$0 = *((char *)&main::ds+OFFSET_STRUCT_DEVICESLOT_MODE) -- _deref_pbuz1=_deref_pbuc1 
  lda ds+OFFSET_STRUCT_DEVICESLOT_MODE
  ldy #0
  sta (main__0),y
  // [13] main::i#1 = ++ main::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [14] if(main::i#1!=2) goto main::@1 -- vwuz1_neq_vbuc1_then_la1 
  lda.z i+1
  bne __b1
  lda.z i
  cmp #2
  bne __b1
  // main::@return
  // [15] return 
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
  .fill $fd, 0
.segment Data
  __1: .byte 'B', 'W'
  .text "f2"
  .byte 0
  .fill $fd, 0

