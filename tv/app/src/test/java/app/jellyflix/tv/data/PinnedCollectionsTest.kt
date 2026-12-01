package app.jellyflix.tv.data

import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PinnedCollectionsTest {
    private val ids = (0 until 9).map { "0123456789abcdef0123456789abcde$it" }

    @Test
    fun aCollectionIsPinnedAndUnpinnedUpToTheLimit() {
        var layout = HomeLayout()
        for (id in ids) layout = layout.pinToggled(id)
        assertEquals(ids.take(HomeLayout.MAX_PINNED), layout.pinned)
        assertTrue(layout.isPinned(ids[0]))
        assertFalse(layout.isPinned(ids[8]))
        val less = layout.pinToggled(ids[0])
        assertEquals(ids.subList(1, HomeLayout.MAX_PINNED), less.pinned)
        assertEquals(ids[8], less.pinToggled(ids[8]).pinned.last())
        assertFalse(layout.isDefault)
        assertFalse(HomeLayout(mergeContinue = true).isDefault)
        assertTrue(HomeLayout().isDefault)
    }

    @Test
    fun somethingThatIsNotAnIdIsNeverPinned() {
        assertEquals(HomeLayout(), HomeLayout().pinToggled("../etc/passwd"))
        assertEquals(HomeLayout(), HomeLayout().pinToggled("x"))
    }

    @Test
    fun savedChoicesAreCleanedUp() {
        val layout = HomeLayout.sanitized(true, null, null, mergeContinue = true, pinned = listOf(ids[0], ids[0], "x", 4, "a b", ids[1]))
        assertEquals(listOf(ids[0], ids[1]), layout.pinned)
        assertTrue(layout.mergeContinue)
        assertFalse(HomeLayout.sanitized(true, null, null, mergeContinue = null, pinned = null).mergeContinue)
        assertEquals(HomeLayout.MAX_PINNED, HomeLayout.sanitized(true, null, null, pinned = ids).pinned.size)
    }

    @Test
    fun theNewRowSitsAfterCollectionsAndAnOlderCopyGetsIt() {
        assertEquals(HomeRow.entries.indexOf(HomeRow.Collections) + 1, HomeRow.entries.indexOf(HomeRow.Pinned))
        assertTrue(HomeRow.Pinned in HomeLayout.sanitized(true, listOf("continue"), emptyList()).order)
    }

    @Test
    fun theChoicesGoThroughTheLocalStoreTheBackupAndTheSync() {
        val look = Appearance(home = HomeLayout(mergeContinue = true, pinned = listOf(ids[2], ids[3])))
        assertEquals(look.home, Appearance.decode(look.encode()::get).home)
        assertEquals(look.home, AppearanceBackup.parse(AppearanceBackup.merge(null, look))?.home)
    }

    @Test
    fun theKeyIsTheServersPlainFormAndComesBackAsAnId() {
        val id = UUID.fromString("01234567-89ab-cdef-0123-456789abcdef")
        val key = HomeLayout.pinKey(id)
        assertEquals("0123456789abcdef0123456789abcdef", key)
        assertEquals(id, HomeLayout.uuidOf(key))
        assertEquals(id, HomeLayout.uuidOf("01234567-89ab-cdef-0123-456789abcdef"))
        assertNull(HomeLayout.uuidOf("bx0001"))
        assertNull(HomeLayout.uuidOf("0123456789abcdef0123456789abcdeZ"))
    }
}
