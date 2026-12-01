package buildlogic

/**
 * The four values a release build needs to be signed with the upload key. They all come from
 * the environment so no keystore or password is ever committed.
 */
data class ReleaseSigning(
    val storeFilePath: String,
    val storePassword: String,
    val keyAlias: String,
    val keyPassword: String,
)

/**
 * Returns the release signing inputs when the environment carries all four of them, and null
 * otherwise. A partially configured environment is treated as "not configured", so a local
 * release build keeps using the debug key instead of failing on a missing password.
 */
fun releaseSigning(env: Map<String, String?>): ReleaseSigning? {
    val storeFilePath = env[KEYSTORE_PATH]?.trim().orEmpty()
    val storePassword = env[KEYSTORE_PASSWORD]?.trim().orEmpty()
    val keyAlias = env[KEY_ALIAS]?.trim().orEmpty()
    val keyPassword = env[KEY_PASSWORD]?.trim().orEmpty()
    if (storeFilePath.isEmpty() ||
        storePassword.isEmpty() ||
        keyAlias.isEmpty() ||
        keyPassword.isEmpty()
    ) {
        return null
    }
    return ReleaseSigning(
        storeFilePath = storeFilePath,
        storePassword = storePassword,
        keyAlias = keyAlias,
        keyPassword = keyPassword,
    )
}

const val KEYSTORE_PATH = "M3U_GLOW_KEYSTORE_PATH"
const val KEYSTORE_PASSWORD = "M3U_GLOW_KEYSTORE_PASSWORD"
const val KEY_ALIAS = "M3U_GLOW_KEY_ALIAS"
const val KEY_PASSWORD = "M3U_GLOW_KEY_PASSWORD"
