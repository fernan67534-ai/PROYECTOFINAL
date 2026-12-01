package main.com.breakbreak.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import main.com.breakbreak.entity.Level;
import java.util.List;

public class LevelDAO extends AbstractDAO<Level> {

    public LevelDAO(EntityManagerFactory factory) {
        super(factory);
    }

    public void insert(Level level) {
        executeTransaction(em -> em.persist(level));
    }

    public List<Level> getAllLevels() {
        try (EntityManager em = factory.createEntityManager()) {
            return em.createQuery("SELECT l FROM Level l ORDER BY l.id ASC", Level.class).getResultList();
        }
    }

    public Level getById(long id) {
        try (EntityManager em = factory.createEntityManager()) {
            return em.find(Level.class, id);
        }
    }

    public void update(Level level) {
        executeTransaction(em -> em.merge(level));
    }

    public void delete(Long id) {
        executeTransaction(em -> {
            Level managedLevel = em.find(Level.class, id);
            if (managedLevel != null) {
                em.remove(managedLevel);
            }
        });
    }

    public void renumberLevels() {
        List<Level> all = getAllLevels();
        executeTransaction(em -> {
            em.createQuery("DELETE FROM Level").executeUpdate();
            for (Level old : all) {
                em.persist(new Level(old.getBlockSchema(), old.getBackgroundImage(), old.getBackgroundAudio()));
            }
        });
    }
}
