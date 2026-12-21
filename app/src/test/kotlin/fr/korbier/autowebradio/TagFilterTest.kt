package fr.korbier.autowebradio

import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TagFilterTest {
    private fun station(id: String, vararg tags: String) = Station(id, id, "https://$id.example/s").copy(tags = tags.toList())

    private val stations = listOf(station("a", "jazz", "rock"), station("b", "jazz"), station("c"), station("d", "rock", "pop"))

    @Test
    fun `available tags are counted and sorted alphabetically`() {
        assertEquals(
            listOf(TagCount("jazz", 2), TagCount("pop", 1), TagCount("rock", 2)),
            TagFilter.available(stations)
        )
    }

    @Test
    fun `filter keeps stations with all selected tags`() {
        assertEquals(stations, TagFilter.apply(stations, emptyList()))
        assertEquals(listOf("a", "b"), TagFilter.apply(stations, listOf("jazz")).map { it.id })
        assertEquals(listOf("a"), TagFilter.apply(stations, listOf("jazz", "rock")).map { it.id })
        assertTrue(TagFilter.apply(stations, listOf("metal")).isEmpty())
    }

    @Test
    fun `random avoids the current station when possible`() {
        val two = stations.take(2)
        repeat(20) { assertEquals("b", TagFilter.random(two, "a", Random(it))?.id) }
        assertEquals("a", TagFilter.random(listOf(stations[0]), "a")?.id)
        assertNull(TagFilter.random(emptyList(), null))
    }

    @Test
    fun `merge order reassigns only the visible slots`() {
        assertEquals(listOf("d", "x", "a", "y"), TagFilter.mergeOrder(listOf("a", "x", "d", "y"), listOf("d", "a")))
    }

    @Test
    fun `enrichment looks each station up once and stops on network failure`() = runBlocking {
        val store = object : StationStore {
            var text: String? = null
            override fun read() = text
            override fun write(value: String) {
                text = value
            }
        }
        val repository = StationRepository(store)
        repository.add("Une", "https://une.example/s")
        repository.add("Deux", "https://deux.example/s")
        var calls = 0
        val found: suspend (List<String>) -> Lookup<DirectoryInfo> = {
            calls++
            Lookup.Found(DirectoryInfo(it))
        }
        val done = TagEnrichment.run(repository, { found(listOf("jazz")) }, {})
        assertEquals(2, done)
        assertEquals(2, calls)
        assertEquals(0, TagEnrichment.run(repository, { found(emptyList()) }, {}))
        assertEquals(2, calls)
        repository.add("Trois", "https://trois.example/s")
        assertEquals(0, TagEnrichment.run(repository, { Lookup.Offline }, {}))
        assertEquals(false, repository.find(repository.all().last().id)!!.tagsChecked)
    }

    @Test
    fun `run one fetches tags of a station added without any`() = runBlocking {
        val store = object : StationStore {
            var text: String? = null
            override fun read() = text
            override fun write(value: String) {
                text = value
            }
        }
        val repository = StationRepository(store)
        val added = repository.add("Une", listOf(StreamVariant("", "https://une.example/s")))
        assertEquals(false, TagEnrichment.runOne(repository, added) { Lookup.Offline })
        val details = StationInfo("https://une.example", "français", "France", "MP3", 128, 42)
        val info = DirectoryInfo(listOf("jazz"), "https://une.example/logo.png", details)
        assertEquals(true, TagEnrichment.runOne(repository, added) { Lookup.Found(info) })
        assertEquals(details, repository.find(added.id)!!.info)
        val reread = StationCodec.decode(StationCodec.encode(repository.all())).first { it.id == added.id }
        assertEquals(details, reread.info)
        assertEquals(true, reread.infoChecked)
        assertEquals(listOf("jazz"), repository.find(added.id)!!.tags)
        assertEquals("https://une.example/logo.png", repository.find(added.id)!!.logoUrl)
        assertEquals(false, TagEnrichment.runOne(repository, repository.find(added.id)!!) { Lookup.Found(DirectoryInfo(listOf("x"))) })
    }

    @Test
    fun `directory logo never replaces a logo already set`() = runBlocking {
        val store = object : StationStore {
            var text: String? = null
            override fun read() = text

            override fun write(text: String) {
                this.text = text
            }
        }
        val repository = StationRepository(store)
        val own = repository.add("Une", "https://une.example/s", "https://une.example/mien.png")
        TagEnrichment.runOne(repository, own) { Lookup.Found(DirectoryInfo(listOf("jazz"), "https://annuaire.example/logo.png")) }
        assertEquals("https://une.example/mien.png", repository.find(own.id)!!.logoUrl)
        assertEquals(listOf("jazz"), repository.find(own.id)!!.tags)
    }

    @Test
    fun `codec round trips tags and reads old lines`() {
        val tagged = station("a", "jazz", "swing").copy(tagsChecked = true)
        val checkedEmpty = station("b").copy(tagsChecked = true)
        val streams = listOf(StreamVariant("hi", "https://m/1"), StreamVariant("lo", "https://m/2"))
        val multi = Station("m", "M", streams, null, 2, 1, listOf("pop"), true)
        val all = listOf(tagged, checkedEmpty, station("c").copy(position = 3), multi.copy(position = 4))
            .mapIndexed { i, s -> s.copy(position = i) }
        assertEquals(all, StationCodec.decode(StationCodec.encode(all)))
        assertEquals(listOf(Station("x", "X", "https://x/s", null, 0)), StationCodec.decode("x\tX\thttps://x/s\t\t0"))
        assertEquals(1, StationCodec.decode("x\tX\thttps://x/s\t\t0\t1").size)
    }

    @Test
    fun `m3u keeps tags through export and import`() {
        val text = StationM3u.export(listOf(station("a", "jazz", "rock"), station("b")))
        val drafts = StationM3u.parse(text)
        assertEquals(listOf("jazz", "rock"), drafts[0].tags)
        assertTrue(drafts[1].tags.isEmpty())
        assertTrue("group-title" !in text.lines().last { it.startsWith("#EXTINF") })
    }

    @Test
    fun `favorites filter combines with tags and survives the codec`() {
        val favorites = stations.map { if (it.id in listOf("a", "c")) it.copy(favorite = true) else it }
        assertEquals(listOf("a", "c"), TagFilter.apply(favorites, emptyList(), true).map { it.id })
        assertEquals(listOf("a"), TagFilter.apply(favorites, listOf("jazz"), true).map { it.id })
        val decoded = StationCodec.decode(StationCodec.encode(favorites.mapIndexed { i, s -> s.copy(position = i) }))
        assertEquals(listOf(true, false, true, false), decoded.map { it.favorite })
        assertEquals(listOf("jazz", "rock"), decoded[0].tags)
    }

    @Test
    fun `repository toggles favorite`() {
        val store = object : StationStore {
            var text: String? = null
            override fun read() = text

            override fun write(value: String) {
                text = value
            }
        }
        val repository = StationRepository(store)
        val id = repository.add("Une", "https://une.example/s").id
        assertEquals(true, repository.setFavorite(id, true)?.favorite)
        assertEquals(true, StationRepository(store).find(id)?.favorite)
        assertEquals(false, repository.setFavorite(id, false)?.favorite)
    }
}
