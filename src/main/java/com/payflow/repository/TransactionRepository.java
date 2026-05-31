package com.payflow.repository;

import com.payflow.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /**
     * Derived query to find transactions by sender's UPI ID.
     *
     * @param senderUpiId UPI ID of the sender.
     * @return List of transactions.
     */
    List<Transaction> findBySenderUpiId(String senderUpiId);

    /**
     * Derived query to find transactions by receiver's UPI ID.
     *
     * @param receiverUpiId UPI ID of the receiver.
     * @return List of transactions.
     */
    List<Transaction> findByReceiverUpiId(String receiverUpiId);

    /**
     * Retrieve all transactions where the user is either the sender or the receiver,
     * ordered by transaction time descending.
     *
     * @param senderUpiId   UPI ID of the user as sender.
     * @param receiverUpiId UPI ID of the user as receiver.
     * @return Ordered list of transactions.
     */
    List<Transaction> findBySenderUpiIdOrReceiverUpiIdOrderByTransactionTimeDesc(String senderUpiId, String receiverUpiId);

    /**
     * JPQL query to sum the total money sent by a user.
     *
     * @param upiId UPI ID of the sender.
     * @return Sum of sent funds.
     */
    @Query("SELECT COALESCE(SUM(t.amount), 0.0) FROM Transaction t WHERE t.senderUpiId = :upiId AND t.status = com.payflow.enums.TransactionStatus.SUCCESS")
    Double sumAmountBySenderUpiIdAndStatusSuccess(@Param("upiId") String upiId);

    /**
     * JPQL query to sum the total money received by a user.
     *
     * @param upiId UPI ID of the receiver.
     * @return Sum of received funds.
     */
    @Query("SELECT COALESCE(SUM(t.amount), 0.0) FROM Transaction t WHERE t.receiverUpiId = :upiId AND t.status = com.payflow.enums.TransactionStatus.SUCCESS")
    Double sumAmountByReceiverUpiIdAndStatusSuccess(@Param("upiId") String upiId);

    /**
     * JPQL query to count the total transactions associated with a user (sent or received).
     *
     * @param upiId UPI ID of the user.
     * @return Total count.
     */
    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.senderUpiId = :upiId OR t.receiverUpiId = :upiId")
    Long countAllTransactionsByUpiId(@Param("upiId") String upiId);

    /**
     * JPQL query to calculate transaction volume starting from a specific timestamp.
     *
     * @param start The start boundary timestamp.
     * @return Sum of success transactions in range.
     */
    @Query("SELECT COALESCE(SUM(t.amount), 0.0) FROM Transaction t WHERE t.status = com.payflow.enums.TransactionStatus.SUCCESS AND t.transactionTime >= :start")
    Double sumTransactionVolumeSince(@Param("start") LocalDateTime start);
}
