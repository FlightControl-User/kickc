#pragma target(rt)
// Test MAKELONG4()

#ifdef __RT__
// Exercise all four byte positions within the RT instruction budget.
#define LOOP_COUNT 10
#else
#define LOOP_COUNT 100
#endif

void main() {
    unsigned long* const SCREEN = (unsigned int*)0x0400;
    for(char lolo=0;lolo<LOOP_COUNT;lolo++)
        for(char lohi=0;lohi<LOOP_COUNT;lohi++)
            for(char hilo=0;hilo<LOOP_COUNT;hilo++)
                for(char hihi=0;hihi<LOOP_COUNT;hihi++)
                    *SCREEN = MAKELONG4(hihi, hilo, lohi, lolo);
}
