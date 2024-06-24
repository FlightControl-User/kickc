  // Commodore 64 PRG executable file
.file [name="varmodel-ma_mem-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test two different memory models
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

    // [1] call model_ma_mem
  jsr model_ma_mem
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call model_ssa_zp
  // [12] phi from main::@1 to model_ssa_zp [phi:main::@1->model_ssa_zp]
  jsr model_ssa_zp
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // model_ma_mem
// void model_ma_mem()
model_ma_mem: {

    // constants

    // variables

    // [5] model_ma_mem::screen = (char *) 1024 -- pbum1=pbuc1 
  // A local pointer
  lda #<$400
  sta screen
  lda #>$400
  sta screen+1
  // [6] model_ma_mem::i = 0 -- vbum1=vbuc1 
  lda #0
  sta i
// A local counter
  // model_ma_mem::@1
__b1:
  // [7] *model_ma_mem::screen = 'a' -- _deref_pbum1=vbuc1 
  lda #'a'
  ldy screen
  sty.z $fe
  ldy screen+1
  sty.z $ff
  ldy #0
  sta ($fe),y
  // [8] model_ma_mem::screen = ++ model_ma_mem::screen -- pbum1=_inc_pbum1 
  inc screen
  bne !+
  inc screen+1
!:
  // [9] model_ma_mem::i = ++ model_ma_mem::i -- vbum1=_inc_vbum1 
  inc i
  // [10] if(model_ma_mem::i!=6) goto model_ma_mem::@1 -- vbum1_neq_vbuc1_then_la1 
  lda #6
  cmp i
  bne __b1
  // model_ma_mem::@return
  // [11] return 
  rts
.segment Data
  screen: .word 0
.segment Data
  i: .byte 0
}

    // code segment
.segment Code
  // model_ssa_zp
// void model_ssa_zp()
model_ssa_zp: {

    // constants

    // variables

  .label screen = 2
    // [13] phi from model_ssa_zp to model_ssa_zp::@1 [phi:model_ssa_zp->model_ssa_zp::@1]
  // [13] phi model_ssa_zp::i#2 = 0 [phi:model_ssa_zp->model_ssa_zp::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [13] phi model_ssa_zp::screen#2 = (char *) 1064 [phi:model_ssa_zp->model_ssa_zp::@1#1] -- pbuz1=pbuc1 
  lda #<$428
  sta.z screen
  lda #>$428
  sta.z screen+1
// A local counter
  // [13] phi from model_ssa_zp::@1 to model_ssa_zp::@1 [phi:model_ssa_zp::@1->model_ssa_zp::@1]
  // [13] phi model_ssa_zp::i#2 = model_ssa_zp::i#1 [phi:model_ssa_zp::@1->model_ssa_zp::@1#0] -- register_copy 
  // [13] phi model_ssa_zp::screen#2 = model_ssa_zp::screen#1 [phi:model_ssa_zp::@1->model_ssa_zp::@1#1] -- register_copy 
  // model_ssa_zp::@1
__b1:
  // [14] *model_ssa_zp::screen#2 = 'b' -- _deref_pbuz1=vbuc1 
  lda #'b'
  ldy #0
  sta (screen),y
  // [15] model_ssa_zp::screen#1 = ++ model_ssa_zp::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [16] model_ssa_zp::i#1 = ++ model_ssa_zp::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [17] if(model_ssa_zp::i#1!=6) goto model_ssa_zp::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #6
  bne __b1
  // model_ssa_zp::@return
  // [18] return 
  rts
}

    // File Data Internal or Ignore

