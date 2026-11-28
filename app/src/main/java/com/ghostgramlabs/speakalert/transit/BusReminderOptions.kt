package com.ghostgramlabs.speakalert.transit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import com.google.gson.Gson
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BusStopDraftSaver = Saver<BusStop, String>(
    save = { Gson().toJson(it) },
    restore = { runCatching { Gson().fromJson(it, BusStop::class.java).takeIf { stop -> stop.valid() } }.getOrNull() }
)

@Composable
fun BusReminderOptions(alert: BusAlert, onChange: (BusAlert) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var removing by rememberSaveable { mutableStateOf<Int?>(null) }
    var importRoute by rememberSaveable { mutableStateOf(false) }
    val statuses = remember { mutableStateMapOf<String, String>() }
    var checking by remember { mutableStateOf<String?>(null) }
    val stops by produceState<List<BusStop>>(emptyList()) {
        value = withContext(Dispatchers.IO) { BusStops.load(context) }
    }
    Text("Bus alerts", style = MaterialTheme.typography.titleLarge)
    Text("All buses below share this reminder’s time and repeat settings. Create another reminder for a different schedule. The initial schedule is weekdays at 4:50 PM UAE time.")
    alert.journeys.forEachIndexed { index, journey ->
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(journey.title, style = MaterialTheme.typography.titleMedium)
                Text(if (journey.connectedRoute) "From ${journey.stop.name}" else "${journey.stop.name} · ${journey.stop.codeLabel}")
                Text("Toward ${journey.destination}")
                if (alert.journeys.size > 1) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Include this bus", Modifier.weight(1f))
                        Switch(checked = journey.enabled, enabled = !journey.enabled || alert.journeys.count { it.enabled } > 1,
                            onCheckedChange = { value -> onChange(alert.copy(journeys = alert.journeys.mapIndexed { i, j ->
                                if (i == index) j.copy(enabled = value) else j
                            })) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { editIndex = index }) { Text(if (journey.connectedRoute) "Edit route" else "Edit bus") }
                    TextButton(enabled = alert.journeys.size > 1 && (!journey.enabled || alert.journeys.count { it.enabled } > 1), onClick = { removing = index }) { Text("Remove") }
                }
                val key = journey.toString()
                OutlinedButton(enabled = checking == null, onClick = {
                    checking = key
                    scope.launch {
                        try { statuses[key] = BusGoogleLookup.check(context, journey).status }
                        finally { checking = null }
                    }
                }) { Text(if (checking == key) "Checking…" else if (journey.connectedRoute) "Check connections now" else "Check this bus now") }
                statuses[key]?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    OutlinedButton(enabled = alert.journeys.size < 8, onClick = { adding = true }) { Text("Add bus / stop") }
    OutlinedButton(enabled = alert.journeys.size < 8, onClick = { importRoute = true }) { Text("Import bus route") }
    Text("Up to 8 buses or routes per reminder. Each enabled bus uses at most one Google request when the reminder plays. No continuous polling.",
        style = MaterialTheme.typography.bodySmall)
    Text("Read aloud", style = MaterialTheme.typography.titleMedium)
    val canUncheck = alert.spokenFieldCount > 1
    BusCheck("Bus number", alert.speaksBusNumber, !alert.speaksBusNumber || canUncheck) { onChange(alert.copy(readBusNumber = it)) }
    BusCheck("Departure time", alert.readTime, !alert.readTime || canUncheck) { onChange(alert.copy(readTime = it)) }
    BusCheck("Minutes remaining", alert.readMinutes, !alert.readMinutes || canUncheck) { onChange(alert.copy(readMinutes = it)) }
    BusCheck("Stop name", alert.readStop, !alert.readStop || canUncheck) { onChange(alert.copy(readStop = it)) }
    BusCheck("Direction / destination", alert.readDirection, !alert.readDirection || canUncheck) { onChange(alert.copy(readDirection = it)) }
    BusCheck("Announce timing source", alert.announceTimingSource, alert.readTime || alert.readMinutes || alert.announceTimingSource) {
        onChange(alert.copy(announceTimingSource = it))
    }
    Text("Choose at least one detail to read aloud. Your choices apply when you save the reminder.",
        style = MaterialTheme.typography.bodySmall)
    M2ReminderOptions(alert.journeys.first { it.enabled })
    Text("Google can return scheduled estimates and a limited set of journeys. A missing match does not mean no bus is running. Offline timetable fallback is available only for the original M2 preset.",
        style = MaterialTheme.typography.bodySmall)
    val index = editIndex
    val editing = index?.let { alert.journeys[it] }
    if (importRoute || editing?.connectedRoute == true) {
        MapsStopLinkDialog(routeOnly = true, initialRoute = editing,
            onDismiss = { importRoute = false; editIndex = null }, onRoute = { route ->
                val updated = if (index == null) alert.journeys + route else alert.journeys.mapIndexed { i, previous ->
                    if (index == i) route else previous
                }
                onChange(alert.copy(journeys = updated))
                importRoute = false
                editIndex = null
            }, selected = {})
    } else if (adding || index != null) {
        BusJourneyDialog(initial = index?.let { alert.journeys[it] }, stops = stops + alert.journeys.map { it.stop },
            knownLines = alert.journeys.filterNot { it.connectedRoute }.map { it.line }, onDismiss = { adding = false; editIndex = null }) { changed ->
            val next = if (index == null) alert.journeys + changed else alert.journeys.mapIndexed { i, j -> if (i == index) changed else j }
            onChange(alert.copy(journeys = next))
            adding = false
            editIndex = null
        }
    }
    removing?.let { index ->
        AlertDialog(onDismissRequest = { removing = null }, title = { Text("Remove ${alert.journeys[index].title}?") },
            text = { Text("Remove this stop and line from this reminder?") },
            confirmButton = { TextButton(onClick = {
                val next = alert.journeys.filterIndexed { i, _ -> i != index }
                onChange(alert.copy(journeys = next))
                removing = null
            }) { Text("Remove") } }, dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } })
    }
}

@Composable
private fun BusCheck(label: String, checked: Boolean, enabled: Boolean = true, changed: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, enabled, Role.Checkbox, changed),
        verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onCheckedChange = null, enabled = enabled)
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal fun BusJourneyDialog(initial: BusJourney?, stops: List<BusStop>, knownLines: List<String>,
    title: String = if (initial == null) "Add bus / stop" else "Edit bus / stop", confirmLabel: String = "Apply",
    onDismiss: () -> Unit, onApply: (BusJourney) -> Unit) {
    var stop by rememberSaveable(stateSaver = BusStopDraftSaver) { mutableStateOf(initial?.stop ?: BusAlert.defaultStop) }
    var line by rememberSaveable { mutableStateOf(initial?.line.orEmpty()) }
    var destination by rememberSaveable { mutableStateOf(initial?.destination.orEmpty()) }
    var destinationJson by rememberSaveable { mutableStateOf(initial?.destinationPlace?.let { Gson().toJson(it) }) }
    val destinationPlace = remember(destinationJson) {
        destinationJson?.let { runCatching { Gson().fromJson(it, BusStop::class.java).takeIf { item -> item.valid() } }.getOrNull() }
    }
    var destinationPicker by rememberSaveable { mutableStateOf(false) }
    var picker by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) },
        text = {
            val focusManager = LocalFocusManager.current
            val keyboard = LocalSoftwareKeyboardController.current
            fun finishTyping() { focusManager.clearFocus(force = true); keyboard?.hide() }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Boarding stop", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = { picker = true }) { Text("${stop.name}\n${stop.codeLabel}") }
                OutlinedTextField(value = line, onValueChange = { line = it.take(24); error = false },
                    label = { Text("Bus line") }, placeholder = { Text("M2, 111, 101…") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrect = false, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { finishTyping() }),
                    isError = error && line.isBlank(), supportingText = { Text("Enter the line shown at the stop, or choose one below.") })
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (listOf("M2") + knownLines).distinct().forEach { code ->
                        SuggestionChip(onClick = { line = code }, label = { Text(code) })
                    }
                }
                OutlinedButton(onClick = { finishTyping(); destinationPicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Choose destination from Maps link")
                }
                OutlinedTextField(value = destination, onValueChange = { destination = it.take(240); destinationJson = null; error = false },
                    label = { Text("Destination / direction") }, minLines = 2,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { finishTyping() }),
                    isError = error && destination.isBlank(),
                    supportingText = { Text(if (destinationPlace != null)
                        "Google Maps destination linked. Editing this text switches to a manual destination."
                        else "Enter a destination reached in this direction, including city, or choose a Google Maps link.") })
                if (initial == null) TextButton(onClick = { stop = BusAlert.defaultStop; line = "M2"; destination = BusAlert.defaultDestination; destinationJson = null }) {
                    Text("Use original M2 preset")
                }
                if (error) Text("Enter a bus line and destination.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = {
            val preset = destinationPlace == null && stop == BusAlert.defaultStop && line.trim().equals("M2", true) && destination.trim() == BusAlert.defaultDestination
            val journey = BusJourney(stop, line.trim().uppercase(), destination.trim(), initial?.enabled ?: true, offlineM2 = preset, destinationPlace = destinationPlace)
            if (journey.valid()) onApply(journey) else error = true
        }) { Text(confirmLabel) } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
    if (picker) BusStopPicker(stops.distinctBy { it.id }, initialStop = stop, onDismiss = { picker = false }) { stop = it; picker = false }
    if (destinationPicker) MapsStopLinkDialog(isDestination = true, onDismiss = { destinationPicker = false }) {
        destination = it.name
        destinationJson = Gson().toJson(it)
        error = false
        destinationPicker = false
    }
}
