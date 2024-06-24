  // Commodore 64 PRG executable file
.file [name="cstyle-decl-var-multiple.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test legal definition of multiple local variables with the same name
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// And a little code using them
// void main()
main: {

    // constants

    // variables

  .label c1 = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::c1#4 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c1
  // [1] phi idx#9 = 0 [phi:main->main::@1#1] -- vbuyy=vbuc1 
  tay
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::c1#4 = main::c1#1 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi idx#9 = idx#0 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::c2#2 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [2] phi idx#5 = idx#9 [phi:main::@1->main::@2#1] -- register_copy 
  // [2] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [2] phi main::c2#2 = main::c2#1 [phi:main::@2->main::@2#0] -- register_copy 
  // [2] phi idx#5 = idx#0 [phi:main::@2->main::@2#1] -- register_copy 
  // main::@2
__b2:
  // [3] SCREEN[idx#5] = '*' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #'*'
  sta SCREEN,y
  // [4] idx#0 = ++ idx#5 -- vbuyy=_inc_vbuyy 
  iny
  // [5] main::c2#1 = ++ main::c2#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] if(main::c2#1!=$b) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b2
  // main::@3
  // [7] main::c1#1 = ++ main::c1#4 -- vbuz1=_inc_vbuz1 
  inc.z c1
  // [8] if(main::c1#1!=$b) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z c1
  bne __b1
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore

