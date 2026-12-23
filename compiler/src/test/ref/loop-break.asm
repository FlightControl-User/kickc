  // Commodore 64 PRG executable file
.file [name="loop-break.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests break statement in a simple loop
  // Global constants and variables

    // constants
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
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] if(SCREEN[main::i#2]=='a') goto main::@return -- pbuc1_derefidx_vbuxx_eq_vbuc2_then_la1 
  lda SCREEN,x
  cmp #'a'
  beq __breturn
  // main::@2
  // [3] SCREEN[main::i#2] = 'a' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'a'
  sta SCREEN,x
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=$28*6+1) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28*6+1
  bne __b1
  // main::@return
__breturn:
  // [6] return 
  rts
}

    // File Data Internal or Ignore

