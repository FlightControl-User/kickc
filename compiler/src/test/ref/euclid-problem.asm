  // Commodore 64 PRG executable file
.file [name="euclid-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates a problem where wrong alive ranges result in clobbering an alive variable
// The compiler does not realize that A is alive in the statement b=b-a - and thus can clobber it.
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

  .label a = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::b#2 = 2 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #2
  // [1] phi main::a#2 = $80 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  lda #$80
  sta.z a
  // main::@1
__b1:
  // [2] if(main::a#2!=main::b#2) goto main::@2 -- vbuz1_neq_vbuxx_then_la1 
  cpx.z a
  bne __b2
  // main::@3
  // [3] *SCREEN = main::a#2 -- _deref_pbuc1=vbuz1 
  lda.z a
  sta SCREEN
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] if(main::a#2>main::b#2) goto main::@4 -- vbuz1_gt_vbuxx_then_la1 
  cpx.z a
  bcc __b4
  // main::@5
  // [6] main::b#1 = main::b#2 - main::a#2 -- vbuxx=vbuxx_minus_vbuz1 
  txa
  sec
  sbc.z a
  tax
  // [1] phi from main::@4 main::@5 to main::@1 [phi:main::@4/main::@5->main::@1]
  // [1] phi main::b#2 = main::b#2 [phi:main::@4/main::@5->main::@1#0] -- register_copy 
  // [1] phi main::a#2 = main::a#1 [phi:main::@4/main::@5->main::@1#1] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [7] main::a#1 = main::a#2 - main::b#2 -- vbuz1=vbuz1_minus_vbuxx 
  txa
  eor #$ff
  sec
  adc.z a
  sta.z a
  jmp __b1
}

    // File Data Internal or Ignore

