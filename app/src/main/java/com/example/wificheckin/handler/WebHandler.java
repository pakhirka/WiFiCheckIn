package com.example.wificheckin.handler;

import android.content.Context;
import android.content.res.AssetManager;

import com.example.wificheckin.model.*;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fi.iki.elonen.NanoHTTPD;

/**
 * Обработчик HTTP запросов для веб-сервера
 */
public class WebHandler extends NanoHTTPD {
    
    private static final String MIME_HTML = "text/html; charset=utf-8";
    private static final String MIME_JSON = "application/json; charset=utf-8";
    
    private DataManager dataManager;
    private Gson gson;
    private Context context;
    
    public WebHandler(Context context, int port) {
        super(port);
        this.context = context;
        dataManager = DataManager.getInstance();
        gson = new GsonBuilder().setDateFormat("yyyy-MM-dd HH:mm:ss").create();
    }
    
    @Override
    public Response serve(IHTTPSession session) {
        String uri = session.getUri();
        Method method = session.getMethod();
        
        try {
            if (uri.equals("/") || uri.equals("/index.html")) {
                return serveHomePage();
            } else if (uri.equals("/api/students") && method == Method.GET) {
                return serveStudents();
            } else if (uri.equals("/api/mark") && method == Method.POST) {
                return markAttendance(session);
            } else if (uri.equals("/api/attendance") && method == Method.GET) {
                return serveAttendance();
            } else if (uri.equals("/api/status") && method == Method.GET) {
                return serveStatus();
            } else {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_HTML, "<h1>404 Not Found</h1>");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_HTML, 
                "<h1>Error: " + e.getMessage() + "</h1>");
        }
    }
    
    /**
     * Главная страница для студентов
     */
    private Response serveHomePage() throws IOException {
        String html = loadHtmlFromAssets("index.html");
        return newFixedLengthResponse(Response.Status.OK, MIME_HTML, html);
    }

    /**
     * API: Получить список студентов
     */
    private Response serveStudents() {
        List<Student> students = dataManager.getAllStudents();
        String json = gson.toJson(students);
        return newFixedLengthResponse(Response.Status.OK, MIME_JSON, json);
    }
    
    /**
     * API: Отметить посещаемость
     */
    private Response markAttendance(IHTTPSession session) throws IOException {
        Map<String, String> files = new HashMap<>();
        try {
            // Метод сохраняет временные файлы на диск/в память
            session.parseBody(files);
        } catch (IOException e) {
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, NanoHTTPD.MIME_PLAINTEXT, "Ошибка ввода-вывода: " + e.getMessage());
        } catch (ResponseException e) {
            return newFixedLengthResponse(e.getStatus(), NanoHTTPD.MIME_PLAINTEXT, "Ошибка парсинга: " + e.getMessage());
        }
        
        String jsonData = null;
        if (files.containsKey("postData")) {
            jsonData = files.get("postData");
        }
        
        if (jsonData == null || jsonData.isEmpty()) {
            return newFixedLengthResponse(Response.Status.BAD_REQUEST, MIME_JSON, 
                "{\"success\":false,\"message\":\"Нет данных\"}");
        }
        
        try {
            Map<String, String> data = gson.fromJson(jsonData, Map.class);
            String studentId = data.get("studentId");
            
            if (studentId == null || studentId.isEmpty()) {
                return newFixedLengthResponse(Response.Status.BAD_REQUEST, MIME_JSON, 
                    "{\"success\":false,\"message\":\"Не указан студент\"}");
            }
            
            Student student = dataManager.getStudentById(studentId);
            if (student == null) {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_JSON, 
                    "{\"success\":false,\"message\":\"Студент не найден\"}");
            }
            
            if (dataManager.checkAlreadyMarked(studentId)) {
                return newFixedLengthResponse(Response.Status.OK, MIME_JSON, 
                    "{\"success\":false,\"message\":\"Вы уже отметились сегодня\"}");
            }
            
            AttendanceRecord record = new AttendanceRecord(
                student.getId(),
                student.getName(),
                student.getGroup(),
                dataManager.getCurrentSubject()
            );
            dataManager.addAttendanceRecord(record);
            
            return newFixedLengthResponse(Response.Status.OK, MIME_JSON, 
                "{\"success\":true,\"message\":\"Вы успешно отметились, \" + student.getName() + \"!\"}");
                
        } catch (Exception e) {
            e.printStackTrace();
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_JSON, 
                "{\"success\":false,\"message\":\"Ошибка: " + e.getMessage() + "\"}");
        }
    }
    
    /**
     * API: Получить записи о посещаемости
     */
    private Response serveAttendance() {
        List<AttendanceRecord> records = dataManager.getTodayRecords();
        String json = gson.toJson(records);
        return newFixedLengthResponse(Response.Status.OK, MIME_JSON, json);
    }
    
    /**
     * API: Статус сервера
     */
    private Response serveStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("status", "running");
        status.put("subject", dataManager.getCurrentSubject());
        status.put("studentsCount", dataManager.getAllStudents().size());
        status.put("attendedToday", dataManager.getTodayRecords().size());
        String json = gson.toJson(status);
        return newFixedLengthResponse(Response.Status.OK, MIME_JSON, json);
    }
    
    /**
     * Загрузка HTML файла из assets
     */
    private String loadHtmlFromAssets(String filename) {
        try {
            AssetManager assetManager = context.getAssets();
            InputStream is = assetManager.open(filename);
            if (is == null) {
                return null;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder content = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
            reader.close();
            return content.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
