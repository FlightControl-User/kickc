#pragma target(rt)
// Heavy assignment coalescing test - tests speed and correctness
// Compile with: -Ocoalesce
// This program stresses the coalesce algorithm with many assignments
// and displays results on screen to verify correctness

#pragma var_model(mem)

#define SCREEN (byte*)0x0400
#define SCREEN_SIZE 1000

byte* screen_ptr = SCREEN;
#ifdef __RT__
// Keep row * 40 wide enough to check all ten results without overwriting earlier rows.
word test_result_row = 0;
#else
byte test_result_row = 0;
#endif
byte test_result_col = 0;

// Print a single character to screen
void print_char(byte c) {
    *(SCREEN + test_result_row * 40 + test_result_col) = c;
    test_result_col++;
    if(test_result_col >= 40) {
        test_result_col = 0;
        test_result_row++;
    }
}

// Print a hex byte value
void print_hex_byte(byte val) {
    byte hi = (val >> 4) & 0xf;
    byte lo = val & 0xf;

    if(hi < 10) print_char('0' + hi);
    else print_char('a' + hi - 10);

    if(lo < 10) print_char('0' + lo);
    else print_char('a' + lo - 10);
}

// Print a string
void print_string(byte* str) {
    while(*str != 0) {
        print_char(*str);
        str++;
    }
}

void print_newline() {
    test_result_col = 0;
    test_result_row++;
}

// Test 1: Simple variable assignment chains
// This tests if coalescer can reduce variable count
byte test1_simple_chains() {
    byte a = 10;
    byte b = a;       // b should coalesce with a
    byte c = b;       // c should coalesce with a,b
    byte d = c;       // d should coalesce with a,b,c
    byte e = d;       // e should coalesce with a,b,c,d
    byte f = e + 1;
    byte g = f;
    byte h = g + 2;
    byte i = h;
    byte j = i + 3;

    return j;
}

// Test 2: Loop variable assignments
// Tests coalescing within loops
byte test2_loop_assignments() {
    byte result = 0;
    byte x = 5;

    for(byte i = 0; i < 10; i++) {
        byte y = x;        // should coalesce
        byte z = y + i;    // should coalesce
        byte w = z;        // should coalesce
        result = result + w;
    }

    return result;
}

// Test 3: Nested loop coalescing
byte test3_nested_loops() {
    byte result = 0;

    for(byte i = 0; i < 5; i++) {
        byte a = i;
        for(byte j = 0; j < 5; j++) {
            byte b = a;     // should coalesce with a
            byte c = b + j; // should coalesce
            byte d = c;     // should coalesce with c
            result = result + d;
        }
    }

    return result;
}

// Test 4: Arithmetic expression coalescing
byte test4_arithmetic() {
    byte x = 3;
    byte y = x;
    byte z = y + 5;
    byte w = z;
    byte v = w * 2;
    byte u = v;
    byte t = u + 1;
    byte s = t;
    byte r = s - 2;
    byte q = r;

    return q;
}

// Test 5: Multiple assignment chains
// Tests if coalescer can handle multiple non-interfering chains
byte test5_multiple_chains() {
    byte a1 = 1;
    byte a2 = a1;
    byte a3 = a2;
    byte a4 = a3 + 1;

    byte b1 = 2;
    byte b2 = b1;
    byte b3 = b2;
    byte b4 = b3 + 2;

    return a4 + b4;
}

// Test 6: Conditional assignment coalescing
byte test6_conditionals() {
    byte x = 10;
    byte y = x;
    byte z = y;

    if(x > 5) {
        byte w = z;
        byte v = w + 1;
        return v;
    } else {
        byte w = z;
        byte v = w + 2;
        return v;
    }
}

// Test 7: Array access with coalescing
byte test7_array_access() {
    byte arr[5] = {1, 2, 3, 4, 5};
    byte idx = 2;
    byte idx_copy = idx;
    byte val = arr[idx_copy];
    byte val_copy = val;
    byte result = val_copy + 10;

    return result;
}

// Test 8: Heavy nested coalescing stress test
byte test8_heavy_stress() {
    byte v0 = 7;
    byte v1 = v0;
    byte v2 = v1;
    byte v3 = v2;
    byte v4 = v3;
    byte v5 = v4;
    byte v6 = v5;
    byte v7 = v6;
    byte v8 = v7;
    byte v9 = v8;
    byte v10 = v9;
    byte v11 = v10;
    byte v12 = v11 + 1;
    byte v13 = v12;
    byte v14 = v13;
    byte v15 = v14;

    return v15;
}

// Test 9: Loop with accumulator coalescing
byte test9_loop_accumulator() {
    byte sum = 0;
    byte temp = 0;

    for(byte i = 0; i < 20; i++) {
        temp = i;
        byte temp2 = temp;
        byte temp3 = temp2 + sum;
        sum = temp3;
    }

    return sum;
}

// Test 10: Complex expression trees
byte test10_expression_trees() {
    byte a = 5;
    byte b = a;
    byte c = b + 3;
    byte d = c;
    byte e = d * 2;
    byte f = e;
    byte g = f - 1;
    byte h = g;
    byte i = h + a;
    byte j = i;

    return j;
}

void main() {
    byte i;

    // Clear screen
    for(i = 0; i < 250; i++) {
        *(SCREEN + i) = 0x20;
    }

    test_result_row = 0;
    test_result_col = 0;

    print_string("COALESCE SPEED TEST");
    print_newline();
    print_newline();

    // Test 1
    print_string("T1: Simple chains = ");
    byte res1 = test1_simple_chains();
    print_hex_byte(res1);
    print_newline();

    // Test 2
    print_string("T2: Loop assigns = ");
    byte res2 = test2_loop_assignments();
    print_hex_byte(res2);
    print_newline();

    // Test 3
    print_string("T3: Nested loops = ");
    byte res3 = test3_nested_loops();
    print_hex_byte(res3);
    print_newline();

    // Test 4
    print_string("T4: Arithmetic = ");
    byte res4 = test4_arithmetic();
    print_hex_byte(res4);
    print_newline();

    // Test 5
    print_string("T5: Multi chains = ");
    byte res5 = test5_multiple_chains();
    print_hex_byte(res5);
    print_newline();

    // Test 6
    print_string("T6: Conditionals = ");
    byte res6 = test6_conditionals();
    print_hex_byte(res6);
    print_newline();

    // Test 7
    print_string("T7: Array access = ");
    byte res7 = test7_array_access();
    print_hex_byte(res7);
    print_newline();

    // Test 8
    print_string("T8: Heavy stress = ");
    byte res8 = test8_heavy_stress();
    print_hex_byte(res8);
    print_newline();

    // Test 9
    print_string("T9: Loop accumul = ");
    byte res9 = test9_loop_accumulator();
    print_hex_byte(res9);
    print_newline();

    // Test 10
    print_string("T10: Expr trees = ");
    byte res10 = test10_expression_trees();
    print_hex_byte(res10);
    print_newline();

    print_newline();
    print_string("ALL TESTS COMPLETE");
}

