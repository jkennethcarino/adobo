package dev.jkcarino.adobo.patches.all.contentblocker.hosts

import app.morphe.patcher.StringComparisonType
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.replaceStrings
import app.morphe.patcher.string
import app.morphe.patcher.util.proxy.mutableTypes.encodedValue.MutableStringEncodedValue
import com.android.tools.smali.dexlib2.iface.value.StringEncodedValue
import com.android.tools.smali.dexlib2.immutable.value.ImmutableStringEncodedValue
import dev.jkcarino.adobo.util.findMutableFieldOf
import java.util.logging.Logger

const val UNSPECIFIED_ADDRESS = "0.0.0.0"
const val LOOPBACK_ADDRESS = "127.0.0.1"

/**
 * Configuration for the hosts blocker patch.
 *
 * @property hostsBlocker The parsed hosts entries and AdGuard DNS rules.
 * @property redirectionIp The IP address that replaces blocked hosts.
 * @property wildcard Whether hosts entries also block subdomains. AdGuard rules use their own
 *   anchors.
 */
data class HostsBlockerConfig(
    val hostsBlocker: HostsBlocker,
    val redirectionIp: String = UNSPECIFIED_ADDRESS,
    val wildcard: Boolean = true,
)

/**
 * Creates a patch that replaces blocked hosts in string constants and static string fields.
 *
 * @param configProvider Supplies the blocklist and patch options when the patch runs.
 * @return A patch that redirects blocked hosts to the redirection IP address.
 */
fun baseHostsBlockerPatch(
    configProvider: () -> HostsBlockerConfig,
) = patch {
    val logger = Logger.getLogger(this::class.java.name)

    execute {
        val (hostsBlocker, redirectionIp, wildcard) = configProvider()
        val blockedHosts = mutableSetOf<String>()

        /**
         * Replaces a blocked host in a string with the redirection IP.
         *
         * @param value The string to inspect.
         * @param updateBlockedHosts Whether to record the blocked host for logging.
         * @return The updated string, or null if the host is not blocked.
         */
        fun replaceBlockedHost(
            value: String,
            updateBlockedHosts: Boolean = true,
        ): String? {
            if (!hostsBlocker.isBlocked(value, wildcard)) {
                return null
            }

            val blockedHost = HostsBlocker.extractHost(value) ?: return null
            if (updateBlockedHosts) {
                blockedHosts.add(blockedHost)
            }

            return value.replace(
                oldValue = blockedHost,
                newValue = redirectionIp,
                ignoreCase = true
            )
        }

        replaceStrings(string(".", StringComparisonType.CONTAINS)) { _, _, value ->
            replaceBlockedHost(value)
        }

        classDefForEach { classDef ->
            val matchingFields =
                classDef.fields.mapNotNull { field ->
                    val fieldValue =
                        (field.initialValue as? StringEncodedValue)?.value
                            ?: return@mapNotNull null

                    if (!hostsBlocker.isBlocked(fieldValue, wildcard)) {
                        return@mapNotNull null
                    }
                    field to fieldValue
                }

            if (matchingFields.isEmpty()) {
                return@classDefForEach
            }

            val mutableClass = mutableClassDefBy(classDef)

            for ((field, fieldValue) in matchingFields) {
                val updatedValue = replaceBlockedHost(fieldValue) ?: continue
                val mutableField = mutableClass.findMutableFieldOf(field)

                mutableField.initialValue = MutableStringEncodedValue(
                    ImmutableStringEncodedValue(updatedValue)
                )
            }
        }

        blockedHosts.forEach { host ->
            logger.info("[Found] $host blocked.")
        }

        hostsBlocker.close()
        blockedHosts.clear()
    }
}
