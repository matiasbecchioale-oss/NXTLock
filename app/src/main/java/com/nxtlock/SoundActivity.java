package com.nxtlock;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.provider.Settings;
import android.widget.LinearLayout;

/** Módulo de sonido y vibración. */
public class SoundActivity extends BaseActivity {

    @Override
    protected String screenTitle() {
        return "Sonido y vibración";
    }

    @Override
    protected void build(LinearLayout root) {
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        ContentResolver cr = getContentResolver();

        LinearLayout vol = card(root, "Volúmenes");
        vol.addView(streamSlider(am, "Multimedia", AudioManager.STREAM_MUSIC));
        vol.addView(streamSlider(am, "Tono de llamada", AudioManager.STREAM_RING));
        vol.addView(streamSlider(am, "Notificaciones", AudioManager.STREAM_NOTIFICATION));
        vol.addView(streamSlider(am, "Alarma", AudioManager.STREAM_ALARM));
        vol.addView(streamSlider(am, "Llamadas", AudioManager.STREAM_VOICE_CALL));
        vol.addView(streamSlider(am, "Sonidos del sistema", AudioManager.STREAM_SYSTEM));
        vol.addView(button("Silenciar / activar multimedia", () -> am.adjustStreamVolume(
                AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE,
                AudioManager.FLAG_SHOW_UI)));

        LinearLayout mode = card(root, "Modo del timbre");
        mode.addView(button("Sonido", () -> setRinger(am, AudioManager.RINGER_MODE_NORMAL)));
        mode.addView(button("Vibración", () -> setRinger(am, AudioManager.RINGER_MODE_VIBRATE)));
        mode.addView(button("Silencio", () -> setRinger(am, AudioManager.RINGER_MODE_SILENT)));
        mode.addView(hint("Para usar «Silencio» Android pide el acceso a No molestar."));
        mode.addView(button("Acceso a No molestar", () ->
                openSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)));

        needWriteSettings(root);
        boolean canWrite = canWriteSettings();
        LinearLayout touch = card(root, "Toques y vibración táctil");
        touch.addView(systemToggle("Sonido al tocar la pantalla",
                Settings.System.SOUND_EFFECTS_ENABLED, 1, canWrite, cr));
        touch.addView(systemToggle("Vibración al tocar",
                Settings.System.HAPTIC_FEEDBACK_ENABLED, 1, canWrite, cr));
        touch.addView(systemToggle("Tonos del teclado de marcado",
                Settings.System.DTMF_TONE_WHEN_DIALING, 1, canWrite, cr));
        touch.addView(systemToggle("Sonido al bloquear la pantalla",
                "lockscreen_sounds_enabled", 1, canWrite, cr));

        LinearLayout tones = card(root, "Tonos");
        tones.addView(button("Tono de llamada: " + toneName(RingtoneManager.TYPE_RINGTONE),
                () -> pickTone(RingtoneManager.TYPE_RINGTONE, "Tono de llamada")));
        tones.addView(button("Notificaciones: " + toneName(RingtoneManager.TYPE_NOTIFICATION),
                () -> pickTone(RingtoneManager.TYPE_NOTIFICATION, "Sonido de notificaciones")));
        tones.addView(button("Alarma: " + toneName(RingtoneManager.TYPE_ALARM),
                () -> pickTone(RingtoneManager.TYPE_ALARM, "Tono de alarma")));
        tones.addView(settingToggle("Vibrar además cuando suena", Sys.SYSTEM,
                "vibrate_when_ringing", 1, 0, 0));
        tones.addView(hint("Cambiar los tonos necesita el permiso «Modificar ajustes del "
                + "sistema»."));

        LinearLayout more = card(root, "Más opciones");
        more.addView(button("Abrir ajustes de sonido de TCL",
                () -> openSettings(Settings.ACTION_SOUND_SETTINGS)));
    }

    private int pendingType;

    private String toneName(int type) {
        try {
            Uri u = RingtoneManager.getActualDefaultRingtoneUri(this, type);
            if (u == null) {
                return "Silencio";
            }
            Ringtone r = RingtoneManager.getRingtone(this, u);
            return r == null ? "Predeterminado" : r.getTitle(this);
        } catch (Exception e) {
            return "Predeterminado";
        }
    }

    private void pickTone(int type, String title) {
        pendingType = type;
        Intent i = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, type);
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, title);
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true);
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                RingtoneManager.getActualDefaultRingtoneUri(this, type));
        startActivityForResult(i, 77);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 77 && resultCode == RESULT_OK && data != null) {
            Uri u = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            try {
                RingtoneManager.setActualDefaultRingtoneUri(this, pendingType, u);
            } catch (Exception e) {
                toast("Concede el permiso de ajustes del sistema para cambiar el tono");
            }
            rebuild();
        }
    }

    private android.view.View streamSlider(AudioManager am, String title, int stream) {
        int max = am.getStreamMaxVolume(stream);
        int cur = am.getStreamVolume(stream);
        return slider(title, 0, max, cur, " / " + max, v -> {
            try {
                am.setStreamVolume(stream, v, 0);
            } catch (SecurityException e) {
                toast("No se puede cambiar mientras No molestar está activo");
            }
        });
    }

    private void setRinger(AudioManager am, int mode) {
        try {
            am.setRingerMode(mode);
        } catch (SecurityException e) {
            toast("Concede el acceso a No molestar primero");
        }
    }

    private android.view.View systemToggle(String label, String key, int def, boolean canWrite,
                                           ContentResolver cr) {
        boolean on = Settings.System.getInt(cr, key, def) == 1;
        return toggle(label, on, (b, checked) -> {
            if (!canWrite) {
                toast("Falta el permiso de ajustes del sistema");
                return;
            }
            try {
                Settings.System.putInt(cr, key, checked ? 1 : 0);
            } catch (Exception e) {
                toast("Tu sistema no permite cambiar este ajuste");
            }
        });
    }
}
