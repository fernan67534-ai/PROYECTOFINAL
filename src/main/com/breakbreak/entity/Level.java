package main.com.breakbreak.entity;

import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "levels")
public class Level implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "block_schema", nullable = false, length = 2000)
    private String blockSchema;

    @Column(name = "background_image", nullable = false)
    private String backgroundImage;

    @Column(name = "background_audio", nullable = false)
    private String backgroundAudio;

    public Level() {}

    public Level(String blockSchema, String backgroundImage, String backgroundAudio) {
        this.blockSchema = blockSchema;
        this.backgroundImage = backgroundImage;
        this.backgroundAudio = backgroundAudio;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getBlockSchema() { return blockSchema; }
    public void setBlockSchema(String blockSchema) { this.blockSchema = blockSchema; }

    public String getBackgroundImage() { return backgroundImage; }
    public void setBackgroundImage(String backgroundImage) { this.backgroundImage = backgroundImage; }

    public String getBackgroundAudio() { return backgroundAudio; }
    public void setBackgroundAudio(String backgroundAudio) { this.backgroundAudio = backgroundAudio; }
}
