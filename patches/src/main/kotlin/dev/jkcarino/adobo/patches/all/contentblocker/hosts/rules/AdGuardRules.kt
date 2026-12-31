package dev.jkcarino.adobo.patches.all.contentblocker.hosts.rules

import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.domainSuffixes
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.isIpLiteral
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.isSameOrSubdomainOfAny

/**
 * Matches parsed AdGuard DNS rules against hostnames.
 *
 * Rules are grouped by priority. A `$badfilter` rule disables rules with the same key.
 *
 * @param parsed The parsed AdGuard DNS rules to organize by priority.
 */
internal class AdGuardRules(parsed: List<NetworkRule>) {
    /** Rules that block hosts. */
    private val rules = RuleSet()

    /** Important rules that block hosts. */
    private val importantRules = RuleSet()

    /** Rules that allow hosts. */
    private val whitelistRules = RuleSet()

    /** Important rules that allow hosts. */
    private val importantWhitelistRules = RuleSet()

    init {
        val disabled = parsed
            .filter { it.badfilter }
            .mapTo(hashSetOf()) { it.key }

        for (rule in parsed) {
            if (!rule.badfilter && rule.key !in disabled) {
                setFor(rule.key).add(rule)
            }
        }
    }

    /**
     * Returns the result from a higher-priority rule for a hostname.
     *
     * @param host The normalized hostname to inspect.
     * @return `true` to block the hostname, `false` to allow it, or `null` when no higher-priority
     *   rule matches.
     */
    fun decide(host: String): Boolean? = when {
        importantWhitelistRules.matches(host) -> false
        importantRules.matches(host) -> true
        whitelistRules.matches(host) -> false
        else -> null
    }

    /**
     * Returns `true` if a normal-priority block rule matches a hostname.
     *
     * @param host The normalized hostname to inspect.
     * @return `true` if a normal block rule matches, or `false` otherwise.
     */
    fun isBlocked(host: String): Boolean = rules.matches(host)

    /** Clears all rule sets. */
    fun clear() {
        rules.clear()
        importantRules.clear()
        whitelistRules.clear()
        importantWhitelistRules.clear()
    }

    /**
     * Returns the rule set for a rule key.
     *
     * @param key The key that contains the rule priority flags.
     * @return The rule set for the rule priority.
     */
    private fun setFor(key: RuleKey): RuleSet = when {
        key.whitelist && key.important -> importantWhitelistRules
        key.whitelist -> whitelistRules
        key.important -> importantRules
        else -> rules
    }
}

/** Stores rules for one priority group and matches hostnames against them. */
private class RuleSet {
    /** Hostnames that match exactly. */
    private val exactHosts = hashSetOf<String>()

    /** Domains that match themselves and their subdomains. */
    private val suffixHosts = hashSetOf<String>()

    /** Domain suffixes mapped to their `$denyallow` exclusions. */
    private val denyAllowRules = hashMapOf<String, MutableList<List<String>>>()

    /** Rules that match with a regular expression. */
    private val patternRules = arrayListOf<PatternRule>()

    /**
     * Adds a parsed rule to this rule set.
     *
     * @param rule The rule to add.
     */
    fun add(rule: NetworkRule) {
        val denyAllow = rule.denyAllowDomains

        when (val pattern = rule.pattern) {
            is NetworkPattern.Suffix -> {
                if (denyAllow == null) {
                    suffixHosts += pattern.domain
                } else {
                    denyAllowRules
                        .getOrPut(pattern.domain) { arrayListOf() }
                        .add(denyAllow)
                }
            }
            is NetworkPattern.Exact -> {
                if (denyAllow == null) {
                    exactHosts += pattern.domain
                } else {
                    patternRules += PatternRule(
                        regexp = Regex("^${Regex.escape(pattern.domain)}$"),
                        denyAllowDomains = denyAllow
                    )
                }
            }
            is NetworkPattern.RegexPattern -> {
                patternRules += PatternRule(
                    regexp = pattern.regexp,
                    denyAllowDomains = denyAllow
                )
            }
        }
    }

    /**
     * Returns `true` if any rule in this set matches a hostname.
     *
     * @param host The normalized hostname to inspect.
     * @return `true` if a rule matches, or `false` otherwise.
     */
    fun matches(host: String): Boolean {
        if (host in exactHosts) return true

        val hostIsIp = host.isIpLiteral()

        return host
            .domainSuffixes()
            .any { suffix ->
                suffix in suffixHosts ||
                    !hostIsIp &&
                    denyAllowRules[suffix]?.any {
                        !host.isSameOrSubdomainOfAny(it)
                    } == true
            } || patternRules.any { it.matches(host) }
    }

    /** Removes all rules from this rule set. */
    fun clear() {
        exactHosts.clear()
        suffixHosts.clear()
        denyAllowRules.clear()
        patternRules.clear()
    }
}

/**
 * A rule that matches a hostname with a regular expression.
 *
 * @property regexp The compiled regular expression for the rule.
 * @property denyAllowDomains The domains that the rule excludes, or `null` if the rule has no
 *   `$denyallow` modifier.
 */
private class PatternRule(
    private val regexp: Regex,
    private val denyAllowDomains: List<String>?,
) {
    /**
     * Returns `true` if the rule matches a hostname.
     *
     * @param host The normalized hostname to inspect.
     * @return `true` if the pattern matches and `$denyallow` does not exclude the hostname.
     */
    fun matches(host: String): Boolean = when {
        denyAllowDomains != null &&
            (host.isIpLiteral() ||
                host.isSameOrSubdomainOfAny(denyAllowDomains)) -> {
            false
        }
        else -> regexp.containsMatchIn(host)
    }
}
