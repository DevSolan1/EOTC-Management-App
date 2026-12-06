package com.example.churchmanagementapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.churchmanagementapp.data.model.Parish;

import java.util.List;

@Dao
public interface ParishDao {
    @Insert
    long insert(Parish parish);

    @Update
    void update(Parish parish);

    @Query("SELECT * FROM parishes ORDER BY name ASC")
    List<Parish> getAll();

    @Query("SELECT * FROM parishes WHERE woredaId = :woredaId ORDER BY name ASC")
    List<Parish> getByWoredaId(long woredaId);

    @Query("SELECT * FROM parishes WHERE id = :id LIMIT 1")
    Parish getById(long id);

    @Query("SELECT COUNT(*) FROM parishes")
    int count();

    @Query("SELECT COUNT(*) FROM parishes WHERE woredaId = :woredaId")
    int countByWoredaId(long woredaId);

    @Query("SELECT COUNT(*) FROM parishes WHERE woredaId IN (SELECT id FROM woreda_dioceses WHERE zonalId = :zonalId)")
    int countByZonalId(long zonalId);
}
