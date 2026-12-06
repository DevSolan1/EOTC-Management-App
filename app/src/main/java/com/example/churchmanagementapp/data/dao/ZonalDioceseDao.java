package com.example.churchmanagementapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.churchmanagementapp.data.model.ZonalDiocese;

import java.util.List;

@Dao
public interface ZonalDioceseDao {
    @Insert
    long insert(ZonalDiocese zonalDiocese);

    @Update
    void update(ZonalDiocese zonalDiocese);

    @Query("SELECT * FROM zonal_dioceses ORDER BY name ASC")
    List<ZonalDiocese> getAll();

    @Query("SELECT * FROM zonal_dioceses WHERE id = :id LIMIT 1")
    ZonalDiocese getById(long id);

    @Query("SELECT COUNT(*) FROM zonal_dioceses")
    int count();
}
