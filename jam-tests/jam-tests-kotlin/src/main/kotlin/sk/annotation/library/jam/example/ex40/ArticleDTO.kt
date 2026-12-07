package sk.annotation.library.jam.example.ex40

class AuthorDTO(var id: Long? = null, var displayName: String? = null)

open class ArticleDTO(
    var id: Long? = null,
    var title: String? = null,
    var body: String? = null,
    var author: AuthorDTO? = null,
    var language: String? = null,
    var tags: List<String>? = null,
    var wordCount: Int = 0,
)

class ArticleDetailDTO(var revisionLabel: String? = null) : ArticleDTO()
