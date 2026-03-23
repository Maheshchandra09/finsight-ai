package com.finsight.repository;

import com.finsight.model.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByUserIdOrderByTransactionDateDesc(Long userId);

    @Query("""
        SELECT e FROM Expense e
        WHERE e.user.id = :userId
          AND e.transactionDate BETWEEN :from AND :to
        ORDER BY e.transactionDate DESC
        """)
    List<Expense> findByUserAndDateRange(
            @Param("userId") Long userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    @Query("""
        SELECT e FROM Expense e
        WHERE e.user.id = :userId
          AND FUNCTION('MONTH', e.transactionDate) = :month
          AND FUNCTION('YEAR', e.transactionDate) = :year
        ORDER BY e.amount DESC
        """)
    List<Expense> findByUserAndMonth(
            @Param("userId") Long userId,
            @Param("month") int month,
            @Param("year") int year
    );

    @Query("""
        SELECT e.category.name, SUM(e.amount)
        FROM Expense e
        WHERE e.user.id = :userId
          AND FUNCTION('MONTH', e.transactionDate) = :month
          AND FUNCTION('YEAR', e.transactionDate) = :year
        GROUP BY e.category.name
        """)
    List<Object[]> sumByCategory(
            @Param("userId") Long userId,
            @Param("month") int month,
            @Param("year") int year
    );

    @Query("""
        SELECT COALESCE(SUM(e.amount), 0)
        FROM Expense e
        WHERE e.user.id = :userId
          AND FUNCTION('MONTH', e.transactionDate) = :month
          AND FUNCTION('YEAR', e.transactionDate) = :year
        """)
    BigDecimal totalSpendForMonth(
            @Param("userId") Long userId,
            @Param("month") int month,
            @Param("year") int year
    );

    /** Last N months of expenses for predictions */
    @Query("""
        SELECT e FROM Expense e
        WHERE e.user.id = :userId
          AND e.transactionDate >= :since
        ORDER BY e.transactionDate DESC
        """)
    List<Expense> findRecentExpenses(
            @Param("userId") Long userId,
            @Param("since") LocalDate since
    );
}
