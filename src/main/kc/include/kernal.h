// CBM kernal calls
// Currently CX16 platforms are supported

// Common CBM Kernal Routines

const word CBM_SETNAM = 0xFFBD; // Set the name of a file.
const word CBM_SETLFS = 0xFFBA; // Set the logical file.
const word CBM_OPEN   = 0xFFC0; // Open the file for the current logical file.
const word CBM_CHKIN  = 0xFFC6; // Set the logical channel for input.
const word CBM_READST = 0xFFB7; // Check I/O errors.
const word CBM_CHRIN  = 0xFFCF; // Read a character from the current channel for input.
const word CBM_CLOSE  = 0xFFC3; // Close a logical file.
const word CBM_CLRCHN = 0xFFCC; // Close all logical files.
const word CBM_LOAD   = 0xFFD5; // Load a logical file.
const word CBM_PLOT   = 0xFFF0; // Set or get current cursor location.



#if defined(__CX16__)
#include "cx16-kernal.h"
#else
#error "Target platform does not support kernal.h"
#endif