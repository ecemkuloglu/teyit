package com.teyit.handoff;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface HandoffRepository extends JpaRepository<Handoff, Long> {

    List<Handoff> findAllByOrderByIdAsc();
}
