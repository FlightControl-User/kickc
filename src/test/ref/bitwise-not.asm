  // Commodore 64 PRG executable file
.file [name="bitwise-not.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = ~1 -- _deref_pbuc1=vbuc2 
  lda #1^$ff
  sta SCREEN
  // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::c#2 = 1 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::c#2 = main::c#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = ~ main::c#2 -- vbuaa=_bnot_vbuxx 
  txa
  eor #$ff
  // [3] main::SCREEN[main::c#2] = main::$0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [4] main::c#1 = ++ main::c#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::c#1!=$1b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$1b
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

