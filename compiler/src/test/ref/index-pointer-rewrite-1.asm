  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test array index pointer rewriting
// 16bit array with 8bit index
  // Global constants and variables

    // constants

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
  // [2] if(main::i#2<$19) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$1 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [5] entities[main::$1] = 7 -- pwuc1_derefidx_vbuaa=vbuc2 
  tay
  lda #7
  sta entities,y
  lda #0
  sta entities+1,y
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  entities: .fill 2*$19, 0

