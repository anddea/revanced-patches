/*
 * Copyright (C) 2026 lavinhoque33.
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-04.
 */

package app.morphe.extension.youtube.patches.utils.requests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import app.morphe.extension.shared.innertube.utils.AuthUtils;
import app.morphe.extension.shared.innertube.utils.AuthUtils.AccountSnapshot;
import app.morphe.extension.youtube.patches.utils.requests.MarkWatchedRequest.ReportUrl;
import app.morphe.extension.youtube.patches.utils.requests.MarkWatchedRequest.Tracking;

public class MarkWatchedRequestTest {
    private static final String VIDEO = "abcdefghijk";
    private static final String OTHER_VIDEO = "ABCDEFGHIJK";
    private static final String USER_AGENT = "synthetic-agent/1";

    private static final String PLAYBACK_PATH = "/api/stats/playback";
    private static final String WATCH_TIME_PATH = "/api/stats/watchtime";
    private static final String PLAYBACK_URL = "https://s.youtube.com" + PLAYBACK_PATH
            + "?cl=1&docid=abcdefghijk&ei=ei-value&len=212.5&ns=yt";
    private static final String WATCH_TIME_URL = "https://s.youtube.com" + WATCH_TIME_PATH
            + "?cl=1&docid=abcdefghijk&ei=ei-value&len=212.5&ns=yt";

    // region vetoes

    @Test
    public void signedOutAccountMarksNothing() {
        Rig rig = new Rig();
        rig.environment.account = new AccountSnapshot("", "", "", false);

        assertNothingIsMarked(rig, VIDEO);
    }

    @Test
    public void incognitoMarksNothingEvenForAnAccountWithAPageId() {
        Rig rig = new Rig();
        rig.environment.account = new AccountSnapshot("synthetic-auth-a", "visitor-a", "page-a", true);

        assertNothingIsMarked(rig, VIDEO);
    }

    @Test
    public void blockedWatchHistoryMarksNothing() {
        Rig rig = new Rig();
        rig.environment.historyBlocked = true;

        assertNothingIsMarked(rig, VIDEO);
    }

    @Test
    public void ghostVideoMarksNothingButAnotherVideoIsStillMarked() {
        Rig rig = new Rig();
        rig.environment.ghostVideos.add(VIDEO);

        assertNothingIsMarked(rig, VIDEO);
        assertTrue(rig.marker.canMarkManually(OTHER_VIDEO));
    }

    @Test
    public void ghostSessionMarksNothing() {
        Rig rig = new Rig();
        rig.environment.ghostSession = true;

        assertNothingIsMarked(rig, VIDEO);
        assertNothingIsMarked(rig, OTHER_VIDEO);
    }

    @Test
    public void somethingThatIsNotAVideoIdMarksNothing() {
        for (String videoId : new String[]{null, "", "short", "abcdefghijkl", "abcdefghij!", "abcdefghij "}) {
            Rig rig = new Rig();

            assertNothingIsMarked(rig, videoId);
        }
    }

    private static void assertNothingIsMarked(Rig rig, String videoId) {
        assertFalse(rig.marker.canMarkManually(videoId));

        List<Boolean> results = rig.markManually(videoId);
        assertTrue("The callback is on the main thread", results.isEmpty());
        rig.drain();
        assertEquals(List.of(false), results);

        assertNull(rig.marker.prepareDownload(videoId));
        assertEquals(0, rig.background.size());
        assertTrue(rig.transport.order.isEmpty());
    }

    // endregion

    @Test
    public void switchingAwayAndBackVetoesPendingWritesToTheSameAccount() {
        Rig rig = new Rig();
        String account = "request-generation-test";
        var headers = Map.of("Authorization", "synthetic-generation-auth", "X-Goog-Visitor-Id", "visitor");
        String url = "https://www.youtube.com/youtubei/v1/browse";
        try {
            AuthUtils.setWatchedAccount(account, "", false);
            AuthUtils.setRequestHeaders(url, headers);
            AccountSnapshot before = AuthUtils.getAccountSnapshot();
            rig.environment.account = before;
            List<Boolean> manual = rig.markManually(VIDEO);
            Runnable download = rig.marker.prepareDownload(OTHER_VIDEO);
            assertNotNull(download);

            AuthUtils.setWatchedAccount("incognito", "", true);
            AuthUtils.setWatchedAccount(account, "", false);
            AuthUtils.setRequestHeaders(url, headers);
            rig.environment.account = AuthUtils.getAccountSnapshot();
            assertEquals(before.getAccountKey(), rig.environment.account.getAccountKey());

            download.run();
            rig.drain();
            assertEquals(List.of(false), manual);
            assertTrue(rig.transport.order.isEmpty());
        } finally {
            AuthUtils.setWatchedAccount(null, null, false);
        }
    }

    // region protocol

    @Test
    public void manualMarkSendsTheTrackingRequestAndThenBothReports() {
        Rig rig = new Rig();

        assertTrue(rig.marker.canMarkManually(VIDEO));
        List<Boolean> results = rig.markManually(VIDEO);
        assertTrue("Nothing runs on the thread of the click", rig.transport.order.isEmpty());
        rig.drain();

        assertEquals(List.of(true), results);
        assertEquals(List.of("tracking", "report", "report"), rig.transport.order);
        assertEquals(List.of(VIDEO), rig.transport.trackedVideos);
        assertTrue(rig.transport.reports.get(0).startsWith("https://s.youtube.com" + PLAYBACK_PATH + "?"));
        assertTrue(rig.transport.reports.get(1).startsWith("https://s.youtube.com" + WATCH_TIME_PATH + "?"));
        assertEquals(List.of(USER_AGENT, USER_AGENT), rig.transport.userAgents);
    }

    @Test
    public void everyRequestIsSentWithTheHeadersOfTheCheckedAccount() {
        Rig rig = new Rig();
        rig.environment.account = signedIn("a", "page-a");

        rig.markManually(VIDEO);
        rig.drain();

        assertEquals(3, rig.transport.headers.size());
        for (Map<String, String> header : rig.transport.headers) {
            assertEquals("synthetic-auth-a", header.get("Authorization"));
            assertEquals("page-a", header.get("X-Goog-PageId"));
        }
    }

    @Test
    public void bothReportsShareOneNonceAndEveryAttemptHasANewOne() {
        Rig rig = new Rig();

        rig.markManually(VIDEO);
        rig.drain();
        rig.markManually(VIDEO);
        rig.drain();

        assertEquals(4, rig.transport.reports.size());
        assertEquals("nonce-1", single(rig.transport.reports.get(0), "cpn"));
        assertEquals("nonce-1", single(rig.transport.reports.get(1), "cpn"));
        assertEquals("nonce-2", single(rig.transport.reports.get(2), "cpn"));
        assertEquals("nonce-2", single(rig.transport.reports.get(3), "cpn"));
    }

    @Test
    public void reportsHaveTheProtocolParametersAndKeepTheOnesOfTheServer() {
        Rig rig = new Rig();

        rig.markManually(VIDEO);
        rig.drain();

        String playback = rig.transport.reports.get(0);
        assertEquals("2", single(playback, "ver"));
        assertEquals("211.5", single(playback, "cmt"));
        assertEquals("detailpage", single(playback, "el"));
        assertEquals("ei-value", single(playback, "ei"));
        assertEquals(VIDEO, single(playback, "docid"));
        assertFalse(query(playback).containsKey("st"));

        String watchTime = rig.transport.reports.get(1);
        assertEquals("2", single(watchTime, "ver"));
        assertEquals("211.5", single(watchTime, "cmt"));
        assertEquals("0", single(watchTime, "st"));
        assertEquals("211.5", single(watchTime, "et"));
        assertEquals("detailpage", single(watchTime, "el"));
    }

    @Test
    public void parametersOfTheServerArePassedOnAsTheyAreAndCannotChooseTheValuesTheProtocolSets() {
        String base = "https://s.youtube.com" + WATCH_TIME_PATH + "?docid=" + VIDEO
                + "&cpn=attacker&ver=1&cmt=9&el=shorts&et=5&st=3&len=212.5&ei=a%2Fb+c";

        String url = parse(base, WATCH_TIME_PATH).withValues("nonce", "211.5", true);

        assertEquals("https://s.youtube.com" + WATCH_TIME_PATH + "?docid=" + VIDEO + "&len=212.5&ei=a%2Fb+c"
                + "&ver=2&cpn=nonce&cmt=211.5&el=detailpage&st=0&et=211.5", url);
    }

    @Test
    public void parameterWithAnEscapedNameIsRejectedSoItCannotBeDecodedToOneThatIsReplaced() {
        for (String query : new String[]{
                "docid=" + VIDEO + "&c%70n=second&len=60",
                "d%6Fcid=" + VIDEO + "&docid=" + VIDEO + "&len=60"}) {
            assertNull(query, ReportUrl.parse(url(PLAYBACK_PATH, query), PLAYBACK_PATH, VIDEO));
        }
    }

    @Test
    public void createdNonceIsSixteenCharactersOfTheUrlSafeAlphabet() {
        String first = MarkWatchedRequest.createCpn();

        assertTrue(first.matches("[A-Za-z0-9_-]{16}"));
        assertFalse(first.equals(MarkWatchedRequest.createCpn()));
    }

    // endregion

    // region first-party report urls

    @Test
    public void reportUrlsOfTheFirstPartyHostsAreAccepted() {
        for (String host : new String[]{"s.youtube.com", "www.youtube.com", "S.YouTube.com"}) {
            ReportUrl report = parse("https://" + host + PLAYBACK_PATH + "?docid=" + VIDEO + "&len=60",
                    PLAYBACK_PATH);

            assertTrue(report.withValues("nonce", "59", false).startsWith(
                    "https://" + host.toLowerCase() + PLAYBACK_PATH + "?docid=" + VIDEO + "&len=60&"));
        }
    }

    @Test
    public void reportUrlsOfOtherHostsPathsOrFormsAreRejected() {
        String[] playbackUrls = {
                null,
                "",
                "http://s.youtube.com/api/stats/playback?docid=abcdefghijk",
                "ftp://s.youtube.com/api/stats/playback?docid=abcdefghijk",
                "//s.youtube.com/api/stats/playback?docid=abcdefghijk",
                "/api/stats/playback?docid=abcdefghijk",
                "https:s.youtube.com/api/stats/playback?docid=abcdefghijk",
                "https://evil.example/api/stats/playback?docid=abcdefghijk",
                "https://s.youtube.com.evil.example/api/stats/playback?docid=abcdefghijk",
                "https://evil.example.s.youtube.com/api/stats/playback?docid=abcdefghijk",
                "https://youtube.com/api/stats/playback?docid=abcdefghijk",
                "https://m.youtube.com/api/stats/playback?docid=abcdefghijk",
                "https://youtubei.googleapis.com/api/stats/playback?docid=abcdefghijk",
                "https://s.youtube.com./api/stats/playback?docid=abcdefghijk",
                "https://s.youtube.com@evil.example/api/stats/playback?docid=abcdefghijk",
                "https://evil.example@s.youtube.com/api/stats/playback?docid=abcdefghijk",
                "https://s.youtube.com:8443/api/stats/playback?docid=abcdefghijk",
                "https://s.youtube.com:443/api/stats/playback?docid=abcdefghijk",
                "https://s.youtube.com/api/stats/watchtime?docid=abcdefghijk",
                "https://s.youtube.com/api/stats/playback/?docid=abcdefghijk",
                "https://s.youtube.com/api/stats/playback/../playback?docid=abcdefghijk",
                "https://s.youtube.com/api/stats/%70layback?docid=abcdefghijk",
                "https://s.youtube.com/redirect?q=https://evil.example",
                "https://s.youtube.com/api/stats/playback",
                "https://s.youtube.com/api/stats/playback?",
                "https://s.youtube.com/api/stats/playback?docid=abcdefghijk#fragment",
                "https://s.youtube.com/api/stats/playback?=abcdefghijk",
                "https://s.youtube.com/api/stats/playback?docid=%zz",
                "https://s.youtube.com/api/stats/playback?docid=a b",
                "https://s.youtube.com/api/stats/playback?docid=abcdefghijk\r\nX-Injected: 1",
        };

        for (String url : playbackUrls) {
            assertNull(String.valueOf(url), ReportUrl.parse(url, PLAYBACK_PATH, VIDEO));
        }
        assertNull(ReportUrl.parse(PLAYBACK_URL, WATCH_TIME_PATH, VIDEO));
    }

    @Test
    public void reportUrlsForAnotherVideoOrWithoutOneUnambiguousIdAreRejected() {
        String[] queries = {
                "cl=1&len=60",
                "docid=&len=60",
                "docid&len=60",
                "docid=" + OTHER_VIDEO + "&len=60",
                "docid=" + VIDEO + "x&len=60",
                "docid=" + VIDEO.substring(0, 10) + "%6B&len=60",
                "docid=" + VIDEO + "&docid=" + VIDEO + "&len=60",
                "docid=" + VIDEO + "&docid=" + OTHER_VIDEO + "&len=60",
                "DOCID=" + VIDEO + "&len=60",
                "v=" + VIDEO + "&len=60",
                "id=" + VIDEO + "&len=60",
        };

        for (String query : queries) {
            assertNull(query, ReportUrl.parse(url(PLAYBACK_PATH, query), PLAYBACK_PATH, VIDEO));
        }
        assertNotNull(ReportUrl.parse(url(PLAYBACK_PATH, "docid=" + VIDEO + "&len=60"), PLAYBACK_PATH, VIDEO));
    }

    @Test
    public void reportUrlsWithTooManyParametersOrCharactersAreRejected() {
        assertNotNull(ReportUrl.parse(urlWithParameters(64), PLAYBACK_PATH, VIDEO));
        assertNull(ReportUrl.parse(urlWithParameters(65), PLAYBACK_PATH, VIDEO));

        String longUrl = url(PLAYBACK_PATH, "docid=" + VIDEO + "&x=" + "a".repeat(5000));
        assertNull(ReportUrl.parse(longUrl, PLAYBACK_PATH, VIDEO));
    }

    private static String urlWithParameters(int count) {
        StringBuilder query = new StringBuilder("docid=" + VIDEO);
        for (int i = 1; i < count; i++) {
            query.append("&p").append(i).append('=').append(i);
        }
        return url(PLAYBACK_PATH, query.toString());
    }

    // endregion

    // region duration

    @Test
    public void positionIsOneSecondBeforeTheEndOfTheLengthOfTheReports() {
        assertEquals("211.5", position("len=212.5", "len=212.5", null));
        assertEquals("3599", position("len=3600", "len=3600", null));
        assertEquals("172799", position("len=172800", "len=172800", null));
        assertEquals("0", position("len=1", "len=1", null));
        assertEquals("0", position("len=0.5", "len=0.5", null));
        assertEquals("211.123456", position("len=212.123456", "len=212.123456", null));
        assertEquals("211.5", position("len=212.5", "len=212.50", null));
    }

    @Test
    public void lengthOfTheAnswerIsUsedOnlyWhenTheReportsHaveNone() {
        assertEquals("212", position("cl=1", "cl=1", "213"));
        assertEquals("0", position("cl=1", "cl=1", "1"));
        assertEquals("211.5", position("len=212.5", "cl=1", "9999"));
        assertEquals("211.5", position("cl=1", "len=212.5", "9999"));
    }

    @Test
    public void noLengthOrTwoLengthsThatDifferMeanNoPosition() {
        assertNull(position("cl=1", "cl=1", null));
        assertNull(position("cl=1", "cl=1", ""));
        for (String lengthSeconds : new String[]{"0", "0.0", "-5", "NaN", "Infinity", "1e3", "0x10", "abc", "1.2.3",
                "172801", "99999999", "+5", " 5", "5 "}) {
            assertNull(lengthSeconds, position("cl=1", "cl=1", lengthSeconds));
        }
        assertNull(position("len=212.5", "len=100", "213"));
        assertNull(position("len=212.5", "len=212.6", null));
    }

    @Test
    public void lengthThatIsNotOneFiniteNumberOfSecondsMakesTheUrlUnusable() {
        for (String length : new String[]{"NaN", "Infinity", "-Infinity", "-5", "0", "0.0", "1e3", "1E3", "0x10",
                "0x1p3", "", "abc", "1.2.3", "1,5", "172801", "99999999", "1.1234567", "+5"}) {
            String query = "docid=" + VIDEO + "&len=" + length;
            assertNull("len=" + length, ReportUrl.parse(url(PLAYBACK_PATH, query), PLAYBACK_PATH, VIDEO));
        }
        for (String query : new String[]{"docid=" + VIDEO + "&len=5&len=6", "docid=" + VIDEO + "&len"}) {
            assertNull(query, ReportUrl.parse(url(PLAYBACK_PATH, query), PLAYBACK_PATH, VIDEO));
        }
    }

    private static String position(String playbackQuery, String watchTimeQuery, String lengthSeconds) {
        ReportUrl playback = parse(url(PLAYBACK_PATH, "docid=" + VIDEO + "&" + playbackQuery), PLAYBACK_PATH);
        ReportUrl watchTime = parse(url(WATCH_TIME_PATH, "docid=" + VIDEO + "&" + watchTimeQuery), WATCH_TIME_PATH);
        return ReportUrl.position(playback, watchTime, lengthSeconds);
    }

    // endregion

    // region first-party validation in the attempt

    @Test
    public void noReportIsSentWhenTheTrackingIsNotUsable() {
        String withoutLength = "&len=212.5";
        List<Tracking> unusable = List.of(
                tracking(null, WATCH_TIME_URL),
                tracking(PLAYBACK_URL, null),
                tracking("", ""),
                tracking("https://evil.example" + PLAYBACK_PATH + "?docid=" + VIDEO, WATCH_TIME_URL),
                tracking("https://s.youtube.com@evil.example" + PLAYBACK_PATH + "?docid=" + VIDEO, WATCH_TIME_URL),
                tracking(PLAYBACK_URL, "https://evil.example" + WATCH_TIME_PATH + "?docid=" + VIDEO),
                // The watch time url is the one that is bad, so the playback report is not sent either.
                tracking(PLAYBACK_URL, "https://s.youtube.com" + PLAYBACK_PATH + "?docid=" + VIDEO),
                tracking(PLAYBACK_URL.replace("212.5", "NaN"), WATCH_TIME_URL),
                tracking(PLAYBACK_URL.replace("212.5", "Infinity"), WATCH_TIME_URL),
                tracking(PLAYBACK_URL.replace("212.5", "-1"), WATCH_TIME_URL),
                // The answer is for another video, or does not say which one.
                new Tracking(OTHER_VIDEO, "213", PLAYBACK_URL, WATCH_TIME_URL, USER_AGENT),
                new Tracking(VIDEO + "x", "213", PLAYBACK_URL, WATCH_TIME_URL, USER_AGENT),
                new Tracking("", "213", PLAYBACK_URL, WATCH_TIME_URL, USER_AGENT),
                new Tracking(null, "213", PLAYBACK_URL, WATCH_TIME_URL, USER_AGENT),
                // A report for another video, in the one report or the other.
                tracking(PLAYBACK_URL.replace(VIDEO, OTHER_VIDEO), WATCH_TIME_URL),
                tracking(PLAYBACK_URL, WATCH_TIME_URL.replace(VIDEO, OTHER_VIDEO)),
                tracking(PLAYBACK_URL.replace("docid=", "id="), WATCH_TIME_URL),
                // No length at all, or two that differ.
                new Tracking(VIDEO, null, PLAYBACK_URL.replace(withoutLength, ""),
                        WATCH_TIME_URL.replace(withoutLength, ""), USER_AGENT),
                new Tracking(VIDEO, "0", PLAYBACK_URL.replace(withoutLength, ""),
                        WATCH_TIME_URL.replace(withoutLength, ""), USER_AGENT),
                tracking(PLAYBACK_URL, WATCH_TIME_URL.replace("212.5", "99"))
        );

        for (int i = 0; i < unusable.size(); i++) {
            Rig rig = new Rig();
            rig.transport.answerWith(unusable.get(i));

            List<Boolean> results = rig.markManually(VIDEO);
            rig.drain();

            assertEquals("case " + i, List.of(false), results);
            assertEquals("case " + i, List.of("tracking"), rig.transport.order);
        }
    }

    @Test
    public void lengthOfTheAnswerIsReportedWhenTheReportsHaveNone() {
        Rig rig = new Rig();
        String withoutLength = "&len=212.5";
        rig.transport.answerWith(new Tracking(VIDEO, "213", PLAYBACK_URL.replace(withoutLength, ""),
                WATCH_TIME_URL.replace(withoutLength, ""), USER_AGENT));

        List<Boolean> results = rig.markManually(VIDEO);
        rig.drain();

        assertEquals(List.of(true), results);
        assertEquals("212", single(rig.transport.reports.get(0), "cmt"));
        assertEquals("212", single(rig.transport.reports.get(1), "cmt"));
        assertEquals("212", single(rig.transport.reports.get(1), "et"));
    }

    @Test
    public void aServerAnswerWithoutTrackingIsNotMarked() {
        Rig rig = new Rig();
        rig.transport.answerWith(null);

        List<Boolean> results = rig.markManually(VIDEO);
        rig.drain();

        assertEquals(List.of(false), results);
        assertEquals(List.of("tracking"), rig.transport.order);
    }

    @Test
    public void rejectedReportsAreNotMarkedAndTheNextReportIsNotSent() {
        Rig rig = new Rig();
        rig.transport.acceptReport = url -> false;

        List<Boolean> results = rig.markManually(VIDEO);
        rig.drain();

        assertEquals(List.of(false), results);
        assertEquals(List.of("tracking", "report"), rig.transport.order);

        Rig watchTimeRejected = new Rig();
        watchTimeRejected.transport.acceptReport = url -> url.contains(PLAYBACK_PATH);

        List<Boolean> watchTimeResults = watchTimeRejected.markManually(VIDEO);
        watchTimeRejected.drain();

        assertEquals(List.of(false), watchTimeResults);
        assertEquals(List.of("tracking", "report", "report"), watchTimeRejected.transport.order);
    }

    @Test
    public void aNetworkFailureIsNotMarkedAndCanBeTriedAgain() {
        Rig rig = new Rig();
        rig.transport.failure = new IOException("synthetic network failure");

        List<Boolean> failed = rig.markManually(VIDEO);
        rig.drain();
        rig.transport.failure = null;
        List<Boolean> retried = rig.markManually(VIDEO);
        rig.drain();

        assertEquals(List.of(false), failed);
        assertEquals(List.of(true), retried);
    }

    // endregion

    // region recheck while the request runs

    @Test
    public void anotherAccountAfterTheTrackingRequestStopsBeforeTheFirstReport() {
        Rig rig = new Rig();
        rig.transport.afterTracking = () -> rig.environment.account = signedIn("b", "");

        List<Boolean> results = rig.markManually(VIDEO);
        rig.drain();

        assertEquals(List.of(false), results);
        assertEquals(List.of("tracking"), rig.transport.order);
        assertEquals("synthetic-auth-a", rig.transport.headers.get(0).get("Authorization"));
    }

    @Test
    public void ghostSessionBetweenTheReportsStopsTheWatchTimeReport() {
        Rig rig = new Rig();
        rig.transport.afterReport = () -> rig.environment.ghostSession = true;

        List<Boolean> results = rig.markManually(VIDEO);
        rig.drain();

        assertEquals(List.of(false), results);
        assertEquals(List.of("tracking", "report"), rig.transport.order);
    }

    @Test
    public void incognitoHistoryBlockOrSignOutAfterTheClickStopsTheAttempt() {
        List<Consumer<FakeEnvironment>> changes = List.of(
                environment -> environment.account = new AccountSnapshot("synthetic-auth-a", "visitor-a", "", true),
                environment -> environment.historyBlocked = true,
                environment -> environment.account = new AccountSnapshot("", "", "", false),
                environment -> environment.ghostVideos.add(VIDEO)
        );

        for (Consumer<FakeEnvironment> change : changes) {
            Rig rig = new Rig();
            List<Boolean> results = rig.markManually(VIDEO);
            change.accept(rig.environment);
            rig.drain();

            assertEquals(List.of(false), results);
            assertTrue(rig.transport.order.isEmpty());
        }
    }

    // endregion

    // region manual and automatic

    @Test
    public void manualMarkCanBeAskedForAgainAfterItSucceeded() {
        Rig rig = new Rig();

        List<Boolean> first = rig.markManually(VIDEO);
        rig.drain();
        List<Boolean> second = rig.markManually(VIDEO);
        rig.drain();

        assertEquals(List.of(true), first);
        assertEquals(List.of(true), second);
        assertEquals(List.of("tracking", "report", "report", "tracking", "report", "report"), rig.transport.order);
    }

    @Test
    public void manualMarkIsAllowedForTheVideoThePlayerHasOpen() {
        Rig rig = new Rig();
        rig.environment.playingVideo = VIDEO;

        assertTrue(rig.marker.canMarkManually(VIDEO));
        List<Boolean> results = rig.markManually(VIDEO);
        rig.drain();

        assertEquals(List.of(true), results);
    }

    @Test
    public void downloadTaskMarksOnceInTheBackgroundWithoutAnyCallback() {
        Rig rig = new Rig();

        Runnable task = rig.marker.prepareDownload(VIDEO);
        assertNotNull(task);
        assertEquals("Nothing is queued when the download is", 0, rig.background.size());

        task.run();
        assertTrue("The transfer thread does not wait for the network", rig.transport.order.isEmpty());
        assertEquals(1, rig.background.size());
        rig.drain();

        assertEquals(List.of("tracking", "report", "report"), rig.transport.order);
        assertEquals("A download is silent", 0, rig.main.size());

        task.run();
        rig.drain();
        assertEquals(3, rig.transport.order.size());
    }

    @Test
    public void downloadTaskMarksNothingWhenTheStateChangedBeforeTheDownloadFinished() {
        List<Consumer<FakeEnvironment>> changes = List.of(
                environment -> environment.account = signedIn("b", ""),
                // The same account after the token was renewed is skipped, not written to.
                environment -> environment.account = new AccountSnapshot(
                        "synthetic-auth-a-renewed", "visitor-a", "", false),
                environment -> environment.account = new AccountSnapshot("", "", "", false),
                environment -> environment.account = new AccountSnapshot("synthetic-auth-a", "visitor-a", "", true),
                environment -> environment.historyBlocked = true,
                environment -> environment.ghostVideos.add(VIDEO),
                environment -> environment.ghostSession = true,
                environment -> environment.playingVideo = VIDEO
        );

        for (int i = 0; i < changes.size(); i++) {
            Rig rig = new Rig();
            Runnable task = rig.marker.prepareDownload(VIDEO);
            assertNotNull(task);

            changes.get(i).accept(rig.environment);
            task.run();
            rig.drain();

            assertEquals("change " + i, 0, rig.background.size());
            assertTrue("change " + i, rig.transport.order.isEmpty());
        }
    }

    @Test
    public void skippedDownloadTaskRemembersNothing() {
        Rig rig = new Rig();
        Runnable skipped = rig.marker.prepareDownload(VIDEO);
        rig.environment.ghostSession = true;
        skipped.run();
        rig.drain();
        rig.environment.ghostSession = false;

        Runnable task = rig.marker.prepareDownload(VIDEO);
        assertNotNull(task);
        task.run();
        rig.drain();

        assertEquals(List.of("tracking", "report", "report"), rig.transport.order);
    }

    @Test
    public void downloadQueuedWhileProtectedOrSignedOutHasNoTaskEvenIfItFinishesLater() {
        Rig ghost = new Rig();
        ghost.environment.ghostVideos.add(VIDEO);
        Rig signedOut = new Rig();
        signedOut.environment.account = new AccountSnapshot("", "", "", false);

        assertNull(ghost.marker.prepareDownload(VIDEO));
        assertNull(signedOut.marker.prepareDownload(VIDEO));
        ghost.environment.ghostVideos.clear();
        signedOut.environment.account = signedIn("a", "");
        ghost.drain();
        signedOut.drain();

        assertTrue(ghost.transport.order.isEmpty());
        assertTrue(signedOut.transport.order.isEmpty());
    }

    @Test
    public void downloadOfTheVideoThePlayerHasOpenIsNotMarkedWhileItIsOpen() {
        Rig rig = new Rig();
        rig.environment.playingVideo = VIDEO;

        Runnable task = rig.marker.prepareDownload(VIDEO);
        assertNotNull(task);
        task.run();
        rig.drain();

        assertTrue(rig.transport.order.isEmpty());
    }

    // endregion

    // region sharing and duplicates

    @Test
    public void sameVideoAndAccountWhileAnAttemptRunsSharesTheAttempt() {
        Rig rig = new Rig();

        List<Boolean> first = rig.markManually(VIDEO);
        List<Boolean> second = rig.markManually(VIDEO);
        assertEquals(1, rig.background.size());
        assertTrue(first.isEmpty() && second.isEmpty());
        rig.drain();

        assertEquals(List.of(true), first);
        assertEquals(List.of(true), second);
        assertEquals(List.of(VIDEO), rig.transport.trackedVideos);
    }

    @Test
    public void anotherVideoOrAnotherAccountDoesNotShareTheAttempt() {
        Rig rig = new Rig();

        rig.markManually(VIDEO);
        rig.markManually(OTHER_VIDEO);
        assertEquals(2, rig.background.size());

        rig.environment.account = signedIn("b", "");
        rig.markManually(VIDEO);
        assertEquals(3, rig.background.size());
    }

    @Test
    public void downloadThatFinishesWhileAManualMarkRunsSharesItAndIsMarkedAfterwards() {
        Rig rig = new Rig();
        Runnable task = rig.marker.prepareDownload(VIDEO);
        List<Boolean> results = rig.markManually(VIDEO);

        task.run();
        assertEquals(1, rig.background.size());
        rig.drain();

        assertEquals(List.of(true), results);
        assertEquals(List.of(VIDEO), rig.transport.trackedVideos);
        assertNull(rig.marker.prepareDownload(VIDEO));
    }

    @Test
    public void manualMarkWhileADownloadMarkRunsSharesItsResult() {
        Rig rig = new Rig();
        Runnable task = rig.marker.prepareDownload(VIDEO);
        task.run();

        List<Boolean> results = rig.markManually(VIDEO);
        assertEquals(1, rig.background.size());
        rig.drain();

        assertEquals(List.of(true), results);
        assertEquals(List.of(VIDEO), rig.transport.trackedVideos);
    }

    @Test
    public void videoMarkedForTheAccountIsNotMarkedAgainByAnotherDownloadOfIt() {
        Rig rig = new Rig();
        // The audio and the video download of one video, queued together.
        Runnable audio = rig.marker.prepareDownload(VIDEO);
        Runnable video = rig.marker.prepareDownload(VIDEO);

        audio.run();
        rig.drain();
        video.run();
        rig.drain();

        assertEquals(List.of(VIDEO), rig.transport.trackedVideos);
        assertNull("A retry of a transfer finds the video marked", rig.marker.prepareDownload(VIDEO));
    }

    @Test
    public void manualSuccessMakesTheDownloadOfTheVideoSilentForThatAccountOnly() {
        Rig rig = new Rig();
        rig.markManually(VIDEO);
        rig.drain();

        assertNull(rig.marker.prepareDownload(VIDEO));
        assertNotNull(rig.marker.prepareDownload(OTHER_VIDEO));

        rig.environment.account = signedIn("b", "");
        assertNotNull(rig.marker.prepareDownload(VIDEO));
    }

    @Test
    public void failedAutomaticMarkIsNotRememberedSoTheNextDownloadCanTry() {
        Rig rig = new Rig();
        rig.transport.answerWith(null);
        Runnable failing = rig.marker.prepareDownload(VIDEO);
        failing.run();
        rig.drain();
        assertEquals(List.of("tracking"), rig.transport.order);

        rig.transport.answerWith(trackingFor(VIDEO));
        Runnable next = rig.marker.prepareDownload(VIDEO);
        assertNotNull(next);
        next.run();
        rig.drain();

        assertEquals(List.of("tracking", "tracking", "report", "report"), rig.transport.order);
        assertNull(rig.marker.prepareDownload(VIDEO));
    }

    @Test
    public void automaticMarkIsNotRetriedBlindlyAfterAFailure() {
        Rig rig = new Rig();
        rig.transport.acceptReport = url -> false;
        Runnable task = rig.marker.prepareDownload(VIDEO);

        task.run();
        rig.drain();
        task.run();
        rig.drain();

        assertEquals(List.of("tracking", "report"), rig.transport.order);
    }

    @Test
    public void rememberedVideosAreBounded() {
        Rig rig = new Rig();
        int count = MarkWatchedRequest.Marker.MAX_REMEMBERED + 1;

        for (int i = 0; i < count; i++) {
            Runnable task = rig.marker.prepareDownload(videoId(i));
            assertNotNull(task);
            task.run();
            rig.drain();
        }

        assertNotNull("The oldest one was forgotten", rig.marker.prepareDownload(videoId(0)));
        assertNull("The newest one is remembered", rig.marker.prepareDownload(videoId(count - 1)));
    }

    @Test
    public void startThatIsRejectedAnswersOnceAndLeavesNoAttemptBehind() {
        Executor rejecting = task -> {
            throw new RejectedExecutionException("synthetic");
        };
        Rig rig = new Rig(rejecting);

        List<Boolean> first = rig.markManually(VIDEO);
        List<Boolean> second = rig.markManually(VIDEO);
        rig.drain();

        assertEquals(List.of(false), first);
        assertEquals(List.of(false), second);
    }

    @Test
    public void aBlockedVideoDoesNotDelayAnotherVideo() throws Exception {
        ExecutorService pool = Executors.newCachedThreadPool();
        try {
            CountDownLatch firstStarted = new CountDownLatch(1);
            CountDownLatch releaseFirst = new CountDownLatch(1);
            FakeTransport transport = new FakeTransport() {
                @Override
                public Tracking requestTracking(String videoId, Map<String, String> header) throws IOException {
                    if (VIDEO.equals(videoId)) {
                        firstStarted.countDown();
                        try {
                            releaseFirst.await(10, TimeUnit.SECONDS);
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                        }
                    }
                    return super.requestTracking(videoId, header);
                }
            };
            MarkWatchedRequest.Marker marker = new MarkWatchedRequest.Marker(
                    new FakeEnvironment(), transport, pool, Runnable::run, MarkWatchedRequest::createCpn);
            CountDownLatch firstDone = new CountDownLatch(1);
            CountDownLatch secondDone = new CountDownLatch(1);

            marker.markManually(VIDEO, result -> firstDone.countDown());
            assertTrue(firstStarted.await(10, TimeUnit.SECONDS));
            marker.markManually(OTHER_VIDEO, result -> secondDone.countDown());

            assertTrue("The second video waited for the first", secondDone.await(10, TimeUnit.SECONDS));
            assertEquals("The first video is still blocked", 1, firstDone.getCount());
            releaseFirst.countDown();
            assertTrue(firstDone.await(10, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    // endregion

    // region helpers

    private static AccountSnapshot signedIn(String name, String pageId) {
        return new AccountSnapshot("synthetic-auth-" + name, "visitor-" + name, pageId, false);
    }

    private static String videoId(int index) {
        return String.format("v%010d", index);
    }

    private static ReportUrl parse(String url, String path) {
        ReportUrl report = ReportUrl.parse(url, path, VIDEO);
        assertNotNull(url, report);
        return report;
    }

    private static String url(String path, String query) {
        return "https://s.youtube.com" + path + "?" + query;
    }

    /**
     * The answer for the video with the reports of {@link #PLAYBACK_URL} and {@link #WATCH_TIME_URL}.
     */
    private static Tracking trackingFor(String videoId) {
        return new Tracking(videoId, "213", PLAYBACK_URL.replace(VIDEO, videoId),
                WATCH_TIME_URL.replace(VIDEO, videoId), USER_AGENT);
    }

    /**
     * The answer for the video with these report urls.
     */
    private static Tracking tracking(String playbackUrl, String watchTimeUrl) {
        return new Tracking(VIDEO, "213", playbackUrl, watchTimeUrl, USER_AGENT);
    }

    private static Map<String, List<String>> query(String url) {
        Map<String, List<String>> query = new LinkedHashMap<>();
        for (String pair : URI.create(url).getRawQuery().split("&")) {
            int separator = pair.indexOf('=');
            String name = URLDecoder.decode(pair.substring(0, separator), StandardCharsets.UTF_8);
            String value = URLDecoder.decode(pair.substring(separator + 1), StandardCharsets.UTF_8);
            query.computeIfAbsent(name, key -> new ArrayList<>()).add(value);
        }
        return query;
    }

    private static String single(String url, String name) {
        List<String> values = query(url).get(name);
        assertNotNull(name, values);
        assertEquals(name, 1, values.size());
        return values.get(0);
    }

    /**
     * Runs tasks when told to, so a test decides which thread work is on and when it happens.
     */
    private static final class QueueExecutor implements Executor {
        private final Deque<Runnable> tasks = new ArrayDeque<>();

        @Override
        public synchronized void execute(Runnable task) {
            tasks.add(task);
        }

        synchronized int size() {
            return tasks.size();
        }

        void drain() {
            Runnable task;
            while ((task = poll()) != null) {
                task.run();
            }
        }

        private synchronized Runnable poll() {
            return tasks.poll();
        }
    }

    private static class FakeEnvironment implements MarkWatchedRequest.Environment {
        volatile AccountSnapshot account = signedIn("a", "");
        volatile boolean historyBlocked;
        volatile boolean ghostSession;
        volatile String playingVideo;
        final Set<String> ghostVideos = ConcurrentHashMap.newKeySet();

        @Override
        public AccountSnapshot account() {
            return account;
        }

        @Override
        public boolean historyBlocked() {
            return historyBlocked;
        }

        @Override
        public boolean isGhostProtected(String videoId) {
            return ghostSession || ghostVideos.contains(videoId);
        }

        @Override
        public boolean playsNatively(String videoId) {
            return videoId.equals(playingVideo);
        }
    }

    private static class FakeTransport implements MarkWatchedRequest.Transport {
        final List<String> order = new CopyOnWriteArrayList<>();
        final List<String> trackedVideos = new CopyOnWriteArrayList<>();
        final List<String> reports = new CopyOnWriteArrayList<>();
        final List<String> userAgents = new CopyOnWriteArrayList<>();
        final List<Map<String, String>> headers = new CopyOnWriteArrayList<>();

        volatile Function<String, Tracking> answer = MarkWatchedRequestTest::trackingFor;
        volatile Predicate<String> acceptReport = url -> true;
        volatile IOException failure;
        volatile Runnable afterTracking = () -> { };
        volatile Runnable afterReport = () -> { };

        @Override
        public Tracking requestTracking(String videoId, Map<String, String> header) throws IOException {
            order.add("tracking");
            trackedVideos.add(videoId);
            headers.add(header);
            if (failure != null) {
                throw failure;
            }

            afterTracking.run();
            return answer.apply(videoId);
        }

        void answerWith(Tracking tracking) {
            answer = videoId -> tracking;
        }

        @Override
        public boolean sendReport(String url, String userAgent, Map<String, String> header) throws IOException {
            order.add("report");
            reports.add(url);
            userAgents.add(userAgent);
            headers.add(header);
            if (failure != null) {
                throw failure;
            }

            afterReport.run();
            return acceptReport.test(url);
        }
    }

    private static final class Rig {
        final FakeEnvironment environment = new FakeEnvironment();
        final FakeTransport transport = new FakeTransport();
        final QueueExecutor background = new QueueExecutor();
        final QueueExecutor main = new QueueExecutor();
        final AtomicInteger nonces = new AtomicInteger();
        final MarkWatchedRequest.Marker marker;

        Rig() {
            this(null);
        }

        Rig(Executor backgroundOverride) {
            marker = new MarkWatchedRequest.Marker(
                    environment,
                    transport,
                    backgroundOverride == null ? background : backgroundOverride,
                    main,
                    () -> "nonce-" + nonces.incrementAndGet()
            );
        }

        List<Boolean> markManually(String videoId) {
            List<Boolean> results = new ArrayList<>();
            marker.markManually(videoId, results::add);
            return results;
        }

        void drain() {
            background.drain();
            main.drain();
        }
    }

    // endregion
}
