package tests
import io.github.vossiversuchtsmal.bkmrks.data.*
import io.github.vossiversuchtsmal.bkmrks.data.local.*
import io.github.vossiversuchtsmal.bkmrks.network.PageInfoFetcher
import org.junit.Assert.*
import org.junit.Test
class LogicTest {
    private val f = listOf(FolderEntity(1,"Zoo",-1), FolderEntity(2,"äpfel",-1), FolderEntity(3,"Alt",-1), FolderEntity(4,"Bio",2), FolderEntity(5,"Kern",4), FolderEntity(6,"9 Uhr",-1), FolderEntity(7,"Waise",99))
    private fun bm(id: Long, t: String, folder: Long = -1, tags: String = "", d: String = "") = BookmarkEntity(id,"https://x.de/$id",t,d,tags,folder,"","",id)
    @Test fun lettersAndTree() {
        val m = FolderTree.build(f).byIndexLetter { it.folder.title }
        assertEquals(listOf('A','W','Z','#'), m.keys.toList())
        assertEquals(listOf("Alt","äpfel"), m['A']!!.map { it.folder.title })
        assertEquals("Kern", m['A']!![1].children[0].children[0].folder.title)
        assertEquals(setOf(2L,4L,5L), FolderTree.withDescendants(f, 2))
        assertEquals(listOf("äpfel","Bio","Kern"), FolderTree.path(f, 5))
        assertTrue(FolderTree.path(f, -1).isEmpty())
    }
    @Test fun search() {
        val b = listOf(bm(1,"Rezept Kuchen",5,"backen"), bm(2,"Kuchen Rezept"), bm(3,"Brot",4,"backen,brot","ein Rezept"), bm(4,"Über uns"))
        fun q(q: String, tag: String? = null, fo: Long? = null) = BookmarkFilter.apply(b,f,q,tag,fo).map { it.id }
        assertEquals(listOf(1L,2L,3L,4L), q(""))
        assertEquals(listOf(1L,2L), q("rezept kuchen"))
        assertEquals(listOf(1L,2L,3L), q("rezept"))
        assertEquals(listOf(1L,3L), q("rezept", fo = 2))
        assertEquals(listOf(3L), q("", tag = "brot"))
        assertEquals(listOf(4L), q("uber")); assertEquals(emptyList<Long>(), q("kuchen", tag = "brot"))
    }
    @Test fun urls() {
        fun ok(s: String) = PageInfoFetcher.parseUrl(s)?.toString()
        assertEquals("https://heise.de/", ok("heise.de")); assertEquals("http://a.de/x", ok(" http://a.de/x "))
        for (s in listOf("", "heise", "https://", "https://hei", "ftp://a.de", "a b.de")) assertNull(s, ok(s))
    }
}
