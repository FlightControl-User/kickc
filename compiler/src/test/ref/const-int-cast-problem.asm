  // Commodore 64 PRG executable file
.file [name="const-int-cast-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a problem with converting casted constant numbers to fixed type constant integers
  // Global constants and variables

    // constants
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
  // [1] phi main::i#2 = $79 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #$79
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = main::i#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [3] SCREEN[main::i#2] = main::$0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=$7b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$7b
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

