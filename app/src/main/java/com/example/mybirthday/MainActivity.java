package com.example.mybirthday;

import android.Manifest;
import android.content.ContentProviderOperation;
import android.content.ContentResolver;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;
    private RecyclerView recyclerView;
    private BirthdayAdapter adapter;
    private final List<Contact> decemberBirthdays = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        if (hasAllPermissions()) {
            setupContactsAndBirthdays();
            scheduleDailyBirthdayCheck();
            loadDecemberBirthdays();
            showBirthdays();
        } else {
            requestAllPermissions();
        }
    }

    private boolean hasAllPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAllPermissions() {
        ActivityCompat.requestPermissions(this, new String[]{
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.WRITE_CONTACTS,
                Manifest.permission.SEND_SMS
        }, PERMISSION_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            setupContactsAndBirthdays();
            scheduleDailyBirthdayCheck();
            loadDecemberBirthdays();
            showBirthdays();
        } else {
            Toast.makeText(this, "Необходимы все разрешения для работы приложения", Toast.LENGTH_LONG).show();
        }
    }

    private void setupContactsAndBirthdays() {
        createSampleContactsIfNeeded();
        addDecemberBirthdays();
    }

    // Создаём тестовые контакты, если их ещё нет
    private void createSampleContactsIfNeeded() {
        String[] names = {"Контакт1", "Контакт2", "Контакт3"};
        for (String name : names) {
            if (!contactExists(name)) {
                addContact(name, name.toLowerCase() + "@example.com");
            }
        }
    }

    private boolean contactExists(String name) {
        try (Cursor cursor = getContentResolver().query(
                ContactsContract.Contacts.CONTENT_URI,
                null,
                ContactsContract.Contacts.DISPLAY_NAME + " = ?",
                new String[]{name},
                null)) {
            return cursor != null && cursor.getCount() > 0;
        }
    }

    private void addContact(String name, String email) {
        ArrayList<ContentProviderOperation> ops = new ArrayList<>();

        ops.add(ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build());

        ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name)
                .build());

        ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, email)
                .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_HOME)
                .build());

        try {
            getContentResolver().applyBatch(ContactsContract.AUTHORITY, ops);
            Toast.makeText(this, "Добавлен контакт: " + name, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Ошибка добавления контакта: " + name, Toast.LENGTH_SHORT).show();
        }
    }

    private void addDecemberBirthdays() {
        String[] names = {"Контакт1", "Контакт2", "Контакт3"};
        String[] birthdays = {"1990-12-05", "1985-12-15", "2000-12-25"};

        for (int i = 0; i < names.length; i++) {
            long contactId = getContactId(names[i]);
            if (contactId != -1) {
                addBirthday(contactId, birthdays[i]);
            }
        }
    }

    private long getContactId(String name) {
        try (Cursor cursor = getContentResolver().query(
                ContactsContract.Contacts.CONTENT_URI,
                new String[]{ContactsContract.Contacts._ID},
                ContactsContract.Contacts.DISPLAY_NAME + " = ?",
                new String[]{name},
                null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getLong(0);
            }
            return -1;
        }
    }

    private void addBirthday(long contactId, String birthday) {
        long rawContactId = getRawContactId(contactId);
        if (rawContactId == -1) return;

        ArrayList<ContentProviderOperation> ops = new ArrayList<>();
        ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.Event.START_DATE, birthday)
                .withValue(ContactsContract.CommonDataKinds.Event.TYPE, ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY)
                .build());

        try {
            getContentResolver().applyBatch(ContactsContract.AUTHORITY, ops);
            Toast.makeText(this, "Добавлен день рождения для " + contactId, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private long getRawContactId(long contactId) {
        try (Cursor cursor = getContentResolver().query(
                ContactsContract.RawContacts.CONTENT_URI,
                new String[]{ContactsContract.RawContacts._ID},
                ContactsContract.RawContacts.CONTACT_ID + " = ?",
                new String[]{String.valueOf(contactId)},
                null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getLong(0);
            }
            return -1;
        }
    }

    // Сканируем контакты и собираем тех, у кого ДР в декабре
    private void loadDecemberBirthdays() {
        decemberBirthdays.clear();

        String[] projection = {
                ContactsContract.Data.CONTACT_ID,
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Event.START_DATE
        };

        String selection = ContactsContract.Data.MIMETYPE + " = ? AND " +
                ContactsContract.CommonDataKinds.Event.TYPE + " = ?";

        String[] selectionArgs = {
                ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
                String.valueOf(ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY)
        };

        try (Cursor cursor = getContentResolver().query(
                ContactsContract.Data.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null)) {

            if (cursor != null) {
                int nameIndex = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME);
                int dateIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Event.START_DATE);

                while (cursor.moveToNext()) {
                    String name = cursor.getString(nameIndex);
                    String birthday = cursor.getString(dateIndex);

                    if (birthday != null && birthday.contains("-12-")) {  // простой способ проверки декабря
                        decemberBirthdays.add(new Contact(name, birthday));
                    }
                }
            }
        }
    }

    private void showBirthdays() {
        adapter = new BirthdayAdapter(decemberBirthdays);
        recyclerView.setAdapter(adapter);
    }

    // Планируем ежедневную проверку через WorkManager
    private void scheduleDailyBirthdayCheck() {
        Constraints constraints = new Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build();

        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                BirthdayWorker.class,
                1, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build();

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "daily_birthday_check",
                ExistingPeriodicWorkPolicy.KEEP,  // не перезаписывать существующую задачу
                request
        );
    }
}