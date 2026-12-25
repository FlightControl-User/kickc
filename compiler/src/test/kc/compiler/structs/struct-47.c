#pragma target(rt)
// https://gitlab.com/camelot/kickc/-/issues/588
// Struct offset calculation is ignoring the high byte

#pragma struct_model(classic)
#pragma var_model(struct_mem)

struct __dcb {
    unsigned char ddevic;
    unsigned char dunit;
};
typedef struct __dcb dcb_t;

struct __os {
	char filler1[0x100];
	dcb_t dcb; // this should start at 0x100
};

#ifdef __RT__
// Keep the $100 member offset clear of the CPU stack page.
#define OS (*(struct __os*)0x0400)
#else
#define OS (*(struct __os*)0x0000)
#endif

void main() {
	OS.dcb.ddevic = 1;
	OS.dcb.dunit = 2;
}
