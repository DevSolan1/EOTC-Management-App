package com.example.churchmanagementapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.churchmanagementapp.data.model.AttendanceRecord;

import java.util.List;

@Dao
public interface AttendanceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<AttendanceRecord> records);

    @Query("DELETE FROM attendance_records WHERE eventId = :eventId")
    void deleteByEventId(long eventId);

    @Query("SELECT memberId FROM attendance_records WHERE eventId = :eventId AND present = 1")
    List<Long> getPresentMemberIds(long eventId);

    @Query("SELECT COUNT(*) FROM attendance_records WHERE eventId = :eventId AND present = 1")
    int countPresent(long eventId);

    @Query("SELECT COUNT(*) FROM attendance_records ar INNER JOIN church_events e ON e.id = ar.eventId WHERE ar.present = 1 AND e.eventDate BETWEEN :start AND :end")
    int presentBetween(String start, String end);

    @Query("SELECT COUNT(*) FROM attendance_records ar INNER JOIN church_events e ON e.id = ar.eventId WHERE ar.present = 1 AND e.parishId = :parishId AND e.eventDate BETWEEN :start AND :end")
    int presentForParishBetween(long parishId, String start, String end);

    @Query("SELECT COUNT(*) FROM attendance_records ar INNER JOIN church_events e ON e.id = ar.eventId WHERE ar.present = 1 AND e.woredaId = :woredaId AND e.eventDate BETWEEN :start AND :end")
    int presentForWoredaBetween(long woredaId, String start, String end);

    @Query("SELECT COUNT(*) FROM attendance_records ar INNER JOIN church_events e ON e.id = ar.eventId WHERE ar.present = 1 AND e.zonalId = :zonalId AND e.eventDate BETWEEN :start AND :end")
    int presentForZonalBetween(long zonalId, String start, String end);

    @Query("SELECT COUNT(*) FROM attendance_records ar INNER JOIN church_events e ON e.id = ar.eventId WHERE ar.present = 1 AND e.eventType = :type AND e.eventDate BETWEEN :start AND :end")
    int presentForTypeBetween(String type, String start, String end);

    @Query("SELECT COUNT(*) FROM attendance_records ar INNER JOIN church_events e ON e.id = ar.eventId WHERE ar.present = 1 AND e.parishId = :parishId AND e.eventType = :type AND e.eventDate BETWEEN :start AND :end")
    int presentForParishTypeBetween(long parishId, String type, String start, String end);

    @Query("SELECT COUNT(DISTINCT e.id) FROM church_events e INNER JOIN attendance_records ar ON ar.eventId = e.id WHERE ar.present = 1 AND e.parishId = :parishId AND e.eventDate BETWEEN :start AND :end")
    int eventCountWithAttendanceForParish(long parishId, String start, String end);
}
