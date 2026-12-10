package pl.mobywatel.incidentreporting.routing.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface DecisionJpaRepository extends JpaRepository<DecisionEntity, String> {
}