package com.icelegendsadventure.icelegendsgame.rime.mix

/**
 * Packed credentials. Plaintext must never appear in this file.
 */
internal object RimeVeil {

    val CONFIG_ENDPOINT_BYTES = intArrayOf(
        227, 82, 47, 9, 70, 106, 221, 253, 37, 254, 240, 244,
        180, 86, 127, 30, 58, 201, 184, 234, 49, 149, 156, 232,
        66, 90, 45, 4, 194, 174, 174, 116, 207, 9, 231, 152,
        41, 110, 79, 217, 227, 186,
    )

    val ATTRIBUTION_KEY_BYTES = intArrayOf(
        239, 17, 62, 3, 111, 36, 155, 182, 6, 197, 212, 192,
        129, 87, 104, 18, 52, 209, 161, 215, 55, 152,
    )

    val MESSAGING_PROJECT_BYTES = intArrayOf(
        186, 22, 109, 77, 5, 105, 198, 229, 117, 165, 166, 170,
        229,
    )

    val CHROME_VERSION_BYTES = intArrayOf(
        186, 18, 98, 87, 5, 126, 197, 235, 125, 175, 187, 160,
        233,
    )

    val WEBKIT_VERSION_BYTES = intArrayOf(
        190, 21, 108, 87, 6, 102,
    )

    fun configEndpoint(): String = RimeCodec.unveil(CONFIG_ENDPOINT_BYTES)
    fun attributionKey(): String = RimeCodec.unveil(ATTRIBUTION_KEY_BYTES)
    fun messagingProject(): String = RimeCodec.unveil(MESSAGING_PROJECT_BYTES)
    fun chromeVersion(): String = RimeCodec.unveil(CHROME_VERSION_BYTES)
    fun webkitVersion(): String = RimeCodec.unveil(WEBKIT_VERSION_BYTES)
}
