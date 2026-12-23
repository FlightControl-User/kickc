  // Commodore 64 PRG executable file
.file [name="const-bool-return-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A function that returns a constant boolean crashes the compiler because it produces illegal ASM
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

  .label ox = 2
  .label oy = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::ox#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z ox
  // main::@1
__b1:
  // [2] if(main::ox#2<5) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z ox
  cmp #5
  bcc __b4
  // main::@return
  // [3] return 
  rts
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
__b4:
  // [4] phi main::oy#2 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z oy
  // main::@2
__b2:
  // [5] if(main::oy#2<5) goto main::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z oy
  cmp #5
  bcc __b3
  // main::@4
  // [6] main::ox#1 = ++ main::ox#2 -- vbuz1=_inc_vbuz1 
  inc.z ox
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::ox#2 = main::ox#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b1
  // main::@3
__b3:
  // [7] OBJ_is_solid::oy#0 = main::oy#2 -- vbuaa=vbuz1 
  lda.z oy
  // [8] call OBJ_is_solid
  jsr OBJ_is_solid
  // [9] OBJ_is_solid::return#0 = OBJ_is_solid::return#3
  // main::@7
  // [10] main::$2 = OBJ_is_solid::return#0
  // [11] if(main::$2) goto main::@6 -- vboaa_then_la1 
  cmp #0
  bne __b6
  jmp __b5
  // main::@6
__b6:
  // [12] SCREEN[main::ox#2] = main::oy#2 -- pbuc1_derefidx_vbuz1=vbuz2 
  lda.z oy
  ldy.z ox
  sta SCREEN,y
  // main::@5
__b5:
  // [13] main::oy#1 = ++ main::oy#2 -- vbuz1=_inc_vbuz1 
  inc.z oy
  // [4] phi from main::@5 to main::@2 [phi:main::@5->main::@2]
  // [4] phi main::oy#2 = main::oy#1 [phi:main::@5->main::@2#0] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // OBJ_is_solid
// __register(A) bool OBJ_is_solid(char ox, __register(A) char oy)
OBJ_is_solid: {

    // constants

    // variables

    // [14] if(OBJ_is_solid::oy#0!=OBJ_is_solid::oy#0) goto OBJ_is_solid::@1 -- vbuaa_neq_vbuaa_then_la1 
  tax
  tay
  stx.z $ff
  cpy.z $ff
  bne __b1
  // [17] phi from OBJ_is_solid to OBJ_is_solid::@return [phi:OBJ_is_solid->OBJ_is_solid::@return]
  // [17] phi OBJ_is_solid::return#3 = true [phi:OBJ_is_solid->OBJ_is_solid::@return#0] -- vboaa=vboc1 
  lda #1
  rts
  // [15] phi from OBJ_is_solid to OBJ_is_solid::@1 [phi:OBJ_is_solid->OBJ_is_solid::@1]
  // OBJ_is_solid::@1
__b1:
  // [16] call tile_flag_at
  // [19] phi from OBJ_is_solid::@1 to tile_flag_at [phi:OBJ_is_solid::@1->tile_flag_at]
  jsr tile_flag_at
  // [17] phi from OBJ_is_solid::@1 to OBJ_is_solid::@return [phi:OBJ_is_solid::@1->OBJ_is_solid::@return]
  // [17] phi OBJ_is_solid::return#3 = tile_flag_at::return#1 [phi:OBJ_is_solid::@1->OBJ_is_solid::@return#0] -- vboaa=vboc1 
  lda #tile_flag_at.return
  // OBJ_is_solid::@return
  // [18] return 
  rts
}

    // code segment
.segment Code
  // tile_flag_at
// bool tile_flag_at()
tile_flag_at: {

    // constants
  .label return = 0

    // variables

    // tile_flag_at::@return
  // [20] return 
  rts
}

    // File Data Internal or Ignore

