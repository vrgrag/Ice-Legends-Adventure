package com.icelegendsadventure.icelegendsgame.rime.mix

/**
 * Per-binary veil. Seed, stream length and mix steps are unique to
 * Ice Legends Adventure — do not reuse on a sibling title.
 */
internal object RimeCodec {

    private const val SEED_PHRASE = "Rm4^qL8x_hJ2s"
    private const val STREAM_LEN = 23

    private val stream: IntArray by lazy(::buildStream)

    private fun buildStream(): IntArray {
        var h = 6151
        for (c in SEED_PHRASE) {
            h = (h * 33) xor c.code
        }
        var state = if (h == 0) 0xA5A5A5A5.toInt() else h
        val out = IntArray(STREAM_LEN)
        for (i in 0 until STREAM_LEN) {
            state = state xor (state shl 7)
            state = state xor (state ushr 19)
            state = state xor (state shl 3)
            out[i] = (state ushr 8) and 0xFF
        }
        return out
    }

    fun unveil(packed: IntArray): String {
        if (packed.isEmpty()) return ""
        val chars = CharArray(packed.size)
        for (i in packed.indices) {
            val byte = (packed[i] xor stream[i % STREAM_LEN] xor ((i * 23 + 11) and 0xFF)) and 0xFF
            chars[i] = byte.toChar()
        }
        return String(chars)
    }
}
