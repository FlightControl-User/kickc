  // Commodore 64 PRG executable file
.file [name="iterarray.prg", type="prg", segments="Program"]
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
  .label buf = $1100

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 5 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #5
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$1 = main::i#2 + 2+2 -- vbuaa=vbuxx_plus_vbuc1 
  txa
  clc
  adc #2+2
  // [3] main::buf[main::i#2] = main::$1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta buf,x
  // [4] main::i#1 = main::i#2 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [5] if(main::i#1<$a) goto main::@1 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

