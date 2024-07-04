#pragma encoding(screencode_mixed)
#pragma var_model(local_zp)

#pragma lib_configure
#pragma calling(__varcall)

#pragma var_model(zp)

#include "typedef_lib_types.h"

__export fdata_t data = {'a','b','c'};

char get_f1(fdata_t* f) {

    return f->f1;
}

char get_f2(fdata_t* f) {

    return f->f2;
}

