  // Commodore 64 PRG executable file
.file [name="subexpr-optimize-2.prg", type="prg", segments="Program"]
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

  .label screen = 2
  .label i = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::screen#3 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::screen#3 = main::screen#2 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = main::i#2 + 1 -- vbuaa=vbuz1_plus_1 
  lda.z i
  clc
  adc #1
  // [3] main::$1 = main::$0 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // [4] *main::screen#3 = main::$1 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [5] main::screen#1 = ++ main::screen#3 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [6] main::$2 = main::i#2 + 1 -- vbuaa=vbuz1_plus_1 
  lda.z i
  clc
  adc #1
  // [7] main::$3 = main::$2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // [8] *main::screen#1 = main::$3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [9] main::screen#2 = ++ main::screen#1 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [10] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [11] if(main::i#1!=3) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #3
  cmp.z i
  bne __b1
  // main::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore

