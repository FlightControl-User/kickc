  // Commodore 64 PRG executable file
.file [name="issue-594-case.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label HOSTS = 0
  .label DEVICES = 1
  .label OUT = $8000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label ss = substate

    // variables

  .label substate = 2
    // [0] main::substate = HOSTS -- vbuz1=vbuc1 
  lda #HOSTS
  sta.z substate
  // [1] if(*main::ss==DEVICES) goto main::@1 -- _deref_pbuc1_eq_vbuc2_then_la1 
  lda #DEVICES
  cmp.z ss
  beq __b1
  // [3] phi from main to main::@2 [phi:main->main::@2]
  // [3] phi main::x#0 = 2 [phi:main->main::@2#0] -- vbuaa=vbuc1 
  lda #2
  jmp __b2
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
__b1:
  // [3] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [3] phi main::x#0 = $d [phi:main::@1->main::@2#0] -- vbuaa=vbuc1 
  lda #$d
  // main::@2
__b2:
  // [4] *OUT = main::x#0 -- _deref_pbuc1=vbuaa 
  sta OUT
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

