#pragma target(rt)
// Assign an undeclared variable - should fail gracefully
void main() {
   s = 1;
}