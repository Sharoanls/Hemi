package com.himalayan450.garage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/** The little of MQTT 3.1.1 a group ride needs: connect, listen to one topic, publish to it. It connects again by itself until it is closed. */
public final class Mqtt implements Runnable {
    /** What arrives, on the connection's own thread. */
    public interface Ear { void heard(byte[] body); }

    private static final int KEEP_ALIVE_S = 45, TIMEOUT_MS = 15000, MAX_BODY = 4096;
    private final String host, topic, client;
    private final int port;
    private final boolean tls;
    private final Ear ear;
    private volatile boolean closed;
    private volatile boolean up;
    private volatile Socket socket;
    private DataOutputStream out;

    public Mqtt(String host, int port, boolean tls, String topic, String client, Ear ear) {
        this.host = host;
        this.port = port;
        this.tls = tls;
        this.topic = topic;
        this.client = client;
        this.ear = ear;
    }

    public boolean up() { return up; }

    @Override
    public void run() {
        long wait = 2000;
        while (!closed) {
            try {
                session();
                wait = 2000;
            } catch (IOException | RuntimeException e) {
                if (up) wait = 2000;
            }
            up = false;
            shut();
            if (closed) return;
            try { Thread.sleep(wait); } catch (InterruptedException e) { return; }
            wait = Math.min(60000, wait * 2);
        }
    }

    private void session() throws IOException {
        Socket raw = new Socket();
        socket = raw;
        raw.connect(new InetSocketAddress(host, port), TIMEOUT_MS);
        Socket s = raw;
        if (tls) {
            SSLSocket t = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault()).createSocket(raw, host, port, true);
            // Without this a Java TLS socket checks that the certificate is genuine, but not that it is this server's.
            SSLParameters p = t.getSSLParameters();
            p.setEndpointIdentificationAlgorithm("HTTPS");
            t.setSSLParameters(p);
            t.setSoTimeout(TIMEOUT_MS);
            t.startHandshake();
            s = t;
            socket = t;
        }
        s.setSoTimeout(TIMEOUT_MS);
        DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(s.getInputStream()));
        synchronized (this) { out = new DataOutputStream(s.getOutputStream()); }
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        text(b, "MQTT");
        b.write(4);
        b.write(2);
        b.write(KEEP_ALIVE_S >> 8);
        b.write(KEEP_ALIVE_S);
        text(b, client);
        send(0x10, b.toByteArray());
        byte[][] first = {null};
        if (read(in, first) != 0x20 || first[0].length < 2 || first[0][1] != 0) throw new IOException("refused");
        b.reset();
        b.write(0);
        b.write(1);
        text(b, topic);
        b.write(0);
        send(0x82, b.toByteArray());
        s.setSoTimeout(KEEP_ALIVE_S * 500);
        up = true;
        boolean asked = false;
        while (!closed) {
            int kind;
            try {
                kind = read(in, first);
                asked = false;
            } catch (java.net.SocketTimeoutException e) {
                // Quiet for half the keep-alive: ask once whether the relay is there; quiet again, and it is not.
                if (asked) throw e;
                asked = true;
                send(0xC0, new byte[0]);
                continue;
            }
            if ((kind & 0xF0) != 0x30) continue;
            byte[] p = first[0];
            int n = p.length < 2 ? 0 : ((p[0] & 255) << 8) + (p[1] & 255), from = 2 + n + ((kind & 6) != 0 ? 2 : 0);
            if (from <= p.length && topic.equals(new String(p, 2, n, StandardCharsets.UTF_8))) ear.heard(java.util.Arrays.copyOfRange(p, from, p.length));
        }
    }

    /** Sends to everyone on the topic; false when there is no connection now (the next position will do). */
    public boolean publish(byte[] body) {
        if (!up) return false;
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            text(b, topic);
            b.write(body, 0, body.length);
            send(0x30, b.toByteArray());
            return true;
        } catch (IOException e) {
            shut();
            return false;
        }
    }

    public void close() {
        closed = true;
        try { if (up) send(0xE0, new byte[0]); } catch (IOException ignored) { }
        shut();
    }

    private void shut() {
        Socket s = socket;
        try { if (s != null) s.close(); } catch (IOException ignored) { }
    }

    private synchronized void send(int head, byte[] body) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        b.write(head);
        int n = body.length;
        do {
            int d = n % 128;
            n /= 128;
            b.write(n > 0 ? d | 128 : d);
        } while (n > 0);
        b.write(body, 0, body.length);
        out.write(b.toByteArray());
        out.flush();
    }

    private static int read(DataInputStream in, byte[][] body) throws IOException {
        int head = in.readUnsignedByte(), n = 0, shift = 0, d;
        do {
            d = in.readUnsignedByte();
            n |= (d & 127) << shift;
            shift += 7;
        } while ((d & 128) != 0 && shift < 28);
        if (n > MAX_BODY) throw new IOException("too long");
        body[0] = new byte[n];
        in.readFully(body[0]);
        return head & 0xF0 | head & 6;
    }

    private static void text(ByteArrayOutputStream b, String s) {
        byte[] t = s.getBytes(StandardCharsets.UTF_8);
        b.write(t.length >> 8);
        b.write(t.length);
        b.write(t, 0, t.length);
    }
}
