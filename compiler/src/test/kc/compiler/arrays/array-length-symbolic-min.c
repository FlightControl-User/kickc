#pragma target(rt)
// Illustrates symbolic array lengths

const byte SZ = 15;
#ifdef __RT__
// The symbolic range below includes both endpoints.
byte items[SZ+1];
#else
byte items[SZ];
#endif

// Fills the array item by item with $is, where i is the item# and s is the sub#
void main() {
    byte* cur_item = items;
    for( byte sub: 0..SZ) {
        cur_item[sub] = sub;
    }
}