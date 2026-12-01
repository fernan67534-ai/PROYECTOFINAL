package main.com.breakbreak.service;

import main.com.breakbreak.dao.ScoreDAO;
import main.com.breakbreak.entity.Score;
import java.util.List;

public class ScoreService {
    private final ScoreDAO scoreDAO;

    public ScoreService(ScoreDAO scoreDAO) {
        this.scoreDAO = scoreDAO;
    }

    public void saveScore(Score score) {
        if (score == null) {
            throw new IllegalArgumentException("La puntuación no puede ser nula.");
        }
        if (score.getPlayerName() == null || score.getPlayerName().isBlank()) {
            throw new IllegalArgumentException("El nombre del jugador es obligatorio.");
        }
        if (score.getScore() < 0) {
            throw new IllegalArgumentException("El puntaje no puede ser negativo.");
        }
        if (score.getFecha() == null || score.getFecha().isBlank()) {
            throw new IllegalArgumentException("La fecha de registro es obligatoria.");
        }
        scoreDAO.insert(score);
    }

    public List<Score> getAllScores() {
        return scoreDAO.getAllScores();
    }

    public List<Score> getTop5Scores() {
        return scoreDAO.getTop5Scores();
    }

    public void truncateScores() {
        scoreDAO.truncateScores();
    }
}
