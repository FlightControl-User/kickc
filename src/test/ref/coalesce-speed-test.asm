  // Commodore 64 PRG executable file
.file [name="coalesce-speed-test.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Heavy assignment coalescing test - tests speed and correctness
// Compile with: -Ocoalesce
// This program stresses the coalesce algorithm with many assignments
// and displays results on screen to verify correctness
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // print_char
// Print a single character to screen
// void print_char(__register(X) char c)
print_char: {

    // constants

    // variables

  .label print_char__1 = 2
    // [170] print_char::$5 = test_result_row#51 << 2 -- vbuaa=vbum1_rol_2 
  lda test_result_row
  asl
  asl
  // [171] print_char::$6 = print_char::$5 + test_result_row#51 -- vbuaa=vbuaa_plus_vbum1 
  clc
  adc test_result_row
  // [172] print_char::$0 = print_char::$6 << 3 -- vbuaa=vbuaa_rol_3 
  asl
  asl
  asl
  // [173] print_char::$1 = (char *) 1024 + print_char::$0 -- pbuz1=pbuc1_plus_vbuaa 
  clc
  adc #<$400
  sta.z print_char__1
  lda #>$400
  adc #0
  sta.z print_char__1+1
  // [174] print_char::$1[test_result_col#52] = print_char::c#5 -- pbuz1_derefidx_vbum2=vbuxx 
  ldy test_result_col
  txa
  sta (print_char__1),y
  // [175] test_result_col#0 = ++ test_result_col#52 -- vbum1=_inc_vbum1 
  inc test_result_col
  // [176] if(test_result_col#0<$28) goto print_char::@return -- vbum1_lt_vbuc1_then_la1 
  lda test_result_col
  cmp #$28
  bcc __breturn
  // print_char::@1
  // [177] test_result_row#0 = ++ test_result_row#51 -- vbum1=_inc_vbum1 
  inc test_result_row
  // [178] phi from print_char::@1 to print_char::@return [phi:print_char::@1->print_char::@return]
  // [178] phi test_result_row#1 = test_result_row#0 [phi:print_char::@1->print_char::@return#0] -- register_copy 
  // [178] phi test_result_col#2 = 0 [phi:print_char::@1->print_char::@return#1] -- vbum1=vbuc1 
  lda #0
  sta test_result_col
  rts
  // [178] phi from print_char to print_char::@return [phi:print_char->print_char::@return]
  // [178] phi test_result_row#1 = test_result_row#51 [phi:print_char->print_char::@return#0] -- register_copy 
  // [178] phi test_result_col#2 = test_result_col#0 [phi:print_char->print_char::@return#1] -- register_copy 
  // print_char::@return
__breturn:
  // [179] return 
  rts
}

    // code segment
.segment Code
  // print_hex_byte
// Print a hex byte value
// void print_hex_byte(__register(X) char val)
print_hex_byte: {

    // constants

    // variables

    // [117] print_hex_byte::$0 = print_hex_byte::val#10 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [118] print_hex_byte::hi#0 = print_hex_byte::$0 & $f -- vbuyy=vbuaa_band_vbuc1 
  and #$f
  tay
  // [119] print_hex_byte::lo#0 = print_hex_byte::val#10 & $f -- vbum1=vbuxx_band_vbuc1 
  lda #$f
  sax lo
  // [120] if(print_hex_byte::hi#0<$a) goto print_hex_byte::@1 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$a
  bcc __b1
  // print_hex_byte::@4
  // [121] print_hex_byte::$4 = 'a' + print_hex_byte::hi#0 -- vbuxx=vbuc1_plus_vbuyy 
  tya
  tax
  axs #-['a']
  // [122] print_char::c#1 = print_hex_byte::$4 - $a -- vbuxx=vbuxx_minus_vbuc1 
  txa
  axs #$a
  // [123] call print_char
  // [169] phi from print_hex_byte::@4 to print_char [phi:print_hex_byte::@4->print_char]
  // [169] phi print_char::c#5 = print_char::c#1 [phi:print_hex_byte::@4->print_char#0] -- register_copy 
  // [169] phi test_result_col#52 = test_result_col#104 [phi:print_hex_byte::@4->print_char#1] -- register_copy 
  // [169] phi test_result_row#51 = test_result_row#105 [phi:print_hex_byte::@4->print_char#2] -- register_copy 
  jsr print_char
  // print_hex_byte::@2
__b2:
  // [124] if(print_hex_byte::lo#0<$a) goto print_hex_byte::@3 -- vbum1_lt_vbuc1_then_la1 
  lda lo
  cmp #$a
  bcc __b3
  // print_hex_byte::@5
  // [125] print_hex_byte::$10 = 'a' + print_hex_byte::lo#0 -- vbuaa=vbuc1_plus_vbum1 
  lda #'a'
  clc
  adc lo
  // [126] print_char::c#3 = print_hex_byte::$10 - $a -- vbuxx=vbuaa_minus_vbuc1 
  tax
  axs #$a
  // [127] call print_char
  // [169] phi from print_hex_byte::@5 to print_char [phi:print_hex_byte::@5->print_char]
  // [169] phi print_char::c#5 = print_char::c#3 [phi:print_hex_byte::@5->print_char#0] -- register_copy 
  // [169] phi test_result_col#52 = test_result_col#2 [phi:print_hex_byte::@5->print_char#1] -- register_copy 
  // [169] phi test_result_row#51 = test_result_row#1 [phi:print_hex_byte::@5->print_char#2] -- register_copy 
  jsr print_char
  // print_hex_byte::@return
  // [128] return 
  rts
  // print_hex_byte::@3
__b3:
  // [129] print_char::c#2 = '0' + print_hex_byte::lo#0 -- vbuxx=vbuc1_plus_vbum1 
  lax lo
  axs #-['0']
  // [130] call print_char
  // [169] phi from print_hex_byte::@3 to print_char [phi:print_hex_byte::@3->print_char]
  // [169] phi print_char::c#5 = print_char::c#2 [phi:print_hex_byte::@3->print_char#0] -- register_copy 
  // [169] phi test_result_col#52 = test_result_col#2 [phi:print_hex_byte::@3->print_char#1] -- register_copy 
  // [169] phi test_result_row#51 = test_result_row#1 [phi:print_hex_byte::@3->print_char#2] -- register_copy 
  jsr print_char
  rts
  // print_hex_byte::@1
__b1:
  // [131] print_char::c#0 = '0' + print_hex_byte::hi#0 -- vbuxx=vbuc1_plus_vbuyy 
  tya
  tax
  axs #-['0']
  // [132] call print_char
  // [169] phi from print_hex_byte::@1 to print_char [phi:print_hex_byte::@1->print_char]
  // [169] phi print_char::c#5 = print_char::c#0 [phi:print_hex_byte::@1->print_char#0] -- register_copy 
  // [169] phi test_result_col#52 = test_result_col#104 [phi:print_hex_byte::@1->print_char#1] -- register_copy 
  // [169] phi test_result_row#51 = test_result_row#105 [phi:print_hex_byte::@1->print_char#2] -- register_copy 
  jsr print_char
  jmp __b2
.segment Data
  lo: .byte 0
}

    // code segment
.segment Code
  // print_string
// Print a string
// void print_string(__zp(4) char *str)
print_string: {

    // constants

    // variables

  .label str = 4
    // [105] phi from print_string to print_string::@1 [phi:print_string->print_string::@1]
  // [105] phi test_result_row#105 = test_result_row#120 [phi:print_string->print_string::@1#0] -- register_copy 
  // [105] phi test_result_col#104 = 0 [phi:print_string->print_string::@1#1] -- vbum1=vbuc1 
  lda #0
  sta test_result_col
  // [105] phi print_string::str#13 = print_string::str#16 [phi:print_string->print_string::@1#2] -- register_copy 
  // print_string::@1
__b1:
  // [106] if(*print_string::str#13!=0) goto print_string::@2 -- _deref_pbuz1_neq_0_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_string::@return
  // [107] return 
  rts
  // print_string::@2
__b2:
  // [108] print_char::c#4 = *print_string::str#13 -- vbuxx=_deref_pbuz1 
  ldy #0
  lda (str),y
  tax
  // [109] call print_char
  // [169] phi from print_string::@2 to print_char [phi:print_string::@2->print_char]
  // [169] phi print_char::c#5 = print_char::c#4 [phi:print_string::@2->print_char#0] -- register_copy 
  // [169] phi test_result_col#52 = test_result_col#104 [phi:print_string::@2->print_char#1] -- register_copy 
  // [169] phi test_result_row#51 = test_result_row#105 [phi:print_string::@2->print_char#2] -- register_copy 
  jsr print_char
  // print_string::@3
  // [110] print_string::str#0 = ++ print_string::str#13 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [105] phi from print_string::@3 to print_string::@1 [phi:print_string::@3->print_string::@1]
  // [105] phi test_result_row#105 = test_result_row#1 [phi:print_string::@3->print_string::@1#0] -- register_copy 
  // [105] phi test_result_col#104 = test_result_col#2 [phi:print_string::@3->print_string::@1#1] -- register_copy 
  // [105] phi print_string::str#13 = print_string::str#0 [phi:print_string::@3->print_string::@1#2] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // print_newline
// void print_newline()
print_newline: {

    // constants

    // variables

    // [112] test_result_row#10 = ++ test_result_row#61 -- vbum1=_inc_vbum1 
  inc test_result_row
  // print_newline::@return
  // [113] return 
  rts
}

    // code segment
.segment Code
  // test1_simple_chains
// Test 1: Simple variable assignment chains
// This tests if coalescer can reduce variable count
// char test1_simple_chains()
test1_simple_chains: {

    // constants
  .const a = $a
  // e should coalesce with a,b,c,d
  .const g = a+1
  .const i = g+2
  .label return = i+3

    // variables

    // test1_simple_chains::@return
  // [115] return 
  rts
}

    // code segment
.segment Code
  // test2_loop_assignments
// Test 2: Loop variable assignments
// Tests coalescing within loops
// __register(X) char test2_loop_assignments()
test2_loop_assignments: {

    // constants
  .const x = 5

    // variables

    // [134] phi from test2_loop_assignments to test2_loop_assignments::@1 [phi:test2_loop_assignments->test2_loop_assignments::@1]
  // [134] phi test2_loop_assignments::result#2 = 0 [phi:test2_loop_assignments->test2_loop_assignments::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [134] phi test2_loop_assignments::i#2 = 0 [phi:test2_loop_assignments->test2_loop_assignments::@1#1] -- vbuyy=vbuc1 
  ldy #0
  // test2_loop_assignments::@1
__b1:
  // [135] if(test2_loop_assignments::i#2<$a) goto test2_loop_assignments::@2 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$a
  bcc __b2
  // test2_loop_assignments::@return
  // [136] return 
  rts
  // test2_loop_assignments::@2
__b2:
  // [137] test2_loop_assignments::w#0 = test2_loop_assignments::x + test2_loop_assignments::i#2 -- vbuaa=vbuc1_plus_vbuyy 
  // should coalesce
  tya
  clc
  adc #x
  // [138] test2_loop_assignments::result#1 = test2_loop_assignments::result#2 + test2_loop_assignments::w#0 -- vbuxx=vbuxx_plus_vbuaa 
  stx.z $ff
  clc
  adc.z $ff
  tax
  // [139] test2_loop_assignments::i#1 = ++ test2_loop_assignments::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [134] phi from test2_loop_assignments::@2 to test2_loop_assignments::@1 [phi:test2_loop_assignments::@2->test2_loop_assignments::@1]
  // [134] phi test2_loop_assignments::result#2 = test2_loop_assignments::result#1 [phi:test2_loop_assignments::@2->test2_loop_assignments::@1#0] -- register_copy 
  // [134] phi test2_loop_assignments::i#2 = test2_loop_assignments::i#1 [phi:test2_loop_assignments::@2->test2_loop_assignments::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // test3_nested_loops
// Test 3: Nested loop coalescing
// __register(X) char test3_nested_loops()
test3_nested_loops: {

    // constants

    // variables

    // [141] phi from test3_nested_loops to test3_nested_loops::@1 [phi:test3_nested_loops->test3_nested_loops::@1]
  // [141] phi test3_nested_loops::result#2 = 0 [phi:test3_nested_loops->test3_nested_loops::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [141] phi test3_nested_loops::i#2 = 0 [phi:test3_nested_loops->test3_nested_loops::@1#1] -- vbum1=vbuc1 
  txa
  sta i
  // test3_nested_loops::@1
__b1:
  // [142] if(test3_nested_loops::i#2<5) goto test3_nested_loops::@2 -- vbum1_lt_vbuc1_then_la1 
  lda i
  cmp #5
  bcc __b4
  // test3_nested_loops::@return
  // [143] return 
  rts
  // [144] phi from test3_nested_loops::@1 to test3_nested_loops::@2 [phi:test3_nested_loops::@1->test3_nested_loops::@2]
__b4:
  // [144] phi test3_nested_loops::result#3 = test3_nested_loops::result#2 [phi:test3_nested_loops::@1->test3_nested_loops::@2#0] -- register_copy 
  // [144] phi test3_nested_loops::j#2 = 0 [phi:test3_nested_loops::@1->test3_nested_loops::@2#1] -- vbuyy=vbuc1 
  ldy #0
  // test3_nested_loops::@2
__b2:
  // [145] if(test3_nested_loops::j#2<5) goto test3_nested_loops::@3 -- vbuyy_lt_vbuc1_then_la1 
  cpy #5
  bcc __b3
  // test3_nested_loops::@4
  // [146] test3_nested_loops::i#1 = ++ test3_nested_loops::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [141] phi from test3_nested_loops::@4 to test3_nested_loops::@1 [phi:test3_nested_loops::@4->test3_nested_loops::@1]
  // [141] phi test3_nested_loops::result#2 = test3_nested_loops::result#3 [phi:test3_nested_loops::@4->test3_nested_loops::@1#0] -- register_copy 
  // [141] phi test3_nested_loops::i#2 = test3_nested_loops::i#1 [phi:test3_nested_loops::@4->test3_nested_loops::@1#1] -- register_copy 
  jmp __b1
  // test3_nested_loops::@3
__b3:
  // [147] test3_nested_loops::d#0 = test3_nested_loops::i#2 + test3_nested_loops::j#2 -- vbuaa=vbum1_plus_vbuyy 
  // should coalesce with a
  tya
  clc
  adc i
  // [148] test3_nested_loops::result#1 = test3_nested_loops::result#3 + test3_nested_loops::d#0 -- vbuxx=vbuxx_plus_vbuaa 
  stx.z $ff
  clc
  adc.z $ff
  tax
  // [149] test3_nested_loops::j#1 = ++ test3_nested_loops::j#2 -- vbuyy=_inc_vbuyy 
  iny
  // [144] phi from test3_nested_loops::@3 to test3_nested_loops::@2 [phi:test3_nested_loops::@3->test3_nested_loops::@2]
  // [144] phi test3_nested_loops::result#3 = test3_nested_loops::result#1 [phi:test3_nested_loops::@3->test3_nested_loops::@2#0] -- register_copy 
  // [144] phi test3_nested_loops::j#2 = test3_nested_loops::j#1 [phi:test3_nested_loops::@3->test3_nested_loops::@2#1] -- register_copy 
  jmp __b2
.segment Data
  i: .byte 0
}

    // code segment
.segment Code
  // test4_arithmetic
// Test 4: Arithmetic expression coalescing
// char test4_arithmetic()
test4_arithmetic: {

    // constants
  .const x = 3
  .const w = x+5
  .const u = w*2
  .const s = u+1
  .label return = s-2

    // variables

    // test4_arithmetic::@return
  // [151] return 
  rts
}

    // code segment
.segment Code
  // test5_multiple_chains
// Test 5: Multiple assignment chains
// Tests if coalescer can handle multiple non-interfering chains
// char test5_multiple_chains()
test5_multiple_chains: {

    // constants
  .const a1 = 1
  .const b1 = 2
  .const a4 = a1+1
  .const b4 = b1+2
  .label return = a4+b4

    // variables

    // test5_multiple_chains::@return
  // [153] return 
  rts
}

    // code segment
.segment Code
  // test6_conditionals
// Test 6: Conditional assignment coalescing
// char test6_conditionals()
test6_conditionals: {

    // constants
  .const x = $a
  .label return = x+1

    // variables

    // test6_conditionals::@return
  // [155] return 
  rts
}

    // code segment
.segment Code
  // test7_array_access
// Test 7: Array access with coalescing
// __register(A) char test7_array_access()
test7_array_access: {

    // constants
  .const idx = 2

    // variables

    // [156] test7_array_access::val_copy#0 = *(test7_array_access::arr+test7_array_access::idx) -- vbuaa=_deref_pbuc1 
  lda arr+idx
  // [157] test7_array_access::return#0 = test7_array_access::val_copy#0 + $a -- vbuaa=vbuaa_plus_vbuc1 
  clc
  adc #$a
  // test7_array_access::@return
  // [158] return 
  rts
.segment Data
  arr: .byte 1, 2, 3, 4, 5
}

    // code segment
.segment Code
  // test8_heavy_stress
// Test 8: Heavy nested coalescing stress test
// char test8_heavy_stress()
test8_heavy_stress: {

    // constants
  .const v0 = 7
  .label return = v0+1

    // variables

    // test8_heavy_stress::@return
  // [160] return 
  rts
}

    // code segment
.segment Code
  // test9_loop_accumulator
// Test 9: Loop with accumulator coalescing
// __register(A) char test9_loop_accumulator()
test9_loop_accumulator: {

    // constants

    // variables

    // [162] phi from test9_loop_accumulator to test9_loop_accumulator::@1 [phi:test9_loop_accumulator->test9_loop_accumulator::@1]
  // [162] phi test9_loop_accumulator::sum#2 = 0 [phi:test9_loop_accumulator->test9_loop_accumulator::@1#0] -- vbuaa=vbuc1 
  lda #0
  // [162] phi test9_loop_accumulator::i#2 = 0 [phi:test9_loop_accumulator->test9_loop_accumulator::@1#1] -- vbuxx=vbuc1 
  tax
  // test9_loop_accumulator::@1
__b1:
  // [163] if(test9_loop_accumulator::i#2<$14) goto test9_loop_accumulator::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$14
  bcc __b2
  // test9_loop_accumulator::@return
  // [164] return 
  rts
  // test9_loop_accumulator::@2
__b2:
  // [165] test9_loop_accumulator::sum#1 = test9_loop_accumulator::i#2 + test9_loop_accumulator::sum#2 -- vbuaa=vbuxx_plus_vbuaa 
  stx.z $ff
  clc
  adc.z $ff
  // [166] test9_loop_accumulator::i#1 = ++ test9_loop_accumulator::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [162] phi from test9_loop_accumulator::@2 to test9_loop_accumulator::@1 [phi:test9_loop_accumulator::@2->test9_loop_accumulator::@1]
  // [162] phi test9_loop_accumulator::sum#2 = test9_loop_accumulator::sum#1 [phi:test9_loop_accumulator::@2->test9_loop_accumulator::@1#0] -- register_copy 
  // [162] phi test9_loop_accumulator::i#2 = test9_loop_accumulator::i#1 [phi:test9_loop_accumulator::@2->test9_loop_accumulator::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // test10_expression_trees
// Test 10: Complex expression trees
// char test10_expression_trees()
test10_expression_trees: {

    // constants
  .const a = 5
  .const d = a+3
  .const f = d*2
  .const h = f-1
  .label return = h+a

    // variables

    // test10_expression_trees::@return
  // [168] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#3 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
// Clear screen
  // main::@1
__b1:
  // [2] if(main::i#3<$fa) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$fa
  bcs !__b2+
  jmp __b2
!__b2:
  // [3] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // main::@3
  // [4] call print_string
  // [104] phi from main::@3 to print_string [phi:main::@3->print_string]
  // [104] phi test_result_row#120 = 0 [phi:main::@3->print_string#0] -- vbum1=vbuc1 
  lda #0
  sta test_result_row
  // [104] phi print_string::str#16 = main::str [phi:main::@3->print_string#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_string.str
  lda #>str
  sta.z print_string.str+1
  jsr print_string
  // [5] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [6] call print_newline
  // [111] phi from main::@4 to print_newline [phi:main::@4->print_newline]
  // [111] phi test_result_row#61 = test_result_row#105 [phi:main::@4->print_newline#0] -- register_copy 
  jsr print_newline
  // [7] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [8] call print_newline
  // [111] phi from main::@5 to print_newline [phi:main::@5->print_newline]
  // [111] phi test_result_row#61 = test_result_row#10 [phi:main::@5->print_newline#0] -- register_copy 
  jsr print_newline
  // [9] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [10] call print_string
// Test 1
  // [104] phi from main::@6 to print_string [phi:main::@6->print_string]
  // [104] phi test_result_row#120 = test_result_row#10 [phi:main::@6->print_string#0] -- register_copy 
  // [104] phi print_string::str#16 = main::str1 [phi:main::@6->print_string#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_string.str
  lda #>str1
  sta.z print_string.str+1
  jsr print_string
  // [11] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [12] call test1_simple_chains
  // [114] phi from main::@7 to test1_simple_chains [phi:main::@7->test1_simple_chains]
  jsr test1_simple_chains
  // [13] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [14] call print_hex_byte
  // [116] phi from main::@8 to print_hex_byte [phi:main::@8->print_hex_byte]
  // [116] phi print_hex_byte::val#10 = test1_simple_chains::return#0 [phi:main::@8->print_hex_byte#0] -- vbuxx=vbuc1 
  ldx #test1_simple_chains.return
  jsr print_hex_byte
  // [15] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [16] call print_newline
  // [111] phi from main::@9 to print_newline [phi:main::@9->print_newline]
  // [111] phi test_result_row#61 = test_result_row#1 [phi:main::@9->print_newline#0] -- register_copy 
  jsr print_newline
  // [17] phi from main::@9 to main::@10 [phi:main::@9->main::@10]
  // main::@10
  // [18] call print_string
// Test 2
  // [104] phi from main::@10 to print_string [phi:main::@10->print_string]
  // [104] phi test_result_row#120 = test_result_row#10 [phi:main::@10->print_string#0] -- register_copy 
  // [104] phi print_string::str#16 = main::str2 [phi:main::@10->print_string#1] -- pbuz1=pbuc1 
  lda #<str2
  sta.z print_string.str
  lda #>str2
  sta.z print_string.str+1
  jsr print_string
  // [19] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [20] call test2_loop_assignments
  // [133] phi from main::@11 to test2_loop_assignments [phi:main::@11->test2_loop_assignments]
  jsr test2_loop_assignments
  // [21] test2_loop_assignments::return#2 = test2_loop_assignments::result#2
  // main::@12
  // [22] main::res2#0 = test2_loop_assignments::return#2
  // [23] print_hex_byte::val#1 = main::res2#0
  // [24] call print_hex_byte
  // [116] phi from main::@12 to print_hex_byte [phi:main::@12->print_hex_byte]
  // [116] phi print_hex_byte::val#10 = print_hex_byte::val#1 [phi:main::@12->print_hex_byte#0] -- register_copy 
  jsr print_hex_byte
  // [25] phi from main::@12 to main::@13 [phi:main::@12->main::@13]
  // main::@13
  // [26] call print_newline
  // [111] phi from main::@13 to print_newline [phi:main::@13->print_newline]
  // [111] phi test_result_row#61 = test_result_row#1 [phi:main::@13->print_newline#0] -- register_copy 
  jsr print_newline
  // [27] phi from main::@13 to main::@14 [phi:main::@13->main::@14]
  // main::@14
  // [28] call print_string
// Test 3
  // [104] phi from main::@14 to print_string [phi:main::@14->print_string]
  // [104] phi test_result_row#120 = test_result_row#10 [phi:main::@14->print_string#0] -- register_copy 
  // [104] phi print_string::str#16 = main::str3 [phi:main::@14->print_string#1] -- pbuz1=pbuc1 
  lda #<str3
  sta.z print_string.str
  lda #>str3
  sta.z print_string.str+1
  jsr print_string
  // [29] phi from main::@14 to main::@15 [phi:main::@14->main::@15]
  // main::@15
  // [30] call test3_nested_loops
  // [140] phi from main::@15 to test3_nested_loops [phi:main::@15->test3_nested_loops]
  jsr test3_nested_loops
  // [31] test3_nested_loops::return#2 = test3_nested_loops::result#2
  // main::@16
  // [32] main::res3#0 = test3_nested_loops::return#2
  // [33] print_hex_byte::val#2 = main::res3#0
  // [34] call print_hex_byte
  // [116] phi from main::@16 to print_hex_byte [phi:main::@16->print_hex_byte]
  // [116] phi print_hex_byte::val#10 = print_hex_byte::val#2 [phi:main::@16->print_hex_byte#0] -- register_copy 
  jsr print_hex_byte
  // [35] phi from main::@16 to main::@17 [phi:main::@16->main::@17]
  // main::@17
  // [36] call print_newline
  // [111] phi from main::@17 to print_newline [phi:main::@17->print_newline]
  // [111] phi test_result_row#61 = test_result_row#1 [phi:main::@17->print_newline#0] -- register_copy 
  jsr print_newline
  // [37] phi from main::@17 to main::@18 [phi:main::@17->main::@18]
  // main::@18
  // [38] call print_string
// Test 4
  // [104] phi from main::@18 to print_string [phi:main::@18->print_string]
  // [104] phi test_result_row#120 = test_result_row#10 [phi:main::@18->print_string#0] -- register_copy 
  // [104] phi print_string::str#16 = main::str4 [phi:main::@18->print_string#1] -- pbuz1=pbuc1 
  lda #<str4
  sta.z print_string.str
  lda #>str4
  sta.z print_string.str+1
  jsr print_string
  // [39] phi from main::@18 to main::@19 [phi:main::@18->main::@19]
  // main::@19
  // [40] call test4_arithmetic
  // [150] phi from main::@19 to test4_arithmetic [phi:main::@19->test4_arithmetic]
  jsr test4_arithmetic
  // [41] phi from main::@19 to main::@20 [phi:main::@19->main::@20]
  // main::@20
  // [42] call print_hex_byte
  // [116] phi from main::@20 to print_hex_byte [phi:main::@20->print_hex_byte]
  // [116] phi print_hex_byte::val#10 = test4_arithmetic::return#0 [phi:main::@20->print_hex_byte#0] -- vbuxx=vbuc1 
  ldx #test4_arithmetic.return
  jsr print_hex_byte
  // [43] phi from main::@20 to main::@21 [phi:main::@20->main::@21]
  // main::@21
  // [44] call print_newline
  // [111] phi from main::@21 to print_newline [phi:main::@21->print_newline]
  // [111] phi test_result_row#61 = test_result_row#1 [phi:main::@21->print_newline#0] -- register_copy 
  jsr print_newline
  // [45] phi from main::@21 to main::@22 [phi:main::@21->main::@22]
  // main::@22
  // [46] call print_string
// Test 5
  // [104] phi from main::@22 to print_string [phi:main::@22->print_string]
  // [104] phi test_result_row#120 = test_result_row#10 [phi:main::@22->print_string#0] -- register_copy 
  // [104] phi print_string::str#16 = main::str5 [phi:main::@22->print_string#1] -- pbuz1=pbuc1 
  lda #<str5
  sta.z print_string.str
  lda #>str5
  sta.z print_string.str+1
  jsr print_string
  // [47] phi from main::@22 to main::@23 [phi:main::@22->main::@23]
  // main::@23
  // [48] call test5_multiple_chains
  // [152] phi from main::@23 to test5_multiple_chains [phi:main::@23->test5_multiple_chains]
  jsr test5_multiple_chains
  // [49] phi from main::@23 to main::@24 [phi:main::@23->main::@24]
  // main::@24
  // [50] call print_hex_byte
  // [116] phi from main::@24 to print_hex_byte [phi:main::@24->print_hex_byte]
  // [116] phi print_hex_byte::val#10 = test5_multiple_chains::return#0 [phi:main::@24->print_hex_byte#0] -- vbuxx=vbuc1 
  ldx #test5_multiple_chains.return
  jsr print_hex_byte
  // [51] phi from main::@24 to main::@25 [phi:main::@24->main::@25]
  // main::@25
  // [52] call print_newline
  // [111] phi from main::@25 to print_newline [phi:main::@25->print_newline]
  // [111] phi test_result_row#61 = test_result_row#1 [phi:main::@25->print_newline#0] -- register_copy 
  jsr print_newline
  // [53] phi from main::@25 to main::@26 [phi:main::@25->main::@26]
  // main::@26
  // [54] call print_string
// Test 6
  // [104] phi from main::@26 to print_string [phi:main::@26->print_string]
  // [104] phi test_result_row#120 = test_result_row#10 [phi:main::@26->print_string#0] -- register_copy 
  // [104] phi print_string::str#16 = main::str6 [phi:main::@26->print_string#1] -- pbuz1=pbuc1 
  lda #<str6
  sta.z print_string.str
  lda #>str6
  sta.z print_string.str+1
  jsr print_string
  // [55] phi from main::@26 to main::@27 [phi:main::@26->main::@27]
  // main::@27
  // [56] call test6_conditionals
  // [154] phi from main::@27 to test6_conditionals [phi:main::@27->test6_conditionals]
  jsr test6_conditionals
  // [57] phi from main::@27 to main::@28 [phi:main::@27->main::@28]
  // main::@28
  // [58] call print_hex_byte
  // [116] phi from main::@28 to print_hex_byte [phi:main::@28->print_hex_byte]
  // [116] phi print_hex_byte::val#10 = test6_conditionals::return#0 [phi:main::@28->print_hex_byte#0] -- vbuxx=vbuc1 
  ldx #test6_conditionals.return
  jsr print_hex_byte
  // [59] phi from main::@28 to main::@29 [phi:main::@28->main::@29]
  // main::@29
  // [60] call print_newline
  // [111] phi from main::@29 to print_newline [phi:main::@29->print_newline]
  // [111] phi test_result_row#61 = test_result_row#1 [phi:main::@29->print_newline#0] -- register_copy 
  jsr print_newline
  // [61] phi from main::@29 to main::@30 [phi:main::@29->main::@30]
  // main::@30
  // [62] call print_string
// Test 7
  // [104] phi from main::@30 to print_string [phi:main::@30->print_string]
  // [104] phi test_result_row#120 = test_result_row#10 [phi:main::@30->print_string#0] -- register_copy 
  // [104] phi print_string::str#16 = main::str7 [phi:main::@30->print_string#1] -- pbuz1=pbuc1 
  lda #<str7
  sta.z print_string.str
  lda #>str7
  sta.z print_string.str+1
  jsr print_string
  // [63] phi from main::@30 to main::@31 [phi:main::@30->main::@31]
  // main::@31
  // [64] call test7_array_access
  jsr test7_array_access
  // [65] test7_array_access::return#2 = test7_array_access::return#0
  // main::@32
  // [66] main::res7#0 = test7_array_access::return#2
  // [67] print_hex_byte::val#6 = main::res7#0 -- vbuxx=vbuaa 
  tax
  // [68] call print_hex_byte
  // [116] phi from main::@32 to print_hex_byte [phi:main::@32->print_hex_byte]
  // [116] phi print_hex_byte::val#10 = print_hex_byte::val#6 [phi:main::@32->print_hex_byte#0] -- register_copy 
  jsr print_hex_byte
  // [69] phi from main::@32 to main::@33 [phi:main::@32->main::@33]
  // main::@33
  // [70] call print_newline
  // [111] phi from main::@33 to print_newline [phi:main::@33->print_newline]
  // [111] phi test_result_row#61 = test_result_row#1 [phi:main::@33->print_newline#0] -- register_copy 
  jsr print_newline
  // [71] phi from main::@33 to main::@34 [phi:main::@33->main::@34]
  // main::@34
  // [72] call print_string
// Test 8
  // [104] phi from main::@34 to print_string [phi:main::@34->print_string]
  // [104] phi test_result_row#120 = test_result_row#10 [phi:main::@34->print_string#0] -- register_copy 
  // [104] phi print_string::str#16 = main::str8 [phi:main::@34->print_string#1] -- pbuz1=pbuc1 
  lda #<str8
  sta.z print_string.str
  lda #>str8
  sta.z print_string.str+1
  jsr print_string
  // [73] phi from main::@34 to main::@35 [phi:main::@34->main::@35]
  // main::@35
  // [74] call test8_heavy_stress
  // [159] phi from main::@35 to test8_heavy_stress [phi:main::@35->test8_heavy_stress]
  jsr test8_heavy_stress
  // [75] phi from main::@35 to main::@36 [phi:main::@35->main::@36]
  // main::@36
  // [76] call print_hex_byte
  // [116] phi from main::@36 to print_hex_byte [phi:main::@36->print_hex_byte]
  // [116] phi print_hex_byte::val#10 = test8_heavy_stress::return#0 [phi:main::@36->print_hex_byte#0] -- vbuxx=vbuc1 
  ldx #test8_heavy_stress.return
  jsr print_hex_byte
  // [77] phi from main::@36 to main::@37 [phi:main::@36->main::@37]
  // main::@37
  // [78] call print_newline
  // [111] phi from main::@37 to print_newline [phi:main::@37->print_newline]
  // [111] phi test_result_row#61 = test_result_row#1 [phi:main::@37->print_newline#0] -- register_copy 
  jsr print_newline
  // [79] phi from main::@37 to main::@38 [phi:main::@37->main::@38]
  // main::@38
  // [80] call print_string
// Test 9
  // [104] phi from main::@38 to print_string [phi:main::@38->print_string]
  // [104] phi test_result_row#120 = test_result_row#10 [phi:main::@38->print_string#0] -- register_copy 
  // [104] phi print_string::str#16 = main::str9 [phi:main::@38->print_string#1] -- pbuz1=pbuc1 
  lda #<str9
  sta.z print_string.str
  lda #>str9
  sta.z print_string.str+1
  jsr print_string
  // [81] phi from main::@38 to main::@39 [phi:main::@38->main::@39]
  // main::@39
  // [82] call test9_loop_accumulator
  // [161] phi from main::@39 to test9_loop_accumulator [phi:main::@39->test9_loop_accumulator]
  jsr test9_loop_accumulator
  // [83] test9_loop_accumulator::return#2 = test9_loop_accumulator::sum#2
  // main::@40
  // [84] main::res9#0 = test9_loop_accumulator::return#2
  // [85] print_hex_byte::val#8 = main::res9#0 -- vbuxx=vbuaa 
  tax
  // [86] call print_hex_byte
  // [116] phi from main::@40 to print_hex_byte [phi:main::@40->print_hex_byte]
  // [116] phi print_hex_byte::val#10 = print_hex_byte::val#8 [phi:main::@40->print_hex_byte#0] -- register_copy 
  jsr print_hex_byte
  // [87] phi from main::@40 to main::@41 [phi:main::@40->main::@41]
  // main::@41
  // [88] call print_newline
  // [111] phi from main::@41 to print_newline [phi:main::@41->print_newline]
  // [111] phi test_result_row#61 = test_result_row#1 [phi:main::@41->print_newline#0] -- register_copy 
  jsr print_newline
  // [89] phi from main::@41 to main::@42 [phi:main::@41->main::@42]
  // main::@42
  // [90] call print_string
// Test 10
  // [104] phi from main::@42 to print_string [phi:main::@42->print_string]
  // [104] phi test_result_row#120 = test_result_row#10 [phi:main::@42->print_string#0] -- register_copy 
  // [104] phi print_string::str#16 = main::str10 [phi:main::@42->print_string#1] -- pbuz1=pbuc1 
  lda #<str10
  sta.z print_string.str
  lda #>str10
  sta.z print_string.str+1
  jsr print_string
  // [91] phi from main::@42 to main::@43 [phi:main::@42->main::@43]
  // main::@43
  // [92] call test10_expression_trees
  // [167] phi from main::@43 to test10_expression_trees [phi:main::@43->test10_expression_trees]
  jsr test10_expression_trees
  // [93] phi from main::@43 to main::@44 [phi:main::@43->main::@44]
  // main::@44
  // [94] call print_hex_byte
  // [116] phi from main::@44 to print_hex_byte [phi:main::@44->print_hex_byte]
  // [116] phi print_hex_byte::val#10 = test10_expression_trees::return#0 [phi:main::@44->print_hex_byte#0] -- vbuxx=vbuc1 
  ldx #test10_expression_trees.return
  jsr print_hex_byte
  // [95] phi from main::@44 to main::@45 [phi:main::@44->main::@45]
  // main::@45
  // [96] call print_newline
  // [111] phi from main::@45 to print_newline [phi:main::@45->print_newline]
  // [111] phi test_result_row#61 = test_result_row#1 [phi:main::@45->print_newline#0] -- register_copy 
  jsr print_newline
  // [97] phi from main::@45 to main::@46 [phi:main::@45->main::@46]
  // main::@46
  // [98] call print_newline
  // [111] phi from main::@46 to print_newline [phi:main::@46->print_newline]
  // [111] phi test_result_row#61 = test_result_row#10 [phi:main::@46->print_newline#0] -- register_copy 
  jsr print_newline
  // [99] phi from main::@46 to main::@47 [phi:main::@46->main::@47]
  // main::@47
  // [100] call print_string
  // [104] phi from main::@47 to print_string [phi:main::@47->print_string]
  // [104] phi test_result_row#120 = test_result_row#10 [phi:main::@47->print_string#0] -- register_copy 
  // [104] phi print_string::str#16 = main::str11 [phi:main::@47->print_string#1] -- pbuz1=pbuc1 
  lda #<str11
  sta.z print_string.str
  lda #>str11
  sta.z print_string.str+1
  jsr print_string
  // main::@return
  // [101] return 
  rts
  // main::@2
__b2:
  // [102] ((char *) 1024)[main::i#3] = $20 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #$20
  sta $400,x
  // [103] main::i#2 = ++ main::i#3 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#3 = main::i#2 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
.segment Data
  str: .text "COALESCE SPEED TEST"
  .byte 0
.segment Data
  str1: .text "T1: Simple chains = "
  .byte 0
.segment Data
  str2: .text "T2: Loop assigns = "
  .byte 0
.segment Data
  str3: .text "T3: Nested loops = "
  .byte 0
.segment Data
  str4: .text "T4: Arithmetic = "
  .byte 0
.segment Data
  str5: .text "T5: Multi chains = "
  .byte 0
.segment Data
  str6: .text "T6: Conditionals = "
  .byte 0
.segment Data
  str7: .text "T7: Array access = "
  .byte 0
.segment Data
  str8: .text "T8: Heavy stress = "
  .byte 0
.segment Data
  str9: .text "T9: Loop accumul = "
  .byte 0
.segment Data
  str10: .text "T10: Expr trees = "
  .byte 0
.segment Data
  str11: .text "ALL TESTS COMPLETE"
  .byte 0
}

    // File Data Internal or Ignore
.segment Data
  test_result_col: .byte 0
.segment Data
  test_result_row: .byte 0

