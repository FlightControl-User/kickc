#pragma target(rt)
// Heavy assignment-coalesce stress program.
// Intentionally creates many copy assignments and non-overlapping temporaries
// so Pass4MemoryCoalesceAssignment has a large candidate space.
//
// Suggested compile flags for maximum stress:
//   -Ocoalesce -Onouplift

#pragma var_model(mem)

#define SCREEN ((byte*)0x0400)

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

void nl() {
    col = 0;
    row++;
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
    if(hi < 10)
        putc('0' + hi);
    else
        putc('a' + hi - 10);

    if(lo < 10)
        putc('0' + lo);
    else
        putc('a' + lo - 10);
}

byte kernel_linear(byte seed) {
    byte a00 = seed;
    byte a01 = a00;
    byte a02 = a01;
    byte a03 = a02;
    byte a04 = a03;
    byte a05 = a04;
    byte a06 = a05;
    byte a07 = a06;
    byte a08 = a07;
    byte a09 = a08;
    byte a10 = a09;
    byte a11 = a10;
    byte a12 = a11;
    byte a13 = a12;
    byte a14 = a13;
    byte a15 = a14;
    byte a16 = a15;
    byte a17 = a16;
    byte a18 = a17;
    byte a19 = a18;
    byte a20 = a19;
    byte a21 = a20;
    byte a22 = a21;
    byte a23 = a22;
    byte a24 = a23;
    byte a25 = a24;
    byte a26 = a25;
    byte a27 = a26;
    byte a28 = a27;
    byte a29 = a28;
    byte a30 = a29;
    byte a31 = a30;

    byte b00 = a31 + 3;
    byte b01 = b00;
    byte b02 = b01;
    byte b03 = b02;
    byte b04 = b03;
    byte b05 = b04;
    byte b06 = b05;
    byte b07 = b06;
    byte b08 = b07;
    byte b09 = b08;
    byte b10 = b09;
    byte b11 = b10;
    byte b12 = b11;
    byte b13 = b12;
    byte b14 = b13;
    byte b15 = b14;
    byte b16 = b15;
    byte b17 = b16;
    byte b18 = b17;
    byte b19 = b18;
    byte b20 = b19;
    byte b21 = b20;
    byte b22 = b21;
    byte b23 = b22;
    byte b24 = b23;
    byte b25 = b24;
    byte b26 = b25;
    byte b27 = b26;
    byte b28 = b27;
    byte b29 = b28;
    byte b30 = b29;
    byte b31 = b30;

    return b31;
}

byte kernel_branch_mix(byte seed, byte twist) {
    byte x00 = seed + twist;
    byte x01 = x00;
    byte x02 = x01;
    byte x03 = x02;
    byte x04 = x03;
    byte x05 = x04;
    byte x06 = x05;
    byte x07 = x06;
    byte x08 = x07;
    byte x09 = x08;
    byte x10 = x09;
    byte x11 = x10;
    byte x12 = x11;
    byte x13 = x12;
    byte x14 = x13;
    byte x15 = x14;

    if(x15 & 1) {
        byte y00 = x15 + 1;
        byte y01 = y00;
        byte y02 = y01;
        byte y03 = y02;
        byte y04 = y03;
        byte y05 = y04;
        byte y06 = y05;
        byte y07 = y06;
        byte y08 = y07;
        byte y09 = y08;
        byte y10 = y09;
        byte y11 = y10;
        byte y12 = y11;
        byte y13 = y12;
        byte y14 = y13;
        byte y15 = y14;
        return y15;
    } else {
        byte z00 = x15 + 2;
        byte z01 = z00;
        byte z02 = z01;
        byte z03 = z02;
        byte z04 = z03;
        byte z05 = z04;
        byte z06 = z05;
        byte z07 = z06;
        byte z08 = z07;
        byte z09 = z08;
        byte z10 = z09;
        byte z11 = z10;
        byte z12 = z11;
        byte z13 = z12;
        byte z14 = z13;
        byte z15 = z14;
        return z15;
    }
}

byte kernel_cross_copy(byte seed) {
    byte p00 = seed;
    byte q00 = p00;
    byte r00 = q00;

    byte p01 = r00 + 1;
    byte q01 = p01;
    byte r01 = q01;

    byte p02 = r01 + 2;
    byte q02 = p02;
    byte r02 = q02;

    byte p03 = r02 + 3;
    byte q03 = p03;
    byte r03 = q03;

    byte p04 = r03 + 4;
    byte q04 = p04;
    byte r04 = q04;

    byte p05 = r04 + 5;
    byte q05 = p05;
    byte r05 = q05;

    byte p06 = r05 + 6;
    byte q06 = p06;
    byte r06 = q06;

    byte p07 = r06 + 7;
    byte q07 = p07;
    byte r07 = q07;

    byte p08 = r07 + 8;
    byte q08 = p08;
    byte r08 = q08;

    byte p09 = r08 + 9;
    byte q09 = p09;
    byte r09 = q09;

    byte p10 = r09 + 10;
    byte q10 = p10;
    byte r10 = q10;

    byte p11 = r10 + 11;
    byte q11 = p11;
    byte r11 = q11;

    byte p12 = r11 + 12;
    byte q12 = p12;
    byte r12 = q12;

    byte p13 = r12 + 13;
    byte q13 = p13;
    byte r13 = q13;

    byte p14 = r13 + 14;
    byte q14 = p14;
    byte r14 = q14;

    byte p15 = r14 + 15;
    byte q15 = p15;
    byte r15 = q15;

    byte m0 = r15 ^ 0x5a;
    byte m1 = m0;
    byte m2 = m1;
    byte m3 = m2;
    byte m4 = m3;
    byte m5 = m4;
    byte m6 = m5;
    byte m7 = m6;

    return m7;
}

byte kernel_wide(byte seed, byte salt) {
    byte a0 = seed + salt;
    byte a1 = a0;
    byte a2 = a1;
    byte a3 = a2;
    byte a4 = a3;
    byte a5 = a4;
    byte a6 = a5;
    byte a7 = a6;

    byte b0 = a7 + 1;
    byte b1 = b0;
    byte b2 = b1;
    byte b3 = b2;
    byte b4 = b3;
    byte b5 = b4;
    byte b6 = b5;
    byte b7 = b6;

    byte c0 = b7 + 1;
    byte c1 = c0;
    byte c2 = c1;
    byte c3 = c2;
    byte c4 = c3;
    byte c5 = c4;
    byte c6 = c5;
    byte c7 = c6;

    byte d0 = c7 + 1;
    byte d1 = d0;
    byte d2 = d1;
    byte d3 = d2;
    byte d4 = d3;
    byte d5 = d4;
    byte d6 = d5;
    byte d7 = d6;

    byte e0 = d7 + 1;
    byte e1 = e0;
    byte e2 = e1;
    byte e3 = e2;
    byte e4 = e3;
    byte e5 = e4;
    byte e6 = e5;
    byte e7 = e6;

    byte f0 = e7 + 1;
    byte f1 = f0;
    byte f2 = f1;
    byte f3 = f2;
    byte f4 = f3;
    byte f5 = f4;
    byte f6 = f5;
    byte f7 = f6;

    return f7;
}

void main() {
    byte i;
    byte s0 = 0;
    byte s1 = 0;
    byte s2 = 0;
    byte s3 = 0;

    for(i = 0; i < 240; i++) {
        SCREEN[i] = 0x20;
    }

    for(i = 0; i < 96; i++) {
        byte t0 = kernel_linear(i);
        byte t1 = kernel_branch_mix(t0, i ^ 0x33);
        byte t2 = kernel_cross_copy(t1 ^ i);
        byte t3 = kernel_wide(t2, i + 7);
        s0 = s0 + t0;
        s1 = s1 + t1;
        s2 = s2 + t2;
        s3 = s3 + t3;
    }

    puts("COALESCE LONG PHASE");
    nl();
    puts("Expect compile coalesce to work hard");
    nl();
    nl();

    puts("S0=");
    phex(s0);
    puts(" S1=");
    phex(s1);
    nl();

    puts("S2=");
    phex(s2);
    puts(" S3=");
    phex(s3);
    nl();

    puts("MIX=");
    phex((s0 ^ s1) + (s2 ^ s3));
    nl();

    puts("DONE");
}


