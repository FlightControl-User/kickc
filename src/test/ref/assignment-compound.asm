  // Commodore 64 PRG executable file
.file [name="assignment-compound.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test compound assignment operators
  // Global constants and variables

    // constants
  .label GREEN = 5
  .label RED = 2
  .label screen1 = $400
  .label cols = $d800
  .label screen2 = screen1+$28

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call test
//3
  // [23] phi from main to test [phi:main->test]
  // [23] phi test::i#11 = 0 [phi:main->test#0] -- vbuxx=vbuc1 
  ldx #0
  // [23] phi test::a#11 = 3 [phi:main->test#1] -- vbuz1=vbuc1 
  lda #3
  sta.z test.a
  jsr test
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call test
//4
  // [23] phi from main::@1 to test [phi:main::@1->test]
  // [23] phi test::i#11 = 1 [phi:main::@1->test#0] -- vbuxx=vbuc1 
  ldx #1
  // [23] phi test::a#11 = 3+1 [phi:main::@1->test#1] -- vbuz1=vbuc1 
  lda #3+1
  sta.z test.a
  jsr test
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call test
//3
  // [23] phi from main::@2 to test [phi:main::@2->test]
  // [23] phi test::i#11 = 2 [phi:main::@2->test#0] -- vbuxx=vbuc1 
  ldx #2
  // [23] phi test::a#11 = 3+1-1 [phi:main::@2->test#1] -- vbuz1=vbuc1 
  lda #3+1-1
  sta.z test.a
  jsr test
  // [6] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [7] call test
//18
  // [23] phi from main::@3 to test [phi:main::@3->test]
  // [23] phi test::i#11 = 3 [phi:main::@3->test#0] -- vbuxx=vbuc1 
  ldx #3
  // [23] phi test::a#11 = 3+1-1*6 [phi:main::@3->test#1] -- vbuz1=vbuc1 
  lda #(3+1-1)*6
  sta.z test.a
  jsr test
  // [8] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [9] call test
//9
  // [23] phi from main::@4 to test [phi:main::@4->test]
  // [23] phi test::i#11 = 4 [phi:main::@4->test#0] -- vbuxx=vbuc1 
  ldx #4
  // [23] phi test::a#11 = 3+1-1*6/2 [phi:main::@4->test#1] -- vbuz1=vbuc1 
  lda #(3+1-1)*6/2
  sta.z test.a
  jsr test
  // [10] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [11] call test
//1
  // [23] phi from main::@5 to test [phi:main::@5->test]
  // [23] phi test::i#11 = 5 [phi:main::@5->test#0] -- vbuxx=vbuc1 
  ldx #5
  // [23] phi test::a#11 = 3+1-1*6/2&2-1 [phi:main::@5->test#1] -- vbuz1=vbuc1 
  lda #(3+1-1)*6/2&2-1
  sta.z test.a
  jsr test
  // [12] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [13] call test
//4
  // [23] phi from main::@6 to test [phi:main::@6->test]
  // [23] phi test::i#11 = 6 [phi:main::@6->test#0] -- vbuxx=vbuc1 
  ldx #6
  // [23] phi test::a#11 = 3+1-1*6/2&2-1<<2 [phi:main::@6->test#1] -- vbuz1=vbuc1 
  lda #((3+1-1)*6/2&2-1)<<2
  sta.z test.a
  jsr test
  // [14] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [15] call test
//2
  // [23] phi from main::@7 to test [phi:main::@7->test]
  // [23] phi test::i#11 = 7 [phi:main::@7->test#0] -- vbuxx=vbuc1 
  ldx #7
  // [23] phi test::a#11 = 3+1-1*6/2&2-1<<2>>1 [phi:main::@7->test#1] -- vbuz1=vbuc1 
  lda #((3+1-1)*6/2&2-1)<<2>>1
  sta.z test.a
  jsr test
  // [16] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [17] call test
//4
  // [23] phi from main::@8 to test [phi:main::@8->test]
  // [23] phi test::i#11 = 8 [phi:main::@8->test#0] -- vbuxx=vbuc1 
  ldx #8
  // [23] phi test::a#11 = 3+1-1*6/2&2-1<<2>>1^6 [phi:main::@8->test#1] -- vbuz1=vbuc1 
  lda #((3+1-1)*6/2&2-1)<<2>>1^6
  sta.z test.a
  jsr test
  // [18] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [19] call test
//5
  // [23] phi from main::@9 to test [phi:main::@9->test]
  // [23] phi test::i#11 = 9 [phi:main::@9->test#0] -- vbuxx=vbuc1 
  ldx #9
  // [23] phi test::a#11 = 3+1-1*6/2&2-1<<2>>1^6|1 [phi:main::@9->test#1] -- vbuz1=vbuc1 
  lda #((3+1-1)*6/2&2-1)<<2>>1^6|1
  sta.z test.a
  jsr test
  // [20] phi from main::@9 to main::@10 [phi:main::@9->main::@10]
  // main::@10
  // [21] call test
//1
  // [23] phi from main::@10 to test [phi:main::@10->test]
  // [23] phi test::i#11 = $a [phi:main::@10->test#0] -- vbuxx=vbuc1 
  ldx #$a
  // [23] phi test::a#11 = 3+1-1*6/2&2-1<<2>>1^6|1&1 [phi:main::@10->test#1] -- vbuz1=vbuc1 
  lda #(((3+1-1)*6/2&2-1)<<2>>1^6|1)&1
  sta.z test.a
  jsr test
  // main::@return
  // [22] return 
  rts
}

    // code segment
.segment Code
  // test
// void test(__register(X) char i, __zp(2) char a)
test: {

    // constants

    // variables

  .label a = 2
    // [24] screen1[test::i#11] = test::a#11 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z a
  sta screen1,x
  // [25] screen2#0[test::i#11] = ref[test::i#11] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda ref,x
  sta screen2,x
  // [26] if(ref[test::i#11]==test::a#11) goto test::@1 -- pbuc1_derefidx_vbuxx_eq_vbuz1_then_la1 
  lda ref,x
  cmp.z a
  beq __b1
  // test::@2
  // [27] cols[test::i#11] = RED -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #RED
  sta cols,x
  // test::@return
  // [28] return 
  rts
  // test::@1
__b1:
  // [29] cols[test::i#11] = GREEN -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #GREEN
  sta cols,x
  rts
}

    // File Data Internal or Ignore
.segment Data
  ref: .byte 3, 4, 3, $12, 9, 1, 4, 2, 4, 5, 1, 0

