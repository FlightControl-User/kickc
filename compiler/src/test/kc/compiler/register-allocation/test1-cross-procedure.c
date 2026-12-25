#pragma target(rt)
// Compile with -Onouplift and -Ocoalesce to get the coalesced variables var1 and var2.

#pragma var_model(mem)

__export char* screen = (char*)0x0400;

void foo1(char var1) {
    *screen++ = var1;
}

void foo2(char var2) {
    *screen++ = var2;
}

void main() {
    screen = (char*)0x0400;

    foo1(1);
    foo2(2);
    foo1(3);
    foo2(4);
}