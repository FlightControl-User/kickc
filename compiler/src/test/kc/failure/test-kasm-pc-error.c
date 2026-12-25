#pragma target(c64)
// Reject the unsupported pc directive in inline KickAssembler code.

char* const TABLE = 0x2000;

char a[] = kickasm(pc TABLE) {{
    .byte 1, 2, 3
}};

void main() {
    byte* BORDER_COLOR = (char*)$d020;
    byte i=0;
    while(true) {
        *BORDER_COLOR = TABLE[i++];
    }
}

