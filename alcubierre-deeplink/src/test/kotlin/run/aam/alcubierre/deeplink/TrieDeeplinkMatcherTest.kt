package run.aam.alcubierre.deeplink

import run.aam.alcubierre.deeplink.util.TestDeeplinkRequest
import run.aam.alcubierre.deeplink.util.TestDeeplinkRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull

class TrieDeeplinkMatcherTest {

    private fun createMatcher(routes: List<Pair<DeeplinkRoute, String>>): TrieDeeplinkMatcher =
        TrieDeeplinkMatcher(routes.map { (route, name) -> route to TestScreenConverter(name) })

    @Test
    fun `match single path placeholder and pass query parameter`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "screen", "{screenName}", "view")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "screen", "launcher", "view"),
            mapOf("from" to "external")
        )
        val matcher = createMatcher(listOf(routePattern to "destination_1"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen("destination_1", mapOf("screenName" to "launcher", "from" to "external")),
            result
        )
    }

    @Test
    fun `match multiple path placeholders`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "{section}", "{id}", "detail")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "products", "12345", "detail"),
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "product_detail"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen("product_detail", mapOf("section" to "products", "id" to "12345")),
            result
        )
    }

    @Test
    fun `pass multiple query parameters`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "search")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "search"),
            mapOf("query" to "kotlin", "page" to "1", "filter" to "recent")
        )
        val matcher = createMatcher(listOf(routePattern to "search_results"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen(
                "search_results",
                mapOf("query" to "kotlin", "page" to "1", "filter" to "recent")
            ),
            result
        )
    }

    @Test
    fun `match with no placeholders`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "settings", "profile")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "settings", "profile"),
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "profile_settings"))

        val result = matcher.match(route)

        assertEquals(TestScreen("profile_settings", mapOf()), result)
    }

    @Test
    fun `match with placeholder at the beginning of path`() {
        val routePattern = TestDeeplinkRoute(
            listOf("{protocol}", "user", "profile")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "user", "profile"),
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "user_profile"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen("user_profile", mapOf("protocol" to "app")),
            result
        )
    }

    @Test
    fun `match with placeholder at the end of path`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "user", "{userId}")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "user", "42"),
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "user_view"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen("user_view", mapOf("userId" to "42")),
            result
        )
    }

    @Test
    fun `match with consecutive placeholders in path`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "{category}", "{subcategory}", "{itemId}")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "electronics", "phones", "iphone-15"),
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "item_detail"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen(
                "item_detail",
                mapOf("category" to "electronics", "subcategory" to "phones", "itemId" to "iphone-15")
            ),
            result
        )
    }

    @Test
    fun `match with mixed static and placeholder segments`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "store", "{storeId}", "product", "{productId}", "reviews")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "store", "nyc-001", "product", "widget-42", "reviews"),
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "product_reviews"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen(
                "product_reviews",
                mapOf("storeId" to "nyc-001", "productId" to "widget-42")
            ),
            result
        )
    }

    @Test
    fun `match with optional query parameter missing`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "article", "{articleId}")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "article", "123"),
            mapOf() // No query parameters
        )
        val matcher = createMatcher(listOf(routePattern to "article_view"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen("article_view", mapOf("articleId" to "123")),
            result
        )
    }

    @Test
    fun `all query parameters are passed to the converter`() {
        // Query parameters are not a part of the pattern, so the matcher cannot filter them:
        // the screen converter picks the ones it needs.
        val routePattern = TestDeeplinkRoute(
            listOf("app", "news")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "news"),
            mapOf("category" to "tech", "utm_source" to "email", "utm_campaign" to "newsletter")
        )
        val matcher = createMatcher(listOf(routePattern to "news_feed"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen(
                "news_feed",
                mapOf("category" to "tech", "utm_source" to "email", "utm_campaign" to "newsletter")
            ),
            result
        )
    }

    @Test
    fun `query parameter names are lowercased`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "news")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "news"),
            mapOf("UtmSource" to "email")
        )
        val matcher = createMatcher(listOf(routePattern to "news_feed"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen("news_feed", mapOf("utmsource" to "email")),
            result
        )
    }

    @Test
    fun `first value wins when query names differ only in case`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "news")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "news"),
            linkedMapOf("tag" to "first", "TAG" to "second")
        )
        val matcher = createMatcher(listOf(routePattern to "news_feed"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen("news_feed", mapOf("tag" to "first")),
            result
        )
    }

    @Test
    fun `path placeholder wins over query parameter with the same name`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "news", "{category}")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "news", "tech"),
            mapOf("category" to "sport")
        )
        val matcher = createMatcher(listOf(routePattern to "news_feed"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen("news_feed", mapOf("category" to "tech")),
            result
        )
    }

    @Test
    fun `match with special characters in placeholder values`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "share", "{content}")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "share", "my-awesome-post"),
            mapOf("message" to "Hello%20World%21")
        )
        val matcher = createMatcher(listOf(routePattern to "share_content"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen(
                "share_content",
                mapOf("content" to "my-awesome-post", "message" to "Hello%20World%21")
            ),
            result
        )
    }

    @Test
    fun `no match when path length differs`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "screen", "{screenName}", "view")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "screen", "launcher"), // Too short
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "destination_1"))

        val result = matcher.match(route)

        assertNull(result)
    }

    @Test
    fun `no match when static segments differ`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "screen", "{screenName}", "view")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "page", "launcher", "view"), // 'page' instead of 'screen'
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "destination_1"))

        val result = matcher.match(route)

        assertNull(result)
    }

    @Test
    fun `match the most specific route when multiple patterns exist`() {
        val routePattern1 = TestDeeplinkRoute(
            listOf("app", "{category}", "list")
        )
        val routePattern2 = TestDeeplinkRoute(
            listOf("app", "product", "list")
        )
        val routePattern3 = TestDeeplinkRoute(
            listOf("app", "{category}", "{subcategory}")
        )

        val route = TestDeeplinkRequest(
            listOf("app", "product", "list"),
            mapOf()
        )

        val matcher = createMatcher(
            listOf(
                routePattern1 to "generic_list",
                routePattern2 to "product_list",
                routePattern3 to "category_view"
            )
        )

        val result = matcher.match(route)

        assertEquals(
            TestScreen("product_list", mapOf()),
            result
        )
    }

    @Test
    fun `match with empty string placeholder value`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "search", "{query}")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "search", ""),
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "empty_search"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen("empty_search", mapOf("query" to "")),
            result
        )
    }

    @Test
    fun `ignored placeholder matches any segment and is not passed to the converter`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "article", "{_}", "view")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "article", "42", "view"),
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "article_view"))

        val result = matcher.match(route)

        assertEquals(TestScreen("article_view", mapOf()), result)
    }

    @Test
    fun `ignored placeholder coexists with a named placeholder at the same position`() {
        val ignoredRoute = TestDeeplinkRoute(listOf("app", "{_}", "view"))
        val namedRoute = TestDeeplinkRoute(listOf("app", "{id}", "edit"))

        // The routes share a position, but each converter receives only placeholders of its own route
        // regardless of the insertion order.
        val insertOrders = listOf(
            listOf(ignoredRoute to "view", namedRoute to "edit"),
            listOf(namedRoute to "edit", ignoredRoute to "view")
        )

        for (routes in insertOrders) {
            val matcher = createMatcher(routes)

            assertEquals(
                TestScreen("view", mapOf()),
                matcher.match(TestDeeplinkRequest(listOf("app", "42", "view"), mapOf()))
            )
            assertEquals(
                TestScreen("edit", mapOf("id" to "42")),
                matcher.match(TestDeeplinkRequest(listOf("app", "42", "edit"), mapOf()))
            )
        }
    }

    @Test
    fun `query parameter of ignored route is not shadowed by a named placeholder of another route`() {
        val ignoredRoute = TestDeeplinkRoute(listOf("app", "{_}", "view"))
        val namedRoute = TestDeeplinkRoute(listOf("app", "{id}", "edit"))

        val insertOrders = listOf(
            listOf(ignoredRoute to "view", namedRoute to "edit"),
            listOf(namedRoute to "edit", ignoredRoute to "view")
        )

        for (routes in insertOrders) {
            val matcher = createMatcher(routes)

            assertEquals(
                TestScreen("view", mapOf("id" to "7")),
                matcher.match(TestDeeplinkRequest(listOf("app", "42", "view"), mapOf("id" to "7")))
            )
        }
    }

    @Test
    fun `placeholder value is taken from its own position when another route uses the name elsewhere`() {
        val laterRoute = TestDeeplinkRoute(listOf("app", "{_}", "{id}"))
        val earlierRoute = TestDeeplinkRoute(listOf("app", "{id}", "{_}", "details"))

        val insertOrders = listOf(
            listOf(laterRoute to "later", earlierRoute to "earlier"),
            listOf(earlierRoute to "earlier", laterRoute to "later")
        )

        for (routes in insertOrders) {
            val matcher = createMatcher(routes)

            assertEquals(
                TestScreen("later", mapOf("id" to "2")),
                matcher.match(TestDeeplinkRequest(listOf("app", "1", "2"), mapOf()))
            )
            assertEquals(
                TestScreen("earlier", mapOf("id" to "1")),
                matcher.match(TestDeeplinkRequest(listOf("app", "1", "2", "details"), mapOf()))
            )
        }
    }

    @Test
    fun `different named placeholders at the same position`() {
        val idRoute = TestDeeplinkRoute(listOf("app", "{id}", "view"))
        val nameRoute = TestDeeplinkRoute(listOf("app", "{name}", "edit"))
        val matcher = createMatcher(listOf(idRoute to "view", nameRoute to "edit"))

        assertEquals(
            TestScreen("view", mapOf("id" to "42")),
            matcher.match(TestDeeplinkRequest(listOf("app", "42", "view"), mapOf()))
        )
        assertEquals(
            TestScreen("edit", mapOf("name" to "42")),
            matcher.match(TestDeeplinkRequest(listOf("app", "42", "edit"), mapOf()))
        )
    }

    @Test
    fun `fail on patterns that differ only in placeholder names`() {
        val routePattern1 = TestDeeplinkRoute(listOf("app", "{id}", "view"))
        val routePattern2 = TestDeeplinkRoute(listOf("app", "{name}", "view"))

        assertFails {
            createMatcher(listOf(routePattern1 to "first", routePattern2 to "second"))
        }
    }

    @Test
    fun `fail on duplicate path patterns`() {
        val routePattern1 = TestDeeplinkRoute(
            listOf("app", "view")
        )
        val routePattern2 = TestDeeplinkRoute(
            listOf("app", "view")
        )

        assertFails {
            createMatcher(
                listOf(
                    routePattern1 to "view_by_type",
                    routePattern2 to "view_by_id"
                )
            )
        }
    }

    @Test
    fun `match with deep nested path`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "company", "{companyId}", "department", "{deptId}",
                "team", "{teamId}", "member", "{memberId}")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "company", "acme", "department", "eng",
                "team", "backend", "member", "john-doe"),
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "member_profile"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen(
                "member_profile",
                mapOf(
                    "companyId" to "acme",
                    "deptId" to "eng",
                    "teamId" to "backend",
                    "memberId" to "john-doe"
                )
            ),
            result
        )
    }

    @Test
    fun `match with placeholder containing dashes and underscores`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "item", "{item-id}")
        )
        val route = TestDeeplinkRequest(
            listOf("app", "item", "product-123"),
            mapOf("user_ref" to "user_456")
        )
        val matcher = createMatcher(listOf(routePattern to "item_view"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen(
                "item_view",
                mapOf("item-id" to "product-123", "user_ref" to "user_456")
            ),
            result
        )
    }

    @Test
    fun `no match with completely different structure`() {
        val routePattern = TestDeeplinkRoute(
            listOf("app", "screen", "{screenName}", "view")
        )
        val route = TestDeeplinkRequest(
            listOf("web", "page", "home"),
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "destination_1"))

        val result = matcher.match(route)

        assertNull(result)
    }

    @Test
    fun `match with single segment path`() {
        val routePattern = TestDeeplinkRoute(
            listOf("{root}")
        )
        val route = TestDeeplinkRequest(
            listOf("app"),
            mapOf()
        )
        val matcher = createMatcher(listOf(routePattern to "root_view"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen("root_view", mapOf("root" to "app")),
            result
        )
    }

    @Test
    fun `match complex real-world scenario`() {
        val routePattern = TestDeeplinkRoute(
            listOf("myapp", "shop", "{category}", "products", "{productId}")
        )
        val route = TestDeeplinkRequest(
            listOf("myapp", "shop", "electronics", "products", "laptop-xps-15"),
            mapOf(
                "variant" to "pro",
                "color" to "silver",
                "size" to "15inch",
                "ref" to "email-campaign-2024"
            )
        )
        val matcher = createMatcher(listOf(routePattern to "product_detail_page"))

        val result = matcher.match(route)

        assertEquals(
            TestScreen(
                "product_detail_page",
                mapOf(
                    "category" to "electronics",
                    "productId" to "laptop-xps-15",
                    "variant" to "pro",
                    "color" to "silver",
                    "size" to "15inch",
                    "ref" to "email-campaign-2024"
                )
            ),
            result
        )
    }

    @Test
    fun `match with shared prefixes at different depths`() {
        val routes = listOf(
            TestDeeplinkRoute(listOf("app", "store")) to "store_home",
            TestDeeplinkRoute(listOf("app", "store", "products")) to "all_products",
            TestDeeplinkRoute(listOf("app", "store", "products", "{productId}")) to "product_detail",
            TestDeeplinkRoute(listOf("app", "store", "products", "{productId}", "reviews")) to "product_reviews",
            TestDeeplinkRoute(listOf("app", "store", "categories")) to "categories_list",
            TestDeeplinkRoute(listOf("app", "store", "categories", "{categoryId}")) to "category_detail",
            TestDeeplinkRoute(listOf("app", "store", "cart")) to "shopping_cart"
        )

        val matcher = createMatcher(routes)

        val result1 = matcher.match(
            TestDeeplinkRequest(listOf("app", "store"), mapOf())
        )
        assertEquals(TestScreen("store_home", mapOf()), result1)

        val result2 = matcher.match(
            TestDeeplinkRequest(listOf("app", "store", "products"), mapOf())
        )
        assertEquals(TestScreen("all_products", mapOf()), result2)

        val result3 = matcher.match(
            TestDeeplinkRequest(listOf("app", "store", "products", "laptop-123"), mapOf())
        )
        assertEquals(TestScreen("product_detail", mapOf("productId" to "laptop-123")), result3)

        val result4 = matcher.match(
            TestDeeplinkRequest(listOf("app", "store", "products", "laptop-123", "reviews"), mapOf())
        )
        assertEquals(TestScreen("product_reviews", mapOf("productId" to "laptop-123")), result4)

        val result5 = matcher.match(
            TestDeeplinkRequest(listOf("app", "store", "categories"), mapOf())
        )
        assertEquals(TestScreen("categories_list", mapOf()), result5)

        val result6 = matcher.match(
            TestDeeplinkRequest(listOf("app", "store", "categories", "electronics"), mapOf())
        )
        assertEquals(TestScreen("category_detail", mapOf("categoryId" to "electronics")), result6)

        val result7 = matcher.match(
            TestDeeplinkRequest(listOf("app", "store", "cart"), mapOf())
        )
        assertEquals(TestScreen("shopping_cart", mapOf()), result7)
    }

    @Test
    fun `placeholder route is matched when the static segment leads to another route`() {
        val matcher = createMatcher(
            listOf(
                TestDeeplinkRoute(listOf("app", "feature", "main", "details")) to "main_details",
                TestDeeplinkRoute(listOf("app", "feature", "{id}", "edit")) to "edit",
                TestDeeplinkRoute(listOf("app", "{section}", "main", "{tab}", "info")) to "info"
            )
        )

        assertEquals(
            TestScreen("main_details", mapOf()),
            matcher.match(TestDeeplinkRequest(listOf("app", "feature", "main", "details"), mapOf()))
        )
        assertEquals(
            TestScreen("edit", mapOf("id" to "main")),
            matcher.match(TestDeeplinkRequest(listOf("app", "feature", "main", "edit"), mapOf()))
        )
        assertEquals(
            TestScreen("info", mapOf("section" to "feature", "tab" to "details")),
            matcher.match(TestDeeplinkRequest(listOf("app", "feature", "main", "details", "info"), mapOf()))
        )
        assertNull(matcher.match(TestDeeplinkRequest(listOf("app", "feature", "main", "view"), mapOf())))
    }
}
