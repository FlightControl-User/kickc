#include "deploy_model.h"
#pragma lib_configure
#pragma lib_export(bar)
#pragma var_model(zp)

void bar(char* screen, char c) {
    if(*screen > 0)
        foo(screen--, c++);
}
