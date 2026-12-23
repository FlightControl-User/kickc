  // Commodore 64 PRG executable file
.file [name="unused-vars.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// used vars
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
  // used vars
  .const col = 2
  .label COLS = $d800

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::COLS[main::i#2] = main::col -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #col
  sta COLS,x
  // [3] SCREEN[main::i#2] = ++++2/2 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #2/2+1+1
  sta SCREEN,x
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=$65) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$65
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

