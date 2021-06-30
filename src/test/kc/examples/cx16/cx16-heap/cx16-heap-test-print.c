#pragma var_model(mem)

#include <stdio.h>
#include <string.h>
#include <cx16.h>
#include <cx16-heap.h>

void main() {

	byte s1 = 0;

	heap_address ha1 = heap_segment_bram(
		s1,
		cx16_bram_pack(1, (cx16_ptr)0xA000),
		cx16_size_pack(0x2000)
	); // add a segment of 8 banks * $2000 bytes + 1 bank of $1000 bytes;

	clrscr();

	heap_handle h1 = heap_alloc(s1, 512);
	heap_handle h2 = heap_alloc(s1, 512);
	heap_handle h3 = heap_alloc(s1, 512);
	heap_handle h4 = heap_alloc(s1, 256);
	heap_handle h5 = heap_alloc(s1, 320);
	// heap_handle h6 = heap_alloc(s1, 124);
	// heap_handle h7 = heap_alloc(s1, 320);
	// heap_handle h8 = heap_alloc(s1, 124);
	heap_free(s1, h2);
	heap_free(s1, h4);
	// heap_free(s1, h7);
	// heap_free(s1, h2);
	// heap_free(s1, h8);
	// heap_free(s1, h4);
	// heap_handle h10 = heap_alloc(s1, 32);
	heap_handle h11 = heap_alloc(s1, 256);
	heap_handle h12 = heap_alloc(s1, 257);

	heap_dump_bram(s1);


}