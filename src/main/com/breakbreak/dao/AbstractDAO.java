package main.com.breakbreak.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import java.util.function.Consumer;

public abstract class AbstractDAO<T> {
    protected final EntityManagerFactory factory;

    protected AbstractDAO(EntityManagerFactory factory) {
        this.factory = factory;
    }

    protected void executeTransaction(Consumer<EntityManager> operation) {
        try (EntityManager em = factory.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                operation.accept(em);
                tx.commit();
            } catch (Exception e) {
                if (tx != null && tx.isActive()) {
                    tx.rollback();
                }
                throw new RuntimeException("Error en la operación de persistencia: " + e.getMessage(), e);
            }
        }
    }
}
