

void cbm_k_setlfs(char channel, char device, char secondary);
void cbm_k_setnam(char* filename);
char cbm_k_open();
char cbm_k_close(char channel);
char cbm_k_chkin(char channel);
void cbm_k_clrchn();
char cbm_k_chrin();
char cbm_k_readst();
char cbm_k_load(char* address, char verify);
