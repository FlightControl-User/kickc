// Post-increment expression causes  java.lang.ClassCastException: class dk.camelot64.kickc.model.values.ConstantBinary cannot be cast to class dk.camelot64.kickc.model.values.LValue
// Report an attempt to modify a constant pointer expression.

char* const SCREEN = (char*)0x0400;

void main() {
    *(SCREEN+999)++;
}
