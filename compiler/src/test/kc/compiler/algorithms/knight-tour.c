#pragma target(rt)
// Knight's Tour — Warnsdorff's Heuristic
//
// Finds a complete knight's tour on an 8x8 board starting at (0,0).
// Each visited square is shown as a 2-digit move number (01..64).
// Squares are colored in 16-color groups (4 moves per color) so the path
// reads as a rainbow from start (red) to finish (black).
//
// Screen layout (40x25):
//   Row 2: title
//   Rows 4-11: 8x8 board, 2 chars per square (cols 12-27)
//   Row 13: "DONE - KNIGHT'S TOUR COMPLETE"

byte* SCREEN = (byte*)$0400;
byte* COLORS = (byte*)$d800;

// Knight move deltas encoded as unsigned bytes (254=-2, 255=-1)
byte DX[8] = {2, 1, 255, 254, 254, 255, 1, 2};
byte DY[8] = {1, 2, 2, 1, 255, 254, 254, 255};

// 16 C64 colors for groups of 4 moves (4 moves × 16 groups = 64 squares)
byte MOVE_COLORS[16] = {2, 8, 7, 5, 14, 3, 9, 6, 13, 4, 10, 11, 15, 1, 12, 0};

// Tens and ones digit for move numbers 1..64 (index 0 unused)
byte TENS[65] = {
    0,
    0,0,0,0,0,0,0,0,0,
    1,1,1,1,1,1,1,1,1,1,
    2,2,2,2,2,2,2,2,2,2,
    3,3,3,3,3,3,3,3,3,3,
    4,4,4,4,4,4,4,4,4,4,
    5,5,5,5,5,5,5,5,5,5,
    6,6,6,6,6
};
byte ONES[65] = {
    0,
    1,2,3,4,5,6,7,8,9,
    0,1,2,3,4,5,6,7,8,9,
    0,1,2,3,4,5,6,7,8,9,
    0,1,2,3,4,5,6,7,8,9,
    0,1,2,3,4,5,6,7,8,9,
    0,1,2,3,4,5,6,7,8,9,
    0,1,2,3,4
};

// Visit order: 0 = unvisited, 1..64 = move number
byte board[64];

// Board base address on screen: starts at row 4, col 12
// = 4*40 + 12 = 172
const word BOARD_BASE = 172;

// Count valid unvisited moves reachable from square (x,y)
byte count_moves(byte x, byte y) {
    byte cnt = 0;
    for (byte i : 0..7) {
        byte nx = x + DX[i];
        byte ny = y + DY[i];
        if (nx < 8 && ny < 8) {
            if (board[ny * 8 + nx] == 0) cnt++;
        }
    }
    return cnt;
}

// Write a string from a byte array to the screen starting at position pos
void write_title(byte* src, word pos, byte len, byte color) {
    for (byte i=0; i<len; i++) {
        SCREEN[pos + i] = src[i];
        COLORS[pos + i] = color;
    }
}

void main() {
    // ── Clear board array ───────────────────────────────────────────────────
    for (byte i : 0..63) board[i] = 0;

    // ── Draw title ──────────────────────────────────────────────────────────
    byte title[] = "  knights tour - warnsdorff  ";
    write_title(title, 2*40, 29, 7);  // row 2, white

    // ── Draw empty board: alternating grey squares ──────────────────────────
    for (byte by : 0..7) {
        for (byte bx : 0..7) {
            word off = BOARD_BASE + (word)by * 40 + (word)bx * 2;
            SCREEN[off]   = $2D;  // '-' unvisited marker
            SCREEN[off+1] = $2D;
            byte c = ((bx + by) & 1) ? 11 : 15;  // dark grey / light grey
            COLORS[off]   = c;
            COLORS[off+1] = c;
        }
    }

    // ── Warnsdorff's heuristic starting at (0,0) ───────────────────────────
    byte x = 0;
    byte y = 0;

    for (byte move : 1..64) {
        // Mark square as visited
        board[y * 8 + x] = move;
        word off = BOARD_BASE + (word)y * 40 + (word)x * 2;
        byte col = MOVE_COLORS[(move - 1) >> 2];   // 4 moves per color group

        // Display 2-digit move number with group color
        SCREEN[off]   = $30 + TENS[move];
        SCREEN[off+1] = $30 + ONES[move];
        COLORS[off]   = col;
        COLORS[off+1] = col;

        if (move < 64) {
            // Choose the neighbor with the fewest onward moves (Warnsdorff)
            byte best_x = 0;
            byte best_y = 0;
            byte best_c = 9;   // sentinel: > 8

            for (byte i : 0..7) {
                byte nx = x + DX[i];
                byte ny = y + DY[i];
                if (nx < 8 && ny < 8) {
                    if (board[ny * 8 + nx] == 0) {
                        byte cnt = count_moves(nx, ny);
                        if (cnt < best_c) {
                            best_c = cnt;
                            best_x = nx;
                            best_y = ny;
                        }
                    }
                }
            }
            x = best_x;
            y = best_y;
        }
    }

    // ── Write completion message ────────────────────────────────────────────
    byte done[] = "  tour complete - 64 squares  ";
    write_title(done, 13*40, 30, 14);  // row 13, light blue
}


