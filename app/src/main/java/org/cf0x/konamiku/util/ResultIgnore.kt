package org.cf0x.konamiku.util

/** Explicitly discards a [Result] for best-effort side effects. */
inline fun Result<*>.ignore(): Unit = Unit
