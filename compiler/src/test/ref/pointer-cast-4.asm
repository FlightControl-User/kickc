  // Commodore 64 PRG executable file
.file [name="pointer-cast-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests casting pointer types to other pointer types does not produce any ASM code
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label bscreen = $400
  .label wscreen = bscreen

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$1 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [3] main::wscreen#0[main::$1] = (unsigned int)main::i#2 -- pwuc1_derefidx_vbuaa=_word_vbuxx 
  tay
  txa
  sta wscreen,y
  lda #0
  sta wscreen+1,y
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=3) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #3
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

