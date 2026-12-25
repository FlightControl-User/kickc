#pragma target(rt)

struct Block {
	unsigned int data;
	unsigned int next;
	unsigned int prev;
};

struct Block blocks[10];

void main() {
#ifdef __RT__
    // Give each previous block a distinct address in screen RAM.
    struct Block* previous = (struct Block*)0x0400;
    for(char j=0;j<10;j++) {
        blocks[j].prev = (unsigned int)previous;
        blocks[j].next = 0x100 + j;
        previous++;
    }
#endif
    struct Block* ptr = blocks; 
    for(char i=0;i<10;i++) {
        struct Block* ptr2; 
        ptr2 = (struct Block*)ptr->prev;
        ptr2->next = ptr->next;
        ptr++;
    }
}
