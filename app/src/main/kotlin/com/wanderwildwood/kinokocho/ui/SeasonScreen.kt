package com.wanderwildwood.kinokocho.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.mudita.mmd.components.text.TextMMD
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import com.wanderwildwood.kinokocho.R
import com.wanderwildwood.kinokocho.key.Hazard
import com.wanderwildwood.kinokocho.key.Prevalence
import com.wanderwildwood.kinokocho.key.Taxon
import java.text.DateFormatSymbols
import java.util.Locale

/**
 * What the pack expects to be about this month.
 *
 * A calendar, not an identification. It says nothing about the mushroom in anyone's
 * hand — it says what season it is, which is the one thing a journal can tell you
 * before you have found anything at all, and the thing that decides where to walk.
 *
 * Deliberately offline and location-free. The apps that do this properly read live
 * weather for a place, which would cost this app both the INTERNET permission and a
 * GPS fix, and a foraging spot is exactly the thing not to hand to a weather service.
 * The month and the region pack are already here and cost nothing.
 *
 * **The dangerous ones are listed, and listed first.** A month view that quietly left
 * out the Amanitas would read as a list of things to pick, which is the one thing this
 * app must never produce.
 *
 * **And the sought-after ones are listed too**, which is not a retreat from that. The
 * top of this page used to hold nothing but poisons, and a page that can only warn is a
 * page nobody opens in September — the warning is worth most when it is on the list
 * somebody was going to read anyway. "Sought after" says people go looking for it. It
 * is not this app saying anything is safe to eat, and the line under the heading says
 * so rather than leaving it to be inferred.
 *
 * **And a way to look one up.** A hundred taxa now carry a page worth reading, and
 * there was no way to reach one out of season: the app could tell you about a morel in
 * April and had nothing to say about it in September. Typing anything searches the whole
 * pack and forgets the month; an empty box is the calendar again.
 *
 * Short on purpose. It was every taxon recorded in the month, which for September is
 * most of the pack — a calendar of everything is a calendar of nothing. What is left is
 * the ones a walker actually meets, except that anything lethal is here however rarely
 * it turns up. Dropping a death cap for being uncommon is not a trade this app makes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeasonScreen(
    taxa: List<Taxon>,
    month: Int,
    onClose: () -> Unit,
    onOpen: (String) -> Unit = {},
) {
    var query by remember { mutableStateOf("") }
    val looking = query.isNotBlank()

    val inSeason = taxa.filter { it.seasonMonths.isEmpty() || month in it.seasonMonths }
    val found = if (!looking) emptyList() else taxa
        .filter {
            it.scientificName.contains(query, ignoreCase = true) ||
                it.commonName?.contains(query, ignoreCase = true) == true
        }
        .sortedBy { it.scientificName }

    val worthKnowing = if (looking) emptyList() else worthKnowing(inSeason)
    val rest = if (looking) found else (inSeason - worthKnowing.toSet())
        .sortedBy { it.scientificName }
    val monthName = DateFormatSymbols(Locale.getDefault()).months[month - 1]

    val listState = rememberLazyListState()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        TopAppBarMMD(
            title = {
                TextMMD(if (looking) stringResource(R.string.season_title_looking) else stringResource(R.string.season_title_month, monthName))
            },
        )
        Box(Modifier.weight(1f)) {
            PagedColumn(
                Modifier,
                state = listState,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 12.dp),
                showCutRow = true,
            ) {
                item {
                    TextFieldMMD(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        placeholder = { TextMMD(stringResource(R.string.season_search_placeholder)) },
                        singleLine = true,
                    )
                    TextMMD(
                        if (looking) {
                            stringResource(R.string.season_search_count, found.size, taxa.size)
                        } else {
                            stringResource(R.string.season_month_count, inSeason.size, taxa.size, monthName)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                    )
                }

                if (worthKnowing.isNotEmpty()) {
                    item {
                        HorizontalDividerMMD(Modifier.padding(top = 10.dp))
                        TextMMD(
                            stringResource(R.string.season_worth_knowing),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        )
                        TextMMD(
                            stringResource(R.string.season_worth_knowing_body),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    items(worthKnowing.size) { i ->
                        val t = worthKnowing[i]
                        TaxonLine(t, onOpen, plate = true, confusion = confusedWith(t, inSeason))
                        if (i < worthKnowing.lastIndex) DottedRule(start = 56.dp, end = 0.dp)
                    }
                }

                item {
                    HorizontalDividerMMD(Modifier.padding(top = 10.dp))
                    TextMMD(
                        if (looking) stringResource(R.string.season_heading_found) else stringResource(R.string.season_heading_also_about),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    )
                }
                /*
                 * The same sentence the top of the page gets, for the rest of the list and for
                 * search results.
                 *
                 * The fix that stopped five rows all reading "Sought after." was applied to the
                 * short list at the top and nowhere else, so the long list under it and every
                 * search result still carried the bare label — which restates the heading and
                 * says nothing anyone can act on. Searching "morel" printed the false morel with
                 * its harm and then two morels reading only "Sought after.", when what those two
                 * rows most needed to say was that they are taken for the mushroom listed
                 * immediately above them.
                 *
                 * Against the whole pack while looking one up, because a search is explicitly
                 * "whatever month they are out in" and a confusion that only holds in season is
                 * the wrong answer to a question that has left the calendar behind. Against what
                 * is in season while browsing the month, which is what the top of the page does.
                 */
                val against = if (looking) taxa else inSeason
                items(rest.size) { i ->
                    TaxonLine(rest[i], onOpen, confusion = confusedWith(rest[i], against))
                    if (i < rest.lastIndex) DottedRule(start = 0.dp, end = 0.dp)
                }

                item {
                    OutlinedButtonMMD(
                        onClick = onClose,
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp),
                    ) { TextMMD(stringResource(R.string.season_close)) }
                }
            }
        }
    }
}

/**
 * One taxon, named, with the one thing worth saying about it here.
 *
 * Still no edibility and still no ranking. A dangerous one carries its severity and its
 * note, because that is information a person needs before they are holding it rather
 * than after; a sought-after one is marked as sought after and nothing more.
 */
@Composable
private fun TaxonLine(
    taxon: Taxon,
    onOpen: (String) -> Unit,
    plate: Boolean = false,
    confusion: Taxon? = null,
) {
    val danger = taxon.hazard.severity.alwaysShow
    // Tapping a name opens the same page a shortlist opens, with nothing laid against
    // it. Reading about a mushroom before finding one is how anybody learns which ones
    // to look at, and the page was already written.
    Row(
        Modifier.fillMaxWidth()
            .clickable { onOpen(taxon.id) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        /*
         * A thumbnail of the mushroom, where the list is short enough to want one.
         *
         * Only at the top of the page. Down in "also about" there are ninety names and
         * twelve drawings between them, and a column of mostly-empty boxes is a worse
         * list than one with no pictures at all. Up here the list is the ten worth
         * knowing, and those are the dangerous ones and what they are confused with,
         * which is exactly the set that has plates — recognising one on sight is the
         * whole reason that section is at the top.
         */
        if (plate) {
            val drawing = TaxonPlate.of(taxon.id)
            Box(Modifier.size(56.dp).padding(end = 8.dp)) {
                if (drawing != null) {
                    Image(
                        painter = painterResource(drawing),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        Column(Modifier.weight(1f)) {
        TextMMD(
            taxon.commonName?.let { "${taxon.scientificName} — $it" }
                ?: taxon.scientificName,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (danger) FontWeight.Bold else FontWeight.Normal,
        )
        when {
            danger -> TextMMD(
                when (taxon.hazard.severity) {
                    Hazard.Severity.LETHAL -> stringResource(R.string.season_hazard_lethal)
                    Hazard.Severity.SEVERE -> stringResource(R.string.season_hazard_severe)
                    else -> ""
                } + (taxon.hazard.note?.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
            )
            taxon.sought -> TextMMD(
                // What it is taken for, in preference to saying "Sought after" a fifth
                // time. The heading has already explained the word; five rows repeating
                // it say nothing a person could act on, and the mushroom standing next
                // to this one in the same week is the thing they walked out needing.
                (confusion?.let { stringResource(R.string.season_taken_for, nameOf(it), harmOf(it)) }
                    ?: stringResource(R.string.season_sought_after)) +
                    when (taxon.hazard.severity) {
                        Hazard.Severity.GI -> " " + stringResource(R.string.season_sought_gi)
                        Hazard.Severity.INTOXICATION -> " " + stringResource(R.string.season_sought_intoxicating)
                        Hazard.Severity.UNKNOWN -> " " + stringResource(R.string.season_sought_unknown)
                        else -> ""
                    },
                style = MaterialTheme.typography.bodySmall,
            )
            // Anything else the pack has something against. Without this branch a row
            // like Chlorophyllum molybdites — which the pack's own note calls the most
            // common cause of mushroom poisoning in North America — appeared down the
            // long list as a bare name with nothing beside it, because it is neither
            // lethal nor looked for. Twenty-one rows were silent that way.
            taxon.hazard.severity == Hazard.Severity.GI -> TextMMD(
                stringResource(R.string.season_hazard_gi),
                style = MaterialTheme.typography.bodySmall,
            )
            taxon.hazard.severity == Hazard.Severity.INTOXICATION -> TextMMD(
                stringResource(R.string.season_hazard_intoxicating),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        }
    }
}

/** How a confused-with mushroom is best referred to in one clause. */
@Composable
private fun nameOf(taxon: Taxon): String =
    taxon.commonName?.let { stringResource(R.string.season_the_common_name, it) } ?: taxon.scientificName

/** What it does to you, as the tail of that clause. */
@Composable
private fun harmOf(taxon: Taxon): String = when (taxon.hazard.severity) {
    Hazard.Severity.LETHAL -> stringResource(R.string.season_harm_lethal)
    Hazard.Severity.SEVERE -> stringResource(R.string.season_harm_severe)
    Hazard.Severity.GI -> stringResource(R.string.season_harm_gi)
    Hazard.Severity.INTOXICATION -> stringResource(R.string.season_harm_intoxicating)
    else -> stringResource(R.string.season_harm_other)
}

/**
 * The worst thing a sought-after mushroom is taken for, out of the ones also in season.
 *
 * This is the sentence that earns the sought-after half of the list its place on the
 * page. It says nothing about eating anything and ranks nothing — only that the two
 * are out in the same week and get mistaken for one another, which is the reason to
 * read a month page before a walk rather than after one.
 */
fun confusedWith(taxon: Taxon, inSeason: List<Taxon>): Taxon? {
    val out = inSeason.associateBy { it.id }

    /*
     * Both directions, because confusion is mutual and the pack records it once.
     *
     * This read only the taxon's own lookalike list, so a warning could appear only on
     * the row of whichever of the pair happened to be written up first — and that is
     * usually the dangerous one, whose page already says it. The row that needs the
     * sentence is the *other* one: the mushroom somebody is out looking for.
     *
     * The honey mushroom is the case that shows it. Galerina marginata lists Armillaria
     * mellea as a lookalike and its own note says people have died from a small quantity
     * picked among honey mushrooms. Armillaria mellea does not list Galerina back — so
     * the sought-after row, the one a person reads before going out, said only "Sought
     * after." while the pack held exactly the sentence it needed.
     *
     * An edge is a claim that two mushrooms get mistaken for one another. Which end it
     * was written from is an accident of how the pack was filled in.
     */
    val named = taxon.lookalikes.mapNotNull { out[it.taxon] }
    val naming = inSeason.filter { other ->
        other.id != taxon.id && other.lookalikes.any { it.taxon == taxon.id }
    }

    return (named + naming)
        .distinctBy { it.id }
        .filter { it.hazard.severity.ordinal > Hazard.Severity.UNKNOWN.ordinal }
        .maxByOrNull { it.hazard.severity.ordinal }
}

/**
 * The ones worth naming at the top, out of everything in season.
 *
 * Lethal whatever its prevalence; otherwise the ones a walker actually meets, whether
 * they are looked for or avoided. Ordered by how badly it would go to get it wrong, then
 * by how likely you are to meet it.
 *
 * A function rather than four lines inside the composable, because the rule is the part
 * worth being sure of: that a death cap cannot be dropped for being uncommon, and that
 * the list stays a list rather than becoming the pack again.
 */
fun worthKnowing(inSeason: List<Taxon>): List<Taxon> {
    val order = compareBy<Taxon>({ it.prevalence.ordinal }, { it.scientificName })

    // Everything that can kill, however rarely it turns up. Dropping a death cap for
    // being uncommon is not a trade this app makes.
    val lethal = inSeason
        .filter { it.hazard.severity == Hazard.Severity.LETHAL }
        .sortedWith(order)
    val harmful = inSeason
        .filter {
            it.hazard.severity == Hazard.Severity.SEVERE &&
                it.prevalence != Prevalence.UNCOMMON
        }
        .sortedWith(order)
    val sought = inSeason
        .filter {
            it.sought && !it.hazard.severity.alwaysShow &&
                it.prevalence != Prevalence.UNCOMMON
        }
        .sortedWith(order)

    /*
     * Half and half, rather than by severity.
     *
     * Sorting the whole list by how bad it would be put eight hazards above the first
     * mushroom anybody was looking for, which is the page it was before the sought-after
     * ones were added to it at all. The two halves are given their own room: the
     * dangerous ones lead, because a person may be holding one, and the ones people go
     * out for are on the same short list rather than below a fold nobody reaches.
     */
    val dangerous = (lethal + harmful).take(maxOf(HALF, lethal.size))
    return dangerous + sought.take(MOST - dangerous.size)
}

/**
 * How many the month view will name at the top.
 *
 * A number rather than a scroll. Ten is about what a person carries out of the door,
 * and half of them are the ones they were hoping to find.
 */
private const val MOST = 10
private const val HALF = MOST / 2

/** The row on the journal that opens it. */
@Composable
fun SeasonRow(month: Int, count: Int, onOpen: () -> Unit) {
    val monthName = DateFormatSymbols(Locale.getDefault()).months[month - 1]
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextMMD(
            pluralStringResource(R.plurals.season_row, count, count, monthName),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f, fill = false),
        )
        // The mark is for the eye; a screen reader already hears a button.
        TextMMD(
            "\u203a",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 6.dp).clearAndSetSemantics {},
        )
    }
}
