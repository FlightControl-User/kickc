  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test array index pointer rewriting
// 16bit array with 16bit index
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__1 = 2
  .label main__2 = 2
  .label i = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // main::@1
__b1:
  // [2] if(main::i#2<$19) goto main::@2 -- vwuz1_lt_vbuc1_then_la1 
  lda.z i+1
  bne !+
  lda.z i
  cmp #$19
  bcc __b2
!:
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$1 = main::i#2 << 1 -- vwuz1=vwuz2_rol_1 
  lda.z i
  asl
  sta.z main__1
  lda.z i+1
  rol
  sta.z main__1+1
  // [5] main::$2 = entities + main::$1 -- pwuz1=pwuc1_plus_vwuz1 
  lda.z main__2
  clc
  adc #<entities
  sta.z main__2
  lda.z main__2+1
  adc #>entities
  sta.z main__2+1
  // [6] *main::$2 = 7 -- _deref_pwuz1=vbuc1 
  lda #7
  ldy #0
  sta (main__2),y
  tya
  iny
  sta (main__2),y
  // [7] main::i#1 = ++ main::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  entities: .fill 2*$19, 0

