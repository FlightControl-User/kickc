#pragma target(rt)
// Test inline KickAssembler code

void main() {
    while(true) {
        // KickAsm inline code
        kickasm {{
            inc $d020
        }}
#ifdef __RT__
        break;
#endif
    }
}

// KickAsm data initializer
__export char A[] = kickasm {{
    .byte 1, 2, 3
}};
