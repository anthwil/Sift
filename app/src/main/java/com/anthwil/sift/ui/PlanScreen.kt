package com.anthwil.sift.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthwil.sift.SiftApp
import com.anthwil.sift.data.isPremium
import com.anthwil.sift.logic.FixPlan
import kotlinx.coroutines.launch

@Composable
fun PlanScreen(onPremium: () -> Unit, onTour: () -> Unit) {
    val store = SiftApp.instance.store
    val state by store.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    if (!state.isPremium) {
        Column(Modifier.padding(16.dp)) {
            PremiumLock("Your personal fix plan turns each breach into simple steps, a few each week.", onPremium, onTour)
        }
        return
    }

    val tasks = FixPlan.build(state)
    val open = tasks.filter { it.id !in state.completedTasks }
    val steps = open.filterNot { it.habit }
    val habits = open.filter { it.habit }
    val thisWeek = steps.take(FixPlan.THIS_WEEK_COUNT)
    val later = steps.drop(FixPlan.THIS_WEEK_COUNT)
    val done = tasks.filter { it.id in state.completedTasks }
    var showDone by remember { mutableStateOf(false) }

    fun toggle(id: String) = scope.launch {
        store.update { s ->
            val nowDone = id !in s.completedTasks
            s.copy(
                completedTasks = if (nowDone) s.completedTasks + id else s.completedTasks - id,
                // Keep the phone check's auto-update card in sync.
                autoUpdatesOn = if (id == "auto-updates") nowDone else s.autoUpdatesOn,
            )
        }
    }

    LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Progress header
        item {
            SectionCard {
                Text(
                    if (open.isEmpty()) "All done. Amazing work!" else "${done.size} of ${tasks.size} steps done",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                )
                LinearProgressIndicator(
                    progress = { if (tasks.isEmpty()) 1f else done.size.toFloat() / tasks.size },
                    modifier = Modifier.fillMaxWidth().height(10.dp),
                    trackColor = colors.surfaceContainer,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
                Text(
                    if (state.emails.isEmpty()) "Check your email to get steps made just for you. Until then, start with the good habits below."
                    else "A few steps a week is plenty. Start with the one at the top.",
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                )
            }
        }

        if (open.isEmpty()) item {
            Surface(color = colors.primaryContainer, shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Celebration, null, tint = colors.primary)
                    Text("  Sift will keep watching and add new steps if anything changes.",
                        color = colors.onPrimaryContainer)
                }
            }
        }

        if (thisWeek.isNotEmpty()) {
            item { SectionTitle("Your next steps") }
            items(thisWeek, key = { it.id }) { t ->
                val i = thisWeek.indexOf(t)
                StepCard(i + 1, t, done = false, onToggle = { toggle(it) }, featured = i == 0)
            }
        }
        if (later.isNotEmpty()) {
            item { Spacer(Modifier.height(4.dp)); SectionTitle("Coming up") }
            items(later, key = { it.id }) { t -> StepCard(null, t, done = false, onToggle = { toggle(it) }) }
        }
        if (habits.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionTitle("Good habits for everyone")
                Text("Smart for anyone, even with no leaks. Do them whenever you have a few minutes.",
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            items(habits, key = { it.id }) { t ->
                StepCard(null, t, done = false, onToggle = { toggle(it) }, featured = steps.isEmpty() && habits.first() == t)
            }
        }
        if (done.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth().clickable { showDone = !showDone }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Done (${done.size})", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Icon(if (showDone) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                }
            }
            if (showDone) items(done, key = { it.id }) { t -> StepCard(null, t, done = true, onToggle = { toggle(it) }) }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
