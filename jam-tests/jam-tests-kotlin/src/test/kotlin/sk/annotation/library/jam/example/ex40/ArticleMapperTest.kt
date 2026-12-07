package sk.annotation.library.jam.example.ex40

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import sk.annotation.library.jam.utils.MapperUtil

class ArticleMapperTest {
    private val mapper = MapperUtil.getMapper(ArticleMapper::class.java)

    @BeforeEach
    fun setUp() {
        mapper.authors = AuthorDirectory()
        mapper.trail.clear()
    }

    private fun article() = Article(
        id = 3,
        title = "  Hello   World ",
        body = "Kotlin  meets   annotation processing",
        author = AuthorRef(8, "alice"),
        meta = ArticleMeta("en", mutableListOf("kotlin", "kapt")),
        revision = 4,
    )

    @Test
    fun interceptorCompletesDTOFromEmbeddedPart() {
        val dto = mapper.toDTO(article())

        assertEquals("en", dto.language)
        assertEquals(listOf("kotlin", "kapt"), dto.tags)
        assertEquals(4, dto.wordCount)
        assertEquals(listOf("toDTO:  Hello   World "), mapper.trail)
    }

    @Test
    fun customMapperFromLateinitPropertyIsUsed() {
        val dto = mapper.toDTO(article())

        assertEquals(8L, dto.author?.id)
        assertEquals("ALICE", dto.author?.displayName)
    }

    @Test
    fun ignoredHelperIsNotUsedAsConverter() {
        assertEquals("  Hello   World ", mapper.toDTO(article()).title)
    }

    @Test
    fun interceptorWithAnySourceRunsOnUpdate() {
        val target = Article(id = 1, revision = 7)
        val dto = mapper.toDTO(article()).apply { id = 99; title = "New title" }

        assertSame(target, mapper.update(dto, target))
        assertEquals(1L, target.id)
        assertEquals("New title", target.title)
        assertEquals(8, target.revision)
        assertEquals("mapper", target.changedBy)
    }

    @Test
    fun nullDTOKeepsTarget() {
        val target = Article(revision = 7)

        assertSame(target, mapper.update(null, target))
        assertEquals(7, target.revision)
        assertNull(target.changedBy)
    }

    @Test
    fun genericHelperKeepsSubtype() {
        val detail = ArticleDetailDTO()

        val result: ArticleDetailDTO = mapper.toAnyDTO(article(), "rev-", detail)

        assertSame(detail, result)
        assertEquals("rev-4", detail.revisionLabel)
        assertEquals("en", detail.language)
        assertEquals("ALICE", detail.author?.displayName)
    }
}
