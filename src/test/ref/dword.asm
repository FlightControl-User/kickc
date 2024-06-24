  // Commodore 64 PRG executable file
.file [name="dword.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const a = $ee6b2800
  .label SCREEN = $400

    // variables

  .label b = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::b#0 = main::a + main::i#2 -- vduz1=vduc1_plus_vbuxx 
  txa
  clc
  adc #<a
  sta.z b
  lda #>a
  adc #0
  sta.z b+1
  lda #<a>>$10
  adc #0
  sta.z b+2
  lda #>a>>$10
  adc #0
  sta.z b+3
  // [3] main::c#0 = (char)main::b#0 -- vbuaa=_byte_vduz1 
  lda.z b
  // [4] main::SCREEN[main::i#2] = main::c#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [5] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] if(main::i#1!=$65) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$65
  bne __b1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

