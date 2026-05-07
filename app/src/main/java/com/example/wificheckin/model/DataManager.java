package com.example.wificheckin.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Менеджер данных для хранения студентов и записей о посещаемости
 */
public class DataManager {
    private static DataManager instance;
    
    // Хранилище студентов (id -> Student)
    private Map<String, Student> students;
    
    // Хранилище записей о посещаемости
    private List<AttendanceRecord> attendanceRecords;
    
    // Текущий предмет
    private String currentSubject;
    
    private DataManager() {
        students = new ConcurrentHashMap<>();
        attendanceRecords = new ArrayList<>();
        currentSubject = "Лекция";
        
        // Добавляем тестовых студентов
        addStudent(new Student("1", "Иванов Иван", "Группа ИТ-21"));
        addStudent(new Student("2", "Петров Петр", "Группа ИТ-21"));
        addStudent(new Student("3", "Сидоров Сидор", "Группа ИТ-21"));
        addStudent(new Student("4", "Кузнецов Кузьма", "Группа ИТ-22"));
        addStudent(new Student("5", "Смирнова Анна", "Группа ИТ-22"));
    }
    
    public static synchronized DataManager getInstance() {
        if (instance == null) {
            instance = new DataManager();
        }
        return instance;
    }
    
    public void addStudent(Student student) {
        students.put(student.getId(), student);
    }
    
    public List<Student> getAllStudents() {
        return new ArrayList<>(students.values());
    }
    
    public Student getStudentById(String id) {
        return students.get(id);
    }
    
    public void addAttendanceRecord(AttendanceRecord record) {
        attendanceRecords.add(record);
    }
    
    public List<AttendanceRecord> getAttendanceRecords() {
        return new ArrayList<>(attendanceRecords);
    }
    
    public List<AttendanceRecord> getTodayRecords() {
        List<AttendanceRecord> today = new ArrayList<>();
        long now = System.currentTimeMillis();
        long startOfDay = now - (now % 86400000);
        
        for (AttendanceRecord record : attendanceRecords) {
            if (record.getTimestamp().getTime() >= startOfDay) {
                today.add(record);
            }
        }
        return today;
    }
    
    public String getCurrentSubject() {
        return currentSubject;
    }
    
    public void setCurrentSubject(String subject) {
        this.currentSubject = subject;
    }
    
    public boolean checkAlreadyMarked(String studentId) {
        for (AttendanceRecord record : attendanceRecords) {
            if (record.getStudentId().equals(studentId)) {
                long now = System.currentTimeMillis();
                long startOfDay = now - (now % 86400000);
                if (record.getTimestamp().getTime() >= startOfDay) {
                    return true;
                }
            }
        }
        return false;
    }
}
