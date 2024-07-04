#pragma encoding(screencode_mixed)
#pragma var_model(local_zp)

#pragma lib_configure
#pragma calling(__varcall)
#pragma lib_export(get_f1, get_f2)
#pragma calling(__phicall)

#include "struct_lib_types.h"

char get_f1(struct data* d) {

    return d->f1;
}

char get_f2(struct data* d) {

    return d->f2;
}
