package com.spendwise.repository;

import com.spendwise.entity.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.*;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    Optional<Budget> findByIdAndUserId(Long id, Long owner);
    List<Budget> findByUserIdAndBudgetYearAndBudgetMonth(Long owner, int year, int month);
    boolean existsByCategoryId(Long categoryId);
}
