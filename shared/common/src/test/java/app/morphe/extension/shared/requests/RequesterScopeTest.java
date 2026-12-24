package app.morphe.extension.shared.requests;

import org.junit.Test;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import static org.junit.Assert.*;

public class RequesterScopeTest {
    @Test public void nestedRoutesRestoreAfterSuccessAndFailure() throws Exception {
        Requester.ConnectionProvider outer = url -> null;
        Requester.ConnectionProvider inner = url -> { throw new IOException("fixture"); };
        assertNull(Requester.scopedConnection());
        Requester.withConnection(outer, () -> {
            assertSame(outer, Requester.scopedConnection());
            try {
                Requester.withConnection(inner, () -> Requester.openHttpConnection(new URL("https://example.invalid")));
                fail("Scoped transport must handle the connection");
            } catch (IOException expected) {
                assertEquals("fixture", expected.getMessage());
            }
            assertSame(outer, Requester.scopedConnection());
            assertNull(Requester.openConnection(new URL("https://example.invalid")));
            return null;
        });
        assertNull(Requester.scopedConnection());
    }

    @Test public void routeCanBeCapturedForBackgroundWork() throws Exception {
        Requester.ConnectionProvider route = url -> null;
        Requester.withConnection(route, () -> {
            Requester.ConnectionProvider captured = Requester.scopedConnection();
            var work = new java.util.concurrent.FutureTask<>(() -> {
                assertNull(Requester.scopedConnection());
                return Requester.withConnection(captured, () -> {
                    assertSame(route, Requester.scopedConnection());
                    return Requester.openHttpConnection(new URL("https://example.invalid"));
                });
            });
            new Thread(work).start();
            assertNull(work.get(5, java.util.concurrent.TimeUnit.SECONDS));
            return null;
        });
        assertNull(Requester.scopedConnection());
    }
}
