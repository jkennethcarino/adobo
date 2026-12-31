package dev.jkcarino.adobo.patches.all.contentblocker.hosts

import dev.jkcarino.adobo.patches.all.contentblocker.hosts.parsing.parseBlocklist
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.rules.AdGuardRules
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.domainSuffixes
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.isBlockableHost
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.normalizedDomain
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.urlHostOrNull
import java.io.File
import java.util.logging.Logger

/**
 * Matches hostnames against parsed hosts entries and AdGuard DNS rules.
 *
 * @property hostsEntries The normalized hosts-file and plain-domain entries.
 * @property adGuardRules The parsed AdGuard DNS rules.
 * @property ignoredRuleCount The number of unsupported rules that the parser skipped.
 */
class HostsBlocker private constructor(
    private val hostsEntries: HashSet<String>,
    private val adGuardRules: AdGuardRules,
    val ignoredRuleCount: Int,
) {
    /**
     * Returns `true` if a hostname is blocked.
     *
     * @param host The hostname or URL to inspect.
     * @param wildcard Whether hosts entries also block subdomains. The default is `true`.
     * @return `true` if the hostname is blocked, or `false` otherwise.
     */
    fun isBlocked(host: String, wildcard: Boolean = true): Boolean {
        val hostname = host.normalizedDomain()
            .urlHostOrNull()
            ?.takeIf { it.isBlockableHost() }
            ?: return false

        return adGuardRules.decide(hostname)
            ?: (isHostsEntryBlocked(hostname, wildcard) ||
                adGuardRules.isBlocked(hostname))
    }

    /**
     * Returns `true` if a hostname or one of its parent domains is in the hosts entries.
     *
     * @param host The normalized hostname to inspect.
     * @param wildcard Whether to include parent domains.
     * @return `true` if a hosts entry blocks the hostname, or `false` otherwise.
     */
    private fun isHostsEntryBlocked(host: String, wildcard: Boolean): Boolean {
        return if (wildcard) {
            host.domainSuffixes().any { it in hostsEntries }
        } else {
            host in hostsEntries
        }
    }

    /** Clears the parsed hosts entries and AdGuard DNS rules. */
    fun close() {
        hostsEntries.clear()
        adGuardRules.clear()
    }

    companion object {
        private val logger = Logger.getLogger(HostsBlocker::class.java.name)

        /**
         * Parses a blocklist from a file.
         *
         * @param file The file that contains the blocklist.
         * @return A [HostsBlocker] instance for the parsed blocklist.
         */
        fun fromFile(file: File): HostsBlocker = file.useLines { load(it) }

        /**
         * Parses a blocklist from a string.
         *
         * @param input The blocklist text to parse.
         * @return A [HostsBlocker] instance for the parsed blocklist.
         */
        fun fromString(input: String): HostsBlocker = load(input.lineSequence())

        /**
         * Extracts the host from a hostname or URL.
         *
         * @param input The hostname or URL.
         * @return The extracted host, or `null` if extraction fails.
         */
        fun extractHost(input: String): String? = input.urlHostOrNull()

        /**
         * Parses blocklist lines and builds a [HostsBlocker] instance.
         *
         * @param lines The blocklist lines to parse.
         * @return A [HostsBlocker] instance for the parsed blocklist.
         */
        private fun load(lines: Sequence<String>): HostsBlocker {
            val list = parseBlocklist(lines)
            if (list.ignoredCount > 0) {
                logger.info(
                    "Ignored ${list.ignoredCount} unsupported rule(s) while parsing blocklist."
                )
            }
            return HostsBlocker(
                hostsEntries = list.hosts,
                adGuardRules = AdGuardRules(list.rules),
                ignoredRuleCount = list.ignoredCount
            )
        }
    }
}
