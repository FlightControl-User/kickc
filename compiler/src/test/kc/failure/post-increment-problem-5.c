#pragma target(rt)
// Post-increment expression causes  java.lang.ClassCastException: class kickc.model.values.ConstantBinary cannot be cast to class kickc.model.values.LValue
// Report an attempt to modify a constant pointer expression.

char* const SCREEN = (char*)0x0400;

void main() {
    *(SCREEN+999)++;
}
