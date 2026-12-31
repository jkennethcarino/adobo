package dev.jkcarino.adobo.patches.all.contentblocker.hosts.util

import java.net.IDN
import java.net.URI

/** The maximum length of a domain name in characters. */
private const val MAX_DOMAIN_LENGTH = 253

/** The maximum length of one domain label in characters. */
private const val MAX_LABEL_LENGTH = 63

/** Characters that can appear in an IPv6 literal. */
private const val IPV6_CHARS = "0123456789abcdefABCDEF:.%[]"

/**
 * Returns this string as a lowercase ASCII domain name.
 *
 * The function trims whitespace and trailing dots and converts internationalized names with
 * `IDN.toASCII`.
 *
 * @return The normalized domain name.
 */
internal fun String.normalizedDomain(): String {
    val trimmed = trim().trimEnd('.')
    val ascii =
        if (trimmed.all { it.code < 0x80 }) {
            trimmed
        } else {
            runCatching { IDN.toASCII(trimmed) }
                .getOrDefault(trimmed)
        }
    return ascii.lowercase()
}

/**
 * Returns the host part of this hostname or URL.
 *
 * @return The host, or `null` if the URI is invalid or has no host.
 */
internal fun String.urlHostOrNull(): String? {
    return runCatching {
        URI.create(
            if ("://" in this) {
                this
            } else {
                "http://$this"
            }
        ).host
    }.getOrNull()
}

/**
 * Returns `true` if this domain has a valid length and valid label lengths.
 *
 * @return `true` if the domain length and all label lengths are valid.
 */
internal fun String.hasValidLabels(): Boolean {
    return length <= MAX_DOMAIN_LENGTH &&
        split('.').all { it.length in 1..MAX_LABEL_LENGTH }
}

/**
 * Returns `true` if this domain can be blocked.
 *
 * A blockable host has at least two labels and valid label lengths.
 *
 * @return `true` if the domain is blockable.
 */
internal fun String.isBlockableHost(): Boolean = '.' in this && hasValidLabels()

/**
 * Returns this domain followed by each parent domain.
 *
 * @return A sequence of domain suffixes.
 */
internal fun String.domainSuffixes(): Sequence<String> {
    return generateSequence(this) {
        if ('.' in it) it.substringAfter('.') else null
    }
}

/**
 * Returns `true` if this domain equals one of the domains or is a subdomain of one.
 *
 * @param domains The domains to compare with.
 * @return `true` if this domain matches a domain or its subdomain.
 */
internal fun String.isSameOrSubdomainOfAny(domains: List<String>): Boolean {
    return domains.any { domain -> this == domain || endsWith(".$domain") }
}

/**
 * Returns `true` if this string is an IPv4 or IPv6 literal.
 *
 * @return `true` if the string has an IPv4 or IPv6 literal form.
 */
internal fun String.isIpLiteral(): Boolean {
    if (':' in this) return all { it in IPV6_CHARS }

    val parts = split('.')
    return parts.size == 4 &&
        parts.all { part ->
            part.length in 1..3 &&
                part.all(Char::isDigit)
        }
}
