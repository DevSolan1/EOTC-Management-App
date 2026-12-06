package com.example.churchmanagementapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.churchmanagementapp.data.model.ChurchEvent;

import java.util.List;

@Dao
public interface ChurchEventDao {
    @Insert
    long insert(ChurchEvent event);

    @Update
    void update(ChurchEvent event);

    @Query("SELECT * FROM church_events ORDER BY eventDate DESC, id DESC")
    List<ChurchEvent> getAll();

    @Query("SELECT * FROM church_events WHERE id = :id LIMIT 1")
    ChurchEvent getById(long id);

    @Query("SELECT * FROM church_events WHERE parishId = :parishId ORDER BY eventDate DESC")
    List<ChurchEvent> getByParishId(long parishId);

    @Query("SELECT * FROM church_events WHERE woredaId = :woredaId ORDER BY eventDate DESC")
    List<ChurchEvent> getByWoredaId(long woredaId);

    @Query("SELECT * FROM church_events WHERE zonalId = :zonalId ORDER BY eventDate DESC")
    List<ChurchEvent> getByZonalId(long zonalId);

    @Query("SELECT COUNT(*) FROM church_events")
    int count();

    @Query("SELECT COUNT(*) FROM church_events WHERE parishId = :parishId")
    int countByParishId(long parishId);

    @Query("SELECT COUNT(*) FROM church_events WHERE woredaId = :woredaId")
    int countByWoredaId(long woredaId);

    @Query("SELECT COUNT(*) FROM church_events WHERE zonalId = :zonalId")
    int countByZonalId(long zonalId);
}
