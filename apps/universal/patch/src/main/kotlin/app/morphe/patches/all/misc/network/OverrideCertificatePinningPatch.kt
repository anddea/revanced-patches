package app.morphe.patches.all.misc.network

import app.morphe.patches.all.UniversalPatchStrings
import app.reseam.patch.patch

private const val NETWORK_SECURITY_CONFIG_ATTRIBUTE_NAME = "android:networkSecurityConfig"

private val NETWORK_SECURITY_CONFIG = """
    <?xml version="1.0" encoding="utf-8"?>
    <network-security-config>
        <base-config cleartextTrafficPermitted="true">
            <trust-anchors>
                <certificates src="system" />
                <certificates
                    src="user"
                    overridePins="true" />
            </trust-anchors>
        </base-config>
        <debug-overrides>
            <trust-anchors>
                <certificates src="system" />
                <certificates
                    src="user"
                    overridePins="true" />
            </trust-anchors>
        </debug-overrides>
    </network-security-config>
""".trimIndent()

@Suppress("unused")
val overrideCertificatePinningPatch = patch(UniversalPatchStrings.overrideCertificatePinning) {
    description(UniversalPatchStrings.overrideCertificatePinningDescription)

    execute {
        val existingConfig = manifest.edit {
            findByTag("application").first()[NETWORK_SECURITY_CONFIG_ATTRIBUTE_NAME]
        }?.removePrefix("@0x")?.toUInt(16)?.let(resources::getString)

        if (existingConfig == null) {
            resources.addFile(
                "xml",
                "network_security_config",
                "res/xml/network_security_config.xml",
                NETWORK_SECURITY_CONFIG.toByteArray(),
            )
            manifest.setAttributeString("application", "networkSecurityConfig", "@xml/network_security_config")
            return@execute
        }

        files.editXml(existingConfig) {
            listOf("base-config", "debug-overrides").forEach { tagName ->
                findByTag(tagName).first().children
                    .filter { it.tag == "trust-anchors" }
                    .forEach { anchor ->
                        val userCertificates = anchor.children.filter { it.tag == "certificates" && it["src"] == "user" }
                        userCertificates.forEach { it["overridePins"] = "true" }
                        if (userCertificates.isEmpty()) {
                            anchor.appendChild(
                                createElement("certificates").apply {
                                    this["src"] = "user"
                                    this["overridePins"] = "true"
                                },
                            )
                        }
                    }
            }
        }
    }
}
