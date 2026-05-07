package com.example.wificheckin.model;

import java.util.Date;

/**
 * Модель записи о посещении занятия
 */
public class AttendanceRecord {
    private String id;
    private String studentId;
    private String studentName;
    private String group;
    private Date timestamp;
    private String subject;
    
    public AttendanceRecord() {}
    
    public AttendanceRecord(String studentId, String studentName, String group, String subject) {
        this.id = java.util.UUID.randomUUID().toString();
        this.studentId = studentId;
        this.studentName = studentName;
        this.group = group;
        this.subject = subject;
        this.timestamp = new Date();
    }
    
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getStudentId() {
        return studentId;
    }
    
    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }
    
    public String getStudentName() {
        return studentName;
    }
    
    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }
    
    public String getGroup() {
        return group;
    }
    
    public void setGroup(String group) {
        this.group = group;
    }
    
    public Date getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(Date timestamp) {
        this.timestamp = timestamp;
    }
    
    public String getSubject() {
        return subject;
    }
    
    public void setSubject(String subject) {
        this.subject = subject;
    }
}
