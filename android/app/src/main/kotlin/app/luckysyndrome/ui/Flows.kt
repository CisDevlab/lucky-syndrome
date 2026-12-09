package app.luckysyndrome.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Instant

/** Emits "now" immediately and then every [periodMs]; drives countdowns, buff expiry and day rollover. */
fun ticker(periodMs: Long = 30_000): Flow<Instant> = flow {
    while (true) {
        emit(Instant.now())
        delay(periodMs)
    }
}
