package sk.annotation.library.jam.example.ex40

import sk.annotation.library.jam.annotations.*
import sk.annotation.library.jam.annotations.enums.IgnoreType
import sk.annotation.library.jam.annotations.enums.MapperVisibility

// Plain service, typically injected by an IoC container
open class AuthorDirectory {
    open fun toAuthorDTO(ref: AuthorRef): AuthorDTO = AuthorDTO(ref.id, ref.login?.uppercase())
}

@Mapper
@MapperConfig(
    fieldIgnore = [
        FieldIgnore(types = [Article::class], value = ["id", "revision", "changedBy"], ignored = IgnoreType.IGNORE_WRITE),
        FieldIgnore(types = [ArticleDTO::class], value = ["wordCount"]),
    ],
)
abstract class ArticleMapper {
    // lateinit exposes the field with the setter visibility, JAM uses it as a custom mapper
    lateinit var authors: AuthorDirectory

    val trail = mutableListOf<String>()

    abstract fun toDTO(article: Article): ArticleDTO

    abstract fun update(dto: ArticleDTO?, article: Article?): Article?

    // Public generic helper; the extra parameter keeps it out of JAM's converters
    fun <T : ArticleDTO> toAnyDTO(article: Article, revisionPrefix: String, @Return(true) ret: T): T {
        @Suppress("UNCHECKED_CAST")
        val dto = fill(article, ret) as T
        if (dto is ArticleDetailDTO) dto.revisionLabel = revisionPrefix + article.revision
        return dto
    }

    protected abstract fun fill(article: Article, @Return(true) ret: ArticleDTO): ArticleDTO

    // Partial mapping of an embedded part into the same DTO
    protected abstract fun copyMeta(meta: ArticleMeta?, @Return(true) dto: ArticleDTO): ArticleDTO

    protected fun onArticleDTO(article: Article?, dto: ArticleDTO?) {
        if (article == null || dto == null) return
        copyMeta(article.meta, dto)
        dto.wordCount = normalize(article.body)?.split(" ")?.size ?: 0
        trail.add("toDTO:" + article.title)
    }

    protected fun onArticle(dto: Any?, article: Article?) {
        if (dto !is ArticleDTO || article == null) return
        article.revision++
        article.changedBy = "mapper"
    }

    // String -> String: without IGNORED it would become a converter for every text field
    @JamVisibility(MapperVisibility.IGNORED)
    fun normalize(text: String?): String? = text?.trim()?.replace(Regex("\\s+"), " ")
}
