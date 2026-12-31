package com.wanderwildwood.kinokocho.ui

import androidx.annotation.StringRes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import android.text.format.DateFormat
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.mudita.mmd.components.text.TextMMD
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import com.wanderwildwood.kinokocho.R
import com.wanderwildwood.kinokocho.data.FullObservation
import java.util.Locale

/**
 * Everything recorded, newest first.
 *
 * The list is the app. A journal that opens on a form is a form; one that opens on
 * what you have already found is a journal, and the reason to carry it is that the
 * last three walks are in your hand.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(
    entries: List<FullObservation>,
    onOpen: (Long) -> Unit,
    onNew: () -> Unit,
    onAbout: () -> Unit,
    onBackup: () -> Unit = {},
    deleted: Boolean = false,
    /** What the Undo bar says: a find deleted from the journal, or one thrown away. */
    @StringRes deletedText: Int = R.string.journal_deleted,
    onUndo: () -> Unit = {},
    seasonRow: (@Composable () -> Unit)? = null,
) {
    // The i opens the two things behind it: the backup, and About.
    var menu by rememberSaveable { mutableStateOf(false) }
    if (menu) {
        JournalMenu(
            onDismiss = { menu = false },
            onBackup = { menu = false; onBackup() },
            onAbout = { menu = false; onAbout() },
        )
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {

            TopAppBarMMD(
                title = { TextMMD(stringResource(R.string.journal_title)) },
                actions = {
                    // Backup and About live behind an i, not in a settings list: it is the first
                    // thing a stranger looks for and neither is a setting. A 22dp mark in a 48dp
                    // target, the same three numbers as every other app of this shop.
                    Box(
                        Modifier.size(48.dp).clickable(role = Role.Button) { menu = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Info,
                            contentDescription = stringResource(R.string.journal_cd_about),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
            )

            // What is about this month, before anything has been found. It is the one
            // thing a journal can say when it is still empty.
            if (seasonRow != null) {
                seasonRow()
                DottedRule()
            }

            /*
             * A way to find one again.
             *
             * A journal is kept for years, and the whole point of keeping it is going
             * back to something. Newest-first with no way to look is fine at a dozen
             * finds and useless at three hundred — "that white one from the spring, below
             * the spring" is a thing a person remembers in exactly these terms: a name, a
             * place, a month.
             *
             * It appears only once there is enough to lose something in. A search box
             * over four finds is furniture.
             */
            var query by remember { mutableStateOf("") }
            if (entries.size > ENOUGH_TO_LOSE_ONE_IN) {
                TextFieldMMD(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    placeholder = { TextMMD(stringResource(R.string.journal_search_placeholder)) },
                    singleLine = true,
                )
            }
            val context = LocalContext.current
            val locale = FindDate.locale(context.resources)
            val twentyFourHour = DateFormat.is24HourFormat(context)
            val shown = remember(entries, query, locale, twentyFourHour) {
                entries.matching(query, locale, twentyFourHour)
            }

            when {
                entries.isEmpty() -> Empty(Modifier.weight(1f))
                shown.isEmpty() -> Column(
                    Modifier.weight(1f).fillMaxWidth().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TextMMD(
                        stringResource(R.string.journal_search_no_match),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                else -> {
                    val listState = rememberLazyListState()
                    Box(Modifier.weight(1f)) {
                        PagedColumn(state = listState, showCutRow = true) {
                            items(shown, key = { it.observation.id }) { entry ->
                                EntryRow(entry, onOpen = { onOpen(entry.observation.id) })
                                DottedRule()
                            }
                        }
                    }
                }
            }

            // After a delete or a discard, until the person moves on: the way to put the find back.
            if (deleted) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).testTag("undo_bar")) {
                    TextMMD(stringResource(deletedText), style = MaterialTheme.typography.bodyMedium)
                    OutlinedButtonMMD(
                        onClick = onUndo,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(48.dp),
                    ) { TextMMD(stringResource(R.string.journal_undo)) }
                }
            }

            ButtonMMD(
                onClick = onNew,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            ) { TextMMD(stringResource(R.string.journal_record_a_find)) }
        }
    }
}

@Composable
private fun Empty(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(R.drawable.art_launcher_chanterelle),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(72.dp),
        )
        TextMMD(
            stringResource(R.string.journal_empty_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp),
        )
        TextMMD(
            stringResource(R.string.journal_empty_body),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/**
 * One find: its name large, and one quiet line under it.
 *
 * The name is only ever what somebody wrote down; the app does not guess one, so a find
 * without it says so. How much of the sheet was filled in, the photographs and a spore
 * print still to come are inside the find, and so is deleting it.
 */
@Composable
private fun EntryRow(entry: FullObservation, onOpen: () -> Unit) {
    val context = LocalContext.current
    val named = entry.observation.identifiedAs.takeIf { it.isNotBlank() }

    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        TextMMD(
            named ?: stringResource(R.string.journal_not_named),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (named != null) FontWeight.Bold else FontWeight.Normal,
        )
        TextMMD(
            listOfNotNull(
                FindDate.brief(context, entry.observation.recordedAt),
                rowDetail(entry.observation.placeNote, entry.observation.note),
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** What follows the date on a row: the place, else the note, on one run of text; null if neither. */
internal fun rowDetail(place: String, note: String): String? =
    listOf(place, note)
        .firstOrNull { it.isNotBlank() }
        ?.trim()
        ?.replace(Regex("\\s+"), " ")

/**
 * The finds a search matches, or all of them when nothing is being searched for.
 *
 * Matches on the four things a person actually remembers about a find: what it turned out
 * to be, where it was, what they wrote about it, and roughly when. The date is matched as
 * the words it is displayed as, so "September" and "2026" both work and neither needs a
 * date picker to express.
 */
fun List<FullObservation>.matching(
    query: String,
    locale: Locale = Locale.getDefault(),
    twentyFourHour: Boolean = false,
): List<FullObservation> {
    val q = query.trim()
    if (q.isBlank()) return this
    return filter { entry ->
        val o = entry.observation
        listOf(o.identifiedAs, o.placeNote, o.note, FindDate.searchable(o.recordedAt, locale, twentyFourHour))
            .any { it.contains(q, ignoreCase = true) }
    }
}

/**
 * How many finds it takes before a journal is worth searching.
 *
 * Below this the list is the search. A box over four finds is furniture.
 */
private const val ENOUGH_TO_LOSE_ONE_IN = 6
