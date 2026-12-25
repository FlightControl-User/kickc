#pragma target(rt)
// Demonstrates missing fragment _deref_pwuc1=_deref_pwuc1_plus_vwuc2
// https://gitlab.com/camelot/kickc/-/issues/435 reported by G.B.

typedef struct myStruct
{
    unsigned int a, b;
} myStruct;

void update(myStruct *s, unsigned int size)
{
    s->a += size;
}

int main(void)
{
    myStruct s;
#ifdef __RT__
    s.a = 255;
#endif
    update(&s, 1000);
#ifdef __RT__
    *(unsigned int*)0x0400 = s.a;
#endif
    return 0;
}
