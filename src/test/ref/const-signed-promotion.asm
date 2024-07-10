  // Commodore 64 PRG executable file
.file [name="const-signed-promotion.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test fragment promotion of a constant (400) to signed word even if it also matches an unsigned word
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$1 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [3] world[main::$1] = $190 -- pwsc1_derefidx_vbuaa=vwsc2 
  tay
  lda #<$190
  sta world,y
  lda #>$190
  sta world+1,y
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=3) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #3
  bne __b1
  // main::@2
  // [6] *main::screen = *world -- _deref_pwsc1=_deref_pwsc2 
  lda world
  sta screen
  lda world+1
  sta screen+1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  world: .fill 2*3, 0

