package com.example.churchmanagementapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.churchmanagementapp.data.model.User;

import java.util.List;

@Dao
public interface UserDao {
    @Insert
    long insert(User user);

    @Query("SELECT * FROM users WHERE username = :username AND password = :password LIMIT 1")
    User login(String username, String password);

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    User getById(long id);

    @Query("SELECT COUNT(*) FROM users")
    int count();

    /** Used by Holy Synod to create Zonal Admin accounts. */
    @Query("SELECT * FROM users WHERE role = 'ZONAL_ADMIN' ORDER BY fullName ASC")
    List<User> getZonalAdmins();

    /** Used by Zonal Admin to create Woreda Admin accounts within their zone. */
    @Query("SELECT * FROM users WHERE role = 'WOREDA_ADMIN' AND zonalId = :zonalId ORDER BY fullName ASC")
    List<User> getWoredaAdminsForZone(long zonalId);

    /** Used by Woreda Admin to create Parish Admin accounts within their woreda. */
    @Query("SELECT * FROM users WHERE role = 'PARISH_ADMIN' AND woredaId = :woredaId ORDER BY fullName ASC")
    List<User> getParishAdminsForWoreda(long woredaId);

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    User getByUsername(String username);
}
