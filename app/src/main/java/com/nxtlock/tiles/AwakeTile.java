package com.nxtlock.tiles;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import com.nxtlock.Prefs;

/** Mosaico de ajustes rápidos: mantiene la pantalla siempre encendida. */
public class AwakeTile extends TileService {

    @Override
    public void onStartListening() {
        refresh();
    }

    @Override
    public void onClick() {
        Prefs p = new Prefs(this);
        p.raw().edit().putBoolean(Prefs.K_AWAKE, !p.awake()).apply();
        refresh();
    }

    private void refresh() {
        Tile t = getQsTile();
        if (t == null) {
            return;
        }
        t.setState(new Prefs(this).awake() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.updateTile();
    }
}
