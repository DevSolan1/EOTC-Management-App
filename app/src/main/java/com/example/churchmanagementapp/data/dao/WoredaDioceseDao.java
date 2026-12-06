package com.example.churchmanagementapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.churchmanagementapp.data.model.WoredaDiocese;

import java.util.List;

@Dao
public interface WoredaDioceseDao {
    @Insert
    long insert(WoredaDiocese woredaDiocese);

    @Update
    void update(WoredaDiocese woredaDiocese);

    @Query("SELECT * FROM woreda_dioceses ORDER BY name ASC")
    List<WoredaDiocese> getAll();

    @Query("SELECT * FROM woreda_dioceses WHERE zonalId = :zonalId ORDER BY name ASC")
    List<WoredaDiocese> getByZonalId(long zonalId);

    @Query("SELECT * FROM woreda_dioceses WHERE id = :id LIMIT 1")
    WoredaDiocese getById(long id);

    @Query("SELECT COUNT(*) FROM woreda_dioceses")
    int count();

    @Query("SELECT COUNT(*) FROM woreda_dioceses WHERE zonalId = :zonalId")
    int countByZonalId(long zonalId);
}
