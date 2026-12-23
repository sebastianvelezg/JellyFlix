package app.jellyflix.tv.data

/**
 * The cards the person holding the remote still has to look at, in a Match on the sofa. It lives on the TV so a card leaves the moment
 * its button is pressed, without waiting for the container; the votes are sent behind it, in order. Only the person's last vote can be
 * taken back, and only while they still have cards: with the last card the turn is over.
 */
data class CouchDeck(
    val seat: String,
    val round: Int,
    val cards: List<MatchCard>,
    val total: Int,
    /** The card just voted on, which "undo" brings back. */
    val last: MatchCard? = null,
) {
    val card: MatchCard? get() = cards.firstOrNull()

    /** The place of [card] in the round, from 1. */
    val place: Int get() = (total - cards.size + 1).coerceIn(1, maxOf(total, 1))

    /** The card on top was voted on. */
    fun voted(): CouchDeck = card?.let { copy(cards = cards.drop(1), last = it.takeIf { cards.size > 1 }) } ?: this

    /** The last card comes back to the top; voting on it again replaces the vote. */
    fun undone(): CouchDeck = last?.let { copy(cards = listOf(it) + cards, last = null) } ?: this

    /** A vote did not get through: its card comes back (once), in front of the others. */
    fun returned(card: MatchCard): CouchDeck = if (cards.any { it.id == card.id }) this else copy(cards = listOf(card) + cards, last = null)
}
