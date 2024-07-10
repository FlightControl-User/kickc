  // Commodore 64 PRG executable file
.file [name="roll-variable.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Rolling constants by a variable amount
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

  .label b = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::b#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z b
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::b#2 = main::b#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = $55 << main::b#2 -- vbuaa=vbuc1_rol_vbuz1 
  lda #$55
  ldy.z b
  cpy #0
  beq !e+
!:
  asl
  dey
  bne !-
!e:
  // [3] main::screen[main::b#2] = main::$0 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z b
  sta screen,y
  // [4] main::b#1 = ++ main::b#2 -- vbuz1=_inc_vbuz1 
  inc.z b
  // [5] if(main::b#1!=8) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #8
  cmp.z b
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

