// Tests a return value from a library function.

#pragma encoding(screencode_mixed)
#pragma var_model(zp)


#include "library_return.h"

// Linkage
#pragma link("library.ld")

__export char test = 0;

void main() {

    test = return_1(10);
    test = return_2(20);
}
