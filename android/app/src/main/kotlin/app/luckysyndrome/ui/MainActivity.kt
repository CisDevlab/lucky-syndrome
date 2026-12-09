package app.luckysyndrome.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.luckysyndrome.LuckyApp
import kotlinx.coroutines.flow.MutableStateFlow

/** Where a notification asked us to go. Consumed once by [LuckyRoot]. */
sealed interface PendingDestination {
    data class Event(val occurrenceId: String) : PendingDestination
    data object Log : PendingDestination
}

class MainActivity : ComponentActivity() {
    private val pending = MutableStateFlow<PendingDestination?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handle(intent)
        val container = (application as LuckyApp).container
        setContent { LuckyRoot(container, pending) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        intent ?: return
        val occurrenceId = intent.getStringExtra(EXTRA_OCCURRENCE_ID)
        pending.value = when {
            occurrenceId != null -> PendingDestination.Event(occurrenceId)
            intent.getStringExtra(EXTRA_DESTINATION) == DESTINATION_LOG -> PendingDestination.Log
            else -> pending.value
        }
    }

    companion object {
        const val EXTRA_OCCURRENCE_ID = "occurrence_id"
        const val EXTRA_DESTINATION = "destination"
        const val DESTINATION_LOG = "log"
    }
}
