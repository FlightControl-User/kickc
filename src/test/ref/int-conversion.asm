  // Commodore 64 PRG executable file
.file [name="int-conversion.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests different integer literal types
  // Global constants and variables

    // constants
  .label RED = 2
  .label GREEN = 5
  .label TYPEID_CHAR = 1
  .label TYPEID_SIGNED_CHAR = 2
  .label TYPEID_UNSIGNED_INT = 3
  .label TYPEID_INT = 4
  .label TYPEID_UNSIGNED_LONG = 5
  .label TYPEID_LONG = 6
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

  .label s = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::s#2 = SCREEN [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z s
  lda #>SCREEN
  sta.z s+1
  // main::@1
__b1:
  // [2] if(main::s#2<SCREEN+$3e8) goto main::@2 -- pbuz1_lt_pbuc1_then_la1 
  lda.z s+1
  cmp #>SCREEN+$3e8
  bcc __b2
  bne !+
  lda.z s
  cmp #<SCREEN+$3e8
  bcc __b2
!:
  // [3] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // main::@3
  // [4] call testUnaryOperator
  // [10] phi from main::@3 to testUnaryOperator [phi:main::@3->testUnaryOperator]
  jsr testUnaryOperator
  // [5] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [6] call testBinaryOperator
  // [23] phi from main::@4 to testBinaryOperator [phi:main::@4->testBinaryOperator]
  jsr testBinaryOperator
  // main::@return
  // [7] return 
  rts
  // main::@2
__b2:
  // [8] *main::s#2 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (s),y
  // [9] main::s#1 = ++ main::s#2 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::s#2 = main::s#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // testUnaryOperator
// void testUnaryOperator()
testUnaryOperator: {

    // constants

    // variables

    // [11] call assertType
// Unary Operations
  // [96] phi from testUnaryOperator to assertType [phi:testUnaryOperator->assertType]
  // [96] phi idx#106 = 0 [phi:testUnaryOperator->assertType#0] -- vbuxx=vbuc1 
  ldx #0
  // [96] phi assertType::t2#42 = TYPEID_CHAR [phi:testUnaryOperator->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_CHAR
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_CHAR [phi:testUnaryOperator->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [12] phi from testUnaryOperator to testUnaryOperator::@1 [phi:testUnaryOperator->testUnaryOperator::@1]
  // testUnaryOperator::@1
  // [13] call assertType
  // [96] phi from testUnaryOperator::@1 to assertType [phi:testUnaryOperator::@1->assertType]
  // [96] phi idx#106 = idx#109 [phi:testUnaryOperator::@1->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_SIGNED_CHAR [phi:testUnaryOperator::@1->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_SIGNED_CHAR
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_SIGNED_CHAR [phi:testUnaryOperator::@1->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [14] phi from testUnaryOperator::@1 to testUnaryOperator::@2 [phi:testUnaryOperator::@1->testUnaryOperator::@2]
  // testUnaryOperator::@2
  // [15] call assertType
  // [96] phi from testUnaryOperator::@2 to assertType [phi:testUnaryOperator::@2->assertType]
  // [96] phi idx#106 = idx#109 [phi:testUnaryOperator::@2->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_INT [phi:testUnaryOperator::@2->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_INT [phi:testUnaryOperator::@2->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [16] phi from testUnaryOperator::@2 to testUnaryOperator::@3 [phi:testUnaryOperator::@2->testUnaryOperator::@3]
  // testUnaryOperator::@3
  // [17] call assertType
  // [96] phi from testUnaryOperator::@3 to assertType [phi:testUnaryOperator::@3->assertType]
  // [96] phi idx#106 = idx#109 [phi:testUnaryOperator::@3->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_INT [phi:testUnaryOperator::@3->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_INT [phi:testUnaryOperator::@3->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [18] phi from testUnaryOperator::@3 to testUnaryOperator::@4 [phi:testUnaryOperator::@3->testUnaryOperator::@4]
  // testUnaryOperator::@4
  // [19] call assertType
  // [96] phi from testUnaryOperator::@4 to assertType [phi:testUnaryOperator::@4->assertType]
  // [96] phi idx#106 = idx#109 [phi:testUnaryOperator::@4->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testUnaryOperator::@4->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testUnaryOperator::@4->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [20] phi from testUnaryOperator::@4 to testUnaryOperator::@5 [phi:testUnaryOperator::@4->testUnaryOperator::@5]
  // testUnaryOperator::@5
  // [21] call assertType
  // [96] phi from testUnaryOperator::@5 to assertType [phi:testUnaryOperator::@5->assertType]
  // [96] phi idx#106 = idx#109 [phi:testUnaryOperator::@5->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_LONG [phi:testUnaryOperator::@5->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_LONG [phi:testUnaryOperator::@5->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // testUnaryOperator::@return
  // [22] return 
  rts
}

    // code segment
.segment Code
  // testBinaryOperator
// void testBinaryOperator()
testBinaryOperator: {

    // constants

    // variables

    // [24] call assertType
// Binary Operations between unsigned byte & other types
  // [96] phi from testBinaryOperator to assertType [phi:testBinaryOperator->assertType]
  // [96] phi idx#106 = $28 [phi:testBinaryOperator->assertType#0] -- vbuxx=vbuc1 
  ldx #$28
  // [96] phi assertType::t2#42 = TYPEID_CHAR [phi:testBinaryOperator->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_CHAR
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_CHAR [phi:testBinaryOperator->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [25] phi from testBinaryOperator to testBinaryOperator::@1 [phi:testBinaryOperator->testBinaryOperator::@1]
  // testBinaryOperator::@1
  // [26] call assertType
  // [96] phi from testBinaryOperator::@1 to assertType [phi:testBinaryOperator::@1->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@1->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_CHAR [phi:testBinaryOperator::@1->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_CHAR
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_CHAR [phi:testBinaryOperator::@1->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [27] phi from testBinaryOperator::@1 to testBinaryOperator::@2 [phi:testBinaryOperator::@1->testBinaryOperator::@2]
  // testBinaryOperator::@2
  // [28] call assertType
  // [96] phi from testBinaryOperator::@2 to assertType [phi:testBinaryOperator::@2->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@2->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@2->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@2->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [29] phi from testBinaryOperator::@2 to testBinaryOperator::@3 [phi:testBinaryOperator::@2->testBinaryOperator::@3]
  // testBinaryOperator::@3
  // [30] call assertType
  // [96] phi from testBinaryOperator::@3 to assertType [phi:testBinaryOperator::@3->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@3->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_INT [phi:testBinaryOperator::@3->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_INT [phi:testBinaryOperator::@3->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [31] phi from testBinaryOperator::@3 to testBinaryOperator::@4 [phi:testBinaryOperator::@3->testBinaryOperator::@4]
  // testBinaryOperator::@4
  // [32] call assertType
  // [96] phi from testBinaryOperator::@4 to assertType [phi:testBinaryOperator::@4->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@4->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@4->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@4->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [33] phi from testBinaryOperator::@4 to testBinaryOperator::@5 [phi:testBinaryOperator::@4->testBinaryOperator::@5]
  // testBinaryOperator::@5
  // [34] call assertType
  // [96] phi from testBinaryOperator::@5 to assertType [phi:testBinaryOperator::@5->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@5->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_LONG [phi:testBinaryOperator::@5->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_LONG [phi:testBinaryOperator::@5->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // testBinaryOperator::@6
  // [35] idx#18 = ++ idx#109 -- vbuxx=_inc_vbuxx 
  inx
  // [36] call assertType
// Binary Operations between signed byte & other types
  // [96] phi from testBinaryOperator::@6 to assertType [phi:testBinaryOperator::@6->assertType]
  // [96] phi idx#106 = idx#18 [phi:testBinaryOperator::@6->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_CHAR [phi:testBinaryOperator::@6->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_CHAR
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_CHAR [phi:testBinaryOperator::@6->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [37] phi from testBinaryOperator::@6 to testBinaryOperator::@7 [phi:testBinaryOperator::@6->testBinaryOperator::@7]
  // testBinaryOperator::@7
  // [38] call assertType
  // [96] phi from testBinaryOperator::@7 to assertType [phi:testBinaryOperator::@7->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@7->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_SIGNED_CHAR [phi:testBinaryOperator::@7->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_SIGNED_CHAR
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_SIGNED_CHAR [phi:testBinaryOperator::@7->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [39] phi from testBinaryOperator::@7 to testBinaryOperator::@8 [phi:testBinaryOperator::@7->testBinaryOperator::@8]
  // testBinaryOperator::@8
  // [40] call assertType
  // [96] phi from testBinaryOperator::@8 to assertType [phi:testBinaryOperator::@8->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@8->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@8->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@8->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [41] phi from testBinaryOperator::@8 to testBinaryOperator::@9 [phi:testBinaryOperator::@8->testBinaryOperator::@9]
  // testBinaryOperator::@9
  // [42] call assertType
  // [96] phi from testBinaryOperator::@9 to assertType [phi:testBinaryOperator::@9->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@9->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_INT [phi:testBinaryOperator::@9->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_INT [phi:testBinaryOperator::@9->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [43] phi from testBinaryOperator::@9 to testBinaryOperator::@10 [phi:testBinaryOperator::@9->testBinaryOperator::@10]
  // testBinaryOperator::@10
  // [44] call assertType
  // [96] phi from testBinaryOperator::@10 to assertType [phi:testBinaryOperator::@10->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@10->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@10->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@10->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [45] phi from testBinaryOperator::@10 to testBinaryOperator::@11 [phi:testBinaryOperator::@10->testBinaryOperator::@11]
  // testBinaryOperator::@11
  // [46] call assertType
  // [96] phi from testBinaryOperator::@11 to assertType [phi:testBinaryOperator::@11->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@11->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_LONG [phi:testBinaryOperator::@11->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_LONG [phi:testBinaryOperator::@11->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // testBinaryOperator::@12
  // [47] idx#25 = ++ idx#109 -- vbuxx=_inc_vbuxx 
  inx
  // [48] call assertType
// Binary Operations between unsigned word & other types
  // [96] phi from testBinaryOperator::@12 to assertType [phi:testBinaryOperator::@12->assertType]
  // [96] phi idx#106 = idx#25 [phi:testBinaryOperator::@12->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@12->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@12->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [49] phi from testBinaryOperator::@12 to testBinaryOperator::@13 [phi:testBinaryOperator::@12->testBinaryOperator::@13]
  // testBinaryOperator::@13
  // [50] call assertType
  // [96] phi from testBinaryOperator::@13 to assertType [phi:testBinaryOperator::@13->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@13->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@13->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@13->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [51] phi from testBinaryOperator::@13 to testBinaryOperator::@14 [phi:testBinaryOperator::@13->testBinaryOperator::@14]
  // testBinaryOperator::@14
  // [52] call assertType
  // [96] phi from testBinaryOperator::@14 to assertType [phi:testBinaryOperator::@14->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@14->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@14->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@14->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [53] phi from testBinaryOperator::@14 to testBinaryOperator::@15 [phi:testBinaryOperator::@14->testBinaryOperator::@15]
  // testBinaryOperator::@15
  // [54] call assertType
  // [96] phi from testBinaryOperator::@15 to assertType [phi:testBinaryOperator::@15->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@15->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@15->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@15->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [55] phi from testBinaryOperator::@15 to testBinaryOperator::@16 [phi:testBinaryOperator::@15->testBinaryOperator::@16]
  // testBinaryOperator::@16
  // [56] call assertType
  // [96] phi from testBinaryOperator::@16 to assertType [phi:testBinaryOperator::@16->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@16->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@16->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@16->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [57] phi from testBinaryOperator::@16 to testBinaryOperator::@17 [phi:testBinaryOperator::@16->testBinaryOperator::@17]
  // testBinaryOperator::@17
  // [58] call assertType
  // [96] phi from testBinaryOperator::@17 to assertType [phi:testBinaryOperator::@17->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@17->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_LONG [phi:testBinaryOperator::@17->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_LONG [phi:testBinaryOperator::@17->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [59] phi from testBinaryOperator::@17 to testBinaryOperator::@18 [phi:testBinaryOperator::@17->testBinaryOperator::@18]
  // testBinaryOperator::@18
  // [60] call assertType
// Binary Operations between signed word & other types
  // [96] phi from testBinaryOperator::@18 to assertType [phi:testBinaryOperator::@18->assertType]
  // [96] phi idx#106 = $50 [phi:testBinaryOperator::@18->assertType#0] -- vbuxx=vbuc1 
  ldx #$50
  // [96] phi assertType::t2#42 = TYPEID_INT [phi:testBinaryOperator::@18->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_INT [phi:testBinaryOperator::@18->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [61] phi from testBinaryOperator::@18 to testBinaryOperator::@19 [phi:testBinaryOperator::@18->testBinaryOperator::@19]
  // testBinaryOperator::@19
  // [62] call assertType
  // [96] phi from testBinaryOperator::@19 to assertType [phi:testBinaryOperator::@19->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@19->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_INT [phi:testBinaryOperator::@19->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_INT [phi:testBinaryOperator::@19->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [63] phi from testBinaryOperator::@19 to testBinaryOperator::@20 [phi:testBinaryOperator::@19->testBinaryOperator::@20]
  // testBinaryOperator::@20
  // [64] call assertType
  // [96] phi from testBinaryOperator::@20 to assertType [phi:testBinaryOperator::@20->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@20->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@20->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_INT [phi:testBinaryOperator::@20->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [65] phi from testBinaryOperator::@20 to testBinaryOperator::@21 [phi:testBinaryOperator::@20->testBinaryOperator::@21]
  // testBinaryOperator::@21
  // [66] call assertType
  // [96] phi from testBinaryOperator::@21 to assertType [phi:testBinaryOperator::@21->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@21->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_INT [phi:testBinaryOperator::@21->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_INT
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_INT [phi:testBinaryOperator::@21->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [67] phi from testBinaryOperator::@21 to testBinaryOperator::@22 [phi:testBinaryOperator::@21->testBinaryOperator::@22]
  // testBinaryOperator::@22
  // [68] call assertType
  // [96] phi from testBinaryOperator::@22 to assertType [phi:testBinaryOperator::@22->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@22->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@22->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@22->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [69] phi from testBinaryOperator::@22 to testBinaryOperator::@23 [phi:testBinaryOperator::@22->testBinaryOperator::@23]
  // testBinaryOperator::@23
  // [70] call assertType
  // [96] phi from testBinaryOperator::@23 to assertType [phi:testBinaryOperator::@23->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@23->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_LONG [phi:testBinaryOperator::@23->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_LONG [phi:testBinaryOperator::@23->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // testBinaryOperator::@24
  // [71] idx#39 = ++ idx#109 -- vbuxx=_inc_vbuxx 
  inx
  // [72] call assertType
// Binary Operations between unsigned dword & other types
  // [96] phi from testBinaryOperator::@24 to assertType [phi:testBinaryOperator::@24->assertType]
  // [96] phi idx#106 = idx#39 [phi:testBinaryOperator::@24->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@24->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@24->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [73] phi from testBinaryOperator::@24 to testBinaryOperator::@25 [phi:testBinaryOperator::@24->testBinaryOperator::@25]
  // testBinaryOperator::@25
  // [74] call assertType
  // [96] phi from testBinaryOperator::@25 to assertType [phi:testBinaryOperator::@25->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@25->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@25->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@25->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [75] phi from testBinaryOperator::@25 to testBinaryOperator::@26 [phi:testBinaryOperator::@25->testBinaryOperator::@26]
  // testBinaryOperator::@26
  // [76] call assertType
  // [96] phi from testBinaryOperator::@26 to assertType [phi:testBinaryOperator::@26->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@26->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@26->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@26->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [77] phi from testBinaryOperator::@26 to testBinaryOperator::@27 [phi:testBinaryOperator::@26->testBinaryOperator::@27]
  // testBinaryOperator::@27
  // [78] call assertType
  // [96] phi from testBinaryOperator::@27 to assertType [phi:testBinaryOperator::@27->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@27->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@27->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@27->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [79] phi from testBinaryOperator::@27 to testBinaryOperator::@28 [phi:testBinaryOperator::@27->testBinaryOperator::@28]
  // testBinaryOperator::@28
  // [80] call assertType
  // [96] phi from testBinaryOperator::@28 to assertType [phi:testBinaryOperator::@28->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@28->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@28->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@28->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [81] phi from testBinaryOperator::@28 to testBinaryOperator::@29 [phi:testBinaryOperator::@28->testBinaryOperator::@29]
  // testBinaryOperator::@29
  // [82] call assertType
  // [96] phi from testBinaryOperator::@29 to assertType [phi:testBinaryOperator::@29->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@29->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@29->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@29->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // testBinaryOperator::@30
  // [83] idx#46 = ++ idx#109 -- vbuxx=_inc_vbuxx 
  inx
  // [84] call assertType
// Binary Operations between signed dword & other types
  // [96] phi from testBinaryOperator::@30 to assertType [phi:testBinaryOperator::@30->assertType]
  // [96] phi idx#106 = idx#46 [phi:testBinaryOperator::@30->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_LONG [phi:testBinaryOperator::@30->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_LONG [phi:testBinaryOperator::@30->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [85] phi from testBinaryOperator::@30 to testBinaryOperator::@31 [phi:testBinaryOperator::@30->testBinaryOperator::@31]
  // testBinaryOperator::@31
  // [86] call assertType
  // [96] phi from testBinaryOperator::@31 to assertType [phi:testBinaryOperator::@31->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@31->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_LONG [phi:testBinaryOperator::@31->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_LONG [phi:testBinaryOperator::@31->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [87] phi from testBinaryOperator::@31 to testBinaryOperator::@32 [phi:testBinaryOperator::@31->testBinaryOperator::@32]
  // testBinaryOperator::@32
  // [88] call assertType
  // [96] phi from testBinaryOperator::@32 to assertType [phi:testBinaryOperator::@32->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@32->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_LONG [phi:testBinaryOperator::@32->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_LONG [phi:testBinaryOperator::@32->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [89] phi from testBinaryOperator::@32 to testBinaryOperator::@33 [phi:testBinaryOperator::@32->testBinaryOperator::@33]
  // testBinaryOperator::@33
  // [90] call assertType
  // [96] phi from testBinaryOperator::@33 to assertType [phi:testBinaryOperator::@33->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@33->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_LONG [phi:testBinaryOperator::@33->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_LONG [phi:testBinaryOperator::@33->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [91] phi from testBinaryOperator::@33 to testBinaryOperator::@34 [phi:testBinaryOperator::@33->testBinaryOperator::@34]
  // testBinaryOperator::@34
  // [92] call assertType
  // [96] phi from testBinaryOperator::@34 to assertType [phi:testBinaryOperator::@34->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@34->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@34->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_UNSIGNED_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_UNSIGNED_LONG [phi:testBinaryOperator::@34->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // [93] phi from testBinaryOperator::@34 to testBinaryOperator::@35 [phi:testBinaryOperator::@34->testBinaryOperator::@35]
  // testBinaryOperator::@35
  // [94] call assertType
  // [96] phi from testBinaryOperator::@35 to assertType [phi:testBinaryOperator::@35->assertType]
  // [96] phi idx#106 = idx#109 [phi:testBinaryOperator::@35->assertType#0] -- register_copy 
  // [96] phi assertType::t2#42 = TYPEID_LONG [phi:testBinaryOperator::@35->assertType#1] -- vbuz1=vbuc1 
  lda #TYPEID_LONG
  sta.z assertType.t2
  // [96] phi assertType::t1#42 = TYPEID_LONG [phi:testBinaryOperator::@35->assertType#2] -- vbuyy=vbuc1 
  tay
  jsr assertType
  // testBinaryOperator::@return
  // [95] return 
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
    // [97] if(assertType::t1#42==assertType::t2#42) goto assertType::@1 -- vbuyy_eq_vbuz1_then_la1 
  tya
  cmp.z t2
  beq __b1
  // assertType::@3
  // [98] COLS[idx#106] = RED -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #RED
  sta COLS,x
  // assertType::@2
__b2:
  // [99] SCREEN[idx#106] = assertType::t1#42 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta SCREEN,x
  // [100] idx#109 = ++ idx#106 -- vbuxx=_inc_vbuxx 
  inx
  // assertType::@return
  // [101] return 
  rts
  // assertType::@1
__b1:
  // [102] COLS[idx#106] = GREEN -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #GREEN
  sta COLS,x
  jmp __b2
}

    // File Data Internal or Ignore

