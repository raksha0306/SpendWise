package com.spendwise.repository;

import com.spendwise.entity.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.*;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByIdAndUserId(Long id, Long owner);
    List<Category> findByUserIdOrderByTypeAscNameAsc(Long userId);
    boolean existsByUserIdAndTypeAndNameIgnoreCaseAndIdNot(Long userId, Kind type, String name, Long id);
}
