package com.sauravcrm.repository;

import com.sauravcrm.model.Subscriber;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SubscriberRepository extends JpaRepository<Subscriber, String> {
    List<Subscriber> findByNameContainingIgnoreCaseOrMsisdnContainingOrIdContainingIgnoreCase(
        String name, String msisdn, String id);
    List<Subscriber> findByType(String type);
    List<Subscriber> findByStatus(String status);
}
