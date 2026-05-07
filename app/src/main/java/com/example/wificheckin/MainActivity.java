package com.example.wificheckin;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.text.format.Formatter;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.wificheckin.model.DataManager;
import com.example.wificheckin.service.WebServerService;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/**
 * Главное приложение - сервер учета посещаемости
 */
public class MainActivity extends AppCompatActivity {
    
    private static final int PERMISSION_REQUEST_CODE = 100;
    
    private TextView statusText;
    private TextView urlText;
    private TextView studentsCountText;
    private TextView attendedCountText;
    private Button startStopButton;
    private Button refreshButton;
    
    private WebServerService serverService;
    private boolean isBound = false;
    private boolean isServerRunning = false;
    
    private final android.os.Handler handler = new android.os.Handler();
    private Runnable updateRunnable;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        initViews();
        checkPermissions();
    }
    
    private void initViews() {
        statusText = findViewById(R.id.statusText);
        urlText = findViewById(R.id.urlText);
        studentsCountText = findViewById(R.id.studentsCountText);
        attendedCountText = findViewById(R.id.attendedCountText);
        startStopButton = findViewById(R.id.startStopButton);
        refreshButton = findViewById(R.id.refreshButton);
        
        startStopButton.setOnClickListener(v -> toggleServer());
        refreshButton.setOnClickListener(v -> updateInfo());
    }
    
    private void checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) 
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, 
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 
                    PERMISSION_REQUEST_CODE);
            }
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, 
                                          @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Разрешение получено", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    /**
     * Запуск или остановка сервера
     */
    private void toggleServer() {
        if (isServerRunning) {
            stopServer();
        } else {
            startServer();
        }
    }
    
    private void startServer() {
        Intent intent = new Intent(this, WebServerService.class);
        intent.putExtra("port", WebServerService.DEFAULT_PORT);
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        
        isServerRunning = true;
        updateUI();
        Toast.makeText(this, "Сервер запускается...", Toast.LENGTH_SHORT).show();
    }
    
    private void stopServer() {
        Intent intent = new Intent(this, WebServerService.class);
        stopService(intent);
        
        isServerRunning = false;
        updateUI();
        Toast.makeText(this, "Сервер остановлен", Toast.LENGTH_SHORT).show();
    }
    
    /**
     * Обновление информации на экране
     */
    private void updateInfo() {
        DataManager dataManager = DataManager.getInstance();
        
        studentsCountText.setText("Студентов в списке: " + dataManager.getAllStudents().size());
        attendedCountText.setText("Отметились сегодня: " + dataManager.getTodayRecords().size());
        
        if (isServerRunning) {
            String ip = getIpAddress();
            urlText.setText("URL: http://" + ip + ":" + WebServerService.DEFAULT_PORT);
        } else {
            urlText.setText("URL: Сервер остановлен");
        }
    }
    
    /**
     * Получение IP адреса устройства в локальной сети
     */
    private String getIpAddress() {
        try {
            // Пробуем получить IP через WifiManager
            WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null && wifiManager.isWifiEnabled()) {
                WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                int ipInt = wifiInfo.getIpAddress();
                if (ipInt != 0) {
                    return Formatter.formatIpAddress(ipInt);
                }
            }
            
            // Альтернативный способ через NetworkInterface
            List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
            for (NetworkInterface intf : interfaces) {
                // Пропускаем неактивные интерфейсы и loopback (127.0.0.1) на уровне железа
                if (!intf.isUp() || intf.isLoopback()) continue;

                Enumeration<InetAddress> adrs = intf.getInetAddresses();
                while (adrs.hasMoreElements()) {
                    InetAddress addr = adrs.nextElement();

                    // Проверяем, что это именно IPv4 и не localhost
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        return ip; // Возвращаем первый найденный подходящий IP
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "127.0.0.1";
    }
    
    private void updateUI() {
        if (isServerRunning) {
            statusText.setText("Статус: ✅ Сервер запущен");
            statusText.setTextColor(getColor(android.R.color.holo_green_dark));
            startStopButton.setText("⏹ Остановить сервер");
            startStopButton.setBackgroundColor(getColor(android.R.color.holo_red_light));
            updateInfo();
        } else {
            statusText.setText("Статус: ⏹ Сервер остановлен");
            statusText.setTextColor(getColor(android.R.color.holo_red_dark));
            startStopButton.setText("▶ Запустить сервер");
            startStopButton.setBackgroundColor(getColor(android.R.color.holo_green_light));
            urlText.setText("URL: Сервер остановлен");
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        updateUI();
        
        // Автообновление каждые 3 секунды
        updateRunnable = new Runnable() {
            @Override
            public void run() {
                updateInfo();
                handler.postDelayed(this, 3000);
            }
        };
        handler.post(updateRunnable);
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        if (updateRunnable != null) {
            handler.removeCallbacks(updateRunnable);
        }
    }
}
