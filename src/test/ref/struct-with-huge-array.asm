  // Commodore 64 PRG executable file
.file [name="struct-with-huge-array.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_BUG = $11a
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__2 = 2
  .label main__3 = 4
  .label i = 6
    // [0] *(&main::b) = memset(bug, SIZEOF_STRUCT_BUG) -- _deref_pssc1=_memset_vwuc2 
  lda #<b
  sta.z $fe
  lda #>b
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
  cpy #<SIZEOF_STRUCT_BUG
  bne !n-
  cpx #>SIZEOF_STRUCT_BUG
  bne !n-
  // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // main::@1
__b1:
  // [2] if(main::i#2<SIZEOF_STRUCT_BUG) goto main::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>SIZEOF_STRUCT_BUG
  bcc __b2
  bne !+
  lda.z i
  cmp #<SIZEOF_STRUCT_BUG
  bcc __b2
!:
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$2 = (char *)&main::b + main::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<b
  sta.z main__2
  lda.z i+1
  adc #>b
  sta.z main__2+1
  // [5] main::$3 = SCREEN + main::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<SCREEN
  sta.z main__3
  lda.z i+1
  adc #>SCREEN
  sta.z main__3+1
  // [6] *main::$3 = *main::$2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (main__2),y
  sta (main__3),y
  // [7] main::i#1 = ++ main::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
.segment Data
  b: .fill SIZEOF_STRUCT_BUG, 0
}

    // File Data Internal or Ignore

