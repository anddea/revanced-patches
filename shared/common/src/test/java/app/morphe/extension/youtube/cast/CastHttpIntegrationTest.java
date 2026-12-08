package app.morphe.extension.youtube.cast;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exercises production HTTP parsing and serving with a simulated receiver socket. */
public class CastHttpIntegrationTest {
    private static InetAddress localAddress() throws Exception {
        for (NetworkInterface iface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!iface.isUp() || iface.isLoopback()) continue;
            for (InterfaceAddress address : iface.getInterfaceAddresses()) {
                if (address.getAddress() instanceof Inet4Address && address.getNetworkPrefixLength() > 0) return address.getAddress();
            }
        }
        throw new IllegalStateException("No active IPv4 network for HTTP integration test");
    }
    private record Response(int status, Map<String,String> headers, byte[] body) {}
    private static Response request(CastStreamServer server, String url, String method, String range) throws Exception {
        URL target=new URL(url);
        String head=method+" "+target.getFile()+" HTTP/1.1\r\nHost: "+target.getAuthority()+"\r\n";
        if(range!=null)head+="Range: "+range+"\r\n";
        final byte[] request=(head+"Connection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
        ByteArrayOutputStream output=new ByteArrayOutputStream();
        Socket receiver=new Socket() {
            public InputStream getInputStream(){return new ByteArrayInputStream(request);}
            public OutputStream getOutputStream(){return output;}
        };
        var field=CastStreamServer.class.getDeclaredField("server");field.setAccessible(true);
        Object http=field.get(server);
        var serve=http.getClass().getDeclaredMethod("serve",Socket.class);serve.setAccessible(true);serve.invoke(http,receiver);
        byte[] response=output.toByteArray();String text=new String(response,StandardCharsets.US_ASCII);int split=text.indexOf("\r\n\r\n");
        assertTrue("Complete HTTP response",split>=0);
        String[] lines=text.substring(0,split).split("\r\n");Map<String,String> headers=new HashMap<>();
        for(int i=1;i<lines.length;i++){int colon=lines[i].indexOf(':');headers.put(lines[i].substring(0,colon).toLowerCase(Locale.ROOT),lines[i].substring(colon+1).trim());}
        return new Response(Integer.parseInt(lines[0].split(" ")[1]),headers,Arrays.copyOfRange(response,split+4,response.length));
    }
    @Test public void receiverCanReadSeekProbeAndInvalidateMedia() throws Exception {
        byte[] bytes="0123456789".getBytes(StandardCharsets.US_ASCII); AtomicInteger writes=new AtomicInteger(); InetAddress sender=localAddress();
        try(CastStreamServer server=new CastStreamServer(sender)) {
            server.put("media.mp4",new CastStreamServer.Source() {
                public long length(){return bytes.length;}
                public String contentType(){return "video/mp4";}
                public void write(OutputStream out,long start,long count)throws IOException{writes.incrementAndGet();out.write(bytes,(int)start,(int)count);}
            });
            String url=server.getUrl("media.mp4"); Response r=request(server,url,"GET","bytes=3-5");
            assertEquals(206,r.status);assertEquals("bytes 3-5/10",r.headers.get("content-range"));assertEquals("*",r.headers.get("access-control-allow-origin"));assertArrayEquals("345".getBytes(StandardCharsets.US_ASCII),r.body);
            r=request(server,url,"GET","bytes=-2");assertEquals(206,r.status);assertArrayEquals("89".getBytes(StandardCharsets.US_ASCII),r.body);
            int before=writes.get();r=request(server,url,"HEAD",null);assertEquals(200,r.status);assertEquals("10",r.headers.get("content-length"));assertEquals(0,r.body.length);assertEquals(before,writes.get());
            r=request(server,url,"OPTIONS",null);assertEquals(204,r.status);assertTrue(r.headers.get("access-control-allow-headers").contains("Range"));
            assertEquals(405,request(server,url,"POST",null).status);
            URL parsed=new URL(url);assertEquals(404,request(server,parsed.getProtocol()+"://"+parsed.getAuthority()+"/media.mp4","GET",null).status);
            server.clear();assertEquals(404,request(server,url,"GET",null).status);
        }
    }
}
