#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#include "typedef_lib_types.h"

#include <typedef_lib.p>
#include <print_lib.p>

#include <stdio.h>

void main() {

    clrscr();

    printf("get(1) = %s", get(1));
}
