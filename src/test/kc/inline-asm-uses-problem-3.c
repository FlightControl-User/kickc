// Demonstrates problem with inline ASM usages - and early-detect constants
// zp2 should be forced to live at address $fc - but is identified to be constant by Pass1EarlyConstantIdentification

void main() {
    asm_call('A');
    asm_call('B');
}

inline void asm_call(char param) {
    asm {
        lda param
        sta $28
    }
}