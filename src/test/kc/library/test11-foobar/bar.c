
#pragma lib_configure
#pragma lib_export(bar)
#pragma var_model(zp)

#include "foo.ph"

void __stackcall bar(char* screen, char c) {
    if(*screen > 0)
        foo(screen--, c++);
}
