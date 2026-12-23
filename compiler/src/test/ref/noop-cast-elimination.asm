  // Commodore 64 PRG executable file
.file [name="noop-cast-elimination.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test elimination of noop-casts (signed byte to byte)
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

  .label sw = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::sw#2 = $1234 [phi:main->main::@1#0] -- vwsz1=vwsc1 
  lda #<$1234
  sta.z sw
  lda #>$1234
  sta.z sw+1
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::sw#2 = main::sw#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::sw#1 = main::sw#2 + (signed char)main::i#2 -- vwsz1=vwsz1_plus_vbsxx 
  txa
  sta.z $ff
  clc
  adc.z sw
  sta.z sw
  lda.z $ff
  ora #$7f
  bmi !+
  lda #0
!:
  adc.z sw+1
  sta.z sw+1
  // [3] main::$1 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [4] main::screen[main::$1] = main::sw#1 -- pwsc1_derefidx_vbuaa=vwsz1 
  tay
  lda.z sw
  sta screen,y
  lda.z sw+1
  sta screen+1,y
  // [5] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] if(main::i#1!=$b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

