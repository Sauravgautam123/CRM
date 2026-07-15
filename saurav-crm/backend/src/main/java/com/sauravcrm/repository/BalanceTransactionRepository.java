package com.sauravcrm.repository;

import com.sauravcrm.model.BalanceTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BalanceTransactionRepository extends JpaRepository<BalanceTransaction, Long> {
    List<BalanceTransaction> findByOwnerTypeAndOwnerIdOrderByIdDesc(String ownerType, String ownerId);
}
