package com.example.churchmanagementapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.churchmanagementapp.data.model.AuditLog;

import java.util.List;

@Dao
public interface AuditLogDao {
    @Insert
    long insert(AuditLog log);

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    List<AuditLog> getAll();

    @Query("SELECT * FROM audit_logs WHERE targetType = :type AND targetId = :id ORDER BY timestamp DESC")
    List<AuditLog> getForTarget(String type, long id);
}
