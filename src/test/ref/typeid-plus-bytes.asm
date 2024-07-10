  // Commodore 64 PRG executable file
.file [name="typeid-plus-bytes.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that plus creates the expected type for all legal combinations of bytes (signed/unsigned - constant/variable)
  // Global constants and variables

    // constants
  .label TYPEID_CHAR = 1
  .label TYPEID_SIGNED_CHAR = 2
  .label SCREEN = $400
  .label SSCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call testUnsigned
  jsr testUnsigned
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call testUnsignedVals
  jsr testUnsignedVals
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call testSigned
  jsr testSigned
  // [6] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [7] call testSignedVals
  jsr testSignedVals
  // main::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // testUnsigned
// void testUnsigned()
testUnsigned: {

    // constants

    // variables

    // [9] *SCREEN = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN
  // [10] *(SCREEN+1) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  lda #TYPEID_CHAR
  sta SCREEN+1
  // [11] *(SCREEN+2) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+2
  // [12] *(SCREEN+3) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN+3
  // [13] *(SCREEN+4) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  lda #TYPEID_CHAR
  sta SCREEN+4
  // [14] *(SCREEN+5) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+5
  // [15] *(SCREEN+6) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+6
  // [16] *(SCREEN+7) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+7
  // [17] *(SCREEN+8) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+8
  // [18] *(SCREEN+9) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+9
  // [19] *(SCREEN+$a) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a
  // testUnsigned::@return
  // [20] return 
  rts
}

    // code segment
.segment Code
  // testUnsignedVals
// void testUnsignedVals()
testUnsignedVals: {

    // constants
  .const ubc1 = $fa

    // variables

  .label ubv1 = 2
    // [21] testUnsignedVals::ubv1 = $fa -- vbuz1=vbuc1 
  lda #$fa
  sta.z ubv1
  // [22] *(SCREEN+$28) = $fa -- _deref_pbuc1=vbuc2 
  sta SCREEN+$28
  // [23] *(SCREEN+$29) = testUnsignedVals::ubc1 -- _deref_pbuc1=vbuc2 
  lda #ubc1
  sta SCREEN+$29
  // [24] *(SCREEN+$2a) = testUnsignedVals::ubv1 -- _deref_pbuc1=vbuz1 
  lda.z ubv1
  sta SCREEN+$2a
  // [25] *(SCREEN+$2b) = $78+$82 -- _deref_pbuc1=vbuc2 
  lda #$78+$82
  sta SCREEN+$2b
  // [26] *(SCREEN+$2c) = testUnsignedVals::ubc1+$fa -- _deref_pbuc1=vbuc2 
  lda #ubc1+$fa
  sta SCREEN+$2c
  // [27] *(SCREEN+$2d) = $fa+testUnsignedVals::ubc1 -- _deref_pbuc1=vbuc2 
  lda #$fa+ubc1
  sta SCREEN+$2d
  // [28] testUnsignedVals::$2 = testUnsignedVals::ubv1 + $fa -- vbuxx=vbuz1_plus_vbuc1 
  lax.z ubv1
  axs #-[$fa]
  // [29] *(SCREEN+$2e) = testUnsignedVals::$2 -- _deref_pbuc1=vbuxx 
  stx SCREEN+$2e
  // [30] testUnsignedVals::$3 = $fa + testUnsignedVals::ubv1 -- vbuxx=vbuc1_plus_vbuz1 
  lax.z ubv1
  axs #-[$fa]
  // [31] *(SCREEN+$2f) = testUnsignedVals::$3 -- _deref_pbuc1=vbuxx 
  stx SCREEN+$2f
  // [32] testUnsignedVals::$4 = testUnsignedVals::ubv1 + testUnsignedVals::ubc1 -- vbuaa=vbuz1_plus_vbuc1 
  lda #ubc1
  clc
  adc.z ubv1
  // [33] *(SCREEN+$30) = testUnsignedVals::$4 -- _deref_pbuc1=vbuaa 
  sta SCREEN+$30
  // [34] testUnsignedVals::$5 = testUnsignedVals::ubc1 + testUnsignedVals::ubv1 -- vbuaa=vbuc1_plus_vbuz1 
  lda #ubc1
  clc
  adc.z ubv1
  // [35] *(SCREEN+$31) = testUnsignedVals::$5 -- _deref_pbuc1=vbuaa 
  sta SCREEN+$31
  // [36] testUnsignedVals::$6 = testUnsignedVals::ubv1 + testUnsignedVals::ubv1 -- vbuaa=vbuz1_plus_vbuz1 
  lda.z ubv1
  asl
  // [37] *(SCREEN+$32) = testUnsignedVals::$6 -- _deref_pbuc1=vbuaa 
  sta SCREEN+$32
  // testUnsignedVals::@return
  // [38] return 
  rts
}

    // code segment
.segment Code
  // testSigned
// void testSigned()
testSigned: {

    // constants

    // variables

    // [39] *(SCREEN+$28*2) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN+$28*2
  // [40] *(SCREEN+++$28*2) = TYPEID_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  lda #TYPEID_SIGNED_CHAR
  sta SCREEN+$28*2+1
  // [41] *(SCREEN+++++$28*2) = TYPEID_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+$28*2+1+1
  // [42] *(SCREEN+++++++$28*2) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN+$28*2+1+1+1
  // [43] *(SCREEN+++++++++$28*2) = TYPEID_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  lda #TYPEID_SIGNED_CHAR
  sta SCREEN+$28*2+1+1+1+1
  // [44] *(SCREEN+++++++++++$28*2) = TYPEID_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+$28*2+1+1+1+1+1
  // [45] *(SCREEN+++++++++++++$28*2) = TYPEID_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+$28*2+1+1+1+1+1+1
  // [46] *(SCREEN+++++++++++++++$28*2) = TYPEID_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+$28*2+1+1+1+1+1+1+1
  // [47] *(SCREEN+++++++++++++++++$28*2) = TYPEID_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+$28*2+1+1+1+1+1+1+1+1
  // [48] *(SCREEN+++++++++++++++++++$28*2) = TYPEID_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+$28*2+1+1+1+1+1+1+1+1+1
  // [49] *(SCREEN+++++++++++++++++++++$28*2) = TYPEID_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+$28*2+1+1+1+1+1+1+1+1+1+1
  // testSigned::@return
  // [50] return 
  rts
}

    // code segment
.segment Code
  // testSignedVals
// void testSignedVals()
testSignedVals: {

    // constants
  .const sbc1 = -$78

    // variables

  .label sbv1 = 3
    // [51] testSignedVals::sbv1 = -$78 -- vbsz1=vbsc1 
  lda #-$78
  sta.z sbv1
  // [52] *(SSCREEN+$28*3) = -$78 -- _deref_pbsc1=vbsc2 
  sta SSCREEN+$28*3
  // [53] *(SSCREEN+++$28*3) = testSignedVals::sbc1 -- _deref_pbsc1=vbsc2 
  lda #sbc1
  sta SSCREEN+$28*3+1
  // [54] *(SSCREEN+++++$28*3) = testSignedVals::sbv1 -- _deref_pbsc1=vbsz1 
  lda.z sbv1
  sta SSCREEN+$28*3+1+1
  // [55] *(SSCREEN+++++++$28*3) = -$46+-$32 -- _deref_pbsc1=vbsc2 
  lda #-$46+-$32
  sta SSCREEN+$28*3+1+1+1
  // [56] *(SSCREEN+++++++++$28*3) = testSignedVals::sbc1+-$78 -- _deref_pbsc1=vbsc2 
  lda #sbc1+-$78
  sta SSCREEN+$28*3+1+1+1+1
  // [57] *(SSCREEN+++++++++++$28*3) = -$78+testSignedVals::sbc1 -- _deref_pbsc1=vbsc2 
  lda #-$78+sbc1
  sta SSCREEN+$28*3+1+1+1+1+1
  // [58] testSignedVals::$2 = testSignedVals::sbv1 + -$78 -- vbsxx=vbsz1_plus_vbsc1 
  lax.z sbv1
  axs #-[-$78]
  // [59] *(SSCREEN+++++++++++++$28*3) = testSignedVals::$2 -- _deref_pbsc1=vbsxx 
  stx SSCREEN+$28*3+1+1+1+1+1+1
  // [60] testSignedVals::$3 = -$78 + testSignedVals::sbv1 -- vbsxx=vbsc1_plus_vbsz1 
  lax.z sbv1
  axs #-[-$78]
  // [61] *(SSCREEN+++++++++++++++$28*3) = testSignedVals::$3 -- _deref_pbsc1=vbsxx 
  stx SSCREEN+$28*3+1+1+1+1+1+1+1
  // [62] testSignedVals::$4 = testSignedVals::sbv1 + testSignedVals::sbc1 -- vbsaa=vbsz1_plus_vbsc1 
  lda #sbc1
  clc
  adc.z sbv1
  // [63] *(SSCREEN+++++++++++++++++$28*3) = testSignedVals::$4 -- _deref_pbsc1=vbsaa 
  sta SSCREEN+$28*3+1+1+1+1+1+1+1+1
  // [64] testSignedVals::$5 = testSignedVals::sbc1 + testSignedVals::sbv1 -- vbsaa=vbsc1_plus_vbsz1 
  lda #sbc1
  clc
  adc.z sbv1
  // [65] *(SSCREEN+++++++++++++++++++$28*3) = testSignedVals::$5 -- _deref_pbsc1=vbsaa 
  sta SSCREEN+$28*3+1+1+1+1+1+1+1+1+1
  // [66] testSignedVals::$6 = testSignedVals::sbv1 + testSignedVals::sbv1 -- vbsaa=vbsz1_plus_vbsz1 
  lda.z sbv1
  asl
  // [67] *(SSCREEN+++++++++++++++++++++$28*3) = testSignedVals::$6 -- _deref_pbsc1=vbsaa 
  sta SSCREEN+$28*3+1+1+1+1+1+1+1+1+1+1
  // testSignedVals::@return
  // [68] return 
  rts
}

    // File Data Internal or Ignore

