package dev.jkcarino.adobo.patches.all.contentblocker.hosts.rules

/** A parsed AdGuard rule pattern. */
internal sealed interface NetworkPattern {
    /**
     * A domain suffix pattern.
     *
     * @property domain The domain that matches itself and its subdomains.
     */
    data class Suffix(val domain: String) : NetworkPattern

    /**
     * An exact hostname pattern.
     *
     * @property domain The hostname that must match exactly.
     */
    data class Exact(val domain: String) : NetworkPattern

    /**
     * A regular expression pattern.
     *
     * @property regexp The compiled regular expression.
     */
    data class RegexPattern(val regexp: Regex) : NetworkPattern
}

/**
 * The fields that identify a rule for `$badfilter` matching.
 *
 * @property whitelist Whether the rule is an exception rule.
 * @property important Whether the rule has the `$important` modifier.
 * @property pattern The rule pattern text.
 * @property denyAllowDomains The domains excluded by `$denyallow`, or `null` when the rule has no
 *   `$denyallow` modifier.
 */
internal data class RuleKey(
    val whitelist: Boolean,
    val important: Boolean,
    val pattern: String,
    val denyAllowDomains: List<String>?,
)

/**
 * A parsed AdGuard DNS rule.
 *
 * @property key The rule key for `$badfilter` matching.
 * @property pattern The parsed rule pattern.
 * @property denyAllowDomains The domains excluded by `$denyallow`, or `null` when the rule has no
 *   `$denyallow` modifier.
 * @property badfilter Whether the rule has the `$badfilter` modifier.
 */
internal class NetworkRule(
    val key: RuleKey,
    val pattern: NetworkPattern,
    val denyAllowDomains: List<String>?,
    val badfilter: Boolean,
)
