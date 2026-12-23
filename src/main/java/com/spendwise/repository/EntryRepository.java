package com.spendwise.repository;

import com.spendwise.entity.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.*;

public interface EntryRepository extends JpaRepository<Entry, Long>, JpaSpecificationExecutor<Entry> {
    Optional<Entry> findByIdAndUserId(Long id, Long owner);
    List<Entry> findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescIdDesc(Long owner, LocalDate start, LocalDate end);
    boolean existsByCategoryId(Long categoryId);

    @Query("select coalesce(sum(e.amount),0) from Entry e where e.user.id = :owner and e.type = :type")
    java.math.BigDecimal total(Long owner, Kind type);
}
