package com.payflow.repository;

import com.payflow.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Derived query to find a user by their unique UPI ID.
     *
     * @param upiId UPI ID of the user.
     * @return Optional containing the User if found, otherwise empty.
     */
    Optional<User> findByUpiId(String upiId);

    /**
     * JPQL query with Pessimistic Locking to fetch a user and lock the row to avoid race conditions.
     *
     * @param upiId UPI ID of the user.
     * @return Optional containing the locked User if found, otherwise empty.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.upiId = :upiId")
    Optional<User> findByUpiIdWithLock(@Param("upiId") String upiId);

    /**
     * Derived query to check if a user exists with the given UPI ID.
     *
     * @param upiId UPI ID to check.
     * @return true if a user exists, false otherwise.
     */
    boolean existsByUpiId(String upiId);

    /**
     * Derived query to check if a user exists with the given phone number.
     *
     * @param phoneNumber Phone number to check.
     * @return true if a user exists, false otherwise.
     */
    boolean existsByPhoneNumber(String phoneNumber);

    /**
     * JPQL query to retrieve all users whose balance is strictly greater than the specified amount.
     *
     * JPQL is database independent, leverages Hibernate caching, and validates schema at compile-time.
     *
     * @param amount The balance threshold.
     * @return List of matching users.
     */
    @Query("""
    SELECT u
    FROM User u
    WHERE u.balance > :amount
    """)
    List<User> findUsersWithBalanceGreaterThan(@Param("amount") Double amount);

    /**
     * Example of a native SQL query.
     *
     * Why Native Queries are LESS preferred than JPQL or Derived Methods:
     * 1. Lack of Database Portability: It relies on the database's specific SQL dialect. Switching database vendors (e.g. from H2 to PostgreSQL) can break native queries.
     * 2. Bypasses JPA Lifecycle and Cache: Native updates bypass Hibernate's persistence context (first-level cache), which can result in dirty reads or out-of-sync entities.
     * 3. No Compile-time Check: Unlike JPQL, errors in native query syntax or table/column naming are only caught at runtime.
     * 4. Pagination / Dynamic Sorting Limitations: Spring Data JPA cannot easily append database-agnostic pagination features to native queries.
     *
     * @return List of active users retrieved via native SQL query.
     */
    @Query(value = "SELECT * FROM users WHERE active = true", nativeQuery = true)
    List<User> findAllActiveUsersNative();
}
