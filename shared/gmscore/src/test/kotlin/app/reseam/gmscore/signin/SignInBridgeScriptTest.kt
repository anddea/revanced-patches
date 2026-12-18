// SPDX-FileCopyrightText: 2026 anddea

package app.reseam.gmscore.signin

import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class SignInBridgeScriptTest {
    @Test fun generateCompatibilityScriptForJavaScriptSecurityChecks() {
        val script = signInBridgeScript("synthetic-id", 123, 28, "[\"quote\\\"@example.invalid\"]")
        File("build/security-test/bridge.js").apply { parentFile!!.mkdirs(); writeText(script) }
    }
}
