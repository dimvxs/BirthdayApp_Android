package com.example.mybirthday;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public class BirthdayReceiver extends BroadcastReceiver {

    private static final String UNIQUE_WORK_NAME = "daily_birthday_scan";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }

        if ("android.intent.action.DATE_CHANGED".equals(intent.getAction()) ||
                "android.intent.action.TIME_SET".equals(intent.getAction()) ||          // на всякий случай
                "android.intent.action.TIMEZONE_CHANGED".equals(intent.getAction())) {

            // Планируем или переподтверждаем периодическую задачу
            PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                    BirthdayWorker.class,
                    1, TimeUnit.DAYS)
                    .build();

            WorkManager.getInstance(context)
                    .enqueueUniquePeriodicWork(
                            UNIQUE_WORK_NAME,
                            ExistingPeriodicWorkPolicy.KEEP,   // KEEP — не заменять существующую
                            request
                    );
        }
    }
}