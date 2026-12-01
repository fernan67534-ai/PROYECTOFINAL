package main.com.breakbreak.app;

import jakarta.persistence.EntityManagerFactory;
import main.com.breakbreak.components.admin.LevelAdminPanel;
import main.com.breakbreak.components.gameplay.*;
import main.com.breakbreak.components.hud.*;
import main.com.breakbreak.config.HibernateUtil;
import main.com.breakbreak.core.GameLoop;
import main.com.breakbreak.dao.LevelDAO;
import main.com.breakbreak.dao.ScoreDAO;
import main.com.breakbreak.entity.Level;
import main.com.breakbreak.entity.Score;
import main.com.breakbreak.enums.CollisionType;
import main.com.breakbreak.enums.State;
import main.com.breakbreak.service.LevelService;
import main.com.breakbreak.service.ScoreService;
import main.com.breakbreak.util.GameEventListener;
import main.com.breakbreak.util.MusicPlayer;
import main.com.breakbreak.util.SoundPlayer;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BrickBreakApp extends JFrame implements GameEventListener {

    private BackgroundComponent background;

    private final JLayeredPane gamePanel;
    private final JPanel sidebarPanel;

    private RecordPanel recordPanel;
    private ScorePanel scorePanel;
    private LivePanel livePanel;
    private LevelPanel levelPanel;

    private final JButton playButton;
    private final JButton resetButton;
    private final JButton adminButton;
    private final JButton exitButton;

    private PaddleComponent paddle;
    private BallComponent ball;
    private BorderComponent border;
    private BlockComponent[][] blocks;
    private final List<BlockComponent> blockList = new ArrayList<>();
    private GameLoop gameLoop;
    private GameOverPanel gameOverPanel;
    private WinPanel winPanel;
    private NameEntryPanel nameEntryPanel;
    private BonoSidebarPanel bonoSidebarPanel;

    private final LevelService levelService;
    private final ScoreService scoreService;

    private List<Level> levels = new ArrayList<>();
    private int currentLevelIndex = 0;
    private int levelsCompleted = 0;
    private int currentRecord = 0;

    private boolean pendingWin = false;
    private boolean scoreSaved = false;

    public BrickBreakApp() {
        SoundPlayer.getInstance().preload();
        MusicPlayer.getInstance().preload();

        EntityManagerFactory factory = HibernateUtil.getEntityManagerFactory();
        this.levelService = new LevelService(new LevelDAO(factory));
        this.scoreService = new ScoreService(new ScoreDAO(factory));

        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        GraphicsConfiguration gc = getGraphicsConfiguration();
        Insets screenInsets = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        int usableHeight = screenSize.height - screenInsets.top - screenInsets.bottom;

        int baseW = 860;
        int baseH = Math.min(780, usableHeight - 10);
        int arenaH = baseH - 40;

        setTitle("BREAKBREAK - PARADIS EDITION");
        setSize(baseW, baseH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        getContentPane().setLayout(null);
        getContentPane().setBackground(new Color(10, 10, 10));

        gamePanel = new JLayeredPane();
        gamePanel.setBounds(0, 0, 480, arenaH);
        gamePanel.setLayout(null);
        getContentPane().add(gamePanel);

        sidebarPanel = new JPanel();
        sidebarPanel.setBounds(480, 0, 380, arenaH);
        sidebarPanel.setBackground(new Color(20, 21, 23));
        sidebarPanel.setLayout(null);
        sidebarPanel.setBorder(BorderFactory.createLineBorder(Color.BLACK, 5));
        getContentPane().add(sidebarPanel);

        border = new BorderComponent(new Rectangle(0, 0, 480, arenaH));
        Rectangle area = border.getInnerBounds();

        int paddleY = arenaH - 140;
        int ballY = paddleY - 110;

        ball = new BallComponent(227, ballY, 26, 26);
        paddle = new PaddleComponent(195, paddleY, 90, 20);

        background = new BackgroundComponent(480, arenaH);
        gamePanel.add(background, Integer.valueOf(-10));

        this.blocks = new BlockComponent[LevelService.ROWS][LevelService.COLUMNS];

        gamePanel.add(ball, Integer.valueOf(0));
        gamePanel.add(paddle, Integer.valueOf(0));
        gamePanel.add(border, Integer.valueOf(5));

        this.setFocusable(true);
        this.requestFocusInWindow();
        gamePanel.setFocusable(true);
        gamePanel.requestFocusInWindow();

        gamePanel.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                if (gameLoop != null && (gameLoop.getState() == State.RUNNING || gameLoop.getState() == State.READY)) {
                    int newX = e.getX() - (paddle.getWidth() / 2);
                    if (newX < area.x) newX = area.x;
                    if (newX + paddle.getWidth() > area.x + area.width) newX = area.x + area.width - paddle.getWidth();
                    paddle.setLocation(newX, paddle.getY());
                }
            }
        });

        gamePanel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                if (gameLoop != null && playButton.isEnabled()) {
                    gameLoop.lanzarPelotaMagnetica();
                }
            }
        });
        gameOverPanel = new GameOverPanel(0, 0, 480, arenaH);
        gamePanel.add(gameOverPanel, Integer.valueOf(10));

        nameEntryPanel = new NameEntryPanel();
        nameEntryPanel.setLocation(50, (arenaH - NameEntryPanel.PANEL_HEIGHT) / 2);
        gamePanel.add(nameEntryPanel, Integer.valueOf(20));
        nameEntryPanel.getConfirmButton().addActionListener(e -> finishGameAndSaveScore(pendingWin));

        recordPanel = new RecordPanel();
        scorePanel = new ScorePanel();
        livePanel = new LivePanel();
        levelPanel = new LevelPanel();
        bonoSidebarPanel = new BonoSidebarPanel();

        playButton = new MaterialButton("JUGAR");
        playButton.setFont(new Font("Monospaced", Font.BOLD, 12));
        playButton.setFocusable(false);

        resetButton = new MaterialButton("REINICIAR");
        resetButton.setFont(new Font("Monospaced", Font.BOLD, 12));
        resetButton.setFocusable(false);
        resetButton.setEnabled(false);

        adminButton = new MaterialButton("ADMIN");
        adminButton.setFont(new Font("Monospaced", Font.BOLD, 12));
        adminButton.setFocusable(false);

        exitButton = new MaterialButton("SALIR");
        exitButton.setFont(new Font("Monospaced", Font.BOLD, 12));
        exitButton.setFocusable(false);

        double scaleY = arenaH / 740.0;
        recordPanel.setBounds(46, (int)(8 * scaleY), 288, (int)(70 * scaleY));
        scorePanel.setBounds(46, (int)(85 * scaleY), 288, (int)(136 * scaleY));
        livePanel.setBounds(66, (int)(228 * scaleY), 248, (int)(136 * scaleY));
        levelPanel.setBounds(70, (int)(372 * scaleY), 240, (int)(136 * scaleY));
        bonoSidebarPanel.setBounds(30, (int)(518 * scaleY), 320, (int)(65 * scaleY));

        sidebarPanel.add(recordPanel);
        sidebarPanel.add(scorePanel);
        sidebarPanel.add(livePanel);
        sidebarPanel.add(levelPanel);
        sidebarPanel.add(bonoSidebarPanel);

        int btnY1 = (int)(592 * scaleY);
        int btnY2 = (int)(640 * scaleY);
        playButton.setBounds(35, btnY1, 150, 38);
        resetButton.setBounds(195, btnY1, 150, 38);
        adminButton.setBounds(35, btnY2, 150, 38);
        exitButton.setBounds(195, btnY2, 150, 38);

        sidebarPanel.add(playButton);
        sidebarPanel.add(resetButton);
        sidebarPanel.add(adminButton);
        sidebarPanel.add(exitButton);

        gameLoop = new GameLoop(gamePanel, ball, paddle, border, blocks, new ArrayList<>());
        gameLoop.addListener(this);
        gameLoop.setBonoSidebarPanel(bonoSidebarPanel);

        playButton.addActionListener(e -> {
            if (gameLoop != null && !levels.isEmpty()) {
                if (gameLoop.getState() == State.RUNNING) {
                    gameLoop.pause();
                    MusicPlayer.getInstance().stop();
                    playButton.setText("REANUDAR");
                } else {
                    gameLoop.start();
                    if (currentLevelIndex < levels.size()) {
                        MusicPlayer.getInstance().playLevelMusic(levels.get(currentLevelIndex).getBackgroundAudio());
                    }
                    playButton.setText("PAUSA");
                    resetButton.setEnabled(true);
                }
            }
            gamePanel.requestFocusInWindow();
        });

        resetButton.addActionListener(e -> {
            if (gameLoop != null) {
                gameLoop.resetGame();
            }
            gamePanel.requestFocusInWindow();
        });

        adminButton.addActionListener(e -> {
            if (gameLoop != null && gameLoop.getState() == State.RUNNING) {
                gameLoop.pause();
                MusicPlayer.getInstance().stop();
                playButton.setText("REANUDAR");
            }
            LevelAdminPanel adminWindow = new LevelAdminPanel();
            adminWindow.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent ev) {
                    reloadLevelsFromDatabase();
                }
            });
            adminWindow.setVisible(true);
        });

        exitButton.addActionListener(e -> {
            MusicPlayer.getInstance().stop();
            HibernateUtil.shutdown();
            System.exit(0);
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                gamePanel.requestFocusInWindow();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                MusicPlayer.getInstance().stop();
                HibernateUtil.shutdown();
            }
        });

        this.currentRecord = 0;
        recordPanel.setRecord(0);

        reloadLevelsFromDatabase();
    }

    @Override
    public void onScoreChanged(int currentScore) {
        scorePanel.setScore(currentScore);

        if (currentScore > currentRecord) {
            currentRecord = currentScore;
            recordPanel.setRecord(currentRecord);
            recordPanel.repaint();
        }
    }
    private void reloadLevelsFromDatabase() {
        try {
            this.levels = levelService.getAllLevels();
        } catch (Exception e) {
            this.levels = new ArrayList<>();
            JOptionPane.showMessageDialog(this, "Error al consultar niveles en SQLite:\n" + e.getMessage(), "Error de Base de Datos", JOptionPane.ERROR_MESSAGE);
        }

        if (this.levels == null || this.levels.isEmpty()) {
            playButton.setEnabled(false);
            playButton.setText("SIN NIVELES");
            resetButton.setEnabled(false);
            JOptionPane.showMessageDialog(
                    this,
                    "No hay niveles registrados en la base de datos.\nUsa el botón ADMIN para crear al menos un nivel antes de jugar.",
                    "Base de Datos Vacía",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        this.currentLevelIndex = 0;
        this.levelsCompleted = 0;
        this.scoreSaved = false;
        this.pendingWin = false;

        loadLevel(this.levels.get(0));
        playButton.setEnabled(true);
        playButton.setText("JUGAR");
    }

    public void loadLevel(Level level) {
        if (level == null) return;

        if (gameLoop != null && gameLoop.getState() == State.RUNNING) {
            gameLoop.pause();
        }

        removeBlocks();

        String[][] matrix;
        try {
            matrix = levelService.toBlockMatrix(level.getBlockSchema());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                    this,
                    "El nivel ID " + level.getId() + " tiene un esquema inválido:\n" + e.getMessage(),
                    "Error de Esquema de Nivel",
                    JOptionPane.ERROR_MESSAGE
            );
            playButton.setEnabled(false);
            return;
        }

        Rectangle area = border.getInnerBounds();
        int cols = LevelService.COLUMNS; // 15
        int rows = LevelService.ROWS;    // 10
        int blockW = (area.width - 6) / cols;
        int blockH = 20;
        int gridStartX = area.x + 3;
        int gridStartY = area.y + 15;

        this.blocks = new BlockComponent[rows][cols];
        this.blockList.clear();

        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                String blockType = matrix[c][r];
                if (blockType != null) {
                    int bx = gridStartX + (c * blockW);
                    int by = gridStartY + (r * blockH);
                    BlockComponent block = new BlockComponent(bx, by, blockW, blockH, blockType);
                    this.blocks[r][c] = block;
                    this.blockList.add(block);
                    gamePanel.add(block, Integer.valueOf(0));
                }
            }
        }

        if (gameLoop != null) {
            gameLoop.setBlocks(this.blocks);
            gameLoop.nextRound();
        }

        levelPanel.setLevel(currentLevelIndex + 1);
        if (background != null) {
            background.setBackgroundImage(level.getBackgroundImage());
        }
        MusicPlayer.getInstance().playLevelMusic(level.getBackgroundAudio());

        gamePanel.revalidate();
        gamePanel.repaint();
    }

    private void removeBlocks() {
        for (BlockComponent b : blockList) {
            if (b != null) {
                gamePanel.remove(b);
            }
        }
        blockList.clear();
        if (this.blocks != null) {
            for (int r = 0; r < this.blocks.length; r++) {
                if (this.blocks[r] != null) {
                    for (int c = 0; c < this.blocks[r].length; c++) {
                        this.blocks[r][c] = null;
                    }
                }
            }
        }
    }

    @Override
    public void onLifeLost(int currentLives) {
        livePanel.setLives(currentLives);
        playButton.setText("REANUDAR");
        gamePanel.requestFocusInWindow();
    }

    @Override
    public void onLevelStarted(int levelNumber) {
        levelPanel.setLevel(levelNumber);
    }

    @Override
    public void onCollisionOccurred(CollisionType type) {}

    @Override
    public void onVictory(int finalScore) {
        levelsCompleted++;

        if (levelsCompleted < levels.size()) {
            currentLevelIndex++;
            Level nextLevel = levels.get(currentLevelIndex);
            loadLevel(nextLevel);
            playButton.setEnabled(true);
            playButton.setText("JUGAR");
            gamePanel.requestFocusInWindow();
            return;
        }

        this.pendingWin = true;
        showNameEntry(finalScore, true);
    }

    @Override
    public void onGameOver(int finalScore) {
        this.pendingWin = false;
        showNameEntry(finalScore, false);
    }

    private void showNameEntry(int score, boolean won) {
        playButton.setEnabled(false);
        playButton.setText(won ? "¡VICTORIA!" : "DERROTA");
        resetButton.setEnabled(false);

        nameEntryPanel.showWithScore(score);
        gamePanel.setComponentZOrder(nameEntryPanel, 0);
        gamePanel.revalidate();
        gamePanel.repaint();
    }

    private void finishGameAndSaveScore(boolean won) {
        if (scoreSaved) {
            return;
        }

        String nombre = nameEntryPanel.getPlayerName();
        if (nombre.isEmpty()) {
            nombre = "Jugador";
        }
        int puntajeFinal = (gameLoop != null) ? gameLoop.getScore() : nameEntryPanel.getFinalScore();
        String fechaActual = LocalDate.now().toString();

        Score nuevoRegistro = new Score(nombre, puntajeFinal, fechaActual);

        try {
            scoreService.saveScore(nuevoRegistro);
            scoreSaved = true;
        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Error al guardar la puntuación en SQLite:\n" + e.getMessage() + "\nInténtalo de nuevo.",
                    "Error de Persistencia",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        nameEntryPanel.setVisible(false);

        if (won) {
            MusicPlayer.getInstance().playWinMusic();
            if (winPanel != null) {
                gamePanel.remove(winPanel);
            }
            winPanel = new WinPanel(puntajeFinal);
            winPanel.setBounds(0, 0, gamePanel.getWidth(), gamePanel.getHeight());
            gamePanel.add(winPanel, Integer.valueOf(15));
            gamePanel.setComponentZOrder(winPanel, 0);
        } else {
            MusicPlayer.getInstance().playGameOverMusic();
            gamePanel.setComponentZOrder(gameOverPanel, 0);
            gameOverPanel.setVisible(true);
        }

        resetButton.setEnabled(true);
        resetButton.setText("REINICIAR");
        gamePanel.revalidate();
        gamePanel.repaint();
    }

    @Override
    public void onReset() {
        MusicPlayer.getInstance().stop();

        scorePanel.setScore(0);
        livePanel.setLives(3);

        this.scoreSaved = false;
        this.pendingWin = false;
        this.currentLevelIndex = 0;
        this.levelsCompleted = 0;

        gameOverPanel.setVisible(false);
        if (nameEntryPanel != null) {
            nameEntryPanel.setVisible(false);
        }

        if (winPanel != null) {
            gamePanel.remove(winPanel);
            winPanel = null;
        }

        for (Component c : gamePanel.getComponents()) {
            if (c instanceof WinPanel) {
                gamePanel.remove(c);
            }
        }

        if (levels != null && !levels.isEmpty()) {
            loadLevel(levels.get(0));
            playButton.setText("JUGAR");
            playButton.setEnabled(true);
        } else {
            playButton.setText("SIN NIVELES");
            playButton.setEnabled(false);
        }

        resetButton.setText("REINICIAR");
        resetButton.setEnabled(false);

        if (bonoSidebarPanel != null) {
            bonoSidebarPanel.reset();
        }

        ball.setVisible(true);
        paddle.setVisible(true);
        gamePanel.revalidate();
        gamePanel.repaint();
        gamePanel.requestFocusInWindow();
    }
}
