  .file                               [name="call-banked-phi-memvars.prg", type="prg", segments="Program"]
.segmentdef Program                 [segments="Basic, Code, Data"]
.segmentdef Basic                   [start=$0801]
.segmentdef Code                    [start=$80d]
.segmentdef Data                    [startAfter="Code"]
.segmentdef RAM_Bank1               [start=$A000, min=$A000, max=$BFFF, align=$100]
.segmentdef RAM_Bank2               [start=$A000, min=$A000, max=$BFFF, align=$100]
.segmentdef ROM_Bank1               [start=$C000, min=$C000, max=$FFFF, align=$100]
.segment Basic
:BasicUpstart(main)
.segment Code
.segment Data


    // File Comments
/**
 * Test banked calls with memory variables.
 * The parameters & return should end up in the shared/common bank.
 */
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // main::@1
__b1:
  // [2] if(main::i#2<5) goto main::@2 -- vbuyy_lt_vbuc1_then_la1 
  cpy #5
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] plus::b#0 = (int)main::i#2 -- vwsm1=_sword_vbuyy 
  tya
  sta plus.b
  lda #0
  sta plus.b+1
  // [5] call plus
  // [18] phi from main::@2 to plus [phi:main::@2->plus]
  // [18] phi plus::b#2 = plus::b#0 [phi:main::@2->plus#0] -- register_copy 
  // [18] phi plus::a#2 = $64 [phi:main::@2->plus#1] -- call_phi_close_cx16_ram 
  lda #<$64
  sta plus.a
  lda #>$64
  sta plus.a+1
  sta.z $ff
  lda.z 0
  pha
  lda #1
  sta.z 0
  lda.z $ff
  jsr plus
  sta.z $ff
  pla
  sta.z 0
  lda.z $ff
  // [6] plus::return#0 = plus::return#2
  // main::@3
  // [7] main::$1 = plus::return#0
  // [8] main::$4 = main::i#2 << 1 -- vbuxx=vbuyy_rol_1 
  tya
  asl
  tax
  // [9] SCREEN[main::$4] = main::$1 -- pwsc1_derefidx_vbuxx=vwsm1 
  lda main__1
  sta SCREEN,x
  lda main__1+1
  sta SCREEN+1,x
  // [10] main::$2 = $a + main::i#2 -- vbuxx=vbuc1_plus_vbuyy 
  tya
  tax
  axs #-[$a]
  // [11] plus::b#1 = (int)main::i#2 -- vwsm1=_sword_vbuyy 
  tya
  sta plus.b
  lda #0
  sta plus.b+1
  // [12] call plus
  // [18] phi from main::@3 to plus [phi:main::@3->plus]
  // [18] phi plus::b#2 = plus::b#1 [phi:main::@3->plus#0] -- register_copy 
  // [18] phi plus::a#2 = $c8 [phi:main::@3->plus#1] -- call_phi_close_cx16_ram 
  lda #<$c8
  sta plus.a
  lda #>$c8
  sta plus.a+1
  sta.z $ff
  lda.z 0
  pha
  lda #1
  sta.z 0
  lda.z $ff
  jsr plus
  sta.z $ff
  pla
  sta.z 0
  lda.z $ff
  // [13] plus::return#1 = plus::return#2
  // main::@4
  // [14] main::$3 = plus::return#1
  // [15] main::$5 = main::$2 << 1 -- vbuxx=vbuxx_rol_1 
  txa
  asl
  tax
  // [16] SCREEN[main::$5] = main::$3 -- pwsc1_derefidx_vbuxx=vwsm1 
  lda main__3
  sta SCREEN,x
  lda main__3+1
  sta SCREEN+1,x
  // [17] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b1
.segment Data
  .label main__1 = plus.b
.segment Data
  .label main__3 = plus.b
}

    // code segment
.segment RAM_Bank1
  // plus
// __mem() int plus(__mem() int a, __mem() int b)
// __bank(cx16_ram, 1) 
plus: {

    // constants

    // variables

    // [19] plus::r#1 = 2 + plus::a#2 -- vwsm1=vwsc1_plus_vwsm2 
  clc
  lda a
  adc #<2
  sta r
  lda a+1
  adc #>2
  sta r+1
  // [20] plus::r#2 = plus::r#1 + plus::b#2 -- vwsm1=vwsm1_plus_vwsm2 
  clc
  lda r
  adc b
  sta r
  lda r+1
  adc b+1
  sta r+1
  // [21] plus::r#3 = plus::r#2 + plus::a#2 -- vwsm1=vwsm1_plus_vwsm2 
  clc
  lda r
  adc a
  sta r
  lda r+1
  adc a+1
  sta r+1
  // [22] plus::return#2 = plus::r#3 + plus::b#2 -- vwsm1=vwsm2_plus_vwsm1 
  clc
  lda return
  adc r
  sta return
  lda return+1
  adc r+1
  sta return+1
  // plus::@return
  // [23] return 
  rts
.segment Data
  b: .word 0
.segment Data
  .label return = b
.segment RAM_Bank1
  r: .word 0
.segment Data
  a: .word 0
}

    // File Data Internal or Ignore

