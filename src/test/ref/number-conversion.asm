  // Commodore 64 PRG executable file
.file [name="number-conversion.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests conversion of numbers to correct int types
// See https://gitlab.com/camelot/kickc/issues/181
  // Global constants and variables

    // constants
  .label TYPEID_SIGNED_CHAR = 2
  .label TYPEID_INT = 4
  .label TYPEID_LONG = 6
  .label TYPEID_CHAR = 1
  .label TYPEID_UNSIGNED_INT = 3
  .label TYPEID_UNSIGNED_LONG = 5
  .label RED = 2
  .label GREEN = 5
  .label SCREEN = $400
  .label COLS = $d800

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call assertType
  // [71] phi from main to assertType [phi:main->assertType]
  // [71] phi idx#80 = 0 [phi:main->assertType#0] -- vbuxx=vbuc1 
  ldx #0
  // [71] phi assertType::t2#35 = TYPEID_SIGNED_CHAR [phi:main->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_SIGNED_CHAR
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_SIGNED_CHAR [phi:main->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call assertType
  // [71] phi from main::@1 to assertType [phi:main::@1->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@1->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_INT [phi:main::@1->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_INT [phi:main::@1->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call assertType
  // [71] phi from main::@2 to assertType [phi:main::@2->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@2->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_LONG [phi:main::@2->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_LONG [phi:main::@2->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [6] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [7] call assertType
  // [71] phi from main::@3 to assertType [phi:main::@3->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@3->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_INT [phi:main::@3->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_INT [phi:main::@3->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [8] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [9] call assertType
  // [71] phi from main::@4 to assertType [phi:main::@4->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@4->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_INT [phi:main::@4->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_INT [phi:main::@4->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [10] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [11] call assertType
  // [71] phi from main::@5 to assertType [phi:main::@5->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@5->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_LONG [phi:main::@5->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_LONG [phi:main::@5->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [12] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [13] call assertType
  // [71] phi from main::@6 to assertType [phi:main::@6->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@6->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_LONG [phi:main::@6->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_LONG [phi:main::@6->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [14] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [15] call assertType
  // [71] phi from main::@7 to assertType [phi:main::@7->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@7->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_LONG [phi:main::@7->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_LONG [phi:main::@7->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [16] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [17] call assertType
  // [71] phi from main::@8 to assertType [phi:main::@8->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@8->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_LONG [phi:main::@8->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_LONG [phi:main::@8->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [18] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [19] call assertType
  // [71] phi from main::@9 to assertType [phi:main::@9->assertType]
  // [71] phi idx#80 = $28 [phi:main::@9->assertType#0] -- vbuxx=vbuc1 
  ldx #$28
  // [71] phi assertType::t2#35 = TYPEID_CHAR [phi:main::@9->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_CHAR
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_CHAR [phi:main::@9->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [20] phi from main::@9 to main::@10 [phi:main::@9->main::@10]
  // main::@10
  // [21] call assertType
  // [71] phi from main::@10 to assertType [phi:main::@10->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@10->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_CHAR [phi:main::@10->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_CHAR
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_CHAR [phi:main::@10->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [22] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [23] call assertType
  // [71] phi from main::@11 to assertType [phi:main::@11->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@11->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_INT [phi:main::@11->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_INT [phi:main::@11->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [24] phi from main::@11 to main::@12 [phi:main::@11->main::@12]
  // main::@12
  // [25] call assertType
  // [71] phi from main::@12 to assertType [phi:main::@12->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@12->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_INT [phi:main::@12->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_INT [phi:main::@12->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [26] phi from main::@12 to main::@13 [phi:main::@12->main::@13]
  // main::@13
  // [27] call assertType
  // [71] phi from main::@13 to assertType [phi:main::@13->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@13->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@13->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_LONG [phi:main::@13->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [28] phi from main::@13 to main::@14 [phi:main::@13->main::@14]
  // main::@14
  // [29] call assertType
  // [71] phi from main::@14 to assertType [phi:main::@14->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@14->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_INT [phi:main::@14->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_INT [phi:main::@14->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [30] phi from main::@14 to main::@15 [phi:main::@14->main::@15]
  // main::@15
  // [31] call assertType
  // [71] phi from main::@15 to assertType [phi:main::@15->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@15->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_INT [phi:main::@15->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_INT [phi:main::@15->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [32] phi from main::@15 to main::@16 [phi:main::@15->main::@16]
  // main::@16
  // [33] call assertType
  // [71] phi from main::@16 to assertType [phi:main::@16->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@16->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@16->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_LONG [phi:main::@16->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [34] phi from main::@16 to main::@17 [phi:main::@16->main::@17]
  // main::@17
  // [35] call assertType
  // [71] phi from main::@17 to assertType [phi:main::@17->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@17->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@17->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_LONG [phi:main::@17->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [36] phi from main::@17 to main::@18 [phi:main::@17->main::@18]
  // main::@18
  // [37] call assertType
  // [71] phi from main::@18 to assertType [phi:main::@18->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@18->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@18->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_LONG [phi:main::@18->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [38] phi from main::@18 to main::@19 [phi:main::@18->main::@19]
  // main::@19
  // [39] call assertType
  // [71] phi from main::@19 to assertType [phi:main::@19->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@19->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@19->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_LONG [phi:main::@19->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [40] phi from main::@19 to main::@20 [phi:main::@19->main::@20]
  // main::@20
  // [41] call assertType
  // [71] phi from main::@20 to assertType [phi:main::@20->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@20->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@20->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_LONG [phi:main::@20->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [42] phi from main::@20 to main::@21 [phi:main::@20->main::@21]
  // main::@21
  // [43] call assertType
  // [71] phi from main::@21 to assertType [phi:main::@21->assertType]
  // [71] phi idx#80 = $50 [phi:main::@21->assertType#0] -- vbuxx=vbuc1 
  ldx #$50
  // [71] phi assertType::t2#35 = TYPEID_CHAR [phi:main::@21->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_CHAR
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_CHAR [phi:main::@21->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [44] phi from main::@21 to main::@22 [phi:main::@21->main::@22]
  // main::@22
  // [45] call assertType
  // [71] phi from main::@22 to assertType [phi:main::@22->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@22->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_CHAR [phi:main::@22->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_CHAR
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_CHAR [phi:main::@22->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [46] phi from main::@22 to main::@23 [phi:main::@22->main::@23]
  // main::@23
  // [47] call assertType
  // [71] phi from main::@23 to assertType [phi:main::@23->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@23->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_CHAR [phi:main::@23->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_CHAR
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_CHAR [phi:main::@23->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [48] phi from main::@23 to main::@24 [phi:main::@23->main::@24]
  // main::@24
  // [49] call assertType
  // [71] phi from main::@24 to assertType [phi:main::@24->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@24->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_INT [phi:main::@24->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_INT [phi:main::@24->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [50] phi from main::@24 to main::@25 [phi:main::@24->main::@25]
  // main::@25
  // [51] call assertType
  // [71] phi from main::@25 to assertType [phi:main::@25->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@25->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_INT [phi:main::@25->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_INT [phi:main::@25->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [52] phi from main::@25 to main::@26 [phi:main::@25->main::@26]
  // main::@26
  // [53] call assertType
  // [71] phi from main::@26 to assertType [phi:main::@26->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@26->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@26->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_LONG [phi:main::@26->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [54] phi from main::@26 to main::@27 [phi:main::@26->main::@27]
  // main::@27
  // [55] call assertType
  // [71] phi from main::@27 to assertType [phi:main::@27->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@27->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_INT [phi:main::@27->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_INT [phi:main::@27->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [56] phi from main::@27 to main::@28 [phi:main::@27->main::@28]
  // main::@28
  // [57] call assertType
  // [71] phi from main::@28 to assertType [phi:main::@28->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@28->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_INT [phi:main::@28->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_INT [phi:main::@28->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [58] phi from main::@28 to main::@29 [phi:main::@28->main::@29]
  // main::@29
  // [59] call assertType
  // [71] phi from main::@29 to assertType [phi:main::@29->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@29->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_INT [phi:main::@29->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_INT [phi:main::@29->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [60] phi from main::@29 to main::@30 [phi:main::@29->main::@30]
  // main::@30
  // [61] call assertType
  // [71] phi from main::@30 to assertType [phi:main::@30->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@30->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@30->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_LONG [phi:main::@30->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [62] phi from main::@30 to main::@31 [phi:main::@30->main::@31]
  // main::@31
  // [63] call assertType
  // [71] phi from main::@31 to assertType [phi:main::@31->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@31->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@31->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_LONG [phi:main::@31->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [64] phi from main::@31 to main::@32 [phi:main::@31->main::@32]
  // main::@32
  // [65] call assertType
  // [71] phi from main::@32 to assertType [phi:main::@32->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@32->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@32->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_LONG [phi:main::@32->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [66] phi from main::@32 to main::@33 [phi:main::@32->main::@33]
  // main::@33
  // [67] call assertType
  // [71] phi from main::@33 to assertType [phi:main::@33->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@33->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@33->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_UNSIGNED_LONG [phi:main::@33->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [68] phi from main::@33 to main::@34 [phi:main::@33->main::@34]
  // main::@34
  // [69] call assertType
  // [71] phi from main::@34 to assertType [phi:main::@34->assertType]
  // [71] phi idx#80 = idx#39 [phi:main::@34->assertType#0] -- register_copy 
  // [71] phi assertType::t2#35 = TYPEID_UNSIGNED_LONG [phi:main::@34->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [71] phi assertType::t1#35 = TYPEID_LONG [phi:main::@34->assertType#2] -- vbuyy=vbuc1 
  ldy #TYPEID_LONG
  jsr assertType
  // main::@return
  // [70] return 
  rts
}

    // code segment
.segment Code
  // assertType
// Check that the two passed type IDs are equal.
// Shows a letter symbolizing t1
// If they are equal the letter is green - if not it is red.
// void assertType(__register(Y) char t1, __zp(2) char t2)
assertType: {

    // constants

    // variables

  .label t2 = 2
    // [72] if(assertType::t1#35==assertType::t2#35) goto assertType::@1 -- vbuyy_eq_vbuz1_then_la1 
  tya
  cmp.z t2
  beq __b1
  // assertType::@3
  // [73] COLS[idx#80] = RED -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #RED
  sta COLS,x
  // assertType::@2
__b2:
  // [74] SCREEN[idx#80] = assertType::t1#35 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta SCREEN,x
  // [75] idx#39 = ++ idx#80 -- vbuxx=_inc_vbuxx 
  inx
  // assertType::@return
  // [76] return 
  rts
  // assertType::@1
__b1:
  // [77] COLS[idx#80] = GREEN -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #GREEN
  sta COLS,x
  jmp __b2
}

    // File Data Internal or Ignore

