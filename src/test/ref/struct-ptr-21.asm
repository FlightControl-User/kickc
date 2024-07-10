  // Commodore 64 PRG executable file
.file [name="struct-ptr-21.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates problem with conditions using negated struct references
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_SETTING_BUF = 1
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
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::i#2<*((char *)settings)) goto main::@2 -- vbuxx_lt__deref_pbuc1_then_la1 
  cpx settings
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$1 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [5] SCREEN[main::$1] = (*((unsigned int **)settings+OFFSET_STRUCT_SETTING_BUF))[main::$1] -- pwuc1_derefidx_vbuaa=(_deref_qwuc2)_derefidx_vbuaa 
  tay
  lda settings+OFFSET_STRUCT_SETTING_BUF
  sta.z $fe
  lda settings+OFFSET_STRUCT_SETTING_BUF+1
  sta.z $ff
  lda ($fe),y
  sta SCREEN,y
  iny
  lda ($fe),y
  sta SCREEN,y
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  seq: .word 1, 2, 3
.segment Data
  settings: .byte 3
  .word seq

