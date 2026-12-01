package site.resortpro.android.feature.checkout

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okio.ByteString.Companion.decodeBase64

/** Compare identities only; the API still verifies the JWT signature and authorizes the write. */
internal fun sameCheckoutIdentity(first: String, second: String): Boolean {
    fun identity(token: String): Pair<String, String>? = runCatching {
        val payload = token.split('.').getOrNull(1)?.decodeBase64()?.utf8() ?: return null
        val claims = Json.parseToJsonElement(payload).jsonObject
        val user = claims["sub"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        val tenant = claims["tenantId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        user to tenant
    }.getOrNull()
    val initial = identity(first) ?: return false
    return initial == identity(second)
}
