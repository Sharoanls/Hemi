package com.himalayan450.garage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

public class GroupRideNetTest {
    /** A relay that passes every message on to everyone, and keeps what it saw. */
    private static final class Relay implements AutoCloseable {
        final ServerSocket door = new ServerSocket(0, 10, InetAddress.getLoopbackAddress());
        final List<OutputStream> all = new CopyOnWriteArrayList<>();
        final List<Socket> sockets = new CopyOnWriteArrayList<>();
        final List<byte[]> seen = new CopyOnWriteArrayList<>();

        Relay() throws IOException {
            new Thread(() -> {
                try { while (true) { Socket s = door.accept(); sockets.add(s); new Thread(() -> serve(s)).start(); } } catch (IOException ignored) { }
            }).start();
        }

        private void serve(Socket s) {
            try {
                DataInputStream in = new DataInputStream(s.getInputStream());
                OutputStream out = s.getOutputStream();
                while (true) {
                    int head = in.readUnsignedByte(), n = 0, sh = 0, d;
                    do { d = in.readUnsignedByte(); n |= (d & 127) << sh; sh += 7; } while (d > 127);
                    byte[] b = new byte[n];
                    in.readFully(b);
                    if (head == 0x10) out.write(new byte[] {0x20, 2, 0, 0});
                    if (head == 0x82) { out.write(new byte[] {(byte) 0x90, 3, b[0], b[1], 0}); all.add(out); }
                    if (head == 0x30) {
                        seen.add(b);
                        for (OutputStream o : all) try { o.write(0x30); if (n > 127) o.write(n % 128 | 128); o.write(n > 127 ? n / 128 : n); o.write(b); o.flush(); } catch (IOException gone) { all.remove(o); }
                    }
                }
            } catch (IOException ignored) { }
        }

        void drop() throws IOException { all.clear(); for (Socket s : sockets) s.close(); sockets.clear(); }

        @Override
        public void close() throws IOException { door.close(); drop(); }
    }

    private static void waitUp(Mqtt m) throws InterruptedException {
        for (int i = 0; i < 400 && !m.up(); i++) Thread.sleep(25);
        assertTrue("connected", m.up());
    }

    private static Mqtt join(Relay r, GroupCrypt k, String id, BlockingQueue<String> into) {
        Mqtt m = new Mqtt("127.0.0.1", r.door.getLocalPort(), false, k.topic, id, b -> { String s = k.open(b); if (s != null) into.add(s); });
        new Thread(m).start();
        return m;
    }

    @Test
    public void ridersHearEachOtherAndTheRelayReadsNothing() throws Exception {
        String code = GroupCrypt.newCode();
        BlockingQueue<String> a = new LinkedBlockingQueue<>(), b = new LinkedBlockingQueue<>();
        try (Relay r = new Relay()) {
            GroupCrypt ka = new GroupCrypt(code), kb = new GroupCrypt(code.toLowerCase(java.util.Locale.ROOT));
            Mqtt ma = join(r, ka, "a", a), mb = join(r, kb, "b", b);
            waitUp(ma);
            waitUp(mb);
            String place = "{\"n\":\"Asha\",\"la\":12.97,\"lo\":77.59,\"padding\":\"" + "x".repeat(200) + "\"}";
            assertTrue(ma.publish(ka.seal(place)));
            assertEquals(place, b.poll(5, TimeUnit.SECONDS));
            assertFalse(new String(r.seen.get(0), StandardCharsets.ISO_8859_1).contains("Asha"));
            assertFalse(new String(r.seen.get(0), StandardCharsets.ISO_8859_1).contains(code));
            r.drop();
            Thread.sleep(300);
            waitUp(mb);
            waitUp(ma);
            assertTrue("after the line fell", mb.publish(kb.seal("hello")));
            a.clear();
            mb.publish(kb.seal("again"));
            assertEquals("again", next(a, "again"));
            ma.close();
            mb.close();
            assertFalse(ma.publish(new byte[1]));
        }
    }

    private static String next(BlockingQueue<String> q, String want) throws InterruptedException {
        String s;
        do s = q.poll(5, TimeUnit.SECONDS); while (s != null && !s.equals(want));
        return s;
    }

    @Test
    public void anotherCodeOpensNothing() throws Exception {
        GroupCrypt a = new GroupCrypt("HK7PQ2MNB4XT"), b = new GroupCrypt("HK7PQ2MNB4XU");
        byte[] s = a.seal("13.1,77.6");
        assertEquals("13.1,77.6", a.open(s));
        assertNull(b.open(s));
        assertNotEquals(a.topic, b.topic);
        s[s.length - 1] ^= 1;
        assertNull("changed on the way", a.open(s));
        assertNull(a.open(new byte[5]));
        assertNull(a.open(null));
    }

    @Test
    public void codesAreForgivingToType() {
        assertTrue(GroupCrypt.valid("hk7p q2mn b4xt"));
        assertTrue(GroupCrypt.valid("HK7P-Q2MN-B4XT"));
        assertFalse(GroupCrypt.valid("HK7PQ2MNB4X"));
        assertFalse(GroupCrypt.valid(null));
        for (int i = 0; i < 200; i++) assertTrue(GroupCrypt.valid(GroupCrypt.newCode()));
    }
}
