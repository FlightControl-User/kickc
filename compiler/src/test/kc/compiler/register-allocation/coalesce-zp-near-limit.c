#pragma target(rt)
// Coalesce/ZP stress runtime test.
//
// Goal:
// - Keep strong zero-page pressure (ssa_zp + reserved ZP range)
// - Create many short-lived copy/temporary waves that can be coalesced
// - Produce deterministic bytes in the Result segment across all runtime modes:
//   none, normal, coalesced, uplifted
//
// Correctness contract:
// - The generated runtime result bytes must be identical across modes.
// - Timing/cycle differences are informational only.

#pragma var_model(ssa_zp)
#pragma zp_reserve(1..223)

#pragma data_seg(Result)
byte RESULT[16];

#pragma data_seg(Data)

byte* const SCREEN = (byte*)0x0400;

byte row = 0;
byte col = 0;

void putc(byte ch) {
    SCREEN[row * 40 + col] = ch;
    col++;
    if(col == 40) {
        col = 0;
        row++;
    }
}

void puts(byte* txt) {
    while(*txt) {
        putc(*txt);
        txt++;
    }
}

void phex(byte v) {
    byte hi = (v >> 4) & 0x0f;
    byte lo = v & 0x0f;
    putc((hi < 10) ? ('0' + hi) : ('A' + hi - 10));
    putc((lo < 10) ? ('0' + lo) : ('A' + lo - 10));
}

void nl() {
    col = 0;
    row++;
}

byte kernel_chain(byte seed) {
    byte a0 = seed;
    byte a1 = a0;
    byte a2 = a1;
    byte a3 = a2;
    byte a4 = a3;
    byte a5 = a4;
    byte a6 = a5;
    byte a7 = a6;
    byte b0 = a7 + 3;
    byte b1 = b0;
    byte b2 = b1;
    byte b3 = b2;
    byte b4 = b3;
    byte b5 = b4;
    byte b6 = b5;
    byte b7 = b6;
    return b7;
}

byte kernel_mix(byte a, byte b, byte c) {
    byte t0 = a + b;
    byte t1 = t0 ^ c;
    byte t2 = t1 + 0x17;
    byte t3 = t2 ^ a;
    byte t4 = t3 + b;
    byte t5 = t4 ^ 0x5a;
    byte t6 = t5 + c;
    byte t7 = t6 ^ b;
    return t7;
}

byte kernel_wave(byte seed, byte round) {
    byte x0 = seed + round;
    byte x1 = x0;
    byte x2 = x1;
    byte x3 = x2;
    byte x4 = x3;
    byte x5 = x4;
    byte x6 = x5;
    byte x7 = x6;

    if(x7 & 1) {
        byte y0 = x7 + 1;
        byte y1 = y0;
        byte y2 = y1;
        byte y3 = y2;
        byte y4 = y3;
        byte y5 = y4;
        return y5;
    } else {
        byte z0 = x7 + 2;
        byte z1 = z0;
        byte z2 = z1;
        byte z3 = z2;
        byte z4 = z3;
        byte z5 = z4;
        return z5;
    }
}

void main() {
    byte i;
    byte v = 0x31;
    byte acc = 0;
    word sum = 0;

    for(i = 0; i < 16; i++) {
        byte c = kernel_chain(v + i);
        byte m = kernel_mix(c, v ^ i, (byte)(i + 0x10));
        byte w = kernel_wave(m, i);

        acc = acc ^ w;
        sum = sum + (word)w + (word)(i * 3);
        v = m ^ c ^ w;
    }

    RESULT[0] = 0xC5;
    RESULT[1] = 0x5A;
    RESULT[2] = acc;
    RESULT[3] = (byte)(sum >> 8);
    RESULT[4] = (byte)sum;
    RESULT[5] = v;
    RESULT[6] = (byte)(acc + v);
    RESULT[7] = (byte)(acc ^ (byte)sum);

    for(i = 8; i < 16; i++) {
        RESULT[i] = (byte)(RESULT[i - 8] + (i * 7));
    }

    puts((byte*)"COAL ZP TEST");
    nl();
    puts((byte*)"ACC=");
    phex(RESULT[2]);
    puts((byte*)" SUM=");
    phex(RESULT[3]);
    phex(RESULT[4]);
    puts((byte*)" V=");
    phex(RESULT[5]);
    nl();
    puts((byte*)"R0..");
    for(i = 0; i < 8; i++) {
        putc(' ');
        phex(RESULT[i]);
    }
}


