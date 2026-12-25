package run.aam.alcubierre.deeplink.util

import run.aam.alcubierre.deeplink.DeeplinkRequest
import run.aam.alcubierre.deeplink.DeeplinkRoute

class TestDeeplinkRoute(
    override val segments: List<String>
) : DeeplinkRoute

class TestDeeplinkRequest(
    override val segments: List<String>,
    query: Map<String, String>
) : DeeplinkRequest {

    override val query: DeeplinkRequest.QueryPart = TestQueryPart(query)

    class TestQueryPart(
        private val values: Map<String, String>
    ) : DeeplinkRequest.QueryPart {

        override val names: Set<String>
            get() = values.keys

        override fun get(name: String): String? =
            values[name]
    }
}
