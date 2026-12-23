  // Commodore 64 PRG executable file
.file [name="wfragment1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Adding a missing word-fragment for Travis Fisher
  // Global constants and variables

    // constants
  .label MAX_OBJECTS = $10

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] move_enemy::obj_slot#0 = main::i#2 -- vbuaa=vbuyy 
  tya
  // [3] call move_enemy
  jsr move_enemy
  // main::@2
  // [4] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [5] if(main::i#1!=6) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #6
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // move_enemy
// bool move_enemy(__register(A) char obj_slot)
move_enemy: {

    // constants

    // variables

    // [7] move_enemy::$0 = move_enemy::obj_slot#0 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // [8] OBJ_WORLD_X[move_enemy::$0] = OBJ_WORLD_X[move_enemy::$0] - 1 -- pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_minus_1 
  tax
  lda OBJ_WORLD_X,x
  bne !+
  dec OBJ_WORLD_X+1,x
!:
  dec OBJ_WORLD_X,x
  // move_enemy::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  OBJ_WORLD_X: .fill 2*MAX_OBJECTS, 0

