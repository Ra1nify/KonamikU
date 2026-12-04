package org.cf0x.konamiku.nfc

/**
 * Parses the block list of a FeliCa Read/Write Without Encryption command: [count] elements starting at
 * [start] in [frame].
 *
 * Each element starts with a byte whose bit 7 is the length flag. Set: a 2-byte element, the second byte is
 * the block number. Clear: a 3-byte element, the next two bytes are the block number, little-endian. Bits 6–4
 * (access mode) and 3–0 (service list index) do not change which block is addressed. Layout as in nfcpy
 * `nfc/tag/tt3.py` `BlockCode.pack`. Example: `80 00 80 82` addresses blocks 0x00 and 0x82.
 *
 * @return the block numbers, or null when an element runs past the end of [frame].
 */
fun parseFelicaBlockList(frame: ByteArray, start: Int, count: Int): List<Int>? {
    val blocks = ArrayList<Int>(count)
    var pos = start
    repeat(count) {
        if (pos >= frame.size) return null
        val twoByte = (frame[pos].toInt() and 0x80) != 0
        val length = if (twoByte) 2 else 3
        if (pos + length > frame.size) return null
        val low = frame[pos + 1].toInt() and 0xFF
        blocks += if (twoByte) low else low or ((frame[pos + 2].toInt() and 0xFF) shl 8)
        pos += length
    }
    return blocks
}
