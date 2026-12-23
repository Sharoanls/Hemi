package com.himalayan450.garage;

public class OpenDash implements Runnable {
    private final GarageActivity act;

    public OpenDash(GarageActivity act) {
        this.act = act;
    }

    @Override
    public void run() {
        act.openDash();
    }
}
