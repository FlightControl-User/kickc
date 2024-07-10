  // Commodore 64 PRG executable file
.file [name="tetris-npe.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// NullPointerException using current_movedown_rate in the main loop
  // Global constants and variables

    // constants
  .label RATE = $32
  .label RASTER = $d012
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi ypos#1 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi counter#11 = RATE [phi:main->main::@1#1] -- vbuyy=vbuc1 
  ldy #RATE
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi ypos#1 = ypos#1 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi counter#11 = counter#0 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
  // main::@2
__b2:
  // [2] if(*RASTER!=$ff) goto main::@2 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp RASTER
  bne __b2
  // main::@3
  // [3] counter#0 = -- counter#11 -- vbuyy=_dec_vbuyy 
  dey
  // [4] if(counter#0!=0) goto main::@1 -- vbuyy_neq_0_then_la1 
  cpy #0
  bne __b2
  // main::@4
  // [5] ypos#0 = ++ ypos#1 -- vbuxx=_inc_vbuxx 
  inx
  // [6] *SCREEN = ypos#0 -- _deref_pbuc1=vbuxx 
  stx SCREEN
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi ypos#1 = ypos#0 [phi:main::@4->main::@1#0] -- register_copy 
  // [1] phi counter#11 = RATE [phi:main::@4->main::@1#1] -- vbuyy=vbuc1 
  ldy #RATE
  jmp __b2
}

    // File Data Internal or Ignore

