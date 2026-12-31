package dev.jkcarino.adobo.patches.all.contentblocker.hosts.parsing

import dev.jkcarino.adobo.patches.all.contentblocker.hosts.rules.NetworkPattern
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.rules.NetworkRule
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.rules.RuleKey
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.hasValidLabels
import dev.jkcarino.adobo.patches.all.contentblocker.hosts.util.normalizedDomain

/** Characters that can appear in a normalized rule domain. */
private const val DOMAIN_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789-_."

/** Characters that can appear in a wildcard pattern. */
private const val WILDCARD_CHARS = "$DOMAIN_CHARS*"

/** The regular expression prefix that matches a hostname or a subdomain. */
private const val REGEX_START_HOST = "(?:^|\\.)"

/**
 * Parses one AdGuard DNS rule line.
 *
 * @param line The trimmed rule text without comments.
 * @return The parsed network rule, or `null` if the rule is unsupported or invalid.
 */
internal fun parseNetworkRule(line: String): NetworkRule? {
    val whitelist = line.startsWith("@@")
    val text = line.removePrefix("@@")

    val hasModifiers = '$' in text && !text.isRegexLiteral()
    val patternText =
        if (hasModifiers) {
            text.substringBeforeLast('$')
        } else text
    val modifiers =
        if (hasModifiers) {
            text.substringAfterLast('$').split(',')
        } else emptyList()

    var important = false
    var badFilter = false
    var denyAllowDomains: List<String>? = null

    for (rawModifier in modifiers) {
        val modifier = rawModifier.trim().lowercase()
        when {
            modifier == "important" -> important = true
            modifier == "badfilter" -> badFilter = true
            modifier.startsWith("denyallow=") && denyAllowDomains == null -> {
                denyAllowDomains = modifier.substringAfter('=')
                    .split('|')
                    .map { it.toRuleDomainOrNull() ?: return null }
            }
            else -> return null
        }
    }

    if (patternText.length < 3 && denyAllowDomains == null) {
        return null
    }

    val trimmedPattern = patternText.trim()
    val pattern = parsePattern(trimmedPattern) ?: return null
    val key = RuleKey(
        whitelist = whitelist,
        important = important,
        pattern = trimmedPattern.lowercase(),
        denyAllowDomains = denyAllowDomains
    )

    return NetworkRule(
        key = key,
        pattern = pattern,
        denyAllowDomains = denyAllowDomains,
        badfilter = badFilter
    )
}

/**
 * Returns `true` if this string has the form `/regex/`.
 *
 * @return `true` if the string starts and ends with `/` and is longer than one character.
 */
private fun String.isRegexLiteral(): Boolean =
    length > 1 && startsWith('/') && endsWith('/')

/**
 * Parses a trimmed AdGuard rule pattern.
 *
 * @param pattern The trimmed rule pattern.
 * @return The parsed pattern, or `null` if the pattern is invalid.
 */
private fun parsePattern(pattern: String): NetworkPattern? {
    if (pattern.isRegexLiteral()) {
        val body = pattern.substring(1, pattern.length - 1)
        return runCatching {
            NetworkPattern.RegexPattern(
                Regex(
                    pattern = body,
                    option = RegexOption.IGNORE_CASE
                )
            )
        }.getOrNull()
    }

    val (prefix, rest) = when {
        pattern.startsWith("||") -> REGEX_START_HOST to pattern.drop(2)
        pattern.startsWith('|') -> "^" to pattern.drop(1)
        else -> "" to pattern
    }
    val mask = rest.removeSuffix("|").removeSuffix("^")
    val rightAnchored = mask != rest

    if ('*' in mask) {
        val wildcard = mask.lowercase()
        if (
            !wildcard.hasValidLabels() ||
            !wildcard.all { it in WILDCARD_CHARS }
        ) {
            return null
        }
        return NetworkPattern.RegexPattern(
            Regex(
                patternToRegexp(
                    mask = wildcard,
                    prefix = prefix,
                    rightAnchored = rightAnchored
                )
            )
        )
    }

    val domain = mask.toRuleDomainOrNull() ?: return null

    return when (prefix) {
        REGEX_START_HOST if rightAnchored -> {
            NetworkPattern.Suffix(domain)
        }
        "^" if rightAnchored -> {
            NetworkPattern.Exact(domain)
        }
        else -> {
            NetworkPattern.RegexPattern(
                Regex(
                    patternToRegexp(
                        mask = domain,
                        prefix = prefix,
                        rightAnchored = rightAnchored
                    )
                )
            )
        }
    }
}

/**
 * Converts a wildcard mask into regular expression text.
 *
 * @param mask The pattern mask. An asterisk matches any text.
 * @param prefix The regular expression prefix for the start of the pattern.
 * @param rightAnchored Whether the pattern must match the end of the hostname.
 * @return The regular expression text.
 */
private fun patternToRegexp(
    mask: String,
    prefix: String,
    rightAnchored: Boolean,
): String {
    val body = mask
        .split('*')
        .joinToString(".*") { Regex.escape(it) }
    val end = if (rightAnchored) "$" else ""
    return "$prefix$body$end"
}

/**
 * Converts this string to a normalized rule domain.
 *
 * @return The normalized domain, or `null` if this string is not a valid rule domain.
 */
private fun String.toRuleDomainOrNull(): String? {
    if (endsWith('.') || this != trim()) return null

    return normalizedDomain().takeIf { domain ->
        domain.hasValidLabels() &&
            domain.all { it in DOMAIN_CHARS }
    }
}
