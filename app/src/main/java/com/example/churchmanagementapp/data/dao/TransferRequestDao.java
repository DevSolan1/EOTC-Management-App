package com.example.churchmanagementapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.churchmanagementapp.data.model.TransferRequest;

import java.util.List;

@Dao
public interface TransferRequestDao {
    @Insert
    long insert(TransferRequest request);

    @Update
    void update(TransferRequest request);

    @Query("SELECT * FROM transfer_requests ORDER BY createdAt DESC")
    List<TransferRequest> getAll();

    /** Pending requests where the member currently belongs to this parish. */
    @Query("SELECT * FROM transfer_requests WHERE fromParishId = :parishId AND status = 'PENDING'")
    List<TransferRequest> getPendingForParish(long parishId);

    /**
     * Pending requests where both parishes are in the same woreda.
     * Used by a Woreda Admin to see approvals in their scope.
     */
    @Query("SELECT * FROM transfer_requests WHERE status = 'PENDING' " +
           "AND fromParishId IN (SELECT id FROM parishes WHERE woredaId = :woredaId) " +
           "AND toParishId IN (SELECT id FROM parishes WHERE woredaId = :woredaId)")
    List<TransferRequest> getPendingWithinWoreda(long woredaId);

    /**
     * Pending requests where both parishes are in the same zone
     * but different woredas. Used by Zonal Admin.
     */
    @Query("SELECT * FROM transfer_requests WHERE status = 'PENDING' " +
           "AND fromParishId IN (SELECT id FROM parishes WHERE woredaId IN " +
           "  (SELECT id FROM woreda_dioceses WHERE zonalId = :zonalId)) " +
           "AND toParishId IN (SELECT id FROM parishes WHERE woredaId IN " +
           "  (SELECT id FROM woreda_dioceses WHERE zonalId = :zonalId))")
    List<TransferRequest> getPendingWithinZone(long zonalId);

    /** All pending requests — Holy Synod cross-zone approvals. */
    @Query("SELECT * FROM transfer_requests WHERE status = 'PENDING'")
    List<TransferRequest> getAllPending();

    @Query("SELECT * FROM transfer_requests WHERE id = :id LIMIT 1")
    TransferRequest getById(long id);

    @Query("SELECT * FROM transfer_requests WHERE memberId = :memberId ORDER BY createdAt DESC")
    List<TransferRequest> getForMember(long memberId);
}
