  // Commodore 64 PRG executable file
.file [name="double-indexing-arrays.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that constant offset indexing into arrays is handled correctly
  // Global constants and variables

    // constants
  .label SCREEN = $400
  .label COLS = $d800

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::x#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::x#2 = main::x#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] SCREEN[main::x#2] = MAPDATA[main::x#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda MAPDATA,x
  sta SCREEN,x
  // [3] COLS[main::x#2] = COLORMAP1[MAPDATA[main::x#2]] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_(pbuc3_derefidx_vbuxx) 
  ldy MAPDATA,x
  lda COLORMAP1,y
  sta COLS,x
  // [4] (SCREEN+$c8)[main::x#2] = (MAPDATA+$c8)[main::x#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda MAPDATA+$c8,x
  sta SCREEN+$c8,x
  // [5] (COLS+$c8)[main::x#2] = COLORMAP1[(MAPDATA+$c8)[main::x#2]] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_(pbuc3_derefidx_vbuxx) 
  ldy MAPDATA+$c8,x
  lda COLORMAP1,y
  sta COLS+$c8,x
  // [6] (SCREEN+$190)[main::x#2] = (MAPDATA+$190)[main::x#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda MAPDATA+$190,x
  sta SCREEN+$190,x
  // [7] (COLS+$190)[main::x#2] = COLORMAP1[(MAPDATA+$190)[main::x#2]] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_(pbuc3_derefidx_vbuxx) 
  ldy MAPDATA+$190,x
  lda COLORMAP1,y
  sta COLS+$190,x
  // [8] (SCREEN+$258)[main::x#2] = (MAPDATA+$258)[main::x#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda MAPDATA+$258,x
  sta SCREEN+$258,x
  // [9] (COLS+$258)[main::x#2] = COLORMAP2[(MAPDATA+$258)[main::x#2]] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_(pbuc3_derefidx_vbuxx) 
  ldy MAPDATA+$258,x
  lda COLORMAP2,y
  sta COLS+$258,x
  // [10] (SCREEN+$320)[main::x#2] = (MAPDATA+$320)[main::x#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda MAPDATA+$320,x
  sta SCREEN+$320,x
  // [11] (COLS+$320)[main::x#2] = COLORMAP2[(MAPDATA+$320)[main::x#2]] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_(pbuc3_derefidx_vbuxx) 
  ldy MAPDATA+$320,x
  lda COLORMAP2,y
  sta COLS+$320,x
  // [12] main::x#1 = ++ main::x#2 -- vbuxx=_inc_vbuxx 
  inx
  // [13] if(main::x#1!=$c9) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$c9
  bne __b1
  // main::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  MAPDATA: .fill $3e8, 0
.segment Data
  COLORMAP1: .fill $100, 0
.segment Data
  COLORMAP2: .fill $100, 0

