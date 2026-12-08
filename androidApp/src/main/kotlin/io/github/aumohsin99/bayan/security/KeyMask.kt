package io.github.aumohsin99.bayan.security

private const val BULLET = "•"

/**
 * Shows a key without revealing it: first 4 and last 4 characters around bullets.
 * Keys of 10 characters or fewer are shown as bullets only.
 */
fun mask(key: String): String =
    if (key.length > 10) key.take(4) + BULLET.repeat(4) + key.takeLast(4)
    else BULLET.repeat(key.length)
