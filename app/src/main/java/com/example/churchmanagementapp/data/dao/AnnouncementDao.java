package com.example.churchmanagementapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.churchmanagementapp.data.model.Announcement;

import java.util.List;

@Dao
public interface AnnouncementDao {
    @Insert
    long insert(Announcement announcement);

    @Query("SELECT * FROM announcements ORDER BY createdAt DESC")
    List<Announcement> getAll();

    @Query("SELECT * FROM announcements WHERE scope = 'NATIONAL' OR (scope = 'ZONAL' AND zonalId = :zonalId) OR (scope = 'WOREDA' AND woredaId = :woredaId) OR (scope = 'PARISH' AND parishId = :parishId) ORDER BY createdAt DESC")
    List<Announcement> getVisible(Long zonalId, Long woredaId, Long parishId);

    @Query("SELECT * FROM announcements WHERE scope = 'NATIONAL' ORDER BY createdAt DESC")
    List<Announcement> getNational();

    @Query("SELECT * FROM announcements WHERE id = :id LIMIT 1")
    Announcement getById(long id);
}
