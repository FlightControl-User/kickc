  // Commodore 64 PRG executable file
.file [name="liverange-call-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Live ranges were not functioning properly, when multiple method calls were chained - each modifying different vars.
// w1 and w2 ended up having the same zero-page register as their live range was not propagated properly
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2

    // variables

  .label w1 = 2
  .label w2 = 4
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [1] call incw1
  // [11] phi from main to incw1 [phi:main->incw1]
  // [11] phi w1#12 = 0 [phi:main->incw1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z w1
  sta.z w1+1
  jsr incw1
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call incw2
  // [14] phi from main::@1 to incw2 [phi:main::@1->incw2]
  // [14] phi w2#11 = 0 [phi:main::@1->incw2#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z w2
  sta.z w2+1
  jsr incw2
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call incw1
  // [11] phi from main::@2 to incw1 [phi:main::@2->incw1]
  // [11] phi w1#12 = w1#13 [phi:main::@2->incw1#0] -- register_copy 
  jsr incw1
  // [6] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [7] call incw2
  // [14] phi from main::@3 to incw2 [phi:main::@3->incw2]
  // [14] phi w2#11 = w2#12 [phi:main::@3->incw2#0] -- register_copy 
  jsr incw2
  // main::@4
  // [8] *main::SCREEN = w1#13 -- _deref_pwuc1=vwuz1 
  lda.z w1
  sta SCREEN
  lda.z w1+1
  sta SCREEN+1
  // [9] *(main::SCREEN+2*SIZEOF_UNSIGNED_INT) = w2#12 -- _deref_pwuc1=vwuz1 
  lda.z w2
  sta SCREEN+2*SIZEOF_UNSIGNED_INT
  lda.z w2+1
  sta SCREEN+2*SIZEOF_UNSIGNED_INT+1
  // main::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // incw1
// void incw1()
incw1: {

    // constants

    // variables

    // [12] w1#13 = ++ w1#12 -- vwuz1=_inc_vwuz1 
  inc.z w1
  bne !+
  inc.z w1+1
!:
  // incw1::@return
  // [13] return 
  rts
}

    // code segment
.segment Code
  // incw2
// void incw2()
incw2: {

    // constants

    // variables

    // [15] w2#12 = ++ w2#11 -- vwuz1=_inc_vwuz1 
  inc.z w2
  bne !+
  inc.z w2+1
!:
  // incw2::@return
  // [16] return 
  rts
}

    // File Data Internal or Ignore

