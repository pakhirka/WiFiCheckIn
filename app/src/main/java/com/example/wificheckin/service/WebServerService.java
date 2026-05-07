package com.example.wificheckin.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.example.wificheckin.MainActivity;
import com.example.wificheckin.R;
import com.example.wificheckin.handler.WebHandler;

import java.io.IOException;

/**
 * Сервис для запуска и управления веб-сервером
 */
public class WebServerService extends Service {
    
    private static final String TAG = "WebServerService";
    private static final int NOTIFICATION_ID = 1001;
    private static final String CHANNEL_ID = "WebServerChannel";
    
    public static final int DEFAULT_PORT = 8080;
    
    private final IBinder binder = new LocalBinder();
    private WebHandler webServer;
    private boolean isRunning = false;
    private int port = DEFAULT_PORT;
    
    public class LocalBinder extends Binder {
        public WebServerService getService() {
            return WebServerService.this;
        }
    }
    
    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }
    
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            port = intent.getIntExtra("port", DEFAULT_PORT);
        }
        
        startForeground(NOTIFICATION_ID, createNotification());
        startServer();
        
        return START_STICKY;
    }
    
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }
    
    @Override
    public void onDestroy() {
        stopServer();
        super.onDestroy();
    }
    
    /**
     * Создание канала уведомлений для Android 8.0+
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Веб-сервер посещаемости",
                NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Сервис работает в фоновом режиме");
            
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
    
    /**
     * Создание уведомления
     */
    private Notification createNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );
        
        String contentText = isRunning ? 
            "Сервер запущен на порту " + port : "Остановка сервера...";
        
        return new NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Веб-сервер посещаемости")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build();
    }
    
    /**
     * Запуск веб-сервера
     */
    public synchronized boolean startServer() {
        if (isRunning) {
            Log.w(TAG, "Сервер уже запущен");
            return true;
        }
        
        try {
            webServer = new WebHandler(this, port);
            webServer.start();
            isRunning = true;
            Log.i(TAG, "Веб-сервер запущен на порту " + port);
            
            // Обновляем уведомление
            startForeground(NOTIFICATION_ID, createNotification());
            
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Ошибка запуска сервера: " + e.getMessage());
            isRunning = false;
            return false;
        }
    }
    
    /**
     * Остановка веб-сервера
     */
    public synchronized void stopServer() {
        if (webServer != null) {
            webServer.stop();
            webServer = null;
            isRunning = false;
            Log.i(TAG, "Веб-сервер остановлен");
        }
    }
    
    /**
     * Проверка состояния сервера
     */
    public boolean isRunning() {
        return isRunning;
    }
    
    /**
     * Получение порта сервера
     */
    public int getPort() {
        return port;
    }
    
    /**
     * Получение IP адреса устройства
     */
    public String getServerUrl() {
        // Здесь можно добавить логику получения реального IP
        // Для простоты возвращаем localhost
        return "http://localhost:" + port;
    }
}
