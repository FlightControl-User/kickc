  // Commodore 64 PRG executable file
.file [name="initializer-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates initializing an object using = { ... } syntax
// Array of words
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

  .label i = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::idx#3 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  txa
  sta.z i
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::idx#3 = main::idx#2 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::$4 = main::i#2 << 1 -- vbuyy=vbuz1_rol_1 
  lda.z i
  asl
  tay
  // [3] main::$0 = byte0  words[main::$4] -- vbuaa=_byte0_pwuc1_derefidx_vbuyy 
  lda words,y
  // [4] main::SCREEN[main::idx#3] = main::$0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [5] main::idx#1 = ++ main::idx#3 -- vbuxx=_inc_vbuxx 
  inx
  // [6] main::$1 = byte1  words[main::$4] -- vbuaa=_byte1_pwuc1_derefidx_vbuyy 
  lda words+1,y
  // [7] main::SCREEN[main::idx#1] = main::$1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [8] main::idx#2 = ++ main::idx#1 -- vbuxx=_inc_vbuxx 
  inx
  // [9] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [10] if(main::i#1!=3) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #3
  cmp.z i
  bne __b1
  // main::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  words: .word 1, 2, 3

