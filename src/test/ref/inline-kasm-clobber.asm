  // Commodore 64 PRG executable file
.file [name="inline-kasm-clobber.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that inline kickasm supports the clobbering directive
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

  .label k = 2
  .label l = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::k#6 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z k
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::k#6 = main::k#1 [phi:main::@5->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::l#4 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z l
  // [2] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [2] phi main::l#4 = main::l#1 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [3] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [3] phi main::m#2 = 0 [phi:main::@2->main::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // [3] phi from main::@3 to main::@3 [phi:main::@3->main::@3]
  // [3] phi main::m#2 = main::m#1 [phi:main::@3->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // kickasm( uses SCREEN) {{ lda #0                     ldx #0                     sta SCREEN,x                  }}
  lda #0
                    ldx #0
                    sta SCREEN,x
                
  // [5] main::m#1 = ++ main::m#2 -- vbuyy=_inc_vbuyy 
  iny
  // [6] if(main::m#1!=$b) goto main::@3 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$b
  bne __b3
  // main::@4
  // [7] main::l#1 = ++ main::l#4 -- vbuz1=_inc_vbuz1 
  inc.z l
  // [8] if(main::l#1!=$b) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z l
  bne __b2
  // main::@5
  // [9] main::k#1 = ++ main::k#6 -- vbuz1=_inc_vbuz1 
  inc.z k
  // [10] if(main::k#1!=$b) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  cmp.z k
  bne __b1
  // main::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore

