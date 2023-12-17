/* Testing an export library flight_lib.asm file generation.

   The result of this compile should result in:
     - A new flight_lib.asm file created in the compiler output directory.
     - A new flight_lib_asm.h file created in the compiler output directory.
*/

#pragma encoding(screencode_mixed)
#pragma var_model(zp)

// Register the compilation as an calc.asm export library output artefact.
// There is no main() function!
#pragma asm_library

// Register the exported procedures that should be included in the calc.asm export library.
#pragma calling(__stackcall)
#pragma asm_export(flight_init)
#pragma calling(__varcall)
#pragma asm_export(flight_route, flight_distance)
#pragma calling(__phicall)

struct flight {
  char flightno;
  char direction;
  char distance;
  unsigned int x, y;
};

struct flight flights[8];

void flight_init(char flightno) {
    flights[flightno].x = 0x8000;
    flights[flightno].y = 0x8000;
}

void flight_route(char flightno, char direction) {
    flights[flightno].direction = direction;
}

void flight_distance(char flightno, unsigned int distance) {
    flights[flightno].distance = distance;
}

void flight_display() {

}

void flight_calculate() {

}
