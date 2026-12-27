package dev.jkcarino.extension.all.detection.vpn;

import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.RouteInfo;
import android.net.TransportInfo;
import android.os.Build;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@SuppressWarnings({"unused", "deprecation"})
public final class BypassVpnDetectionPatch {

    private static final int TYPE_WIFI = ConnectivityManager.TYPE_WIFI;
    private static final int TYPE_VPN = ConnectivityManager.TYPE_VPN;
    private static final String REPLACEMENT_INTERFACE_NAME = "wlan0";

    private static final int TRANSPORT_WIFI_AWARE = 5;
    private static final int TRANSPORT_LOWPAN = 6;
    private static final int TRANSPORT_USB = 8;
    private static final int TRANSPORT_THREAD = 9;
    private static final int TRANSPORT_SATELLITE = 10;

    private static final int[] TRANSPORT_TYPES = {
            NetworkCapabilities.TRANSPORT_CELLULAR,
            NetworkCapabilities.TRANSPORT_WIFI,
            NetworkCapabilities.TRANSPORT_BLUETOOTH,
            NetworkCapabilities.TRANSPORT_ETHERNET,
            TRANSPORT_WIFI_AWARE,
            TRANSPORT_LOWPAN,
            TRANSPORT_USB,
            TRANSPORT_THREAD,
            TRANSPORT_SATELLITE,
    };

    private static final Pattern TRANSPORTS_SECTION =
            Pattern.compile(" Transports: ([^]\\s]*)");
    private static final Pattern CAPABILITIES_SECTION =
            Pattern.compile(" Capabilities: ([^]\\s]*)");
    private static final Pattern VPN_TRANSPORT_INFO =
            Pattern.compile(" ?TransportInfo: <VpnTransportInfo[^>]*>");
    private static final Pattern INTERFACE_SECTION =
            Pattern.compile("(InterfaceName: |mInterface: |interface: )([^]\\s,}]+)");
    private static final Pattern LINK_ADDRESSES_SECTION =
            Pattern.compile("LinkAddresses: \\[[^]]*]");
    private static final Pattern DNS_ADDRESSES_SECTION =
            Pattern.compile("DnsAddresses: \\[[^]]*]");
    private static final Pattern ROUTES_SECTION =
            Pattern.compile("(Routes: )(\\[[^]]*])");

    private BypassVpnDetectionPatch() {
    }

    /**
     * Returns false for the VPN transport. For all other transports, it returns
     * the result from the original method.
     *
     * @param capabilities  the network capabilities to inspect.
     * @param transportType the transport type to inspect.
     * @return true when the network has the transport type and the type is not VPN.
     */
    public static boolean hasTransport(NetworkCapabilities capabilities, int transportType) {
        return transportType != NetworkCapabilities.TRANSPORT_VPN
                && capabilities.hasTransport(transportType);
    }

    /**
     * Returns true for {@code NET_CAPABILITY_NOT_VPN}. For all other
     * capabilities, it returns the result from the original method.
     *
     * @param capabilities the network capabilities to inspect.
     * @param capability   the capability to inspect.
     * @return true when the network has the capability or the capability is NOT_VPN.
     */
    public static boolean hasCapability(NetworkCapabilities capabilities, int capability) {
        return capability == NetworkCapabilities.NET_CAPABILITY_NOT_VPN
                || capabilities.hasCapability(capability);
    }

    /**
     * Returns the transports that the network reports from a fixed list of
     * non-VPN transports. Returns a Wi-Fi transport when the network reports
     * none of them.
     *
     * @param capabilities the network capabilities to read.
     * @return the transport types of the network, or a Wi-Fi type as a fallback.
     */
    public static int[] getTransportTypes(NetworkCapabilities capabilities) {
        int[] result = new int[TRANSPORT_TYPES.length];
        int count = 0;
        for (int transportType : TRANSPORT_TYPES) {
            if (capabilities.hasTransport(transportType)) {
                result[count++] = transportType;
            }
        }
        if (count == 0) {
            return new int[]{NetworkCapabilities.TRANSPORT_WIFI};
        }
        return Arrays.copyOf(result, count);
    }

    /**
     * Returns the capabilities of the network and makes sure that
     * {@code NET_CAPABILITY_NOT_VPN} is present. The result stays sorted.
     * <p>
     * On Android versions before S, it returns only {@code NET_CAPABILITY_NOT_VPN}.
     *
     * @param capabilities the network capabilities to read.
     * @return the capabilities of the network with NOT_VPN included.
     */
    public static int[] getCapabilities(NetworkCapabilities capabilities) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return new int[]{NetworkCapabilities.NET_CAPABILITY_NOT_VPN};
        }
        int[] result = capabilities.getCapabilities();
        for (int capability : result) {
            if (capability == NetworkCapabilities.NET_CAPABILITY_NOT_VPN) {
                return result;
            }
        }

        int[] sanitized = Arrays.copyOf(result, result.length + 1);
        sanitized[result.length] = NetworkCapabilities.NET_CAPABILITY_NOT_VPN;
        Arrays.sort(sanitized);
        return sanitized;
    }

    /**
     * Returns null on Android versions before Q or when the network has a VPN
     * transport. For other networks, it returns the original transport info.
     *
     * @param capabilities the network capabilities to read.
     * @return the transport info, or null when the transport info must stay hidden.
     */
    public static TransportInfo getTransportInfo(NetworkCapabilities capabilities) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
            return null;
        }
        return capabilities.getTransportInfo();
    }

    /**
     * Returns the text form of the network capabilities with VPN details hidden.
     *
     * @param capabilities the network capabilities to format.
     * @return the sanitized text.
     */
    public static String toString(NetworkCapabilities capabilities) {
        return sanitizeCapabilitiesString(capabilities.toString());
    }

    /**
     * Returns the interface name of the link, or null when the name belongs to
     * a VPN interface.
     *
     * @param linkProperties the link properties to read.
     * @return the interface name, or null for a VPN interface.
     */
    public static String getInterfaceName(LinkProperties linkProperties) {
        String name = linkProperties.getInterfaceName();
        return isVpnInterfaceName(name) ? null : name;
    }

    /**
     * Returns the routes of the link and removes routes that use a VPN interface.
     *
     * @param linkProperties the link properties to read.
     * @return the routes that do not use a VPN interface.
     */
    public static List<RouteInfo> getRoutes(LinkProperties linkProperties) {
        List<RouteInfo> routes = linkProperties.getRoutes();
        List<RouteInfo> filtered = new ArrayList<>(routes.size());
        for (RouteInfo route : routes) {
            if (!isVpnInterfaceName(route.getInterface())) {
                filtered.add(route);
            }
        }
        return filtered;
    }

    /**
     * Returns an empty list when the link belongs to a VPN. Returns the original
     * link addresses otherwise.
     *
     * @param linkProperties the link properties to read.
     * @return the link addresses, or an empty list for a VPN link.
     */
    public static List<LinkAddress> getLinkAddresses(LinkProperties linkProperties) {
        if (isVpnLinkProperties(linkProperties)) {
            return Collections.emptyList();
        }
        return linkProperties.getLinkAddresses();
    }

    /**
     * Returns an empty list when the link belongs to a VPN. Returns the original
     * DNS servers otherwise.
     *
     * @param linkProperties the link properties to read.
     * @return the DNS servers, or an empty list for a VPN link.
     */
    public static List<InetAddress> getDnsServers(LinkProperties linkProperties) {
        if (isVpnLinkProperties(linkProperties)) {
            return Collections.emptyList();
        }
        return linkProperties.getDnsServers();
    }

    /**
     * Returns the text form of the link properties with VPN addresses, routes,
     * and interface names hidden.
     *
     * @param linkProperties the link properties to format.
     * @return the sanitized text.
     */
    public static String toString(LinkProperties linkProperties) {
        String value = linkProperties.toString();
        if (isVpnLinkProperties(linkProperties)) {
            value = LINK_ADDRESSES_SECTION.matcher(value).replaceAll("LinkAddresses: []");
            value = DNS_ADDRESSES_SECTION.matcher(value).replaceAll("DnsAddresses: []");
            Matcher routes = ROUTES_SECTION.matcher(value);
            if (routes.find()) {
                value = value.substring(0, routes.start(2))
                        + getRoutes(linkProperties)
                        + value.substring(routes.end(2));
            }
        }
        return sanitizeInterfaceSections(value);
    }

    /**
     * Returns a disconnected Wi-Fi network info for a VPN type on Android 11
     * and later. Returns null for a VPN type on older versions. For other types,
     * it returns the result from the original method.
     *
     * @param manager     the connectivity manager to query.
     * @param networkType the network type to query.
     * @return the network info, or null for a VPN type on Android 10 or older.
     */
    public static NetworkInfo getNetworkInfo(ConnectivityManager manager, int networkType) {
        if (networkType != TYPE_VPN) {
            return manager.getNetworkInfo(networkType);
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return null;
        }

        NetworkInfo networkInfo = new NetworkInfo(TYPE_WIFI, 0, "WIFI", "");
        networkInfo.setDetailedState(
                NetworkInfo.DetailedState.DISCONNECTED,
                null,
                null
        );
        return networkInfo;
    }

    /**
     * Returns all network info entries and removes the VPN entry and null entries.
     *
     * @param manager the connectivity manager to query.
     * @return the network info entries without VPN.
     */
    public static NetworkInfo[] getAllNetworkInfo(ConnectivityManager manager) {
        NetworkInfo[] allNetworkInfo = manager.getAllNetworkInfo();

        List<NetworkInfo> result = new ArrayList<>(allNetworkInfo.length);
        for (NetworkInfo networkInfo : allNetworkInfo) {
            if (networkInfo == null || networkInfo.getType() != TYPE_VPN) {
                result.add(networkInfo);
            }
        }
        return result.toArray(new NetworkInfo[0]);
    }

    /**
     * Returns the Wi-Fi type for a VPN network and the original type otherwise.
     *
     * @param networkInfo the network info to read.
     * @return the network type without VPN.
     */
    public static int getType(NetworkInfo networkInfo) {
        int type = networkInfo.getType();
        return type == TYPE_VPN ? TYPE_WIFI : type;
    }

    /**
     * Returns "WIFI" for a VPN network or a network whose type name is "VPN".
     * Returns the original type name otherwise.
     *
     * @param networkInfo the network info to read.
     * @return the type name without VPN.
     */
    public static String getTypeName(NetworkInfo networkInfo) {
        String typeName = networkInfo.getTypeName();
        if (networkInfo.getType() == TYPE_VPN || "VPN".equalsIgnoreCase(typeName)) {
            return "WIFI";
        }
        return typeName;
    }

    /**
     * Returns the network info text with "VPN" replaced by "WIFI" for a VPN
     * network. Returns the original text otherwise.
     *
     * @param networkInfo the network info to format.
     * @return the sanitized text.
     */
    public static String toString(NetworkInfo networkInfo) {
        String value = networkInfo.toString();
        return networkInfo.getType() == TYPE_VPN ? value.replace("VPN", "WIFI") : value;
    }

    /**
     * Returns {@code wlan0} when the interface name belongs to a VPN interface.
     * Returns the original name otherwise.
     *
     * @param networkInterface the network interface to read.
     * @return the interface name without VPN.
     */
    public static String getName(NetworkInterface networkInterface) {
        String name = networkInterface.getName();
        return isVpnInterfaceName(name) ? REPLACEMENT_INTERFACE_NAME : name;
    }

    /**
     * Returns {@code wlan0} when the display name belongs to a VPN interface.
     * Returns the original display name otherwise.
     *
     * @param networkInterface the network interface to read.
     * @return the display name without VPN.
     */
    public static String getDisplayName(NetworkInterface networkInterface) {
        String displayName = networkInterface.getDisplayName();
        return isVpnInterfaceName(displayName) ? REPLACEMENT_INTERFACE_NAME : displayName;
    }

    /**
     * Returns null when the name belongs to a VPN interface. Returns the result
     * from {@link NetworkInterface#getByName(String)} otherwise.
     *
     * @param name the interface name to look up.
     * @return the network interface, or null for a VPN interface.
     * @throws SocketException when the lookup fails.
     */
    public static NetworkInterface getByName(String name) throws SocketException {
        return isVpnInterfaceName(name) ? null : NetworkInterface.getByName(name);
    }

    /**
     * Returns the network interfaces without VPN interfaces and null entries.
     * Returns null when Android returns no enumeration.
     *
     * @return the network interfaces without VPN, or null.
     * @throws SocketException when Android cannot list the interfaces.
     */
    public static Enumeration<NetworkInterface> getNetworkInterfaces()
            throws SocketException {
        Enumeration<NetworkInterface> allInterfaces =
                NetworkInterface.getNetworkInterfaces();
        if (allInterfaces == null) {
            return null;
        }

        List<NetworkInterface> filtered = new ArrayList<>();
        while (allInterfaces.hasMoreElements()) {
            NetworkInterface networkInterface = allInterfaces.nextElement();
            if (networkInterface != null && !isVpnInterfaceName(networkInterface.getName())) {
                filtered.add(networkInterface);
            }
        }
        return Collections.enumeration(filtered);
    }

    /**
     * Returns true when the interface name of the link belongs to a VPN interface.
     *
     * @param linkProperties the link properties to inspect.
     * @return true when the link uses a VPN interface, false otherwise.
     */
    private static boolean isVpnLinkProperties(LinkProperties linkProperties) {
        return isVpnInterfaceName(linkProperties.getInterfaceName());
    }

    /**
     * Tests whether an interface name belongs to a VPN interface.
     *
     * @param name the interface name to test, or null.
     * @return true when the name belongs to a VPN interface, false otherwise.
     */
    private static boolean isVpnInterfaceName(String name) {
        if (name == null) {
            return false;
        }
        String lowerName = name.toLowerCase(Locale.ROOT);
        // tunl0, gre0, and gretap0 are default Linux tunnel interfaces.
        // They exist even when no VPN is active, so they are not VPN interfaces.
        if (lowerName.equals("tunl0")
                || lowerName.equals("gre0")
                || lowerName.equals("gretap0")) {
            return false;
        }
        if (lowerName.startsWith("tun") // virtual interfaces used by VPN clients
                || lowerName.startsWith("tap") // virtual interfaces used by VPN clients
                || lowerName.startsWith("wg") // WireGuard interface
                || lowerName.startsWith("ppp") // Point-to-Point Protocol interface
                || lowerName.startsWith("ipsec") // IPsec tunnel interfaces
                || lowerName.startsWith("xfrm") // IPsec tunnel interfaces
                || lowerName.startsWith("utun") // user-space tunnel interface
                || lowerName.startsWith("l2tp") // Layer 2 Tunneling Protocol interface
                || lowerName.startsWith("gre") // Generic Routing Encapsulation tunnel interface
                || lowerName.startsWith("tailscale") // Tailscale interface
                || lowerName.startsWith("zt") // ZeroTier interface
                || lowerName.startsWith("he-ipv6") // Hurricane Electric IPv6 tunnel interface
                || lowerName.contains("vpn")) { // any interface name that contains "vpn"
            return true;
        }
        // Some Android versions name VPN interfaces with "if" followed by
        // digits, e.g., "if0".
        if (!lowerName.startsWith("if") || lowerName.length() == 2) {
            return false;
        }
        for (int i = 2; i < lowerName.length(); i++) {
            if (!Character.isDigit(lowerName.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Rewrites the text form of the network capabilities to hide VPN transports
     * and VPN transport info. It also adds {@code NOT_VPN} to the capabilities
     * list if it is missing.
     *
     * @param value the original capabilities text.
     * @return the sanitized text.
     */
    private static String sanitizeCapabilitiesString(String value) {
        Matcher transports = TRANSPORTS_SECTION.matcher(value);
        if (transports.find()) {
            String tokens = transports.group(1);
            if (tokens != null) {
                String sanitized = tokens
                        .replace("|VPN", "")
                        .replace("VPN|", "");
                if (sanitized.equals("VPN")) {
                    sanitized = "";
                }
                if (sanitized.isEmpty()) {
                    sanitized = "WIFI";
                }
                value = replaceGroup(value, transports, sanitized);
            }
        }

        Matcher capabilities = CAPABILITIES_SECTION.matcher(value);
        if (capabilities.find()) {
            String tokens = capabilities.group(1);
            if (tokens != null && !("&" + tokens + "&").contains("&NOT_VPN&")) {
                String sanitized = tokens.isEmpty() ? "NOT_VPN" : tokens + "&NOT_VPN";
                value = replaceGroup(value, capabilities, sanitized);
            }
        }

        return VPN_TRANSPORT_INFO.matcher(value).replaceFirst("");
    }

    /**
     * Replaces VPN interface names in text sections with {@code null}.
     *
     * @param value the text to sanitize.
     * @return the sanitized text.
     */
    private static String sanitizeInterfaceSections(String value) {
        Matcher matcher = INTERFACE_SECTION.matcher(value);
        StringBuilder result = new StringBuilder();
        int last = 0;
        while (matcher.find()) {
            String name = matcher.group(2);
            if (isVpnInterfaceName(name)) {
                result.append(value, last, matcher.start(2));
                result.append("null");
                last = matcher.end(2);
            }
        }
        result.append(value, last, value.length());
        return result.toString();
    }

    /**
     * Replaces group 1 of the last match in the value with the replacement text.
     *
     * @param value       the full text that contains the match.
     * @param matcher     the matcher that contains the match.
     * @param replacement the text to put in group 1.
     * @return the text with group 1 replaced.
     */
    private static String replaceGroup(String value, Matcher matcher, String replacement) {
        return value.substring(0, matcher.start(1))
                + replacement
                + value.substring(matcher.end(1));
    }
}
