  // Commodore 64 PRG executable file
.file [name="struct-ptr-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - array of struct - far pointer math indexing
  // Global constants and variables

    // constants
  .label OFFS_Y = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label point_i = 2
  .label point_i1 = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$9 = main::i#2 << 1 -- vbuyy=vbuxx_rol_1 
  txa
  asl
  tay
  // [3] main::point_i#0 = points + main::$9 -- pssz1=pssc1_plus_vbuyy 
  tya
  clc
  adc #<points
  sta.z point_i
  lda #>points
  adc #0
  sta.z point_i+1
  // [4] ((char *)points)[main::$9] = main::i#2 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta points,y
  // [5] main::$3 = main::i#2 + 4 -- vbuaa=vbuxx_plus_vbuc1 
  txa
  clc
  adc #4
  // [6] ((char *)main::point_i#0)[OFFS_Y] = main::$3 -- pbuz1_derefidx_vbuc1=vbuaa 
  // points[i].x = i;
  ldy #OFFS_Y
  sta (point_i),y
  // [7] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [8] if(main::i#1!=4) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #4
  bne __b1
  // [9] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [9] phi main::i1#2 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [9] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [9] phi main::i1#2 = main::i1#1 [phi:main::@2->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [10] main::$10 = main::i1#2 << 1 -- vbuyy=vbuxx_rol_1 
  txa
  asl
  tay
  // [11] main::point_i1#0 = points + main::$10 -- pssz1=pssc1_plus_vbuyy 
  tya
  clc
  adc #<points
  sta.z point_i1
  lda #>points
  adc #0
  sta.z point_i1+1
  // [12] main::SCREEN[main::i1#2] = ((char *)points)[main::$10] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  lda points,y
  sta SCREEN,x
  // [13] (main::SCREEN+$28)[main::i1#2] = ((char *)main::point_i1#0)[OFFS_Y] -- pbuc1_derefidx_vbuxx=pbuz1_derefidx_vbuc2 
  // SCREEN[i] = points[i].x;
  ldy #OFFS_Y
  lda (point_i1),y
  sta SCREEN+$28,x
  // [14] main::i1#1 = ++ main::i1#2 -- vbuxx=_inc_vbuxx 
  inx
  // [15] if(main::i1#1!=4) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #4
  bne __b2
  // main::@return
  // [16] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .fill 2*4, 0

