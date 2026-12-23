package app.jellyflix.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CouchDeckTest {
    private fun card(id: String) = MatchCard(id, "Film $id", "Movie", null, null, emptyList(), null)
    private val deck = CouchDeck("seat", 1, listOf(card("a"), card("b"), card("c")), total = 3)

    private fun CouchDeck.ids() = cards.map { it.id }

    @Test
    fun `a vote takes the card off the top and moves on`() {
        val next = deck.voted()
        assertEquals("b", next.card?.id)
        assertEquals("a", next.last?.id)
        assertEquals(listOf(1, 2), listOf(deck.place, next.place))
    }

    @Test
    fun `undo brings back the last card only, once`() {
        val back = deck.voted().voted().undone()
        assertEquals(listOf("b", "c"), back.ids())
        assertNull(back.last)
        assertEquals(back, back.undone())
    }

    @Test
    fun `with the last card the turn is over, there is nothing to undo`() {
        val over = deck.voted().voted().voted()
        assertNull(over.card)
        assertNull(over.last)
        assertEquals(over, over.undone())
        assertEquals(over, over.voted())
    }

    @Test
    fun `a vote that did not get through brings its card back, never twice`() {
        val back = deck.voted().voted().returned(card("a"))
        assertEquals(listOf("a", "c"), back.ids())
        assertEquals(back, back.returned(card("a")))
    }
}
