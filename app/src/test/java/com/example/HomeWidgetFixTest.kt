package com.example

import com.example.data.model.Weekday
import com.example.ui.components.HomeWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * F4b additions for 24-009 (widget-order core): the pure HomeWidget ordering
 * rules the drag commit, the WEEK-only visible set and the widget manager all
 * share. Full HomeScreen rendering needs a MainViewModel seam and is specified
 * as blocked; these pin the production functions it calls.
 */
class HomeWidgetFixTest {

    @Test
    fun weekOnlyWidgetSetResolvesToJustTheWeekCard() {
        val hidden = HomeWidget.entries.filter { it != HomeWidget.WEEK }.map { it.id }.toSet()
        val resolved = HomeWidget.resolve(HomeWidget.entries.map { it.id }, hidden)
        // The production filter in HomeScreen drops WEEK when there is no routine;
        // with every other card hidden the week card is the whole page, which is
        // exactly the blank-Home case 24-003 guards with its empty-state card.
        assertEquals(listOf(HomeWidget.WEEK), resolved)
    }

    @Test
    fun freshInstallDefaultsHideOptionalCardsButKeepWeek() {
        val visible = HomeWidget.defaultVisible()
        assertTrue(HomeWidget.WEEK in visible)
        assertFalse(HomeWidget.PHOTO in visible)
        assertFalse(HomeWidget.GOAL in visible)
        assertEquals(
            setOf(HomeWidget.PHOTO.id, HomeWidget.GOAL.id),
            HomeWidget.defaultHiddenIds
        )
        assertEquals(visible, HomeWidget.resolve(emptyList(), null))
    }

    @Test
    fun mergeDropsUnknownAndDuplicateIdsAndRestoresDefaultOrder() {
        val merged = HomeWidget.merge(listOf("streak", "bogus-id", "streak", "today"))
        assertEquals(
            listOf(
                HomeWidget.ACTIONS, HomeWidget.WEEK, HomeWidget.STREAK, HomeWidget.TODAY,
                HomeWidget.STATS, HomeWidget.HEATMAP, HomeWidget.WEIGHT, HomeWidget.RECENT,
                HomeWidget.QUOTE, HomeWidget.PHOTO, HomeWidget.GOAL
            ),
            merged
        )
        assertEquals(HomeWidget.entries.size, merged.distinct().size)
    }

    @Test
    fun previewOrderIsNoOpAtOwnSlotAndMovesCardInPreview() {
        val visible = HomeWidget.defaultVisible()
        val streakIndex = visible.indexOf(HomeWidget.STREAK)
        assertEquals(
            visible,
            HomeWidget.previewOrder(visible, HomeWidget.STREAK.id, streakIndex)
        )
        assertEquals(
            visible,
            HomeWidget.previewOrder(visible, "no-such-widget", 0)
        )

        val preview = HomeWidget.previewOrder(visible, HomeWidget.STREAK.id, 0)
        assertEquals(HomeWidget.STREAK, preview.first())
        assertEquals(visible.size, preview.size)
        assertEquals(visible.toSet(), preview.toSet())
    }

    @Test
    fun moveToInsertionKeepsHiddenWeekAnchoredDuringDragCommit() {
        // Full saved order includes WEEK; the visible list excludes it because
        // no routine is active (HomeScreen filters it out of the drag list).
        val full = listOf(
            HomeWidget.TODAY, HomeWidget.WEEK, HomeWidget.STREAK, HomeWidget.STATS
        )
        val visible = listOf(HomeWidget.TODAY, HomeWidget.STREAK, HomeWidget.STATS)

        val moved = HomeWidget.moveToInsertion(
            full = full,
            visible = visible,
            draggedId = HomeWidget.STATS.id,
            insertionIndex = 0
        )
        assertEquals(HomeWidget.STATS, moved.first())
        // WEEK keeps its place relative to TODAY: the hidden card follows its
        // visible neighbour exactly as it did in the full order.
        assertEquals(
            moved.indexOf(HomeWidget.TODAY) + 1,
            moved.indexOf(HomeWidget.WEEK)
        )

        // Dropping back on its own slot changes nothing.
        val ownIndex = visible.indexOf(HomeWidget.STATS)
        assertEquals(
            full,
            HomeWidget.moveToInsertion(full, visible, HomeWidget.STATS.id, ownIndex)
        )
    }

    @Test
    fun moveClampsAtBothEndsAndAddIsIdempotent() {
        val visible = HomeWidget.defaultVisible()
        assertEquals(
            visible,
            HomeWidget.move(visible, visible.first(), -10)
        )
        assertEquals(
            visible,
            HomeWidget.move(visible, visible.last(), 10)
        )
        val moved = HomeWidget.move(visible, visible.first(), 1)
        assertEquals(visible[1], moved.first())
        assertEquals(visible[0], moved[1])

        assertEquals(visible, HomeWidget.add(visible, visible.first()))
        val added = HomeWidget.add(visible, HomeWidget.PHOTO)
        assertTrue(HomeWidget.PHOTO in added)
        assertEquals(visible.size + 1, added.size)
    }

    @Test
    fun weekdayConstantsCoverTheWholeWeek() {
        assertEquals(1, Weekday.MONDAY)
        assertEquals(7, Weekday.SUNDAY)
        assertEquals(7, Weekday.COUNT)
        assertEquals(
            listOf(1, 2, 3, 4, 5, 6, 7),
            Weekday.ordered(weekStartsOnMonday = true)
        )
        assertEquals(
            listOf(7, 1, 2, 3, 4, 5, 6),
            Weekday.ordered(weekStartsOnMonday = false)
        )
    }
}
