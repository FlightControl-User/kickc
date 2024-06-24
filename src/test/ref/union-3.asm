  // Commodore 64 PRG executable file
.file [name="union-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal union with C-Standard behavior - array of union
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

  .label main__1 = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::i#2<$a) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b2
  // [3] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [3] phi main::i1#2 = 0 [phi:main::@1->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [4] if(main::i1#2<$a) goto main::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b4
  // main::@return
  // [5] return 
  rts
  // main::@4
__b4:
  // [6] main::$4 = main::i1#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [7] SCREEN[main::i1#2] = ((char *)datas)[main::$4] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuaa 
  tay
  lda datas,y
  sta SCREEN,x
  // [8] main::i1#1 = ++ main::i1#2 -- vbuxx=_inc_vbuxx 
  inx
  // [3] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [3] phi main::i1#2 = main::i1#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
  // main::@2
__b2:
  // [9] main::$1 = $1230 + main::i#2 -- vwuz1=vwuc1_plus_vbuxx 
  txa
  clc
  adc #<$1230
  sta.z main__1
  lda #>$1230
  adc #0
  sta.z main__1+1
  // [10] main::$3 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [11] ((unsigned int *)datas)[main::$3] = main::$1 -- pwuc1_derefidx_vbuaa=vwuz1 
  tay
  lda.z main__1
  sta datas,y
  lda.z main__1+1
  sta datas+1,y
  // [12] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  datas: .fill 2*$a, 0

