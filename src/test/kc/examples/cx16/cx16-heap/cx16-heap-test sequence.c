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
		cx16_size_pack(2*0x2000)
	); // add a segment of 8 banks * $2000 bytes + 1 bank of $1000 bytes;

	printf("\nTC01: Allocation A:32 bytes.\n");
	heap_handle h1 = heap_alloc(s1, 32);
	char* p1_data = (char*)heap_data_ptr(h1);
	strcpy(p1_data, "A:32");

	printf("\nTC02: Allocation B:32 bytes.\n");
	heap_handle h2 = heap_alloc(s1, 32);
	char* p2_data = (char*)heap_data_ptr(h2);
	strcpy(p2_data, "B:32");
	// heap_dump(s1);

	printf("\nTC03: Allocation C:32 bytes.\n");
	heap_handle h3 = heap_alloc(s1,32);
	char* p3_data = (char*)heap_data_ptr(h3);
	strcpy(p3_data, "C:32");
	// heap_dump(s1);

	printf("\nTC04: Allocation D:32 bytes.\n");
	heap_handle h4 = heap_alloc(s1,32);
	char* p4_data = (char*)heap_data_ptr(h4);
	strcpy(p4_data, "D:32");
	heap_dump(s1);

	printf("\nTC05: Free C\n");
	heap_free(s1, h3);
	heap_dump(s1);

	printf("\nTC06: Free D\n");
	heap_free(s1, h4);
	heap_dump(s1);

	printf("\nTC07: Allocation of E:32 bytes.\n");
	heap_handle h5 = heap_alloc(s1,32);
	char* p5_data = (char*)heap_data_ptr(h5);
	strcpy(p5_data, "E:32");
	heap_dump(s1);


	printf("\nEnd of sequence.\n");
	while(!getin());


}