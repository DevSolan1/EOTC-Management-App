package com.example.churchmanagementapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.churchmanagementapp.data.model.Member;

import java.util.List;

@Dao
public interface MemberDao {
    @Insert
    long insert(Member member);

    @Update
    void update(Member member);

    @Query("SELECT * FROM members ORDER BY fullName ASC")
    List<Member> getAll();

    @Query("SELECT * FROM members WHERE parishId = :parishId ORDER BY fullName ASC")
    List<Member> getByParishId(long parishId);

    @Query("SELECT * FROM members WHERE id = :id LIMIT 1")
    Member getById(long id);

    @Query("SELECT * FROM members WHERE fullName LIKE '%' || :query || '%' OR baptismName LIKE '%' || :query || '%' OR phoneNumber LIKE '%' || :query || '%' ORDER BY fullName ASC")
    List<Member> search(String query);

    @Query("SELECT * FROM members WHERE parishId = :parishId AND (fullName LIKE '%' || :query || '%' OR baptismName LIKE '%' || :query || '%' OR phoneNumber LIKE '%' || :query || '%') ORDER BY fullName ASC")
    List<Member> searchInParish(long parishId, String query);

    @Query("SELECT COUNT(*) FROM members")
    int count();

    @Query("SELECT COUNT(*) FROM members WHERE parishId = :parishId")
    int countByParishId(long parishId);

    @Query("SELECT COUNT(*) FROM members WHERE parishId IN (SELECT id FROM parishes WHERE woredaId = :woredaId)")
    int countByWoredaId(long woredaId);

    @Query("SELECT COUNT(*) FROM members WHERE parishId IN (SELECT id FROM parishes WHERE woredaId IN (SELECT id FROM woreda_dioceses WHERE zonalId = :zonalId))")
    int countByZonalId(long zonalId);
}
