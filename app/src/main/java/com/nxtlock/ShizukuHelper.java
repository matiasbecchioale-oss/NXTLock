package com.nxtlock;

import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import rikka.shizuku.Shizuku;

/**
 * Acceso a Shizuku: ejecuta comandos de shell con los permisos de ADB (o root).
 * La API pública de Shizuku dejó {@code newProcess} como privado, por eso se usa reflexión.
 */
public final class ShizukuHelper {

    public static final int REQ_CODE = 7001;
    public static final String PKG = "moe.shizuku.privileged.api";

    public static final class Result {
        public final String out;
        public final String err;
        public final int code;

        Result(String out, String err, int code) {
            this.out = out;
            this.err = err;
            this.code = code;
        }

        public boolean ok() {
            return code == 0;
        }

        /** Salida combinada lista para mostrar. */
        public String text() {
            String t = out == null ? "" : out.trim();
            if (err != null && !err.trim().isEmpty()) {
                t = t.isEmpty() ? err.trim() : t + "\n" + err.trim();
            }
            return t.isEmpty() ? (ok() ? "(sin salida)" : "(error " + code + ")") : t;
        }
    }

    private static final ExecutorService POOL = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Method newProcess;

    private ShizukuHelper() {
    }

    /** Shizuku está instalado y en marcha. */
    public static boolean available() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    /** NXTLock ya tiene permiso de Shizuku. */
    public static boolean granted() {
        try {
            return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean ready() {
        return available() && granted();
    }

    public static void requestPermission() {
        try {
            if (Shizuku.isPreV11()) {
                return;
            }
            Shizuku.requestPermission(REQ_CODE);
        } catch (Throwable ignored) {
            // Shizuku no está disponible.
        }
    }

    /** 0 = shell (ADB), 2000 = shell, 0 = root. */
    public static int uid() {
        try {
            return Shizuku.getUid();
        } catch (Throwable t) {
            return -1;
        }
    }

    public static String shortStatus() {
        if (!available()) {
            return "Shizuku no está en marcha";
        }
        if (!granted()) {
            return "Shizuku: falta el permiso";
        }
        return uid() == 0 ? "Shizuku activo (root)" : "Shizuku activo (ADB)";
    }

    public static String statusText() {
        if (!available()) {
            return "Shizuku no está en marcha. Instala la app Shizuku, inícialo (con depuración "
                    + "inalámbrica o por ADB) y vuelve aquí.";
        }
        if (!granted()) {
            return "Shizuku está activo pero NXTLock no tiene permiso. Concédelo desde el Centro "
                    + "Shizuku.";
        }
        return "Shizuku listo.";
    }

    // ------------------------------------------------------------------ ejecución

    private static Process start(String[] cmd) throws Exception {
        if (newProcess == null) {
            newProcess = Shizuku.class.getDeclaredMethod("newProcess", String[].class,
                    String[].class, String.class);
            newProcess.setAccessible(true);
        }
        return (Process) newProcess.invoke(null, cmd, null, null);
    }

    /** Lanza un comando y devuelve el proceso para leer su salida en vivo. */
    public static Process spawn(String cmd) throws Exception {
        return start(new String[] {"sh", "-c", cmd});
    }

    /** Ejecuta y espera (llamar fuera del hilo principal). */
    public static Result exec(String cmd) {
        if (!ready()) {
            return new Result("", "Shizuku no está listo", -1);
        }
        try {
            Process p = start(new String[] {"sh", "-c", cmd});
            final StringBuilder out = new StringBuilder();
            final StringBuilder err = new StringBuilder();
            Thread t1 = pump(p.getInputStream(), out);
            Thread t2 = pump(p.getErrorStream(), err);
            int code = p.waitFor();
            t1.join(2000);
            t2.join(2000);
            return new Result(out.toString(), err.toString(), code);
        } catch (Throwable e) {
            return new Result("", String.valueOf(e), -2);
        }
    }

    private static Thread pump(InputStream in, StringBuilder sb) {
        Thread t = new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(in))) {
                String line;
                while ((line = r.readLine()) != null) {
                    synchronized (sb) {
                        if (sb.length() < 400_000) {
                            sb.append(line).append('\n');
                        }
                    }
                }
            } catch (Exception ignored) {
                // El proceso terminó.
            }
        });
        t.start();
        return t;
    }

    /** Ejecuta en segundo plano y entrega el resultado en el hilo principal. */
    public static void run(String cmd, Consumer<Result> cb) {
        POOL.execute(() -> {
            Result r = exec(cmd);
            if (cb != null) {
                MAIN.post(() -> cb.accept(r));
            }
        });
    }

    /** Escapa un texto para usarlo entre comillas simples en el shell. */
    public static String q(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    /**
     * Concede a NXTLock los permisos avanzados y activa su propio servicio de accesibilidad
     * (esto evita el interruptor gris de «ajustes restringidos»).
     */
    public static void grantAdvanced(String pkg, Consumer<Result> cb) {
        String svc = pkg + "/" + GestureService.class.getName();
        String cmd = "pm grant " + pkg + " android.permission.WRITE_SECURE_SETTINGS; "
                + "pm grant " + pkg + " android.permission.POST_NOTIFICATIONS; "
                + "appops set " + pkg + " WRITE_SETTINGS allow; "
                + "cur=$(settings get secure enabled_accessibility_services); "
                + "case \"$cur\" in *" + svc + "*) ;; "
                + "null|'') settings put secure enabled_accessibility_services " + svc + " ;; "
                + "*) settings put secure enabled_accessibility_services \"$cur:" + svc + "\" ;; "
                + "esac; settings put secure accessibility_enabled 1; echo listo";
        run(cmd, cb);
    }
}
