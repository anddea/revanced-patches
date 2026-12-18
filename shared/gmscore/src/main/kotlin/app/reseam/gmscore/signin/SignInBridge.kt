// SPDX-FileCopyrightText: 2013-2026 microG Project Team
// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: Apache-2.0

package app.reseam.gmscore.signin

import org.json.JSONObject

/** Synchronous compatibility methods for Google's page, without an all-frame Java interface. */
internal fun signInBridgeScript(androidId: String, version: Int, sdk: Int, accountsJson: String): String {
    val values = JSONObject().apply {
        put("getAndroidId", androidId)
        put("getPlayServicesVersionCode", version)
        put("getAuthModuleVersionCode", version)
        put("getBuildVersionSdk", sdk)
        put("getDeviceDataVersionInfo", 1)
        put("getDeviceContactsCount", -1)
        put("getAccounts", accountsJson)
        put("getAllowedDomains", "[]")
        put("getFactoryResetChallenges", "[]")
        put("getPhoneNumber", JSONObject.NULL)
        put("fetchVerifiedPhoneNumber", JSONObject.NULL)
        put("getSimSerial", JSONObject.NULL)
        put("getSimState", 0)
        put("hasPhoneNumber", false)
        put("hasTelephony", false)
        put("isUserOwner", true)
    }

    return """
        (() => {
          if (window !== window.top || location.origin !== '$SIGN_IN_ORIGIN') return;
          const values = $values;
          const bridge = {};
          for (const [name, value] of Object.entries(values)) bridge[name] = () => value;
          for (const name of ['showView','closeView','skipLogin','notifyOnTermsOfServiceAccepted','showKeyboard','hideKeyboard']) {
            bridge[name] = () => window.__rvxGoogleSignIn.postMessage(name);
          }
          // Never send passwords, account input, challenges or arbitrary log text to native code.
          for (const name of ['addAccount','attemptLogin','backupSyncOptIn','clearOldLoginAttempts',
            'fetchIIDToken','goBack','launchEmergencyDialer','log',
            'setAccountIdentifier','setAllActionsEnabled','setBackButtonEnabled','setNewAccountCreated',
            'setPrimaryActionEnabled','setPrimaryActionLabel','setSecondaryActionEnabled',
            'setSecondaryActionLabel','startAfw','sendFido2SkUiEvent','cancelFido2SignRequest']) {
            bridge[name] = () => {};
          }
          bridge.getDroidGuardResult = () => setTimeout(() => {
            if (typeof window.setDgResult === 'function') window.setDgResult('');
          }, 0);
          bridge.startFido2SignRequest = () => setTimeout(() => {
            if (typeof window.setFido2SkResult === 'function') window.setFido2SkResult({errorCode: 9});
          }, 0);
          Object.defineProperty(window, 'mm', {value: Object.freeze(bridge)});
        })();
    """.trimIndent()
}
