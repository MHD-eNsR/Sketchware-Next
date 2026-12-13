package com.besome.sketch.design;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.BitmapFactory;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import a.a.a.Jx;
import a.a.a.ProjectBuilder;
import a.a.a.jC;
import a.a.a.kC;
import a.a.a.lC;
import a.a.a.wq;
import a.a.a.yB;
import a.a.a.yq;
import sketchware.plus.build.ProjectBuildPipeline;
import a.a.a.zy;
import mod.hey.studios.compiler.kotlin.KotlinCompilerBridge;
import mod.hey.studios.project.proguard.ProguardHandler;
import mod.hey.studios.project.stringfog.StringfogHandler;
import mod.jbk.build.BuildProgressReceiver;
import mod.jbk.build.BuiltInLibraries;
import mod.jbk.diagnostic.MissingFileException;
import sketchware.next.R;
import sketchware.plus.security.SecurityGuardHandler;
import sketchware.plus.utility.AppIconManager;
import sketchware.plus.utility.BuildStatsManager;
import sketchware.plus.utility.FileUtil;
import sketchware.plus.utility.FloatingBuildProgressManager;
import mod.jbk.util.LogUtil;

public class BuildService extends Service implements BuildProgressReceiver {

    public static final String ACTION_CANCEL_BUILD = "com.besome.sketch.design.ACTION_CANCEL_BUILD";
    private static final String CHANNEL_ID = "build_service_channel";
    private static final int NOTIFICATION_ID = 500;

    private final IBinder binder = new LocalBinder(this);
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private Future<?> currentTask;
    private NotificationManager notificationManager;

    private BuildProgressReceiver activityReceiver;
    private BuildResultListener resultListener;
    private boolean isBuilding = false;
    private boolean isStopping = false;
    private boolean canceled = false;

    public interface BuildResultListener {
        void onBuildSuccess();
        void onBuildCanceled();
        void onBuildError(String error);
        void onMissingFile(MissingFileException e);
    }

    public static class LocalBinder extends Binder {
        private final WeakReference<BuildService> serviceRef;

        public LocalBinder(BuildService service) {
            this.serviceRef = new WeakReference<>(service);
        }

        public BuildService getService() {
            return serviceRef.get();
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_CANCEL_BUILD.equals(intent.getAction())) {
            cancelBuild();
        }
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        activityReceiver = null;
        resultListener = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        activityReceiver = null;
        resultListener = null;
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdownNow();
        }
    }

    public void setReceiver(BuildProgressReceiver receiver) {
        this.activityReceiver = receiver;
    }

    public void setResultListener(BuildResultListener listener) {
        this.resultListener = listener;
    }

    public boolean isBuilding() {
        return isBuilding;
    }

    public boolean isStopping() {
        return isStopping;
    }

    public void startBuild(String sc_id, yq q) {
        if (isBuilding || isStopping) return;

        isBuilding = true;
        canceled = false;
        isStopping = false;
        
        FloatingBuildProgressManager.getInstance(this).resetProgress();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, createNotification("Starting build...", 0, 20), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(NOTIFICATION_ID, createNotification("Starting build...", 0, 20));
        }
        
        currentTask = executorService.submit(() -> doBuild(sc_id, q));
    }

    private void doBuild(String sc_id, yq q) {
        ProjectBuildPipeline.Outcome outcome = ProjectBuildPipeline.run(
                this,
                sc_id,
                q,
                new ProjectBuildPipeline.Callbacks() {
                    @Override
                    public void onProgress(String progress, int step) {
                        BuildService.this.onProgress(progress, step);
                    }

                    @Override
                    public boolean isCanceled() {
                        return canceled || Thread.interrupted();
                    }
                });

        isBuilding = false;
        isStopping = false;

        switch (outcome.kind) {
            case ProjectBuildPipeline.SUCCESS -> {
                if (resultListener != null) resultListener.onBuildSuccess();
                FloatingBuildProgressManager.getInstance(this).dismissOverlay();
            }
            case ProjectBuildPipeline.CANCELED -> {
                if (resultListener != null) resultListener.onBuildCanceled();
                FloatingBuildProgressManager.getInstance(this).dismissOverlay();
            }
            case ProjectBuildPipeline.MISSING_FILE -> {
                String message = outcome.missingFile != null && outcome.missingFile.getMissingFile() != null
                        ? "Missing file: " + outcome.missingFile.getMissingFile().getName()
                        : "Missing file";
                FloatingBuildProgressManager.getInstance(this).showBuildError(message);
                if (resultListener != null) resultListener.onMissingFile(outcome.missingFile);
            }
            case ProjectBuildPipeline.MISSING_COMPONENTS -> {
                String message = outcome.error != null && !outcome.error.isEmpty()
                        ? outcome.error
                        : "This project needs components that are not installed.";
                FloatingBuildProgressManager.getInstance(this).showBuildError(message);
                // Open the screen with exactly these packs preselected, so the fix is one tap.
                android.content.Intent componentsIntent = new android.content.Intent(this,
                        sketchware.plus.components.ComponentActivity.class);
                componentsIntent.putStringArrayListExtra(
                        sketchware.plus.components.ComponentActivity.EXTRA_COMPONENT_IDS,
                        new java.util.ArrayList<>(outcome.missingComponentIds));
                componentsIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                        | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(componentsIntent);
                if (resultListener != null) resultListener.onBuildError(outcome.error);
            }
            case ProjectBuildPipeline.COMPILER -> {
                String errMsg = outcome.error;
                FloatingBuildProgressManager.getInstance(this).showBuildError(
                        errMsg != null && !errMsg.isEmpty() ? errMsg : "Compilation failed. Tap to view error.");
                if (resultListener != null) resultListener.onBuildError(outcome.error);
            }
            default -> {
                FloatingBuildProgressManager.getInstance(this).showBuildError(
                        "Internal build error: " + (outcome.error != null ? outcome.error : "unknown"));
                if (resultListener != null) resultListener.onBuildError(outcome.error);
            }
        }

        stopForeground(true);
        stopSelf();
    }

    @Override
    public void onProgress(String progress, int step) {
        if (canceled) return;
        
        notificationManager.notify(NOTIFICATION_ID, createNotification(progress, step, 20));
        
        if (activityReceiver != null) {
            activityReceiver.onProgress(progress, step);
        }

        if (FloatingBuildProgressManager.isFeatureEnabled(this)) {
            FloatingBuildProgressManager.getInstance(this).updateProgress(progress, step);
        }
    }

    public void cancelBuild() {
        if (canceled || isStopping) return;
        canceled = true;
        isStopping = true;
        if (currentTask != null) {
            currentTask.cancel(true);
        }
        BuildStatsManager.setResult("Canceled");
    }

    private Notification createNotification(String content, int progress, int max) {
        Intent cancelIntent = new Intent(this, BuildService.class);
        cancelIntent.setAction(ACTION_CANCEL_BUILD);
        PendingIntent pendingCancelIntent = PendingIntent.getService(this, 0, cancelIntent, PendingIntent.FLAG_IMMUTABLE);

        int iconRes = AppIconManager.ICON_DRAWABLES[AppIconManager.getSelectedIcon(this)];

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(iconRes)
                .setLargeIcon(BitmapFactory.decodeResource(getResources(), iconRes))
                .setContentTitle("Building project")
                .setContentText(content)
                .setOngoing(true)
                .setProgress(max, progress, progress == 0)
                .addAction(R.drawable.ic_cancel_white_96dp, "Cancel build", pendingCancelIntent)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Build Service", NotificationManager.IMPORTANCE_LOW);
            notificationManager.createNotificationChannel(channel);
        }
    }
}
