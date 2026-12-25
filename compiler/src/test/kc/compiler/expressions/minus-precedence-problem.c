#pragma target(rt)
const unsigned char matrixSize = 8; // Preserve parentheses when folding nested subtraction in a constant initializer.
const unsigned char matrixSizeMask = 255 - (matrixSize - 1);

void main(void)
{
    *((unsigned char *)0x400) = matrixSizeMask;
}
