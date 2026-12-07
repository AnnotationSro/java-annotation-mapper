package sk.annotation.library.jam.example.ex40

class AuthorRef(var id: Long? = null, var login: String? = null)

class ArticleMeta(var language: String? = null, var tags: MutableList<String> = mutableListOf())

open class Article(
    var id: Long? = null,
    var title: String? = null,
    var body: String? = null,
    var author: AuthorRef? = null,
    var meta: ArticleMeta? = null,
    var revision: Int = 0,
    var changedBy: String? = null,
)
