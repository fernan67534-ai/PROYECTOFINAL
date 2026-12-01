package main.com.breakbreak.core;

import main.com.breakbreak.components.gameplay.*;
import main.com.breakbreak.components.hud.BonoSidebarPanel;
import main.com.breakbreak.components.hud.HeartComponent;
import main.com.breakbreak.enums.CollisionType;
import main.com.breakbreak.enums.State;
import main.com.breakbreak.events.CollisionEvent;
import main.com.breakbreak.util.GameEventListener;
import main.com.breakbreak.util.CollisionObserver;
import main.com.breakbreak.util.SoundPlayer;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

public class GameLoop implements ActionListener {

    private static final int FPS = 60;
    private static final int DELAY_MS = 1000 / FPS;
    private static final double BASE_SPEED = 4.5;

    private final List<ReclutaComponent> escuadronAliado = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final List<BolaFuego> bolasFuegoActivas = new java.util.concurrent.CopyOnWriteArrayList<>();

    private final JComponent host;
    private final PaddleComponent paddle;
    private final BallComponent ball;
    private final BorderComponent border;
    private BlockComponent[][] blocks;
    private final List<HeartComponent> hearts;
    private final List<GameEventListener> listeners = new ArrayList<>();
    private final PowerUpManager powerUpManager;
    private final List<CollisionObserver> observers = new ArrayList<>();

    private final Timer timer;
    private State state = State.READY;
    private double ballX, ballY;
    private double vx = 3.0;
    private double vy = -3.0;
    private int lives = 3;
    private int totalBlocks = 0;
    private int destroyedBlocks = 0;
    private int score = 0;

    // --- VARIABLES DE ESTADO LÓGICO PARA LOS 19 PODERES ---
    private int damageMultiplier = 1;
    private int scoreMultiplier = 1;
    private boolean stickyPaddle = false;
    private boolean ballAttached = false;
    private boolean armoredPaddle = false;
    private boolean shootingMode = false;
    private long lastShotTime = 0;

    private BonoSidebarPanel bonoSidebarPanel;

    public JComponent getHost() { return this.host; }

    public GameLoop(JComponent host, BallComponent ball, PaddleComponent paddle,
                    BorderComponent border, BlockComponent[][] blocks, List<HeartComponent> hearts) {
        this.host = host;
        this.ball = ball;
        this.paddle = paddle;
        this.border = border;
        this.hearts = hearts;

        setBlocks(blocks);

        this.timer = new Timer(DELAY_MS, this);
        this.timer.setCoalesce(true);

        this.powerUpManager = new PowerUpManager(host, paddle, border);
        this.powerUpManager.setGameLoop(this);
        this.observers.add(this.powerUpManager);

        syncCoordinates();
        this.timer.start();
    }

    public int getScore() {
        return this.score;
    }

    public void setBlocks(BlockComponent[][] nuevosBloques) {
        this.blocks = nuevosBloques;
        this.destroyedBlocks = 0;
        this.totalBlocks = 0;
        if (nuevosBloques != null) {
            for (int r = 0; r < nuevosBloques.length; r++) {
                if (nuevosBloques[r] != null) {
                    for (int c = 0; c < nuevosBloques[r].length; c++) {
                        if (nuevosBloques[r][c] != null) {
                            this.totalBlocks++;
                        }
                    }
                }
            }
        }
    }

    private void resetPositionsAdaptive() {
        int arenaH = (host != null && host.getHeight() > 0) ? host.getHeight() : 740;
        int paddleY = arenaH - 140;
        int ballY = paddleY - 110;

        if (ball != null) {
            ball.setSize(26, 26);
            ball.setLocation(227, ballY);
        }
        if (paddle != null) {
            paddle.setBounds(195, paddleY, 90, 20);
        }
        syncCoordinates();
    }

    public void nextRound() {
        this.state = State.READY;
        this.ballAttached = true;
        this.vx = 3.0;
        this.vy = -3.0;

        this.damageMultiplier = 1;
        this.scoreMultiplier = 1;
        this.stickyPaddle = false;
        this.armoredPaddle = false;
        this.shootingMode = false;

        for (BolaFuego f : bolasFuegoActivas) { if (f != null && host != null) host.remove(f); }
        bolasFuegoActivas.clear();
        for (ReclutaComponent r : escuadronAliado) { if (r != null && host != null) host.remove(r); }
        escuadronAliado.clear();

        if (powerUpManager != null) powerUpManager.clear();
        if (bonoSidebarPanel != null) bonoSidebarPanel.reset();

        resetPositionsAdaptive();
        if (host != null) host.repaint();
        if (timer != null && !timer.isRunning()) timer.start();
    }

    public void syncCoordinates() {
        if (ball != null) {
            this.ballX = ball.getX();
            this.ballY = ball.getY();
        }
    }

    public void addListener(GameEventListener listener) { if (listener != null) listeners.add(listener); }
    public State getState() { return state; }

    public void start() {
        if (state == State.READY || state == State.PAUSED) {
            state = State.RUNNING;
            if (timer != null && !timer.isRunning()) timer.start();
        }
    }

    public void pause() {
        if (state == State.RUNNING) {
            state = State.PAUSED;
            if (timer != null) timer.stop();
        }
    }

    public void resetGameParaSiguienteNivel(BlockComponent[][] nuevosBloques) {
        setBlocks(nuevosBloques);
        nextRound();
    }

    public void resetGame() {
        if (timer != null) timer.stop();
        state = State.READY;
        lives = 3;
        destroyedBlocks = 0;
        score = 0;
        vx = 3.0;
        vy = -3.0;
        this.damageMultiplier = 1;
        this.scoreMultiplier = 1;
        this.stickyPaddle = false;
        this.ballAttached = false;
        this.armoredPaddle = false;
        this.shootingMode = false;

        for (BolaFuego f : bolasFuegoActivas) { if (f != null && host != null) host.remove(f); }
        bolasFuegoActivas.clear();
        for (ReclutaComponent r : escuadronAliado) { if (r != null && host != null) host.remove(r); }
        escuadronAliado.clear();

        if (powerUpManager != null) powerUpManager.clear();
        for (GameEventListener l : listeners) { if (l != null) l.onReset(); }
        if (bonoSidebarPanel != null) bonoSidebarPanel.reset();
        for (HeartComponent h : hearts) { if (h != null) h.setHeartState(true); }

        if (blocks != null) {
            for (int r = 0; r < blocks.length; r++) {
                for (int c = 0; c < blocks[r].length; c++) {
                    if (blocks[r][c] != null) {
                        blocks[r][c].setVisible(true);
                        blocks[r][c].setDestroyed(false);
                    }
                }
            }
        }

        resetPositionsAdaptive();
        if (host != null) host.repaint();
        if (timer != null) timer.start();
    }
    @Override
    public void actionPerformed(ActionEvent e) { update(); }

    private void update() {
        if (host == null || ball == null || paddle == null || border == null || blocks == null) return;

        if (state == State.READY || state == State.RUNNING) {
            for (Component child : host.getComponents()) {
                if (child instanceof BackgroundComponent) {
                    ((BackgroundComponent) child).actualizarAnimacion();
                    break;
                }
            }
        }

        if (state != State.RUNNING && state != State.READY) {
            host.repaint();
            Toolkit.getDefaultToolkit().sync();
            return;
        }

        int size = ball.getWidth();
        Rectangle area = border.getInnerBounds();
        if (area == null) return;

        if ((state == State.READY) || (stickyPaddle && ballAttached)) {
            ballX = paddle.getX() + (paddle.getWidth() / 2) - (size / 2);
            ballY = paddle.getY() - size;
            ball.setPosition(ballX, ballY);
            this.ballAttached = true;
            if (state == State.READY) {
                host.repaint();
                Toolkit.getDefaultToolkit().sync();
                return;
            }
        } else {
            ballX += vx;
            ballY += vy;
        }

        if (ballX <= area.x) { ballX = area.x; vx = Math.abs(vx); }
        else if (ballX + size >= area.x + area.width) { ballX = area.x + area.width - size; vx = -Math.abs(vx); }
        if (ballY <= area.y) { ballY = area.y; vy = Math.abs(vy); }
        ball.setPosition(ballX, ballY);

        // COLISIÓN CONTRA LA PALETA
        if (vy > 0 && ball.getBounds() != null && paddle.getBounds() != null && ball.getBounds().intersects(paddle.getBounds())) {
            SoundPlayer.getInstance().playBounce();

            if (this.stickyPaddle) {
                this.ballAttached = true;
                this.vy = 0;
                this.vx = 0;
            } else {
                int ballCenterX = ball.getX() + size / 2;
                int paddleCenterX = paddle.getX() + paddle.getWidth() / 2;
                double offset = (ballCenterX - paddleCenterX) / (double)(paddle.getWidth() / 2);
                vx = offset * 4.0;
                vy = -Math.abs(vy);
                double currentMagnitude = Math.sqrt(vx * vx + vy * vy);
                if (currentMagnitude > 0) {
                    vx = (vx / currentMagnitude) * BASE_SPEED;
                    vy = (vy / currentMagnitude) * BASE_SPEED;
                }
                ball.setVx((int)Math.round(vx));
                ball.setVy((int)Math.round(vy));
            }
            ballY = paddle.getY() - size;
            ball.setPosition(ballX, ballY);
        }

        // COLISIÓN CONTRA BLOQUES
        outerLoop:
        for (int r = 0; r < blocks.length; r++) {
            for (int c = 0; c < blocks[r].length; c++) {
                BlockComponent block = blocks[r][c];
                if (block != null && block.isVisible() && !block.isDestroyed() && ball.getBounds() != null && ball.getBounds().intersects(block.getBounds())) {
                    SoundPlayer.getInstance().playBlock();

                    vy = -vy;
                    ball.setVy((int)Math.round(vy));
                    boolean blockBroken = false;
                    for (int d = 0; d < damageMultiplier; d++) {
                        if (block.takeDamage()) { blockBroken = true; break; }
                    }
                    int puntosBloque = 10;
                    if (block.getColor() != null) {
                        switch (block.getColor().toUpperCase()) {
                            case "AQUA":   puntosBloque = 10; break;
                            case "CYAN":   puntosBloque = 20; break;
                            case "GREEN":  puntosBloque = 30; break;
                            case "YELLOW": puntosBloque = 40; break;
                            case "BLUE":   puntosBloque = 50; break;
                            case "ORANGE": puntosBloque = 60; break;
                            case "RED":    puntosBloque = 70; break;
                            case "GRAY":   puntosBloque = 80; break;
                        }
                    }
                    if (blockBroken) {
                        destroyedBlocks++;
                        score += (puntosBloque * scoreMultiplier);
                        if (powerUpManager != null) powerUpManager.checkAndSpawn(block);
                        CollisionEvent ev = new CollisionEvent(ball, block, CollisionType.BALL_BLOCK);
                        for (CollisionObserver obs : observers) { if (obs != null) obs.onCollision(ev); }
                    } else {
                        score += (25 * scoreMultiplier);
                    }
                    for (GameEventListener l : listeners) { if (l != null) l.onScoreChanged(score); }
                    checkVictoryConditionInternal();
                    break outerLoop;
                }
            }
        }

        if (powerUpManager != null) {
            powerUpManager.update();
        }

        // DISPARO DE LÁSER / CAÑONES
        if (this.shootingMode) {
            long now = System.currentTimeMillis();
            if (now - lastShotTime > 600) {
                lastShotTime = now;
                SoundPlayer.getInstance().playLaser();

                int centroRaquetaX = paddle.getX() + (paddle.getWidth() / 2) - 16;
                int spawnY = paddle.getY() - 32;
                BolaFuego fuegoIzquierda = new BolaFuego(centroRaquetaX, spawnY, -2.5, -5.0);
                BolaFuego fuegoCentro    = new BolaFuego(centroRaquetaX, spawnY,  0.0, -6.0);
                BolaFuego fuegoDerecha   = new BolaFuego(centroRaquetaX, spawnY,  2.5, -5.0);
                bolasFuegoActivas.add(fuegoIzquierda);
                bolasFuegoActivas.add(fuegoCentro);
                bolasFuegoActivas.add(fuegoDerecha);
                if (host != null) {
                    host.add(fuegoIzquierda, Integer.valueOf(0));
                    host.add(fuegoCentro, Integer.valueOf(0));
                    host.add(fuegoDerecha, Integer.valueOf(0));
                }
            }
        }
        for (BolaFuego fuego : bolasFuegoActivas) {
            fuego.actualizarPosicion();
            if (fuego.getY() < area.y || fuego.getX() < area.x || fuego.getX() > area.x + area.width) {
                if (host != null) host.remove(fuego);
                bolasFuegoActivas.remove(fuego);
                continue;
            }
            for (int r = 0; r < blocks.length; r++) {
                for (int c = 0; c < blocks[r].length; c++) {
                    BlockComponent b = blocks[r][c];
                    if (b != null && b.isVisible() && !b.isDestroyed() && fuego.getBounds().intersects(b.getBounds())) {
                        SoundPlayer.getInstance().playBlock();
                        if (host != null) host.remove(fuego);
                        bolasFuegoActivas.remove(fuego);
                        boolean broken = false;
                        for (int d = 0; d < damageMultiplier; d++) { if (b.takeDamage()) { broken = true; break; } }
                        int ptsLaser = 10;
                        if (b.getColor() != null) {
                            switch (b.getColor().toUpperCase()) {
                                case "AQUA":   ptsLaser = 10; break;
                                case "CYAN":   ptsLaser = 20; break;
                                case "GREEN":  ptsLaser = 30; break;
                                case "YELLOW": ptsLaser = 40; break;
                                case "BLUE":   ptsLaser = 50; break;
                                case "ORANGE": ptsLaser = 60; break;
                                case "RED":    ptsLaser = 70; break;
                            }
                        }
                        if (broken) {
                            destroyedBlocks++;
                            score += (ptsLaser * scoreMultiplier);
                            if (powerUpManager != null) powerUpManager.checkAndSpawn(b);
                        } else {
                            score += (25 * scoreMultiplier);
                        }
                        for (GameEventListener l : listeners) { if (l != null) l.onScoreChanged(score); }
                        checkVictoryConditionInternal();
                        break;
                    }
                }
            }
        }
        // =========================================================================
        // ⚔️ SIMULACIÓN Y PROCESAMIENTO TÁCTICO DEL ESCUADRÓN DE RECLUTAS ALIADOS
        // =========================================================================
        for (ReclutaComponent recluta : escuadronAliado) {
            double rVx = recluta.getVx(); double rVy = recluta.getVy();
            int rX = recluta.getX() + (int)Math.round(rVx); int rY = recluta.getY() + (int)Math.round(rVy);
            if (rX <= area.x) { rX = area.x; rVx = -rVx; }
            else if (rX + recluta.getWidth() >= area.x + area.width) { rX = area.x + area.width - recluta.getWidth(); rVx = -rVx; }
            if (rY <= area.y) { rY = area.y; rVy = -rVy; }
            recluta.setVx(rVx); recluta.setVy(rVy); recluta.setLocation(rX, rY);

            if (rVy > 0 && recluta.getBounds() != null && paddle.getBounds() != null && recluta.getBounds().intersects(paddle.getBounds())) {
                rVy = -Math.abs(rVy);
                recluta.setVy(rVy);
                recluta.setLocation(recluta.getX(), paddle.getY() - recluta.getHeight());
            }

            if (rY + recluta.getHeight() >= area.y + area.height) { if (host != null) host.remove(recluta); escuadronAliado.remove(recluta); continue; }
            for (int r = 0; r < blocks.length; r++) {
                for (int c = 0; c < blocks[r].length; c++) {
                    BlockComponent b = blocks[r][c];
                    if (b != null && b.isVisible() && !b.isDestroyed() && recluta.getBounds().intersects(b.getBounds())) {
                        SoundPlayer.getInstance().playBlock();
                        rVy = -rVy; recluta.setVy(rVy);
                        boolean broken = false;
                        for (int d = 0; d < damageMultiplier; d++) { if (b.takeDamage()) { broken = true; break; } }
                        int ptsRec = 10;
                        if (b.getColor() != null) {
                            switch (b.getColor().toUpperCase()) {
                                case "AQUA":   ptsRec = 10; break;
                                case "CYAN":   ptsRec = 20; break;
                                case "GREEN":  ptsRec = 30; break;
                            }
                        }
                        if (broken) {
                            destroyedBlocks++; score += (ptsRec * scoreMultiplier);
                            if (powerUpManager != null) powerUpManager.checkAndSpawn(b);
                        } else { score += (25 * scoreMultiplier); }
                        for (GameEventListener l : listeners) { if (l != null) l.onScoreChanged(score); }
                        checkVictoryConditionInternal();
                        break;
                    }
                }
            }
        }

        // =========================================================================
        // COMPUERTA DE SEGURIDAD FINAL: VALIDACIÓN DE CAÍDA AL VACÍO
        // =========================================================================
        if (ball != null && area != null) {
            if (ball.getY() + size >= area.y + area.height) {
                loseLife();
            }
        }
        if (host != null) host.repaint();
        Toolkit.getDefaultToolkit().sync();
    }

    public void loseLife() {
        SoundPlayer.getInstance().playLoseBall();

        if (timer != null) timer.stop();
        lives--;

        for (BolaFuego f : bolasFuegoActivas) { if (f != null && host != null) host.remove(f); }
        bolasFuegoActivas.clear();
        for (ReclutaComponent r : escuadronAliado) { if (r != null && host != null) host.remove(r); }
        escuadronAliado.clear();

        if (lives > 0) {
            resetPositionsAdaptive();
            vx = 3.0; vy = -3.0; state = State.READY;
            for (GameEventListener l : listeners) { if (l != null) l.onLifeLost(lives); }
            if (timer != null) timer.start();
        } else {
            if (powerUpManager != null) powerUpManager.clear();
            state = State.GAME_OVER;
            for (GameEventListener l : listeners) { if (l != null) l.onGameOver(score); }
        }
    }

    private void checkVictoryConditionInternal() {
        if (totalBlocks > 0 && destroyedBlocks >= totalBlocks) {
            state = State.WIN;
            if (timer != null) timer.stop();
            for (GameEventListener l : listeners) { if (l != null) l.onVictory(score); }
        }
    }

    public void setBonoSidebarPanel(BonoSidebarPanel panel) { this.bonoSidebarPanel = panel; }
    public BonoSidebarPanel getBonoSidebarPanel() { return this.bonoSidebarPanel; }
    public void setVx(double vx) { this.vx = vx; }
    public void setVy(double vy) { this.vy = vy; }
    public double getVx() { return this.vx; }
    public double getVy() { return this.vy; }
    public BallComponent getBall() { return this.ball; }
    public PaddleComponent getPaddle() { return this.paddle; }

    public void addScore(int points) {
        this.score += points;
        for (GameEventListener l : listeners) { if (l != null) l.onScoreChanged(this.score); }
    }

    public void recoverLife() {
        if (this.lives < 4) {
            this.lives++;
            for (GameEventListener l : listeners) { if (l != null) l.onLifeLost(this.lives); }
        }
    }

    public void setGlobalDamageMultiplier(int mult) { this.damageMultiplier = mult; }
    public void setStickyPaddle(boolean active) { this.stickyPaddle = active; if (!active) this.ballAttached = false; }
    public void setArmoredPaddle(boolean active) { this.armoredPaddle = active; }
    public void setScoreMultiplier(int mult) { this.scoreMultiplier = mult; }

    public void lanzarPelotaMagnetica() {
        if (state == State.READY || (this.stickyPaddle && this.ballAttached)) {
            this.ballAttached = false;
            if (state == State.READY) state = State.RUNNING;
            this.vx = (Math.random() > 0.5 ? 3.0 : -3.0);
            this.vy = -BASE_SPEED;
        }
    }

    public void enableShootingMode(boolean active) { this.shootingMode = active; }

    public void duplicateBall() {
        if (host != null && paddle != null) {
            for (ReclutaComponent r : escuadronAliado) {
                if (r != null) host.remove(r);
            }
            escuadronAliado.clear();

            ReclutaComponent mikasa = new ReclutaComponent(paddle.getX(), paddle.getY() - 50, "mikasa", -3.5, -4.5);
            ReclutaComponent armin  = new ReclutaComponent(paddle.getX() + paddle.getWidth() - 38, paddle.getY() - 50, "armin", 3.5, -4.5);

            escuadronAliado.add(mikasa);
            escuadronAliado.add(armin);

            host.add(mikasa, Integer.valueOf(0));
            host.add(armin, Integer.valueOf(0));

            this.addScore(100);
            host.repaint();
        }
    }

    public void triggerRumbleEffect() {
        if (blocks == null || blocks.length == 0 || blocks[0] == null) return;

        boolean bloqueDestruido = false;
        for (int c = 0; c < blocks[0].length; c++) {
            BlockComponent block = blocks[0][c];
            if (block != null && block.isVisible() && !block.isDestroyed()) {
                block.setVisible(false);
                block.setDestroyed(true);
                destroyedBlocks++;
                bloqueDestruido = true;

                int pts = 10;
                if (block.getColor() != null) {
                    switch (block.getColor().toUpperCase()) {
                        case "AQUA":   pts = 10; break;
                        case "CYAN":   pts = 20; break;
                        case "GREEN":  pts = 30; break;
                        case "YELLOW": pts = 40; break;
                        case "BLUE":   pts = 50; break;
                        case "ORANGE": pts = 60; break;
                    }
                }
                score += (pts * scoreMultiplier);
            }
        }
        if (bloqueDestruido) {
            SoundPlayer.getInstance().playBlock();
        }
        for (GameEventListener l : listeners) {
            if (l != null) l.onScoreChanged(this.score);
        }
        checkVictoryConditionInternal();
    }

    public void destroyAllBasicBlocks() {
        if (blocks == null) return;
        boolean bloqueDestruido = false;
        for (int r = 0; r < blocks.length; r++) {
            for (int c = 0; c < blocks[r].length; c++) {
                BlockComponent block = blocks[r][c];
                if (block != null && block.isVisible() && !block.isDestroyed()) {
                    String color = (block.getColor() != null) ? block.getColor().toLowerCase() : "";
                    if (color.contains("green") || color.contains("aqua") || color.contains("cyan")) {
                        block.setVisible(false);
                        block.setDestroyed(true);
                        destroyedBlocks++;
                        bloqueDestruido = true;

                        int pts = 10;
                        if (color.contains("cyan")) {
                            pts = 20;
                        } else if (color.contains("green")) {
                            pts = 30;
                        }
                        score += (pts * scoreMultiplier);
                    }
                }
            }
        }
        if (bloqueDestruido) {
            SoundPlayer.getInstance().playBlock();
        }
        for (GameEventListener l : listeners) {
            if (l != null) l.onScoreChanged(this.score);
        }
        checkVictoryConditionInternal();
    }
}
