  // Commodore 64 PRG executable file
.file [name="struct-pos-fill.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Example of structs that can be optimized by going planar
// https://cc65.github.io/mailarchive/2010-09/8593.html?fbclid=IwAR1IF_cTdyWcFeKU93VfL2Un1EuLjkGh7O7dQ4EVj4kpJzJAj01dbmEFQt8
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POS_Y = 1
  .label XSPACE = $14
  .label YSPACE = $14

    // variables

  .label idx = 2
  .label line = 3
  .label x = 4
  .label y = 5
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi y#1 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [1] phi idx#1 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  sta.z idx
  // [1] phi x#11 = 0 [phi:main->main::@1#2] -- vbuz1=vbuc1 
  sta.z x
  // [1] phi line#13 = 0 [phi:main->main::@1#3] -- vbuz1=vbuc1 
  sta.z line
  // main::@1
__b1:
  // [2] if(line#13<8) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z line
  cmp #8
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] x#0 = ++ x#11 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [5] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [5] phi x#12 = x#0 [phi:main::@2->main::@3#0] -- register_copy 
  // [5] phi idx#13 = idx#1 [phi:main::@2->main::@3#1] -- register_copy 
  // [5] phi row#14 = 0 [phi:main::@2->main::@3#2] -- vbuyy=vbuc1 
  ldy #0
  // main::@3
__b3:
  // [6] if(row#14<8) goto main::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #8
  bcc __b4
  // main::@5
  // [7] y#0 = y#1 + YSPACE -- vbuz1=vbuz1_plus_vbuc1 
  lax.z y
  axs #-[YSPACE]
  stx.z y
  // [8] line#1 = ++ line#13 -- vbuz1=_inc_vbuz1 
  inc.z line
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi y#1 = y#0 [phi:main::@5->main::@1#0] -- register_copy 
  // [1] phi idx#1 = idx#13 [phi:main::@5->main::@1#1] -- register_copy 
  // [1] phi x#11 = x#12 [phi:main::@5->main::@1#2] -- register_copy 
  // [1] phi line#13 = line#1 [phi:main::@5->main::@1#3] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [9] main::$3 = idx#13 << 1 -- vbuxx=vbuz1_rol_1 
  lda.z idx
  asl
  tax
  // [10] ((char *)p+OFFSET_STRUCT_POS_Y)[main::$3] = y#1 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z y
  sta p+OFFSET_STRUCT_POS_Y,x
  // [11] ((char *)p)[main::$3] = x#12 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z x
  sta p,x
  // [12] idx#0 = ++ idx#13 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [13] x#1 = x#12 + XSPACE -- vbuz1=vbuz1_plus_vbuc1 
  lax.z x
  axs #-[XSPACE]
  stx.z x
  // [14] row#1 = ++ row#14 -- vbuyy=_inc_vbuyy 
  iny
  // [5] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [5] phi x#12 = x#1 [phi:main::@4->main::@3#0] -- register_copy 
  // [5] phi idx#13 = idx#0 [phi:main::@4->main::@3#1] -- register_copy 
  // [5] phi row#14 = row#1 [phi:main::@4->main::@3#2] -- register_copy 
  jmp __b3
}

    // File Data Internal or Ignore
.segment Data
  p: .fill 2*$40, 0

