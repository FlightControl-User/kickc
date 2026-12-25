#pragma target(c64)
// Reject a numeric address used directly as the left side of an assignment.

void main() {
    $d020 = 0;
}

