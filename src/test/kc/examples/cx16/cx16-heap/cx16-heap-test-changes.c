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
		cx16_size_pack(40*0x2000)
	); // add a segment of 8 banks * $2000 bytes + 1 bank of $1000 bytes;

	printf("\nTC01: First allocation of header 0[8,\"0:8\"] bytes.\n");
	heap_handle h0 = heap_alloc(s1, 6);
	char* p0_data = (char*)heap_data_ptr(h0);
	strcpy(p0_data, "0:8");
	heap_dump(s1);

	printf("\nTC02: Second allocation of 1:16 bytes.\n");
	heap_handle h1 = heap_alloc(s1, 12);
	char* p1_data = (char*)heap_data_ptr(h1);
	strcpy(p1_data, "1:16");
	heap_dump(s1);

	printf("\nTC03: Third allocation of 2:8 bytes.\n");
	heap_handle h2 = heap_alloc(s1,6);
	char* p2_data = (char*)heap_data_ptr(h2);
	strcpy(p2_data, "2:8");
	heap_dump(s1);

	printf("\nTC04: More allocation of 3:8, 4:8, 5:8, 6:16, 7:8 bytes.\n");
	heap_handle h3 = heap_alloc(s1,6);
	char* p3_data = (char*)heap_data_ptr(h3);
	strcpy(p3_data, "3:8");
	heap_handle h4 = heap_alloc(s1,8);
	char* p4_data = (char*)heap_data_ptr(h4);
	strcpy(p4_data, "4:8");
	heap_handle h5 = heap_alloc(s1,8);
	char* p5_data = (char*)heap_data_ptr(h5);
	strcpy(p5_data, "5:8");
	heap_handle h6 = heap_alloc(s1,16);
	char* p6_data = (char*)heap_data_ptr(h6);
	strcpy(p6_data, "6:16");
	heap_handle h7 = heap_alloc(s1,8);
	char* p7_data = (char*)heap_data_ptr(h7);
	strcpy(p7_data, "7:8");
	heap_dump(s1);

	printf("\nEnd of alloc memory, press any key to continue ... \n");
	while(!getin());

	printf("\n\nStart Heap position before free memory:\n");

	printf("\nTC05: First free of handle h4[8,\"4:8\"] bytes.\n");
	heap_free(s1, h4);
	heap_dump(s1);

	printf("\nTC06: Second free of handle h2[8,\"2:8\"] bytes.\n");
	heap_free(s1, h2);
	heap_dump(s1);

	printf("\nTC07: Third free of handle h6[16,\"6:16\"] bytes.\n");
	heap_free(s1, h6);
	heap_dump(s1);

	printf("\nEnd of free memory without coalescing, press any key to continue ...\n");
	while(!getin());

	printf("\nTC08: Free of handle 1[16,\"1:16\"] bytes,\n");
	printf("coalescing low with handle 2[8,\"2:8\"]\n");
	heap_free(s1, h1);
	heap_dump(s1);

	printf("\nTC09: Free of header 7[8,\"7:8\"] bytes,\n");
	printf("coalescing high with header 6[8,\"6:16\"]\n");
	heap_free(s1, h7);
	heap_dump(s1);

	printf("\nTC10: Free of header 3[8,\"3:8\"] bytes,\n");
	printf("coalescing high with header 1[8,\"1:8\"],\n");
	printf("coalescing low with header 4[24,\"4:16\"].\n");
	heap_free(s1, h3);
	heap_dump(s1);

	printf("\nEnd of free memory with coalescing, press any key to continue ...\n");
	while(!getin());

	printf("\nTC11: Allocate new header of 32 bytes,\n");
	heap_handle h10 = heap_alloc(s1, 32);
	char* p10_data = (char*)heap_data_ptr(h10);
	strcpy(p10_data, "8:32");
	heap_dump(s1);

	printf("\nTC12: Allocate blocks of 8 bytes.\n");
	heap_handle h11 = heap_alloc(s1, 8);
	strcpy((char*)heap_data_ptr(h11), "9:8");
	heap_dump(s1);

	printf("\nTC13: Allocate blocks of 8 bytes.\n");
	heap_handle h12 = heap_alloc(s1, 8);
	strcpy((char*)heap_data_ptr(h12), "10:8");
	heap_dump(s1);

	printf("\nEnd of memory allocation with splits, press any key to continue ...\n");
	while(!getin());

	printf("\nTC14: Free all memory,\n");
	heap_free(s1, h12);
	heap_free(s1, h10);
	heap_free(s1, h11);
	heap_free(s1, h5);
	heap_free(s1, h0);

	heap_dump(s1);

	printf("\nEnd of free all memory, press any key to continue ...\n");
	while(!getin());

	printf("\nTC15: Allocate blocks of 32 bytes.\n");
	heap_handle h13 = heap_alloc(s1, 32);
	strcpy((char*)heap_data_ptr(h13), "L:32");
	heap_dump(s1);

	printf("\nTC16: Free all memory,\n");
	heap_free(s1, h13);
	heap_dump(s1);


	printf("\nTC17: Allocate blocks of 60 bytes.\n");
	heap_handle h14 = heap_alloc(s1, 60);
	strcpy((char*)heap_data_ptr(h14), "M:60");
	heap_dump(s1);


	unsigned int c = 256;
	heap_handle heap_handles[256];

	printf("\nAllocate %u heap blocks.\n", c);
	while(!getin());

	for(int i=0; i<c; i++) {
		heap_size size = rand() >> 8;
		heap_handles[i] = heap_alloc(s1, size);
	}

	printf("\nDone.\n");
	while(!getin());

	for(int x=0; x<3600; x++) {
		unsigned int low = rand() >> 8;
		unsigned int high = rand() >> 8;
		heap_handle temp = 0;
		temp = heap_handles[low];
		heap_handles[low] = heap_handles[high];
		heap_handles[high] = temp;
	}

	printf("\nFree %u heap blocks in random order.\n", c);
	while(!getin());

	for(int i=0; i<c; i++) {
		heap_free(s1, heap_handles[i]);
	}

	printf("\nDone.\n");
	while(!getin());

	printf("\nDumping heap.\n");

	heap_dump(s1);

}