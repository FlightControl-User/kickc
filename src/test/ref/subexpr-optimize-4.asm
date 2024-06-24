  // Commodore 64 PRG executable file
.file [name="subexpr-optimize-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests optimization of identical sub-expressions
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

  .label main__6 = 2
  .label screen = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::screen#3 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@7 to main::@1 [phi:main::@7->main::@1]
  // [1] phi main::screen#3 = main::screen#2 [phi:main::@7->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@7->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::$6 = main::i#2 & 1 -- vbuz1=vbuxx_band_vbuc1 
  lda #1
  sax.z main__6
  // [3] if(0!=main::$6) goto main::@2 -- 0_neq_vbuz1_then_la1 
  lda.z main__6
  bne __b2
  // main::@3
  // [4] main::$2 = main::i#2 << 2 -- vbuaa=vbuxx_rol_2 
  txa
  asl
  asl
  // [5] phi from main::@2 main::@3 to main::@4 [phi:main::@2/main::@3->main::@4]
  // [5] phi main::$5 = main::$4 [phi:main::@2/main::@3->main::@4#0] -- register_copy 
  // main::@4
__b4:
  // [6] *main::screen#3 = main::$5 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [7] main::screen#1 = ++ main::screen#3 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [8] if(0!=main::$6) goto main::@5 -- 0_neq_vbuz1_then_la1 
  lda.z main__6
  bne __b5
  // main::@6
  // [9] main::$8 = main::i#2 << 2 -- vbuaa=vbuxx_rol_2 
  txa
  asl
  asl
  // [10] phi from main::@5 main::@6 to main::@7 [phi:main::@5/main::@6->main::@7]
  // [10] phi main::$11 = main::$10 [phi:main::@5/main::@6->main::@7#0] -- register_copy 
  // main::@7
__b7:
  // [11] *main::screen#1 = main::$11 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [12] main::screen#2 = ++ main::screen#1 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [13] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [14] if(main::i#1!=3) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #3
  bne __b1
  // main::@return
  // [15] return 
  rts
  // main::@5
__b5:
  // [16] main::$10 = main::i#2 + 3 -- vbuaa=vbuxx_plus_vbuc1 
  txa
  clc
  adc #3
  jmp __b7
  // main::@2
__b2:
  // [17] main::$4 = main::i#2 + 3 -- vbuaa=vbuxx_plus_vbuc1 
  txa
  clc
  adc #3
  jmp __b4
}

    // File Data Internal or Ignore

