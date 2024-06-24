  // Commodore 64 PRG executable file
.file [name="zeropage-overflow.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that variables overflow to main memory when zeropage is exhausted
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// And then allocate a bunch of variables
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label a = $f7
  .label h = $f9
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::h#2 = 0 [phi:main->main::@1#0] -- vwsz1=vwsc1 
  lda #<0
  sta.z h
  sta.z h+1
  // [1] phi main::g#2 = 0 [phi:main->main::@1#1] -- vwsm1=vwsc1 
  sta g
  sta g+1
  // [1] phi main::f#2 = 0 [phi:main->main::@1#2] -- vwsm1=vwsc1 
  sta f
  sta f+1
  // [1] phi main::e#2 = 0 [phi:main->main::@1#3] -- vwsm1=vwsc1 
  sta e
  sta e+1
  // [1] phi main::d#2 = 0 [phi:main->main::@1#4] -- vwsm1=vwsc1 
  sta d
  sta d+1
  // [1] phi main::c#2 = 0 [phi:main->main::@1#5] -- vwsm1=vwsc1 
  sta c
  sta c+1
  // [1] phi main::b#2 = 0 [phi:main->main::@1#6] -- vwsm1=vwsc1 
  sta b
  sta b+1
  // [1] phi main::a#4 = 0 [phi:main->main::@1#7] -- vwsz1=vwsc1 
  sta.z a
  sta.z a+1
  // [1] phi main::i#2 = 0 [phi:main->main::@1#8] -- vbuyy=vbuc1 
  tay
  // main::@1
__b1:
  // [2] if(main::i#2<$a) goto main::@2 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$a
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$2 = main::i#2 << 1 -- vbuxx=vbuyy_rol_1 
  tya
  asl
  tax
  // [5] main::SCREEN[main::$2] = main::a#4 -- pwsc1_derefidx_vbuxx=vwsz1 
  lda.z a
  sta SCREEN,x
  lda.z a+1
  sta SCREEN+1,x
  // [6] main::a#1 = ++ main::a#4 -- vwsz1=_inc_vwsz1 
  inc.z a
  bne !+
  inc.z a+1
!:
  // [7] main::SCREEN[main::$2] = main::b#2 -- pwsc1_derefidx_vbuxx=vwsm1 
  lda b
  sta SCREEN,x
  lda b+1
  sta SCREEN+1,x
  // [8] main::b#1 = ++ main::b#2 -- vwsm1=_inc_vwsm1 
  inc b
  bne !+
  inc b+1
!:
  // [9] main::SCREEN[main::$2] = main::c#2 -- pwsc1_derefidx_vbuxx=vwsm1 
  lda c
  sta SCREEN,x
  lda c+1
  sta SCREEN+1,x
  // [10] main::c#1 = ++ main::c#2 -- vwsm1=_inc_vwsm1 
  inc c
  bne !+
  inc c+1
!:
  // [11] main::SCREEN[main::$2] = main::d#2 -- pwsc1_derefidx_vbuxx=vwsm1 
  lda d
  sta SCREEN,x
  lda d+1
  sta SCREEN+1,x
  // [12] main::d#1 = ++ main::d#2 -- vwsm1=_inc_vwsm1 
  inc d
  bne !+
  inc d+1
!:
  // [13] main::SCREEN[main::$2] = main::a#1 -- pwsc1_derefidx_vbuxx=vwsz1 
  lda.z a
  sta SCREEN,x
  lda.z a+1
  sta SCREEN+1,x
  // [14] main::a#2 = ++ main::a#1 -- vwsz1=_inc_vwsz1 
  inc.z a
  bne !+
  inc.z a+1
!:
  // [15] main::SCREEN[main::$2] = main::e#2 -- pwsc1_derefidx_vbuxx=vwsm1 
  lda e
  sta SCREEN,x
  lda e+1
  sta SCREEN+1,x
  // [16] main::e#1 = ++ main::e#2 -- vwsm1=_inc_vwsm1 
  inc e
  bne !+
  inc e+1
!:
  // [17] main::SCREEN[main::$2] = main::f#2 -- pwsc1_derefidx_vbuxx=vwsm1 
  lda f
  sta SCREEN,x
  lda f+1
  sta SCREEN+1,x
  // [18] main::f#1 = ++ main::f#2 -- vwsm1=_inc_vwsm1 
  inc f
  bne !+
  inc f+1
!:
  // [19] main::SCREEN[main::$2] = main::g#2 -- pwsc1_derefidx_vbuxx=vwsm1 
  lda g
  sta SCREEN,x
  lda g+1
  sta SCREEN+1,x
  // [20] main::g#1 = ++ main::g#2 -- vwsm1=_inc_vwsm1 
  inc g
  bne !+
  inc g+1
!:
  // [21] main::SCREEN[main::$2] = main::h#2 -- pwsc1_derefidx_vbuxx=vwsz1 
  lda.z h
  sta SCREEN,x
  lda.z h+1
  sta SCREEN+1,x
  // [22] main::h#1 = ++ main::h#2 -- vwsz1=_inc_vwsz1 
  inc.z h
  bne !+
  inc.z h+1
!:
  // [23] main::SCREEN[main::$2] = main::a#2 -- pwsc1_derefidx_vbuxx=vwsz1 
  lda.z a
  sta SCREEN,x
  lda.z a+1
  sta SCREEN+1,x
  // [24] main::a#3 = ++ main::a#2 -- vwsz1=_inc_vwsz1 
  inc.z a
  bne !+
  inc.z a+1
!:
  // [25] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::h#2 = main::h#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::g#2 = main::g#1 [phi:main::@2->main::@1#1] -- register_copy 
  // [1] phi main::f#2 = main::f#1 [phi:main::@2->main::@1#2] -- register_copy 
  // [1] phi main::e#2 = main::e#1 [phi:main::@2->main::@1#3] -- register_copy 
  // [1] phi main::d#2 = main::d#1 [phi:main::@2->main::@1#4] -- register_copy 
  // [1] phi main::c#2 = main::c#1 [phi:main::@2->main::@1#5] -- register_copy 
  // [1] phi main::b#2 = main::b#1 [phi:main::@2->main::@1#6] -- register_copy 
  // [1] phi main::a#4 = main::a#3 [phi:main::@2->main::@1#7] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#8] -- register_copy 
  jmp __b1
.segment Data
  b: .word 0
.segment Data
  c: .word 0
.segment Data
  d: .word 0
.segment Data
  e: .word 0
.segment Data
  f: .word 0
.segment Data
  g: .word 0
}

    // File Data Internal or Ignore

