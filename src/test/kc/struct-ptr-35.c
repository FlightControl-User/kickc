#include <conio.h>
#include <stdlib.h>
#include <division.h>
#include <printf.h>

struct Tile {
    dword *Tiles;
    word Offset;
    byte Count;
    char Name[20];
};

dword PlayerSprites[12];
dword Enemy2Sprites[12];

struct Tile S1 = {PlayerSprites, 20, 64, "Sven" };
struct Tile S2 = {Enemy2Sprites, 50, 128, "Jesper" };
struct Tile *TileDB[2] = {&S1, &S2}; 

void main() {

    // TileDB[0] = &S1;
    // TileDB[1] = &S2;


    for(int i:0..9) {
        byte rnd = (byte)modr16u(rand(),2,0);
        asm {.byte $db}
        struct Tile *Tile = TileDB[rnd];
        printf("rnd = %d, offset = %u, name = %s\n", (int)rnd, Tile->Offset, Tile->Name);
    }
}
