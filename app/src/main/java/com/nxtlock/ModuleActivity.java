package com.nxtlock;

import android.os.Bundle;
import android.widget.LinearLayout;

/** Pantalla genérica que muestra la página de un módulo según su id. */
public class ModuleActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";

    private Modules.M module;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        module = Modules.find(getIntent().getStringExtra(EXTRA_ID));
    }

    @Override
    protected String screenTitle() {
        return module == null ? "NXTLock" : module.title;
    }

    @Override
    protected void build(LinearLayout root) {
        switch (module.id) {
            case "extra":
                PagesSettings.extra(this, root);
                break;
            case "vision":
                PagesSettings.vision(this, root);
                break;
            case "lock":
                PagesSettings.lock(this, root);
                break;
            case "notifications":
                PagesSettings.notifications(this, root);
                break;
            case "network":
                PagesSettings.network(this, root);
                break;
            case "windows":
                PagesSettings.windows(this, root);
                break;
            case "appearance":
                PagesSettings.appearance(this, root);
                break;
            case "touch":
                PagesSettings.touch(this, root);
                break;
            case "dnd":
                PagesSettings.dnd(this, root);
                break;
            case "buttons":
                PagesTools.buttons(this, root);
                break;
            case "routines":
                PagesTools.routines(this, root);
                break;
            case "performance":
                PagesTools.performance(this, root);
                break;
            case "battery":
                PagesTools.battery(this, root);
                break;
            case "tools":
                PagesTools.tools(this, root);
                break;
            case "apps":
                PagesTools.apps(this, root);
                break;
            case "info":
                PagesInfo.info(this, root);
                break;
            case "qs":
                PagesCustom.qs(this, root);
                break;
            case "statusicons":
                PagesCustom.statusIcons(this, root);
                break;
            case "clock":
                PagesCustom.clock(this, root);
                break;
            case "charge":
                PagesCustom.charge(this, root);
                break;
            case "boot":
                PagesCustom.boot(this, root);
                break;
            case "shizuku":
                PagesShizuku.center(this, root);
                break;
            case "rawtouch":
                PagesShizuku.rawTouch(this, root);
                break;
            case "terminal":
                PagesShizuku.terminal(this, root);
                break;
            case "debloat":
                PagesShizuku.debloat(this, root);
                break;
            case "density":
                PagesShizuku.density(this, root);
                break;
            case "overlays":
                PagesShizuku.overlays(this, root);
                break;
            case "editor":
                PagesShizuku.editor(this, root);
                break;
            case "perfpro":
                PagesShizuku.perf(this, root);
                break;
            case "screenrec":
                PagesShizuku.screenRec(this, root);
                break;
            default:
                break;
        }
    }
}
