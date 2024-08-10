
#pragma lib_configure
#pragma lib_export(foo)
#pragma var_model(mem)

#include "bar.ph"

void __stackcall foo(char* screen, char c) {
    if(*screen > 0)
        bar(screen++, c--);
}
