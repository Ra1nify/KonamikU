#ifndef KONAMIKU_WILDCARD_ROUTE_H
#define KONAMIKU_WILDCARD_ROUTE_H

#include <stdbool.h>
#include <stdint.h>
#include <string.h>

// NCI routing TLVs contain type, length, destination, power and route value.
// Only handle a complete table with the observed Osaifu-Keitai conflict:
// host 88B4 plus FEFE and technology F on the same secure element.
// Work on a copy so the next normal commit restores the stack's cached routes.
static bool isolate_felica_route(const uint8_t *in, size_t size, uint8_t count,
                                uint8_t out[UINT8_MAX], uint8_t *out_size,
                                uint8_t *out_count) {
    if (!in || size > UINT8_MAX) return false;

    enum { TECHNOLOGY = 0, SYSTEM_CODE = 3, NFC_F = 2, HOST = 0, SWITCHED_ON = 1 };
    const uint8_t *default_code = NULL;
    const uint8_t *technology = NULL;
    bool host_active = false;
    size_t pos = 0;
    for (unsigned i = 0; i < count; ++i) {
        if (size - pos < 2) return false;
        const uint8_t *entry = in + pos;
        size_t length = entry[1];
        if (length > size - pos - 2) return false;
        pos += length + 2;

        if (entry[0] == SYSTEM_CODE) {
            if (length != 4) return false;
            int code = (entry[4] << 8) | entry[5];
            if (code == 0x88B4 && entry[2] == HOST && (entry[3] & SWITCHED_ON)) {
                host_active = true;
            }
            if (code == 0xFEFE) {
                if (default_code) return false;
                default_code = entry;
            }
        } else if (entry[0] == TECHNOLOGY) {
            if (length != 3) return false;
            if (entry[4] == NFC_F) {
                if (technology) return false;
                technology = entry;
            }
        }
    }
    if (pos != size || !host_active || !default_code || !technology ||
        technology[2] == HOST || technology[2] != default_code[2] ||
        !(technology[3] & default_code[3] & SWITCHED_ON)) return false;

    // Remove only FEFE. Adjust the technology offset if it followed FEFE.
    size_t before = default_code - in;
    size_t removed = default_code[1] + 2;
    memcpy(out, in, before);
    memcpy(out + before, default_code + removed, size - before - removed);
    size_t offset = technology - in;
    if (technology > default_code) offset -= removed;
    out[offset + 2] = HOST;
    out[offset + 3] = SWITCHED_ON;
    *out_size = (uint8_t)(size - removed);
    *out_count = count - 1;
    return true;
}

#endif
