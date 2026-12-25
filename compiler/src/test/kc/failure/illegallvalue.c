#pragma target(rt)
// Reject an assignment to the expression q+1.
void main() {
    byte q=0;
    q+1=1;
}