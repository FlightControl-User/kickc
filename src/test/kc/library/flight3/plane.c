/* Here we use the flight_lib.asm library functions.
*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// We include the flight_lib_asm.h generated C function prototype file.
// This file contains the C function prototypes for import and usage.
#include "flight_lib_asm.h"

void main() {
    flight_init(2);
    flight_route(2, 10);
    flight_distance(2, 0X2000);
}