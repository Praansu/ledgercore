package com.praansu.ledgercore.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostingRepository extends JpaRepository<PostingEntity, UUID> {
}
