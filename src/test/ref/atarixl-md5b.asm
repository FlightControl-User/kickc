  // Commodore 64 PRG executable file
.file [name="atarixl-md5b.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// 8 bit converted md5 calculator
  // Global constants and variables

    // constants

    // variables

  .label line = 2
  .label idx = 4
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label s = $a
    // [7] phi from main to main::@1 [phi:main->main::@1]
  // [7] phi main::s#2 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z s
  lda #>$400
  sta.z s+1
  // main::@1
__b1:
  // [8] if(main::s#2<$800) goto main::@2 -- pbuz1_lt_vwuc1_then_la1 
  lda.z s+1
  cmp #>$800
  bcc __b2
  bne !+
  lda.z s
  cmp #<$800
  bcc __b2
!:
  // [9] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // main::@3
  // [10] call md5
  // [14] phi from main::@3 to md5 [phi:main::@3->md5]
  jsr md5
  // [11] phi from main::@3 main::@4 to main::@4 [phi:main::@3/main::@4->main::@4]
  // main::@4
__b4:
  jmp __b4
  // main::@2
__b2:
  // [12] *main::s#2 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (s),y
  // [13] main::s#1 = ++ main::s#2 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [7] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [7] phi main::s#2 = main::s#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // print
// void print(__register(X) char i, __zp(5) char a, __zp(4) char b, __zp(3) char c)
print: {

    // constants

    // variables

  .label a = 5
  .label b = 6
  .label c = 7
    // print::print321
  // [37] print::print321_$0 = print::print321_l#0 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [38] line[idx] = HEX[print::print321_$0] -- pbuz1_derefidx_vbuz2=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  ldy.z idx
  sta (line),y
  // [39] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [40] print::print321_$1 = print::print321_l#0 & $f -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #$f
  // [41] line[idx] = HEX[print::print321_$1] -- pbuz1_derefidx_vbuz2=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  ldy.z idx
  sta (line),y
  // [42] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [43] line[idx] = ' ' -- pbuz1_derefidx_vbuz2=vbuc1 
  lda #' '
  ldy.z idx
  sta (line),y
  // [44] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // print::print322
  // [45] print::print322_$0 = print::a#2 >> 4 -- vbuaa=vbuz1_ror_4 
  lda.z a
  lsr
  lsr
  lsr
  lsr
  // [46] line[idx] = HEX[print::print322_$0] -- pbuz1_derefidx_vbuz2=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  ldy.z idx
  sta (line),y
  // [47] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [48] print::print322_$1 = print::a#2 & $f -- vbuaa=vbuz1_band_vbuc1 
  lda #$f
  and.z a
  // [49] line[idx] = HEX[print::print322_$1] -- pbuz1_derefidx_vbuz2=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  ldy.z idx
  sta (line),y
  // [50] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [51] line[idx] = ' ' -- pbuz1_derefidx_vbuz2=vbuc1 
  lda #' '
  ldy.z idx
  sta (line),y
  // [52] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // print::print323
  // [53] print::print323_$0 = print::b#2 >> 4 -- vbuaa=vbuz1_ror_4 
  lda.z b
  lsr
  lsr
  lsr
  lsr
  // [54] line[idx] = HEX[print::print323_$0] -- pbuz1_derefidx_vbuz2=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  ldy.z idx
  sta (line),y
  // [55] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [56] print::print323_$1 = print::b#2 & $f -- vbuaa=vbuz1_band_vbuc1 
  lda #$f
  and.z b
  // [57] line[idx] = HEX[print::print323_$1] -- pbuz1_derefidx_vbuz2=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  ldy.z idx
  sta (line),y
  // [58] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [59] line[idx] = ' ' -- pbuz1_derefidx_vbuz2=vbuc1 
  lda #' '
  ldy.z idx
  sta (line),y
  // [60] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // print::print324
  // [61] print::print324_$0 = print::c#2 >> 4 -- vbuaa=vbuz1_ror_4 
  lda.z c
  lsr
  lsr
  lsr
  lsr
  // [62] line[idx] = HEX[print::print324_$0] -- pbuz1_derefidx_vbuz2=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  ldy.z idx
  sta (line),y
  // [63] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [64] print::print324_$1 = print::c#2 & $f -- vbuaa=vbuz1_band_vbuc1 
  lda #$f
  and.z c
  // [65] line[idx] = HEX[print::print324_$1] -- pbuz1_derefidx_vbuz2=pbuc1_derefidx_vbuaa 
  tay
  lda HEX,y
  ldy.z idx
  sta (line),y
  // [66] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [67] line[idx] = ' ' -- pbuz1_derefidx_vbuz2=vbuc1 
  lda #' '
  ldy.z idx
  sta (line),y
  // [68] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // print::println1
  // [69] line = line + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line
  sta.z line
  bcc !+
  inc.z line+1
!:
  // [70] idx = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // print::@return
  // [71] return 
  rts
}

    // code segment
.segment Code
  // md5
// void md5()
md5: {

    // constants
  .const c = $98

    // variables

  .label a = 8
  .label b = 6
  .label b_1 = 9
    // [15] phi from md5 to md5::@1 [phi:md5->md5::@1]
  // [15] phi md5::a#1 = md5::c#0 [phi:md5->md5::@1#0] -- vbuz1=vbuc1 
  lda #c
  sta.z a
  // [15] phi md5::b#2 = $ef [phi:md5->md5::@1#1] -- vbuz1=vbuc1 
  lda #$ef
  sta.z b_1
  // [15] phi md5::a#3 = $67 [phi:md5->md5::@1#2] -- vbuyy=vbuc1 
  ldy #$67
  // [15] phi md5::i#2 = 0 [phi:md5->md5::@1#3] -- vbuxx=vbuc1 
  ldx #0
  // md5::@1
__b1:
  // [16] if(md5::i#2<4) goto md5::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #4
  bcc __b2
  // md5::@return
  // [17] return 
  rts
  // md5::@2
__b2:
  // [18] print::i#0 = md5::i#2
  // [19] print::a#0 = md5::a#3 -- vbuz1=vbuyy 
  sty.z print.a
  // [20] print::b#0 = md5::b#2 -- vbuz1=vbuz2 
  lda.z b_1
  sta.z print.b
  // [21] print::c#0 = md5::a#1 -- vbuz1=vbuz2 
  lda.z a
  sta.z print.c
  // [22] call print
  // [36] phi from md5::@2 to print [phi:md5::@2->print]
  // [36] phi print::c#2 = print::c#0 [phi:md5::@2->print#0] -- register_copy 
  // [36] phi print::b#2 = print::b#0 [phi:md5::@2->print#1] -- register_copy 
  // [36] phi print::a#2 = print::a#0 [phi:md5::@2->print#2] -- register_copy 
  // [36] phi print::print321_l#0 = print::i#0 [phi:md5::@2->print#3] -- register_copy 
  jsr print
  // md5::@5
  // [23] md5::$2 = md5::i#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [24] if(0==md5::$2) goto md5::@3 -- 0_eq_vbuaa_then_la1 
  cmp #0
  // [25] phi from md5::@5 to md5::@4 [phi:md5::@5->md5::@4]
  // md5::@4
  // md5::@3
  // [26] md5::b#1 = md5::b#2 + 1 -- vbuz1=vbuz2_plus_1 
  ldy.z b_1
  iny
  sty.z b
  // [27] print::i#1 = md5::i#2
  // [28] print::a#1 = md5::a#1 -- vbuz1=vbuz2 
  lda.z a
  sta.z print.a
  // [29] print::b#1 = md5::b#1
  // [30] print::c#1 = md5::b#2 -- vbuz1=vbuz2 
  lda.z b_1
  sta.z print.c
  // [31] call print
  // [36] phi from md5::@3 to print [phi:md5::@3->print]
  // [36] phi print::c#2 = print::c#1 [phi:md5::@3->print#0] -- register_copy 
  // [36] phi print::b#2 = print::b#1 [phi:md5::@3->print#1] -- register_copy 
  // [36] phi print::a#2 = print::a#1 [phi:md5::@3->print#2] -- register_copy 
  // [36] phi print::print321_l#0 = print::i#1 [phi:md5::@3->print#3] -- register_copy 
  jsr print
  // md5::@6
  // [32] md5::i#1 = ++ md5::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [33] md5::a#8 = md5::a#1 -- vbuyy=vbuz1 
  ldy.z a
  // [34] md5::b#8 = md5::b#1 -- vbuz1=vbuz2 
  lda.z b
  sta.z b_1
  // [35] md5::a#9 = md5::b#2 -- vbuz1=vbuz2 
  sta.z a
  // [15] phi from md5::@6 to md5::@1 [phi:md5::@6->md5::@1]
  // [15] phi md5::a#1 = md5::a#9 [phi:md5::@6->md5::@1#0] -- register_copy 
  // [15] phi md5::b#2 = md5::b#8 [phi:md5::@6->md5::@1#1] -- register_copy 
  // [15] phi md5::a#3 = md5::a#8 [phi:md5::@6->md5::@1#2] -- register_copy 
  // [15] phi md5::i#2 = md5::i#1 [phi:md5::@6->md5::@1#3] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] line = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z line
  lda #>$400
  sta.z line+1
  // [2] idx = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call main
  // [6] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  HEX: .text "0123456789abcdef"
  .byte 0

