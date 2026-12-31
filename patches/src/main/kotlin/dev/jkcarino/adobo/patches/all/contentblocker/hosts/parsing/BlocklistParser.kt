package dev.jkcarino.adobo.patches.all.contentblocker.hosts.parsing

import dev.jkcarino.adobo.patches.all.contentblocker.hosts.rules.NetworkRule
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.isBlockableHost
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.isIpLiteral
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.normalizedDomain
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.urlHostOrNull

/** Characters that can mark an AdGuard DNS rule. */
private const val ADGUARD_MARKERS = "$*^|"

/** The regular expression that matches whitespace. */
private val WHITESPACE = Regex("\\s+")

/** The markers that identify cosmetic filter rules. */
private val COSMETIC_MARKERS = listOf("##", "#@#", "#$#", "#%#", "#?#")

/** Local hostnames and IP addresses that the blocker ignores. */
private val RESERVED_HOSTS = setOf(
    "localhost", "localhost6", "localhost.localdomain", "localhost6.localdomain6",
    "local", "broadcasthost", "127.0.0.1", "0.0.0.0", "::1",
    "ip6-localhost", "ip6-loopback", "ip6-localnet", "ip6-mcastprefix",
    "ip6-allnodes", "ip6-allrouters", "ip6-allhosts",
)

/**
 * The parsed contents of a hosts file or AdGuard DNS list.
 *
 * @property hosts The blocked hostnames from hosts-file and plain-domain lines.
 * @property rules The parsed AdGuard DNS rules.
 * @property ignoredCount The number of unsupported or invalid lines that the parser skipped.
 */
internal class Blocklist(
    val hosts: HashSet<String>,
    val rules: List<NetworkRule>,
    val ignoredCount: Int,
)

/**
 * Parses blocklist lines into hosts entries and AdGuard DNS rules.
 *
 * @param lines The blocklist lines to parse.
 * @return The parsed hosts entries, rules, and ignored line count.
 */
internal fun parseBlocklist(lines: Sequence<String>): Blocklist {
    val hosts = hashSetOf<String>()
    val rules = arrayListOf<NetworkRule>()
    var ignored = 0

    for (line in lines.map { it.trim() }) {
        if (
            line.isEmpty() ||
            line.startsWith('!') ||
            line.startsWith('#')
        ) {
            continue
        }

        val opensAsRule = line.startsWith("@@") ||
            line.startsWith('|') ||
            line.startsWith('/')
        val content =
            if (opensAsRule) line else line.substringBefore('#').trim()

        val accepted = when {
            COSMETIC_MARKERS.any { marker -> marker in line } -> false
            opensAsRule || content.any { it in ADGUARD_MARKERS } -> {
                parseNetworkRule(content)
                    ?.also { rules += it } != null
            }
            else -> hosts.addHostsLine(content)
        }

        if (!accepted) {
            ignored++
        }
    }

    return Blocklist(hosts, rules, ignored)
}

/**
 * Adds hostnames from one hosts-style line to this set.
 *
 * @param line The trimmed hosts-style line.
 * @return `true` if the line format is accepted, or `false` if it is invalid.
 */
private fun MutableSet<String>.addHostsLine(line: String): Boolean {
    val tokens = line.split(WHITESPACE)

    if (tokens.size == 1) return addHostname(tokens[0])
    if (!tokens[0].isIpLiteral()) return false

    tokens.drop(1).forEach(::addHostname)

    return true
}

/**
 * Adds a normalized hostname from one token to this set.
 *
 * Reserved local hostnames are accepted but not added.
 *
 * @param token The hostname or URL token.
 * @return `true` if the token is valid or reserved, or `false` otherwise.
 */
private fun MutableSet<String>.addHostname(token: String): Boolean {
    val host = token.urlHostOrNull()?.normalizedDomain() ?: return false

    if (host in RESERVED_HOSTS) return true
    if (!host.isBlockableHost()) return false

    add(host)

    return true
}
