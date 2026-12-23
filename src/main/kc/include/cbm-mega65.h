/// @file
/// Native MEGA65 KERNAL with banked I/O and a CIA time-of-day clock.
#include <cbm-native.h>
#include <cbm-setbnk.h>

/// Return 1 if STOP is pressed, leaving channels and queued keys intact.
unsigned char cbm_k_scan_stop_key(void);
