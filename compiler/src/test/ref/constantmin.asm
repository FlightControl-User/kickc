  // Commodore 64 PRG executable file
.file [name="constantmin.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label STAR = $51
  .label RED = 2
  .label SCREEN = $400
  .label VIC = $d000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = STAR -- _deref_pbuc1=vbuc2 
  lda #STAR
  sta SCREEN
  // [1] *(VIC+$10*2+1) = RED -- _deref_pbuc1=vbuc2 
  lda #RED
  sta VIC+$10*2+1
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::i#2 = $28 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #$28
  // [2] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [2] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [3] SCREEN[main::i#2] = STAR+1 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #STAR+1
  sta SCREEN,x
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=$50) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$50
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

