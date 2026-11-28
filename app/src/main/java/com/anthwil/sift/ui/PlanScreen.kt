package com.anthwil.sift.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthwil.sift.SiftApp
import com.anthwil.sift.data.isPremium
import com.anthwil.sift.logic.FixPlan
import com.anthwil.sift.logic.FixTask
import kotlinx.coroutines.launch

@Composable
fun PlanScreen(onPremium: () -> Unit, onTour: () -> Unit) {
    val store = SiftApp.instance.store
    val state by store.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    if (!state.isPremium) {
        Column(Modifier.padding(16.dp)) {
            PremiumLock("Your personal fix plan turns each breach into simple steps, a few each week.", onPremium, onTour)
        }
        return
    }

    val tasks = FixPlan.build(state)
    val open = tasks.filter { it.id !in state.completedTasks }
    val thisWeek = open.take(FixPlan.THIS_WEEK_COUNT)
    val later = open.drop(FixPlan.THIS_WEEK_COUNT)
    val done = tasks.filter { it.id in state.completedTasks }

    fun toggle(t: FixTask) = scope.launch {
        store.update { s ->
            s.copy(completedTasks = if (t.id in s.completedTasks) s.completedTasks - t.id else s.completedTasks + t.id)
        }
    }

    LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.emails.isEmpty()) item {
            Text("Check an email first to build a plan around your breaches. Here are the basics everyone should do:",
                Modifier.padding(vertical = 8.dp))
        }
        if (thisWeek.isNotEmpty()) {
            item { SectionTitle("This week") }
            items(thisWeek, key = { it.id }) { TaskRow(it, false) { toggle(it) } }
        }
        if (later.isNotEmpty()) {
            item { SectionTitle("Coming up (${later.size})") }
            items(later, key = { it.id }) { TaskRow(it, false) { toggle(it) } }
        }
        if (done.isNotEmpty()) {
            item { SectionTitle("Done (${done.size})") }
            items(done, key = { it.id }) { TaskRow(it, true) { toggle(it) } }
        }
    }
}

@Composable
private fun TaskRow(task: FixTask, done: Boolean, onToggle: () -> Unit) {
    val ctx = LocalContext.current
    SectionCard {
        Row(verticalAlignment = Alignment.Top) {
            Checkbox(checked = done, onCheckedChange = { onToggle() })
            Column(Modifier.weight(1f).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    task.title,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                )
                if (!done) Text(task.detail, style = MaterialTheme.typography.bodyMedium)
                if (!done && task.link != null) {
                    TextButton(onClick = { openUrl(ctx, task.link) }) { Text("Go to ${task.linkLabel}") }
                }
            }
        }
    }
}
