// Run with cc -std=c11 app/src/test/native/wildcard_route_test.c -o /tmp/route-test
#include <assert.h>
#include "../../main/jni/wildcard_route.h"

int main(void) {
    // Galaxy S25 (SM-S931Q), with unrelated AID entries omitted.
    const uint8_t table[] = {
        3, 4, 0xc0, 0x3b, 0xfe, 0xfe,
        3, 4, 0, 1, 0x88, 0xb4,
        1, 3, 0, 0x11, 4,
        0, 3, 0xc0, 0x3b, 0,
        0, 3, 0xc0, 0x3b, 1,
        0, 3, 0xc0, 0x3b, 2
    };
    const uint8_t expected[] = {
        3, 4, 0, 1, 0x88, 0xb4,
        1, 3, 0, 0x11, 4,
        0, 3, 0xc0, 0x3b, 0,
        0, 3, 0xc0, 0x3b, 1,
        0, 3, 0, 1, 2
    };
    uint8_t out[UINT8_MAX], len, count;
    assert(isolate_felica_route(table, sizeof(table), 6, out, &len, &count));
    assert(len == sizeof(expected) && count == 5);
    assert(memcmp(out, expected, len) == 0);

    // Technology first, a different SE identifier and unrelated routes.
    const uint8_t reordered[] = {
        0, 3, 0x86, 1, 2,
        2, 4, 0x86, 1, 0xab, 0xcd,
        3, 4, 0x86, 1, 0x12, 0x34,
        3, 4, 0, 1, 0x88, 0xb4,
        3, 4, 0x86, 1, 0xfe, 0xfe
    };
    assert(isolate_felica_route(reordered, sizeof(reordered), 5, out, &len, &count));
    assert(count == 4 && len == sizeof(reordered) - 6);
    assert(memcmp(out, (uint8_t[]){0, 3, 0, 1, 2}, 5) == 0);
    assert(memcmp(out + 5, reordered + 5, len - 5) == 0);

    // Only act on a complete, matching conflict.
    assert(!isolate_felica_route(reordered, 17, 3, out, &len, &count));
    assert(!isolate_felica_route(table + 6, sizeof(table) - 6, 5, out, &len, &count));
    assert(!isolate_felica_route(table, sizeof(table) - 5, 5, out, &len, &count));
    uint8_t other[sizeof(table)];
    memcpy(other, table, sizeof(table));
    other[2] = 0x86;
    assert(!isolate_felica_route(other, sizeof(other), 6, out, &len, &count));
    other[2] = 0xc0;
    other[9] = 0;
    assert(!isolate_felica_route(other, sizeof(other), 6, out, &len, &count));

    assert(!isolate_felica_route(NULL, 0, 0, out, &len, &count));
    assert(!isolate_felica_route(table, sizeof(table), 5, out, &len, &count));
    for (size_t i = 0; i < sizeof(table); ++i) {
        assert(!isolate_felica_route(table, i, 6, out, &len, &count));
    }
    return 0;
}
