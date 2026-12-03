/*
 * Copyright (C) 2026 lavinhoque33.
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-04.
 */

package app.morphe.extension.shared.innertube.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

import java.util.Map;

import app.morphe.extension.shared.innertube.utils.AuthUtils.AccountSnapshot;

public class AuthUtilsAccountSnapshotTest {
    private static final String AUTHORIZATION = "synthetic-authorization-a";
    private static final String OTHER_AUTHORIZATION = "synthetic-authorization-b";

    @After
    public void clearSelection() {
        AuthUtils.setWatchedAccount(null, null, false);
    }

    @Test
    public void nobodySignedInHasNoAccountKey() {
        AccountSnapshot signedOut = new AccountSnapshot("", "visitor", "", false);

        assertFalse(signedOut.isSignedIn());
        assertEquals("", signedOut.getAccountKey());
        assertFalse(new AccountSnapshot(null, null, null, false).isSignedIn());
    }

    @Test
    public void accountKeyIsAnIrreversibleDigestOfTheAccountValues() {
        AccountSnapshot account = new AccountSnapshot(AUTHORIZATION, "visitor-a", "page-a", false);

        String key = account.getAccountKey();

        assertTrue(key.matches("[0-9a-f]{64}"));
        assertFalse(key.contains(AUTHORIZATION));
        assertFalse(key.contains("page-a"));
        assertEquals(key, new AccountSnapshot(AUTHORIZATION, "visitor-a", "page-a", false).getAccountKey());
    }

    @Test
    public void accountKeyDiffersForAnotherAccountPageOrRenewedToken() {
        String key = new AccountSnapshot(AUTHORIZATION, "visitor-a", "page-a", false).getAccountKey();

        assertNotEquals(key, new AccountSnapshot("synthetic-authorization-b", "visitor-a", "page-a", false)
                .getAccountKey());
        assertNotEquals(key, new AccountSnapshot(AUTHORIZATION, "visitor-a", "page-b", false).getAccountKey());
        // A renewed token is not told from another account, so a job that compares keys skips instead.
        assertNotEquals(key, new AccountSnapshot(AUTHORIZATION + "-renewed", "visitor-a", "page-a", false)
                .getAccountKey());
    }

    @Test
    public void accountKeyIgnoresTheVisitorAndIncognito() {
        String key = new AccountSnapshot(AUTHORIZATION, "visitor-a", "page-a", false).getAccountKey();

        assertEquals(key, new AccountSnapshot(AUTHORIZATION, "visitor-other", "page-a", false).getAccountKey());
        assertEquals(key, new AccountSnapshot(AUTHORIZATION, "visitor-a", "page-a", true).getAccountKey());
        assertTrue(new AccountSnapshot(AUTHORIZATION, "visitor-a", "page-a", true).isIncognito());
    }

    @Test
    public void snapshotHeadersAreTheOnesOfTheAccount() {
        Map<String, String> header = new AccountSnapshot(AUTHORIZATION, "visitor-a", "page-a", false)
                .getRequestHeader();

        assertEquals(3, header.size());
        assertEquals(AUTHORIZATION, header.get("Authorization"));
        assertEquals("visitor-a", header.get("X-Goog-Visitor-Id"));
        assertEquals("page-a", header.get("X-Goog-PageId"));
    }

    @Test
    public void switchRejectsPreviouslyCapturedAndLateCredentials() {
        AuthUtils.setWatchedAccount("switch-source", "", false);
        capture("synthetic-switch-a", "");
        assertTrue(AuthUtils.getAccountSnapshot().isSignedIn());

        AuthUtils.setWatchedAccount("switch-destination", "", false);
        assertFalse(AuthUtils.getAccountSnapshot().isSignedIn());
        capture("synthetic-switch-a", "");
        assertFalse(AuthUtils.getAccountSnapshot().isSignedIn());

        capture("synthetic-switch-b", "");
        AccountSnapshot current = AuthUtils.getAccountSnapshot();
        assertTrue(current.isSignedIn());
        capture("synthetic-switch-a", "");
        assertEquals("synthetic-switch-b", AuthUtils.getAccountSnapshot().getRequestHeader().get("Authorization"));

        AuthUtils.setWatchedAccount(null, null, false);
        capture("synthetic-switch-b", "");
        assertFalse(AuthUtils.getAccountSnapshot().isSignedIn());
        assertNotEquals(current.getSessionGeneration(), AuthUtils.getAccountSnapshot().getSessionGeneration());
    }

    @Test
    public void incognitoRoundTripRequiresFreshHeadersAndChangesGeneration() {
        AuthUtils.setWatchedAccount("brand-account", "brand-page", false);
        capture(OTHER_AUTHORIZATION, "other-page");
        assertFalse(AuthUtils.getAccountSnapshot().isSignedIn());
        capture(AUTHORIZATION, "brand-page");
        AccountSnapshot before = AuthUtils.getAccountSnapshot();
        assertTrue(before.isSignedIn());

        AuthUtils.setWatchedAccount("incognito", "", true);
        capture(AUTHORIZATION, "brand-page");
        assertTrue(AuthUtils.getAccountSnapshot().isIncognito());
        assertFalse(AuthUtils.getAccountSnapshot().isSignedIn());

        AuthUtils.setWatchedAccount("brand-account", "brand-page", false);
        assertFalse(AuthUtils.getAccountSnapshot().isSignedIn());
        capture(AUTHORIZATION, "brand-page");
        AccountSnapshot after = AuthUtils.getAccountSnapshot();
        assertEquals(before.getAccountKey(), after.getAccountKey());
        assertNotEquals(before.getSessionGeneration(), after.getSessionGeneration());
    }

    private static void capture(String auth, String page) {
        AuthUtils.setRequestHeaders("https://www.youtube.com/youtubei/v1/browse",
                Map.of("Authorization", auth, "X-Goog-Visitor-Id", "visitor", "X-Goog-PageId", page));
    }
}
