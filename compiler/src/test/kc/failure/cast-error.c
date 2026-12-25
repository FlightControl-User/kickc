#pragma target(c64)
// Dereferencing an integer without a pointer cast must report a type mismatch.
// Reported by Paul Gardner-Stephen

void main() {
    *$d020 = $01;
}
