package com.himalayan450.garage;

import java.security.GeneralSecurityException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * A group ride: each phone sends its place to the others, sealed with the group's code, through two free public relays at once (one of them may be down).
 * Nothing is kept there: who joins late sees each rider at his next position.
 */
final class GroupRide {
    static final String[] RELAYS = {"broker.emqx.io", "broker.hivemq.com"};
    static final int PORT = 8883;
    private static final long GONE_MS = 30 * 60000L, OLD_MS = 10 * 60000L;
    private static final int MOST = 40;

    final String code, name, me;
    private final GroupCrypt crypt;
    private final Mqtt[] links = new Mqtt[RELAYS.length];
    private final Map<String, JSONObject> riders = new LinkedHashMap<>();

    GroupRide(String code, String name, String me) throws GeneralSecurityException {
        this.code = GroupCrypt.clean(code);
        this.name = name;
        this.me = me;
        crypt = new GroupCrypt(code);
        for (int i = 0; i < links.length; i++) {
            links[i] = new Mqtt(RELAYS[i], PORT, true, crypt.topic, "hemi" + me + i, this::heard);
            Thread t = new Thread(links[i], "group-" + i);
            t.setDaemon(true);
            t.start();
        }
    }

    boolean up() {
        for (Mqtt m : links) if (m.up()) return true;
        return false;
    }

    /** Blocking, off the main thread. */
    boolean tell(JSONObject o) {
        boolean sent = false;
        try {
            o.put("id", me).put("n", name).put("t", System.currentTimeMillis());
            byte[] b = crypt.seal(o.toString());
            for (Mqtt m : links) sent |= m.publish(b);
        } catch (JSONException | GeneralSecurityException ignored) { }
        return sent;
    }

    private void heard(byte[] body) {
        String s = crypt.open(body);
        if (s == null) return;
        try {
            JSONObject o = new JSONObject(s);
            String id = o.optString("id");
            long t = o.optLong("t"), now = System.currentTimeMillis();
            if (id.isEmpty() || id.length() > 24 || id.equals(me) || Math.abs(now - t) > OLD_MS) return;
            synchronized (riders) {
                JSONObject had = riders.get(id);
                // The same word comes by both relays, and may come late by one.
                if (had != null && had.optLong("t") >= t) return;
                if (had == null && riders.size() >= MOST) return;
                o.put("seen", now);
                riders.put(id, o);
            }
        } catch (JSONException ignored) { }
    }

    JSONArray riders() {
        JSONArray a = new JSONArray();
        long now = System.currentTimeMillis();
        synchronized (riders) {
            for (Iterator<JSONObject> i = riders.values().iterator(); i.hasNext(); ) {
                JSONObject o = i.next();
                if (o.optBoolean("bye") || now - o.optLong("seen") > GONE_MS) i.remove();
                else a.put(o);
            }
        }
        return a;
    }

    void leave() {
        Thread t = new Thread(() -> {
            try { tell(new JSONObject().put("bye", true)); } catch (JSONException ignored) { }
            for (Mqtt m : links) m.close();
        }, "group-leave");
        t.setDaemon(true);
        t.start();
    }

}
