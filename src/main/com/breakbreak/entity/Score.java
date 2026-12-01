package main.com.breakbreak.entity;

import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "scores")
public class Score implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "player_name", nullable = false, length = 100)
    private String playerName;

    @Column(name = "score", nullable = false)
    private int score;

    @Column(name = "fecha", nullable = false)
    private String fecha;

    public Score() {}

    public Score(String playerName, int score, String fecha) {
        this.playerName = playerName;
        this.score = score;
        this.fecha = fecha;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getPlayerName() { return playerName; }
    public void setPlayerName(String playerName) { this.playerName = playerName; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
}
