  // Commodore 64 PRG executable file
.file [name="int-literals.prg", type="prg", segments="Program"]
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

  .label idx = 2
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
  // [4] call testSimpleTypes
  // [8] phi from main::@3 to testSimpleTypes [phi:main::@3->testSimpleTypes]
  jsr testSimpleTypes
  // main::@return
  // [5] return 
  rts
  // main::@2
__b2:
  // [6] *main::s#2 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (s),y
  // [7] main::s#1 = ++ main::s#2 -- pbuz1=_inc_pbuz1 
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
  // testSimpleTypes
// void testSimpleTypes()
testSimpleTypes: {

    // constants

    // variables

    // [9] call assertType
// Simple types
  // [41] phi from testSimpleTypes to assertType [phi:testSimpleTypes->assertType]
  // [41] phi idx#44 = 0 [phi:testSimpleTypes->assertType#0] -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [41] phi assertType::t2#16 = TYPEID_CHAR [phi:testSimpleTypes->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_CHAR
  // [41] phi assertType::t1#16 = TYPEID_CHAR [phi:testSimpleTypes->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_CHAR
  jsr assertType
  // [10] phi from testSimpleTypes to testSimpleTypes::@1 [phi:testSimpleTypes->testSimpleTypes::@1]
  // testSimpleTypes::@1
  // [11] call assertType
  // [41] phi from testSimpleTypes::@1 to assertType [phi:testSimpleTypes::@1->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@1->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_CHAR [phi:testSimpleTypes::@1->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_CHAR
  // [41] phi assertType::t1#16 = TYPEID_CHAR [phi:testSimpleTypes::@1->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_CHAR
  jsr assertType
  // [12] phi from testSimpleTypes::@1 to testSimpleTypes::@2 [phi:testSimpleTypes::@1->testSimpleTypes::@2]
  // testSimpleTypes::@2
  // [13] call assertType
  // [41] phi from testSimpleTypes::@2 to assertType [phi:testSimpleTypes::@2->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@2->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_SIGNED_CHAR [phi:testSimpleTypes::@2->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_SIGNED_CHAR
  // [41] phi assertType::t1#16 = TYPEID_SIGNED_CHAR [phi:testSimpleTypes::@2->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_SIGNED_CHAR
  jsr assertType
  // [14] phi from testSimpleTypes::@2 to testSimpleTypes::@3 [phi:testSimpleTypes::@2->testSimpleTypes::@3]
  // testSimpleTypes::@3
  // [15] call assertType
  // [41] phi from testSimpleTypes::@3 to assertType [phi:testSimpleTypes::@3->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@3->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_SIGNED_CHAR [phi:testSimpleTypes::@3->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_SIGNED_CHAR
  // [41] phi assertType::t1#16 = TYPEID_SIGNED_CHAR [phi:testSimpleTypes::@3->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_SIGNED_CHAR
  jsr assertType
  // [16] phi from testSimpleTypes::@3 to testSimpleTypes::@4 [phi:testSimpleTypes::@3->testSimpleTypes::@4]
  // testSimpleTypes::@4
  // [17] call assertType
  // [41] phi from testSimpleTypes::@4 to assertType [phi:testSimpleTypes::@4->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@4->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_UNSIGNED_INT [phi:testSimpleTypes::@4->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_UNSIGNED_INT
  // [41] phi assertType::t1#16 = TYPEID_UNSIGNED_INT [phi:testSimpleTypes::@4->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_UNSIGNED_INT
  jsr assertType
  // [18] phi from testSimpleTypes::@4 to testSimpleTypes::@5 [phi:testSimpleTypes::@4->testSimpleTypes::@5]
  // testSimpleTypes::@5
  // [19] call assertType
  // [41] phi from testSimpleTypes::@5 to assertType [phi:testSimpleTypes::@5->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@5->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_UNSIGNED_INT [phi:testSimpleTypes::@5->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_UNSIGNED_INT
  // [41] phi assertType::t1#16 = TYPEID_UNSIGNED_INT [phi:testSimpleTypes::@5->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_UNSIGNED_INT
  jsr assertType
  // [20] phi from testSimpleTypes::@5 to testSimpleTypes::@6 [phi:testSimpleTypes::@5->testSimpleTypes::@6]
  // testSimpleTypes::@6
  // [21] call assertType
  // [41] phi from testSimpleTypes::@6 to assertType [phi:testSimpleTypes::@6->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@6->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_UNSIGNED_INT [phi:testSimpleTypes::@6->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_UNSIGNED_INT
  // [41] phi assertType::t1#16 = TYPEID_UNSIGNED_INT [phi:testSimpleTypes::@6->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_UNSIGNED_INT
  jsr assertType
  // [22] phi from testSimpleTypes::@6 to testSimpleTypes::@7 [phi:testSimpleTypes::@6->testSimpleTypes::@7]
  // testSimpleTypes::@7
  // [23] call assertType
  // [41] phi from testSimpleTypes::@7 to assertType [phi:testSimpleTypes::@7->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@7->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_INT [phi:testSimpleTypes::@7->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_INT
  // [41] phi assertType::t1#16 = TYPEID_INT [phi:testSimpleTypes::@7->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_INT
  jsr assertType
  // [24] phi from testSimpleTypes::@7 to testSimpleTypes::@8 [phi:testSimpleTypes::@7->testSimpleTypes::@8]
  // testSimpleTypes::@8
  // [25] call assertType
  // [41] phi from testSimpleTypes::@8 to assertType [phi:testSimpleTypes::@8->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@8->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_INT [phi:testSimpleTypes::@8->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_INT
  // [41] phi assertType::t1#16 = TYPEID_INT [phi:testSimpleTypes::@8->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_INT
  jsr assertType
  // [26] phi from testSimpleTypes::@8 to testSimpleTypes::@9 [phi:testSimpleTypes::@8->testSimpleTypes::@9]
  // testSimpleTypes::@9
  // [27] call assertType
  // [41] phi from testSimpleTypes::@9 to assertType [phi:testSimpleTypes::@9->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@9->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_INT [phi:testSimpleTypes::@9->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_INT
  // [41] phi assertType::t1#16 = TYPEID_INT [phi:testSimpleTypes::@9->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_INT
  jsr assertType
  // [28] phi from testSimpleTypes::@9 to testSimpleTypes::@10 [phi:testSimpleTypes::@9->testSimpleTypes::@10]
  // testSimpleTypes::@10
  // [29] call assertType
  // [41] phi from testSimpleTypes::@10 to assertType [phi:testSimpleTypes::@10->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@10->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_UNSIGNED_LONG [phi:testSimpleTypes::@10->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_UNSIGNED_LONG
  // [41] phi assertType::t1#16 = TYPEID_UNSIGNED_LONG [phi:testSimpleTypes::@10->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_UNSIGNED_LONG
  jsr assertType
  // [30] phi from testSimpleTypes::@10 to testSimpleTypes::@11 [phi:testSimpleTypes::@10->testSimpleTypes::@11]
  // testSimpleTypes::@11
  // [31] call assertType
  // [41] phi from testSimpleTypes::@11 to assertType [phi:testSimpleTypes::@11->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@11->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_UNSIGNED_LONG [phi:testSimpleTypes::@11->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_UNSIGNED_LONG
  // [41] phi assertType::t1#16 = TYPEID_UNSIGNED_LONG [phi:testSimpleTypes::@11->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_UNSIGNED_LONG
  jsr assertType
  // [32] phi from testSimpleTypes::@11 to testSimpleTypes::@12 [phi:testSimpleTypes::@11->testSimpleTypes::@12]
  // testSimpleTypes::@12
  // [33] call assertType
  // [41] phi from testSimpleTypes::@12 to assertType [phi:testSimpleTypes::@12->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@12->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_LONG [phi:testSimpleTypes::@12->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_LONG
  // [41] phi assertType::t1#16 = TYPEID_LONG [phi:testSimpleTypes::@12->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_LONG
  jsr assertType
  // [34] phi from testSimpleTypes::@12 to testSimpleTypes::@13 [phi:testSimpleTypes::@12->testSimpleTypes::@13]
  // testSimpleTypes::@13
  // [35] call assertType
  // [41] phi from testSimpleTypes::@13 to assertType [phi:testSimpleTypes::@13->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@13->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_LONG [phi:testSimpleTypes::@13->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_LONG
  // [41] phi assertType::t1#16 = TYPEID_LONG [phi:testSimpleTypes::@13->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_LONG
  jsr assertType
  // [36] phi from testSimpleTypes::@13 to testSimpleTypes::@14 [phi:testSimpleTypes::@13->testSimpleTypes::@14]
  // testSimpleTypes::@14
  // [37] call assertType
  // [41] phi from testSimpleTypes::@14 to assertType [phi:testSimpleTypes::@14->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@14->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_LONG [phi:testSimpleTypes::@14->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_LONG
  // [41] phi assertType::t1#16 = TYPEID_LONG [phi:testSimpleTypes::@14->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_LONG
  jsr assertType
  // [38] phi from testSimpleTypes::@14 to testSimpleTypes::@15 [phi:testSimpleTypes::@14->testSimpleTypes::@15]
  // testSimpleTypes::@15
  // [39] call assertType
  // [41] phi from testSimpleTypes::@15 to assertType [phi:testSimpleTypes::@15->assertType]
  // [41] phi idx#44 = idx#20 [phi:testSimpleTypes::@15->assertType#0] -- register_copy 
  // [41] phi assertType::t2#16 = TYPEID_UNSIGNED_INT [phi:testSimpleTypes::@15->assertType#1] -- vbuyy=vbuc1 
  ldy #TYPEID_UNSIGNED_INT
  // [41] phi assertType::t1#16 = TYPEID_UNSIGNED_INT [phi:testSimpleTypes::@15->assertType#2] -- vbuxx=vbuc1 
  ldx #TYPEID_UNSIGNED_INT
  jsr assertType
  // testSimpleTypes::@return
  // [40] return 
  rts
}

    // code segment
.segment Code
  // assertType
// Check that the two passed type IDs are equal.
// Shows a letter symbolizing t1
// If they are equal the letter is green - if not it is red.
// void assertType(__register(X) char t1, __register(Y) char t2)
assertType: {

    // constants

    // variables

    // [42] if(assertType::t1#16==assertType::t2#16) goto assertType::@1 -- vbuxx_eq_vbuyy_then_la1 
  sty.z $ff
  cpx.z $ff
  beq __b1
  // assertType::@3
  // [43] COLS[idx#44] = RED -- pbuc1_derefidx_vbuz1=vbuc2 
  lda #RED
  ldy.z idx
  sta COLS,y
  // assertType::@2
__b2:
  // [44] SCREEN[idx#44] = assertType::t1#16 -- pbuc1_derefidx_vbuz1=vbuxx 
  ldy.z idx
  txa
  sta SCREEN,y
  // [45] idx#20 = ++ idx#44 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // assertType::@return
  // [46] return 
  rts
  // assertType::@1
__b1:
  // [47] COLS[idx#44] = GREEN -- pbuc1_derefidx_vbuz1=vbuc2 
  lda #GREEN
  ldy.z idx
  sta COLS,y
  jmp __b2
}

    // File Data Internal or Ignore

