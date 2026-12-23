package com.spendwise.repository;

import com.spendwise.entity.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.*;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByEmail(String email);
}
