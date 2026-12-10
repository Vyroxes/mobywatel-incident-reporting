package pl.mobywatel.incidentreporting.registry.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface RegistryCacheJpaRepository extends JpaRepository<RegistryCacheEntity, String> {
}