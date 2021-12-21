// Demonstrating the heap manager in a graphical way

#pragma var_model(mem)

#include <stdio.h>
#include <string.h>
#include <cx16.h>
#include <cx16-heap.h>
#include <cx16-vera.h>
#include <cx16-bitmap.h>
#include <division.h>

void plot_block(word x, word y, word size, byte color) {
	for(unsigned int s=0; s<size; s++) {
		bitmap_plot(x, y, color);
		x++;
		if(x >= 256) {
			x=0;
			y++;
		}
	}
}

void plot_handle(heap_handle handle, word size, byte color) {

	word y = (word)div16u(handle, 256);
	word x = rem16u;
	plot_block(x, y, size, color);
}

void main() {

	// We are going to use only the kernal on the X16.
    cx16_brom_bank_set(CX16_ROM_KERNAL);

    cx16_cpy_vram_from_vram(1, 0xF000, 0, 0xF800, 256*8); // We copy the 128 character set of 8 bytes each.
    vera_layer_mode_tile(1, 0x14000, 0x1F000, 128, 64, 8, 8, 1);

    vera_layer_mode_bitmap(0, (dword)0x00000, 320, 2);

    screenlayer(1);
    textcolor(WHITE);
    bgcolor(BLACK);
    clrscr();

    gotoxy(0,54);
    printf("Vera in bitmap mode,\n");
    printf("color depth 2 bits per pixel.\n");


    gotoxy(0,59);
    textcolor(YELLOW);
    printf("press a key ...");
	while(!getin());

    bitmap_init(0, 0x00000);
    bitmap_clear();
	vera_layer_show(0);

    gotoxy(0,54);
    printf("Vera in bitmap mode,\n");
    printf("color depth 2 bits per pixel.\n");


	byte s1 = 0; // Heap Segment 0, we have 16 of them ...

	heap_address ha1 = heap_segment_bram(
		s1,
		cx16_bram_pack(1, (cx16_ptr)0xA000),
		cx16_size_pack((dword)0x44000)
	); // add a segment of 8 banks * $2000 bytes + 1 bank of $1000 bytes;


	unsigned int c = 1024;
	heap_handle heap_handles[2048] = {0};

	gotoxy(0,22);
	printf("Allocate and Free heap blocks in random order.\n");
	while(!getin()) {
		unsigned int i = modr16u(rand(),c,0);
		// gotoxy(0,23);
		// printf("i = %x", i);
		heap_handle indexHeap = heap_handles[i];
		if(indexHeap) {
			heap_handles[i] = 0;
			heap_handle indexFree = heap_free(s1, indexHeap);
			heap_size sizeHeap = heap_size_get(indexHeap);
			heap_handle dataHeap = heap_data_get(indexHeap);
			plot_handle(dataHeap, sizeHeap / 8, 2);
			plot_handle(indexHeap, 1, 2);
			plot_handle(indexFree, 1, 2);
			// gotoxy(0,24);
			// printf("free = %x   ", indexFree);
		} else {
			// heap_size size = 63;
			heap_size size = modr16u(rand(), 127,0)+1;
			heap_handle indexHeap = heap_alloc(s1, size);
			heap_size sizeHeap = heap_size_get(indexHeap);
			heap_handle dataHeap = heap_data_get(indexHeap);
			plot_handle(dataHeap, sizeHeap / 8, 1);
			plot_handle(indexHeap, 1, 1);
			heap_handles[i] = indexHeap;
			// gotoxy(0,24);
			// printf("alloc = %x  ", indexHeap);
		}
	}

	gotoxy(0,23);
	printf("Done.\n", c);

	while(!getin());

	for(word i=0; i<c; i++) {
		heap_handle indexHeap = heap_handles[i];
		if(indexHeap) {
			heap_handle indexFree = heap_free(s1, heap_handles[i]);
			heap_handle indexHeap = heap_handles[i];
			heap_size sizeHeap = heap_size_get(indexHeap);
			heap_handle dataHeap = heap_data_get(indexHeap);
			plot_handle(dataHeap, sizeHeap / 8, 2);
			plot_handle(indexHeap, 1, 2);
			plot_handle(indexFree, 1, 2);
		}
	}

	gotoxy(0,24);
	printf("Done Freeing.\n");

}