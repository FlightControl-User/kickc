#pragma target(rt)
// Report a type mismatch when initializing an int from the unknown member per->qwe.

struct Person {
    char id;
    char age;
};

void main() {
    struct Person* per;
    int x = per->qwe;
}


