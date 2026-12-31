package org.acme.employeescheduling.persistence;

import jakarta.enterprise.context.ApplicationScoped;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import org.acme.employeescheduling.domain.Break;

@ApplicationScoped
public class BreakRepository implements PanacheRepository<Break> {

}
