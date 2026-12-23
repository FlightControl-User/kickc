  // Commodore 64 PRG executable file
.file [name="duplicate-loop-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Duplicate Loop Problem from Richard-William Loerakker
// Resulted in infinite loop in loop depth analysis
  // Global constants and variables

    // constants
  .label DC00 = $dc00

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // main::@1
__b1:
  // [1] key#0 = *DC00 -- vbuxx=_deref_pbuc1 
  ldx DC00
  // [2] main::$1 = key#0 & $1f -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #$1f
  // [3] if(key#0!=0) goto main::@2 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // main::@3
  // [4] if(main::$1==$1f) goto main::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #$1f
  beq __b1
  // [5] phi from main::@1 main::@3 to main::@2 [phi:main::@1/main::@3->main::@2]
  // main::@2
  jmp __b1
}

    // File Data Internal or Ignore

