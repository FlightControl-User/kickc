  // Commodore 64 PRG executable file
.file [name="unroll-screenfill-for-double.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Fills the screen using two unrolled ranged for()-loops
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // main::@1
  // [1] *main::SCREEN = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN
  // main::@2_1
  // [2] *(main::SCREEN+1*$28) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1*$28
  // main::@2_2
  // [3] *(main::SCREEN+2*$28) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+2*$28
  // main::@2_3
  // [4] *(main::SCREEN+3*$28) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3*$28
  // main::@2_4
  // [5] *(main::SCREEN+4*$28) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+4*$28
  // main::@2_5
  // [6] *(main::SCREEN+5*$28) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5*$28
  // main::@2_6
  // [7] *(main::SCREEN+6*$28) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+6*$28
  // main::@2_7
  // [8] *(main::SCREEN+7*$28) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+7*$28
  // main::@2_8
  // [9] *(main::SCREEN+8*$28) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+8*$28
  // main::@2_9
  // [10] *(main::SCREEN+9*$28) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+9*$28
  // main::@2_10
  // [11] *(main::SCREEN+$a*$28) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a*$28
  // main::@2_11
  // [12] *(main::SCREEN+1) = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta SCREEN+1
  // main::@2_12
  // [13] *(main::SCREEN+1*$28+1) = 1 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1*$28+1
  // main::@2_13
  // [14] *(main::SCREEN+2*$28+1) = 1 -- _deref_pbuc1=vbuc2 
  sta SCREEN+2*$28+1
  // main::@2_14
  // [15] *(main::SCREEN+3*$28+1) = 1 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3*$28+1
  // main::@2_15
  // [16] *(main::SCREEN+4*$28+1) = 1 -- _deref_pbuc1=vbuc2 
  sta SCREEN+4*$28+1
  // main::@2_16
  // [17] *(main::SCREEN+5*$28+1) = 1 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5*$28+1
  // main::@2_17
  // [18] *(main::SCREEN+6*$28+1) = 1 -- _deref_pbuc1=vbuc2 
  sta SCREEN+6*$28+1
  // main::@2_18
  // [19] *(main::SCREEN+7*$28+1) = 1 -- _deref_pbuc1=vbuc2 
  sta SCREEN+7*$28+1
  // main::@2_19
  // [20] *(main::SCREEN+8*$28+1) = 1 -- _deref_pbuc1=vbuc2 
  sta SCREEN+8*$28+1
  // main::@2_20
  // [21] *(main::SCREEN+9*$28+1) = 1 -- _deref_pbuc1=vbuc2 
  sta SCREEN+9*$28+1
  // main::@2_21
  // [22] *(main::SCREEN+$a*$28+1) = 1 -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a*$28+1
  // main::@2_22
  // [23] *(main::SCREEN+2) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta SCREEN+2
  // main::@2_23
  // [24] *(main::SCREEN+1*$28+2) = 2 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1*$28+2
  // main::@2_24
  // [25] *(main::SCREEN+2*$28+2) = 2 -- _deref_pbuc1=vbuc2 
  sta SCREEN+2*$28+2
  // main::@2_25
  // [26] *(main::SCREEN+3*$28+2) = 2 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3*$28+2
  // main::@2_26
  // [27] *(main::SCREEN+4*$28+2) = 2 -- _deref_pbuc1=vbuc2 
  sta SCREEN+4*$28+2
  // main::@2_27
  // [28] *(main::SCREEN+5*$28+2) = 2 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5*$28+2
  // main::@2_28
  // [29] *(main::SCREEN+6*$28+2) = 2 -- _deref_pbuc1=vbuc2 
  sta SCREEN+6*$28+2
  // main::@2_29
  // [30] *(main::SCREEN+7*$28+2) = 2 -- _deref_pbuc1=vbuc2 
  sta SCREEN+7*$28+2
  // main::@2_30
  // [31] *(main::SCREEN+8*$28+2) = 2 -- _deref_pbuc1=vbuc2 
  sta SCREEN+8*$28+2
  // main::@2_31
  // [32] *(main::SCREEN+9*$28+2) = 2 -- _deref_pbuc1=vbuc2 
  sta SCREEN+9*$28+2
  // main::@2_32
  // [33] *(main::SCREEN+$a*$28+2) = 2 -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a*$28+2
  // main::@2_33
  // [34] *(main::SCREEN+3) = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta SCREEN+3
  // main::@2_34
  // [35] *(main::SCREEN+1*$28+3) = 3 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1*$28+3
  // main::@2_35
  // [36] *(main::SCREEN+2*$28+3) = 3 -- _deref_pbuc1=vbuc2 
  sta SCREEN+2*$28+3
  // main::@2_36
  // [37] *(main::SCREEN+3*$28+3) = 3 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3*$28+3
  // main::@2_37
  // [38] *(main::SCREEN+4*$28+3) = 3 -- _deref_pbuc1=vbuc2 
  sta SCREEN+4*$28+3
  // main::@2_38
  // [39] *(main::SCREEN+5*$28+3) = 3 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5*$28+3
  // main::@2_39
  // [40] *(main::SCREEN+6*$28+3) = 3 -- _deref_pbuc1=vbuc2 
  sta SCREEN+6*$28+3
  // main::@2_40
  // [41] *(main::SCREEN+7*$28+3) = 3 -- _deref_pbuc1=vbuc2 
  sta SCREEN+7*$28+3
  // main::@2_41
  // [42] *(main::SCREEN+8*$28+3) = 3 -- _deref_pbuc1=vbuc2 
  sta SCREEN+8*$28+3
  // main::@2_42
  // [43] *(main::SCREEN+9*$28+3) = 3 -- _deref_pbuc1=vbuc2 
  sta SCREEN+9*$28+3
  // main::@2_43
  // [44] *(main::SCREEN+$a*$28+3) = 3 -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a*$28+3
  // main::@2_44
  // [45] *(main::SCREEN+4) = 4 -- _deref_pbuc1=vbuc2 
  lda #4
  sta SCREEN+4
  // main::@2_45
  // [46] *(main::SCREEN+1*$28+4) = 4 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1*$28+4
  // main::@2_46
  // [47] *(main::SCREEN+2*$28+4) = 4 -- _deref_pbuc1=vbuc2 
  sta SCREEN+2*$28+4
  // main::@2_47
  // [48] *(main::SCREEN+3*$28+4) = 4 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3*$28+4
  // main::@2_48
  // [49] *(main::SCREEN+4*$28+4) = 4 -- _deref_pbuc1=vbuc2 
  sta SCREEN+4*$28+4
  // main::@2_49
  // [50] *(main::SCREEN+5*$28+4) = 4 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5*$28+4
  // main::@2_50
  // [51] *(main::SCREEN+6*$28+4) = 4 -- _deref_pbuc1=vbuc2 
  sta SCREEN+6*$28+4
  // main::@2_51
  // [52] *(main::SCREEN+7*$28+4) = 4 -- _deref_pbuc1=vbuc2 
  sta SCREEN+7*$28+4
  // main::@2_52
  // [53] *(main::SCREEN+8*$28+4) = 4 -- _deref_pbuc1=vbuc2 
  sta SCREEN+8*$28+4
  // main::@2_53
  // [54] *(main::SCREEN+9*$28+4) = 4 -- _deref_pbuc1=vbuc2 
  sta SCREEN+9*$28+4
  // main::@2_54
  // [55] *(main::SCREEN+$a*$28+4) = 4 -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a*$28+4
  // main::@2_55
  // [56] *(main::SCREEN+5) = 5 -- _deref_pbuc1=vbuc2 
  lda #5
  sta SCREEN+5
  // main::@2_56
  // [57] *(main::SCREEN+1*$28+5) = 5 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1*$28+5
  // main::@2_57
  // [58] *(main::SCREEN+2*$28+5) = 5 -- _deref_pbuc1=vbuc2 
  sta SCREEN+2*$28+5
  // main::@2_58
  // [59] *(main::SCREEN+3*$28+5) = 5 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3*$28+5
  // main::@2_59
  // [60] *(main::SCREEN+4*$28+5) = 5 -- _deref_pbuc1=vbuc2 
  sta SCREEN+4*$28+5
  // main::@2_60
  // [61] *(main::SCREEN+5*$28+5) = 5 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5*$28+5
  // main::@2_61
  // [62] *(main::SCREEN+6*$28+5) = 5 -- _deref_pbuc1=vbuc2 
  sta SCREEN+6*$28+5
  // main::@2_62
  // [63] *(main::SCREEN+7*$28+5) = 5 -- _deref_pbuc1=vbuc2 
  sta SCREEN+7*$28+5
  // main::@2_63
  // [64] *(main::SCREEN+8*$28+5) = 5 -- _deref_pbuc1=vbuc2 
  sta SCREEN+8*$28+5
  // main::@2_64
  // [65] *(main::SCREEN+9*$28+5) = 5 -- _deref_pbuc1=vbuc2 
  sta SCREEN+9*$28+5
  // main::@2_65
  // [66] *(main::SCREEN+$a*$28+5) = 5 -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a*$28+5
  // main::@2_66
  // [67] *(main::SCREEN+6) = 6 -- _deref_pbuc1=vbuc2 
  lda #6
  sta SCREEN+6
  // main::@2_67
  // [68] *(main::SCREEN+1*$28+6) = 6 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1*$28+6
  // main::@2_68
  // [69] *(main::SCREEN+2*$28+6) = 6 -- _deref_pbuc1=vbuc2 
  sta SCREEN+2*$28+6
  // main::@2_69
  // [70] *(main::SCREEN+3*$28+6) = 6 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3*$28+6
  // main::@2_70
  // [71] *(main::SCREEN+4*$28+6) = 6 -- _deref_pbuc1=vbuc2 
  sta SCREEN+4*$28+6
  // main::@2_71
  // [72] *(main::SCREEN+5*$28+6) = 6 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5*$28+6
  // main::@2_72
  // [73] *(main::SCREEN+6*$28+6) = 6 -- _deref_pbuc1=vbuc2 
  sta SCREEN+6*$28+6
  // main::@2_73
  // [74] *(main::SCREEN+7*$28+6) = 6 -- _deref_pbuc1=vbuc2 
  sta SCREEN+7*$28+6
  // main::@2_74
  // [75] *(main::SCREEN+8*$28+6) = 6 -- _deref_pbuc1=vbuc2 
  sta SCREEN+8*$28+6
  // main::@2_75
  // [76] *(main::SCREEN+9*$28+6) = 6 -- _deref_pbuc1=vbuc2 
  sta SCREEN+9*$28+6
  // main::@2_76
  // [77] *(main::SCREEN+$a*$28+6) = 6 -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a*$28+6
  // main::@2_77
  // [78] *(main::SCREEN+7) = 7 -- _deref_pbuc1=vbuc2 
  lda #7
  sta SCREEN+7
  // main::@2_78
  // [79] *(main::SCREEN+1*$28+7) = 7 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1*$28+7
  // main::@2_79
  // [80] *(main::SCREEN+2*$28+7) = 7 -- _deref_pbuc1=vbuc2 
  sta SCREEN+2*$28+7
  // main::@2_80
  // [81] *(main::SCREEN+3*$28+7) = 7 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3*$28+7
  // main::@2_81
  // [82] *(main::SCREEN+4*$28+7) = 7 -- _deref_pbuc1=vbuc2 
  sta SCREEN+4*$28+7
  // main::@2_82
  // [83] *(main::SCREEN+5*$28+7) = 7 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5*$28+7
  // main::@2_83
  // [84] *(main::SCREEN+6*$28+7) = 7 -- _deref_pbuc1=vbuc2 
  sta SCREEN+6*$28+7
  // main::@2_84
  // [85] *(main::SCREEN+7*$28+7) = 7 -- _deref_pbuc1=vbuc2 
  sta SCREEN+7*$28+7
  // main::@2_85
  // [86] *(main::SCREEN+8*$28+7) = 7 -- _deref_pbuc1=vbuc2 
  sta SCREEN+8*$28+7
  // main::@2_86
  // [87] *(main::SCREEN+9*$28+7) = 7 -- _deref_pbuc1=vbuc2 
  sta SCREEN+9*$28+7
  // main::@2_87
  // [88] *(main::SCREEN+$a*$28+7) = 7 -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a*$28+7
  // main::@2_88
  // [89] *(main::SCREEN+8) = 8 -- _deref_pbuc1=vbuc2 
  lda #8
  sta SCREEN+8
  // main::@2_89
  // [90] *(main::SCREEN+1*$28+8) = 8 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1*$28+8
  // main::@2_90
  // [91] *(main::SCREEN+2*$28+8) = 8 -- _deref_pbuc1=vbuc2 
  sta SCREEN+2*$28+8
  // main::@2_91
  // [92] *(main::SCREEN+3*$28+8) = 8 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3*$28+8
  // main::@2_92
  // [93] *(main::SCREEN+4*$28+8) = 8 -- _deref_pbuc1=vbuc2 
  sta SCREEN+4*$28+8
  // main::@2_93
  // [94] *(main::SCREEN+5*$28+8) = 8 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5*$28+8
  // main::@2_94
  // [95] *(main::SCREEN+6*$28+8) = 8 -- _deref_pbuc1=vbuc2 
  sta SCREEN+6*$28+8
  // main::@2_95
  // [96] *(main::SCREEN+7*$28+8) = 8 -- _deref_pbuc1=vbuc2 
  sta SCREEN+7*$28+8
  // main::@2_96
  // [97] *(main::SCREEN+8*$28+8) = 8 -- _deref_pbuc1=vbuc2 
  sta SCREEN+8*$28+8
  // main::@2_97
  // [98] *(main::SCREEN+9*$28+8) = 8 -- _deref_pbuc1=vbuc2 
  sta SCREEN+9*$28+8
  // main::@2_98
  // [99] *(main::SCREEN+$a*$28+8) = 8 -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a*$28+8
  // main::@2_99
  // [100] *(main::SCREEN+9) = 9 -- _deref_pbuc1=vbuc2 
  lda #9
  sta SCREEN+9
  // main::@2_100
  // [101] *(main::SCREEN+1*$28+9) = 9 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1*$28+9
  // main::@2_101
  // [102] *(main::SCREEN+2*$28+9) = 9 -- _deref_pbuc1=vbuc2 
  sta SCREEN+2*$28+9
  // main::@2_102
  // [103] *(main::SCREEN+3*$28+9) = 9 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3*$28+9
  // main::@2_103
  // [104] *(main::SCREEN+4*$28+9) = 9 -- _deref_pbuc1=vbuc2 
  sta SCREEN+4*$28+9
  // main::@2_104
  // [105] *(main::SCREEN+5*$28+9) = 9 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5*$28+9
  // main::@2_105
  // [106] *(main::SCREEN+6*$28+9) = 9 -- _deref_pbuc1=vbuc2 
  sta SCREEN+6*$28+9
  // main::@2_106
  // [107] *(main::SCREEN+7*$28+9) = 9 -- _deref_pbuc1=vbuc2 
  sta SCREEN+7*$28+9
  // main::@2_107
  // [108] *(main::SCREEN+8*$28+9) = 9 -- _deref_pbuc1=vbuc2 
  sta SCREEN+8*$28+9
  // main::@2_108
  // [109] *(main::SCREEN+9*$28+9) = 9 -- _deref_pbuc1=vbuc2 
  sta SCREEN+9*$28+9
  // main::@2_109
  // [110] *(main::SCREEN+$a*$28+9) = 9 -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a*$28+9
  // main::@2_110
  // [111] *(main::SCREEN+$a) = $a -- _deref_pbuc1=vbuc2 
  lda #$a
  sta SCREEN+$a
  // main::@2_111
  // [112] *(main::SCREEN+1*$28+$a) = $a -- _deref_pbuc1=vbuc2 
  sta SCREEN+1*$28+$a
  // main::@2_112
  // [113] *(main::SCREEN+2*$28+$a) = $a -- _deref_pbuc1=vbuc2 
  sta SCREEN+2*$28+$a
  // main::@2_113
  // [114] *(main::SCREEN+3*$28+$a) = $a -- _deref_pbuc1=vbuc2 
  sta SCREEN+3*$28+$a
  // main::@2_114
  // [115] *(main::SCREEN+4*$28+$a) = $a -- _deref_pbuc1=vbuc2 
  sta SCREEN+4*$28+$a
  // main::@2_115
  // [116] *(main::SCREEN+5*$28+$a) = $a -- _deref_pbuc1=vbuc2 
  sta SCREEN+5*$28+$a
  // main::@2_116
  // [117] *(main::SCREEN+6*$28+$a) = $a -- _deref_pbuc1=vbuc2 
  sta SCREEN+6*$28+$a
  // main::@2_117
  // [118] *(main::SCREEN+7*$28+$a) = $a -- _deref_pbuc1=vbuc2 
  sta SCREEN+7*$28+$a
  // main::@2_118
  // [119] *(main::SCREEN+8*$28+$a) = $a -- _deref_pbuc1=vbuc2 
  sta SCREEN+8*$28+$a
  // main::@2_119
  // [120] *(main::SCREEN+9*$28+$a) = $a -- _deref_pbuc1=vbuc2 
  sta SCREEN+9*$28+$a
  // main::@2_120
  // [121] *(main::SCREEN+$a*$28+$a) = $a -- _deref_pbuc1=vbuc2 
  sta SCREEN+$a*$28+$a
  // main::@return
  // [122] return 
  rts
}

    // File Data Internal or Ignore

