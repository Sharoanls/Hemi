package com.himalayan450.garage;

public class SaveTask implements Runnable {
    private final GarageActivity act;
    private final String name, mime;
    private final byte[] data;

    public SaveTask(GarageActivity act, String name, String mime, byte[] data) {
        this.act = act;
        this.name = name;
        this.mime = mime;
        this.data = data;
    }

    @Override
    public void run() {
        act.requestSave(name, mime, data);
    }
}
