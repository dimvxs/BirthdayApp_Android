package com.example.mybirthday;

import android.content.Context;
import android.telephony.SmsManager;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.Calendar;

public class BirthdayWorker extends Worker {

    public BirthdayWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        // Здесь можно сканировать контакты снова, проверить сегодняшнюю дату
        Calendar today = Calendar.getInstance();
        int month = today.get(Calendar.MONTH) + 1; // Январь = 0
        int day = today.get(Calendar.DAY_OF_MONTH);

        // Пример: Если сегодня ДР в декабре, отправить SMS (нужен номер телефона в контакте; добавь его в addContact)
        // Для простоты: Предположим, у контактов есть номера. Здесь симулируем.
        SmsManager smsManager = SmsManager.getDefault();
        // smsManager.sendTextMessage("номер", null, "С Днем Рождения!", null, null);

        // Можно интегрировать сканирование из MainActivity
        return Result.success();
    }
}