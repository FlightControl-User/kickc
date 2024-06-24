  // Commodore 64 PRG executable file
.file [name="euclid-problem-2.prg", type="prg", segments="Program"]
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

    // [1] call euclid
  // [18] phi from main to euclid [phi:main->euclid]
  // [18] phi euclid::b#9 = 2 [phi:main->euclid#0] -- vbuxx=vbuc1 
  ldx #2
  // [18] phi euclid::a#10 = $80 [phi:main->euclid#1] -- vbuz1=vbuc1 
  lda #$80
  sta.z euclid.a
  jsr euclid
  // [2] euclid::return#0 = euclid::a#5 -- vbuaa=vbuz1 
  lda.z euclid.a
  // main::@1
  // [3] main::$0 = euclid::return#0
  // [4] *SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [5] call euclid
  // [18] phi from main::@1 to euclid [phi:main::@1->euclid]
  // [18] phi euclid::b#9 = $45 [phi:main::@1->euclid#0] -- vbuxx=vbuc1 
  ldx #$45
  // [18] phi euclid::a#10 = $a9 [phi:main::@1->euclid#1] -- vbuz1=vbuc1 
  lda #$a9
  sta.z euclid.a
  jsr euclid
  // [6] euclid::return#1 = euclid::a#5 -- vbuaa=vbuz1 
  lda.z euclid.a
  // main::@2
  // [7] main::$1 = euclid::return#1
  // [8] *(SCREEN+1) = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // [9] call euclid
  // [18] phi from main::@2 to euclid [phi:main::@2->euclid]
  // [18] phi euclid::b#9 = $9b [phi:main::@2->euclid#0] -- vbuxx=vbuc1 
  ldx #$9b
  // [18] phi euclid::a#10 = $ff [phi:main::@2->euclid#1] -- vbuz1=vbuc1 
  lda #$ff
  sta.z euclid.a
  jsr euclid
  // [10] euclid::return#2 = euclid::a#5 -- vbuaa=vbuz1 
  lda.z euclid.a
  // main::@3
  // [11] main::$2 = euclid::return#2
  // [12] *(SCREEN+2) = main::$2 -- _deref_pbuc1=vbuaa 
  sta SCREEN+2
  // [13] call euclid
  // [18] phi from main::@3 to euclid [phi:main::@3->euclid]
  // [18] phi euclid::b#9 = 3 [phi:main::@3->euclid#0] -- vbuxx=vbuc1 
  ldx #3
  // [18] phi euclid::a#10 = $63 [phi:main::@3->euclid#1] -- vbuz1=vbuc1 
  lda #$63
  sta.z euclid.a
  jsr euclid
  // [14] euclid::return#3 = euclid::a#5 -- vbuaa=vbuz1 
  lda.z euclid.a
  // main::@4
  // [15] main::$3 = euclid::return#3
  // [16] *(SCREEN+3) = main::$3 -- _deref_pbuc1=vbuaa 
  sta SCREEN+3
  // main::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // euclid
// Calculate least common denominator using euclids subtraction method
// __register(A) char euclid(__zp(2) char a, __register(X) char b)
euclid: {

    // constants

    // variables

  .label a = 2
    // [19] phi from euclid euclid::@3 euclid::@4 to euclid::@1 [phi:euclid/euclid::@3/euclid::@4->euclid::@1]
  // [19] phi euclid::b#5 = euclid::b#9 [phi:euclid/euclid::@3/euclid::@4->euclid::@1#0] -- register_copy 
  // [19] phi euclid::a#5 = euclid::a#10 [phi:euclid/euclid::@3/euclid::@4->euclid::@1#1] -- register_copy 
  // euclid::@1
__b1:
  // [20] if(euclid::a#5!=euclid::b#5) goto euclid::@2 -- vbuz1_neq_vbuxx_then_la1 
  cpx.z a
  bne __b2
  // euclid::@return
  // [21] return 
  rts
  // euclid::@2
__b2:
  // [22] if(euclid::a#5>euclid::b#5) goto euclid::@3 -- vbuz1_gt_vbuxx_then_la1 
  cpx.z a
  bcc __b3
  // euclid::@4
  // [23] euclid::b#4 = euclid::b#5 - euclid::a#5 -- vbuxx=vbuxx_minus_vbuz1 
  txa
  sec
  sbc.z a
  tax
  jmp __b1
  // euclid::@3
__b3:
  // [24] euclid::a#4 = euclid::a#5 - euclid::b#5 -- vbuz1=vbuz1_minus_vbuxx 
  txa
  eor #$ff
  sec
  adc.z a
  sta.z a
  jmp __b1
}

    // File Data Internal or Ignore

