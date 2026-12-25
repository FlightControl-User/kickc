#pragma target(rt)
byte* SCREEN= (char*)$400; // Check that repeated calls reset the character position to the updated line offset.
byte line = $40;
byte ch = line;

void main() {
    ln();
    ch++;
    ln();
    ch++;
    ln();
    *SCREEN = ch;
    *(SCREEN+40) = line;
}

void ln() {
    line = line + $2;
    ch = line;
}





