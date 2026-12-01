package main.com.breakbreak.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Query;
import main.com.breakbreak.entity.Score;
import java.util.List;

public class ScoreDAO extends AbstractDAO<Score> {

    public ScoreDAO(EntityManagerFactory factory) {
        super(factory);
    }

    public void insert(Score score) {
        executeTransaction(em -> em.persist(score));
    }

    public List<Score> getAllScores() {
        try (EntityManager em = factory.createEntityManager()) {
            Query query = em.createQuery("SELECT s FROM Score s ORDER BY s.score DESC", Score.class);
            return query.getResultList();
        }
    }

    public List<Score> getTop5Scores() {
        try (EntityManager em = factory.createEntityManager()) {
            Query query = em.createQuery("SELECT s FROM Score s ORDER BY s.score DESC", Score.class);
            query.setMaxResults(5);
            return query.getResultList();
        }
    }

    public void truncateScores() {
        executeTransaction(em -> {
            Query query = em.createQuery("DELETE FROM Score s");
            query.executeUpdate();
        });
    }
}
