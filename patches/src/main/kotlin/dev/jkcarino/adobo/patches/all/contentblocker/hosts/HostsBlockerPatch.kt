package dev.jkcarino.adobo.patches.all.contentblocker.hosts

import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.filePathOption
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import java.io.File

@Suppress("unused")
val hostsBlockerPatch = patch(
    name = "Block ads, trackers, and analytics",
    description = "Blocks ads, trackers, analytics, and unwanted content in apps and games " +
        "using a hosts file.",
    default = false
) {
    val hostsOption by filePathOption(
        key = "hosts",
        default = null,
        title = "Hosts file",
        description = "The hosts file containing hosts or domains you want to block.",
        required = true
    ) { filePath ->
        !filePath.isNullOrEmpty() && File(filePath.trim()).isFile
    }

    val redirectionIpOption by stringOption(
        key = "redirectionIp",
        default = UNSPECIFIED_ADDRESS,
        values = mapOf(
            UNSPECIFIED_ADDRESS to UNSPECIFIED_ADDRESS,
            LOOPBACK_ADDRESS to LOOPBACK_ADDRESS
        ),
        title = "Redirection IP",
        description = "The IP address to redirect blocked domains to. " +
            "This will be used with your hosts list to block content.",
        required = true
    ) { ipAddress ->
        val ipAddressPattern = """^\d{1,3}\.\d{1,3}\.\d{1,3}\.\d{1,3}$""".toRegex()
        !ipAddress.isNullOrEmpty() && ipAddress.matches(ipAddressPattern)
    }

    val isWildcardOption by booleanOption(
        key = "isWildcard",
        default = true,
        title = "Wildcard blocking",
        description = "When enabled, hosts entries like \"example.com\" also block subdomains " +
            "like \"www.example.com\" and \"sub.www.example.com\". AdGuard rules such as " +
            "\"||example.com^\" always block subdomains."
    )

    dependsOn(
        baseHostsBlockerPatch {
            val hostsFile = File(hostsOption!!.trim())
            val hostsBlocker = HostsBlocker.fromFile(hostsFile)

            HostsBlockerConfig(
                hostsBlocker = hostsBlocker,
                redirectionIp = redirectionIpOption!!,
                wildcard = isWildcardOption!!
            )
        }
    )
}
