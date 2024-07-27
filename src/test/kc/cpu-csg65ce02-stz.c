// Test the stz instruction.
#pragma cpu(csg65ce02)

__export __zp volatile unsigned char vbuz1 = 0;
__export __mem __address(0xd020) volatile unsigned char vbum1 = 0;
__export __zp volatile signed char vbsz1 = 0;
__export __mem __address(0xd020) volatile signed char vbsm1 = 0;

__export __zp volatile unsigned int vwuz1 = 0;
__export __mem __address(0xd020) volatile unsigned int vwum1 = 0;
__export __zp volatile signed int vwsz1 = 0;
__export __mem __address(0xd020) volatile signed int vwsm1 = 0;

__export __zp volatile unsigned long vduz1 = 0;
__export __mem __address(0xd020) volatile unsigned long vdum1 = 0;
__export __zp volatile signed long vdsz1 = 0;
__export __mem __address(0xd020) volatile signed long vdsm1 = 0;

struct vectors_s {
    char lo[2];
    char hi[2];
};

struct record_s {
    unsigned int n;
    unsigned long ln;
};

__export volatile struct vectors_s vectors;
__export __mem volatile struct vectors_s* p_vectors;

__export volatile struct record_s records[10];
__export volatile struct record_s* p_record;

void setvector(char i, char lo, char hi) {
    vectors.lo[i] = lo;
    vectors.hi[i] = hi;
}

void setrecord(struct record_s* p_record, unsigned int n, unsigned long ln) {
    p_record->n = n;
    p_record->ln = ln;
}

void main() {
    vectors.lo[0] = 0;
    vectors.hi[0] = 0;
    vectors.lo[1] = 0;
    vectors.hi[1] = 0;

    p_vectors = &vectors;

    setvector(0, 0, 0);
    setvector(1, 0, 0);

    p_record = records;

    setrecord(p_record, 0, 0);
    setrecord(p_record+6, 0, 0);
}

