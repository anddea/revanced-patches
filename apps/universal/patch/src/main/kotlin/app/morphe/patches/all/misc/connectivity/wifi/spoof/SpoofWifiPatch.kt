package app.morphe.patches.all.misc.connectivity.wifi.spoof

import app.morphe.extension.all.connectivity.wifi.spoof.bindings.SpoofWifiPatch as SpoofWifi
import app.morphe.patches.all.UniversalPatchStrings
import app.reseam.patch.patch

private val redirects = listOf(
    "Landroid/content/Context;" to SpoofWifi.getSystemService1,
    "Landroid/content/Context;" to SpoofWifi.getSystemService2,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.getActiveNetworkInfo,
    "Landroid/net/NetworkInfo;" to SpoofWifi.isConnected,
    "Landroid/net/NetworkInfo;" to SpoofWifi.isConnectedOrConnecting,
    "Landroid/net/NetworkInfo;" to SpoofWifi.isAvailable,
    "Landroid/net/NetworkInfo;" to SpoofWifi.getState,
    "Landroid/net/NetworkInfo;" to SpoofWifi.getDetailedState,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.isActiveNetworkMetered,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.getActiveNetwork,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.getNetworkInfo,
    "Landroid/net/NetworkCapabilities;" to SpoofWifi.hasTransport,
    "Landroid/net/NetworkCapabilities;" to SpoofWifi.hasCapability,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.registerBestMatchingNetworkCallback,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.registerDefaultNetworkCallback1,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.registerDefaultNetworkCallback2,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.registerNetworkCallback1,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.registerNetworkCallback2,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.registerNetworkCallback3,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.requestNetwork1,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.requestNetwork2,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.requestNetwork3,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.requestNetwork4,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.requestNetwork5,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.unregisterNetworkCallback1,
    "Landroid/net/ConnectivityManager;" to SpoofWifi.unregisterNetworkCallback2,
)

@Suppress("unused")
val spoofWifiPatch = patch(UniversalPatchStrings.spoofWifiConnection) {
    description(UniversalPatchStrings.spoofWifiConnectionDescription)

    execute {
        redirects.forEach { (owner, to) -> bytecode.redirectCalls(owner, to.name, to) }
    }
}
