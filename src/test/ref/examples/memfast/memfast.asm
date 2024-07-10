  // Commodore 64 PRG executable file
.file [name="memfast.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
/**
 * @file memfast.c
 * @author Sven Van de Velde (sven.van.de.velde@telenet.be)
 * @brief Demonstration of functions memcpy_fast and memset_fast
 * for 8 bit architectures.
 * @version 0.1
 * @date 2023-04-14
 * 
 * @copyright Copyright (c) 2023
 * 
 */
  // Global constants and variables

    // constants
  .label LIGHT_BLUE = $e
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400

    // variables

    // code segment
.segment Code
  // clrscr
// clears the screen and moves the cursor to the upper left-hand corner of the screen.
// void clrscr()
clrscr: {

    // constants

    // variables

  .label line_cols = 2
  .label line_text = 4
    // [30] phi from clrscr to clrscr::@1 [phi:clrscr->clrscr::@1]
  // [30] phi clrscr::line_cols#5 = COLORRAM [phi:clrscr->clrscr::@1#0] -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z line_cols
  lda #>COLORRAM
  sta.z line_cols+1
  // [30] phi clrscr::line_text#5 = DEFAULT_SCREEN [phi:clrscr->clrscr::@1#1] -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z line_text
  lda #>DEFAULT_SCREEN
  sta.z line_text+1
  // [30] phi clrscr::l#2 = 0 [phi:clrscr->clrscr::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // clrscr::@1
__b1:
  // [31] if(clrscr::l#2<$19) goto clrscr::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b4
  // clrscr::@return
  // [32] return 
  rts
  // [33] phi from clrscr::@1 to clrscr::@2 [phi:clrscr::@1->clrscr::@2]
__b4:
  // [33] phi clrscr::c#2 = 0 [phi:clrscr::@1->clrscr::@2#0] -- vbuyy=vbuc1 
  ldy #0
  // clrscr::@2
__b2:
  // [34] if(clrscr::c#2<$28) goto clrscr::@3 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b3
  // clrscr::@4
  // [35] clrscr::line_text#1 = clrscr::line_text#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_text
  sta.z line_text
  bcc !+
  inc.z line_text+1
!:
  // [36] clrscr::line_cols#1 = clrscr::line_cols#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_cols
  sta.z line_cols
  bcc !+
  inc.z line_cols+1
!:
  // [37] clrscr::l#1 = ++ clrscr::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [30] phi from clrscr::@4 to clrscr::@1 [phi:clrscr::@4->clrscr::@1]
  // [30] phi clrscr::line_cols#5 = clrscr::line_cols#1 [phi:clrscr::@4->clrscr::@1#0] -- register_copy 
  // [30] phi clrscr::line_text#5 = clrscr::line_text#1 [phi:clrscr::@4->clrscr::@1#1] -- register_copy 
  // [30] phi clrscr::l#2 = clrscr::l#1 [phi:clrscr::@4->clrscr::@1#2] -- register_copy 
  jmp __b1
  // clrscr::@3
__b3:
  // [38] clrscr::line_text#5[clrscr::c#2] = ' ' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #' '
  sta (line_text),y
  // [39] clrscr::line_cols#5[clrscr::c#2] = LIGHT_BLUE -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #LIGHT_BLUE
  sta (line_cols),y
  // [40] clrscr::c#1 = ++ clrscr::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [33] phi from clrscr::@3 to clrscr::@2 [phi:clrscr::@3->clrscr::@2]
  // [33] phi clrscr::c#2 = clrscr::c#1 [phi:clrscr::@3->clrscr::@2#0] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // gotoxy
// Set the cursor to the specified position
// void gotoxy(char x, __register(A) char y)
gotoxy: {

    // constants

    // variables

    // [26] if(gotoxy::y#1<$19+1) goto gotoxy::@return -- vbuaa_lt_vbuc1_then_la1 
  cmp #$19+1
  // [27] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // gotoxy::@1
  // gotoxy::@return
  // [28] return 
  rts
}

    // code segment
.segment Code
  // memcpy_fast
/**
 * @brief Fast copy of data from a source to a destination memory address.
 * Since the amount of bytes to be copied is a byte long, it can be executed very fast.
 * The parameter num can have a value 0, which in case is equal to 256,
 * which allows 256 bytes to be copied using one single byte counter!
 * Depending on the optimization of the compiler, this implementation can
 * result in very fast code, but it should be inlined!
 * 
 * @param destination The memory address as the destination.
 * @param source The memory address as the source.
 * @param num The amount of bytes to be copied. A value of 0 will copy 256 bytes!!!
 * @return void* The resulting destination memory address.
 */
// char * memcpy_fast(char *destination, char *source, __register(X) char num)
memcpy_fast: {

    // constants

    // variables

    // [42] phi from memcpy_fast to memcpy_fast::@1 [phi:memcpy_fast->memcpy_fast::@1]
  // [42] phi memcpy_fast::num#2 = $100 [phi:memcpy_fast->memcpy_fast::@1#0] -- vbuxx=vwuc1 
  ldx #<$100
  // [42] phi from memcpy_fast::@1 to memcpy_fast::@1 [phi:memcpy_fast::@1->memcpy_fast::@1]
  // [42] phi memcpy_fast::num#2 = memcpy_fast::num#0 [phi:memcpy_fast::@1->memcpy_fast::@1#0] -- register_copy 
  // memcpy_fast::@1
__b1:
  // [43] main::bottom[memcpy_fast::num#2] = main::screen[memcpy_fast::num#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda main.screen,x
  sta main.bottom,x
  // [44] memcpy_fast::num#0 = -- memcpy_fast::num#2 -- vbuxx=_dec_vbuxx 
  dex
  // [45] if(0!=memcpy_fast::num#0) goto memcpy_fast::@1 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b1
  // memcpy_fast::@return
  // [46] return 
  rts
}

    // code segment
.segment Code
  // conio_c64_init
// Set initial cursor position
// void conio_c64_init()
conio_c64_init: {

    // constants
  // Position cursor at current line
  .label BASIC_CURSOR_LINE = $d6

    // variables

    // [6] conio_c64_init::line#0 = *conio_c64_init::BASIC_CURSOR_LINE -- vbuaa=_deref_pbuc1 
  lda.z BASIC_CURSOR_LINE
  // [7] if(conio_c64_init::line#0<$19) goto conio_c64_init::@2 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$19
  bcc __b1
  // [9] phi from conio_c64_init to conio_c64_init::@1 [phi:conio_c64_init->conio_c64_init::@1]
  // [9] phi conio_c64_init::line#2 = $19-1 [phi:conio_c64_init->conio_c64_init::@1#0] -- vbuaa=vbuc1 
  lda #$19-1
  // [8] phi from conio_c64_init to conio_c64_init::@2 [phi:conio_c64_init->conio_c64_init::@2]
  // conio_c64_init::@2
  // [9] phi from conio_c64_init::@2 to conio_c64_init::@1 [phi:conio_c64_init::@2->conio_c64_init::@1]
  // [9] phi conio_c64_init::line#2 = conio_c64_init::line#0 [phi:conio_c64_init::@2->conio_c64_init::@1#0] -- register_copy 
  // conio_c64_init::@1
__b1:
  // [10] gotoxy::y#1 = conio_c64_init::line#2
  // [11] call gotoxy
  jsr gotoxy
  // conio_c64_init::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400
  .label bottom = $400+$28*$c

    // variables

    // [13] *((char *) 53272) = $17 -- _deref_pbuc1=vbuc2 
  // Show mixed chars on screen
  lda #$17
  sta $d018
  // [14] call clrscr
// Clear screen
  // [29] phi from main to clrscr [phi:main->clrscr]
  jsr clrscr
  // [15] phi from main to main::@1 [phi:main->main::@1]
  // [15] phi main::memset_fast1_c#0 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [15] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [15] phi main::memset_fast1_c#0 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [16] phi from main::@1 to main::memset_fast1 [phi:main::@1->main::memset_fast1]
  // main::memset_fast1
  // [17] phi from main::memset_fast1 to main::memset_fast1_@1 [phi:main::memset_fast1->main::memset_fast1_@1]
  // [17] phi main::memset_fast1_num#2 = $100 [phi:main::memset_fast1->main::memset_fast1_@1#0] -- vbuxx=vwuc1 
  ldx #<$100
  // [17] phi from main::memset_fast1_@1 to main::memset_fast1_@1 [phi:main::memset_fast1_@1->main::memset_fast1_@1]
  // [17] phi main::memset_fast1_num#2 = main::memset_fast1_num#1 [phi:main::memset_fast1_@1->main::memset_fast1_@1#0] -- register_copy 
  // main::memset_fast1_@1
memset_fast1___b1:
  // [18] main::screen[main::memset_fast1_num#2] = main::memset_fast1_c#0 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta screen,x
  // [19] main::memset_fast1_num#1 = -- main::memset_fast1_num#2 -- vbuxx=_dec_vbuxx 
  dex
  // [20] if(0!=main::memset_fast1_num#1) goto main::memset_fast1_@1 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne memset_fast1___b1
  // [21] phi from main::memset_fast1_@1 to main::@2 [phi:main::memset_fast1_@1->main::@2]
  // main::@2
  // [22] call memcpy_fast
// 256 will be truncated to 0, which will copy 256 bytes!
  // [41] phi from main::@2 to memcpy_fast [phi:main::@2->memcpy_fast]
  jsr memcpy_fast
  // main::@3
  // [23] main::i#1 = ++ main::memset_fast1_c#0 -- vbuyy=_inc_vbuyy 
  iny
  // [24] if(main::i#1!=0) goto main::@1 -- vbuyy_neq_0_then_la1 
  cpy #0
  bne __b1
  // main::@return
  // [25] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // [1] phi from __start to __start::__init1 [phi:__start->__start::__init1]
  // __start::__init1
  // [2] call conio_c64_init
  jsr conio_c64_init
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call main
  jsr main
  // __start::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

