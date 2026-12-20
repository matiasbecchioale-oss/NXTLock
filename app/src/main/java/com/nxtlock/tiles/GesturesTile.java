package com.nxtlock.tiles;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import com.nxtlock.Prefs;

/** Mosaico de ajustes rápidos: activa o desactiva todos los gestos. */
public class GesturesTile extends TileService {

    @Override
    public void onStartListening() {
        refresh();
    }

    @Override
    public void onClick() {
        Prefs p = new Prefs(this);
        p.raw().edit().putBoolean(Prefs.K_MASTER, !p.master()).apply();
        refresh();
    }

    private void refresh() {
        Tile t = getQsTile();
        if (t == null) {
            return;
        }
        t.setState(new Prefs(this).master() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.updateTile();
    }
}
