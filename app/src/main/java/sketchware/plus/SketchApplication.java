package sketchware.plus;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.os.Process;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.multidex.MultiDex;

import com.besome.sketch.tools.CollectErrorActivity;

import mod.jbk.util.LogUtil;
import sketchware.plus.utility.theme.ThemeManager;

public class SketchApplication extends Application {
    private static Context mApplicationContext;

    public static Context getContext() {
        return mApplicationContext;
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        MultiDex.install(this);
    }

    @Override
    public void onCreate() {
        mApplicationContext = getApplicationContext();
        LogUtil.setLogToLogcatToo(true);
        // This version shares .sketchware with the current app, so before its first write the
        // projects are copied, never moved, into a dated folder. Background, once per install.
        sketchware.plus.utility.WorkspaceBackup.ensureOnceAsync(this);
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(@NonNull Thread thread, @NonNull Throwable throwable) {
                LogUtil.e("CRASH", "Uncaught Exception in Thread: " + thread.getName(), throwable);
                Intent intent = new Intent(getApplicationContext(), CollectErrorActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                intent.putExtra("error", Log.getStackTraceString(throwable));
                startActivity(intent);
                Process.killProcess(Process.myPid());
                System.exit(1);
            }
        });
        super.onCreate();
        sketchware.plus.utility.LanguageManager.apply(this);
        ThemeManager.applyTheme(this, ThemeManager.getCurrentTheme(this));
        // Debug logs from a running project land here even when the Logcat Reader screen is closed.
        sketchware.plus.logcat.LogcatCollector.get().start(this);
    }
}
