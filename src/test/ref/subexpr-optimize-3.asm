  // Commodore 64 PRG executable file
.file [name="subexpr-optimize-3.prg", type="prg", segments="Program"]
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

  .label main__4 = 2
  .label screen = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::screen#3 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::screen#3 = main::screen#2 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::$3 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [3] main::$4 = main::$3 + main::i#2 -- vbuz1=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  sta.z main__4
  // [4] main::$2 = main::$4 + 3 -- vbuaa=vbuz1_plus_vbuc1 
  lda #3
  clc
  adc.z main__4
  // [5] *main::screen#3 = main::$2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [6] main::screen#1 = ++ main::screen#3 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [7] main::$5 = main::$4 + 3 -- vbuaa=vbuz1_plus_vbuc1 
  lda #3
  clc
  adc.z main__4
  // [8] *main::screen#1 = main::$5 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [9] main::screen#2 = ++ main::screen#1 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [10] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [11] if(main::i#1!=3) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #3
  bne __b1
  // main::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore

