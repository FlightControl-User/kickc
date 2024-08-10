#include "deploy_model.h"
#pragma lib_configure
#pragma lib_export(foo)
#pragma var_model(mem)

void foo(char* screen, char c) {
    if(*screen > 0)
        bar(screen++, c--);
}
