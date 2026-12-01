package main.com.breakbreak.components.admin;

import jakarta.persistence.EntityManagerFactory;
import main.com.breakbreak.components.hud.MaterialButton;
import main.com.breakbreak.config.HibernateUtil;
import main.com.breakbreak.dao.LevelDAO;
import main.com.breakbreak.dao.ScoreDAO;
import main.com.breakbreak.entity.Level;
import main.com.breakbreak.entity.Score;
import main.com.breakbreak.service.LevelService;
import main.com.breakbreak.service.ScoreService;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class LevelAdminPanel extends JFrame {

    private static final String DEFAULT_BACKGROUND_IMAGE = "/bg (1).png";
    private static final int THUMBNAIL_SIZE = 40;

    private final LevelService levelService;
    private final ScoreService scoreService;

    private LevelTableModel levelTableModel;
    private JTable levelTable;

    private ScoreTableModel scoreTableModel;
    private JTable scoreTable;

    public LevelAdminPanel() {
        EntityManagerFactory factory = HibernateUtil.getEntityManagerFactory();
        this.levelService = new LevelService(new LevelDAO(factory));
        this.scoreService = new ScoreService(new ScoreDAO(factory));

        setTitle("BrickBreak — Administración");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(850, 540);
        setLocationRelativeTo(null);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Niveles", createLevelsTab());
        tabbedPane.addTab("Puntuaciones", createScoresTab());

        setContentPane(tabbedPane);
    }

    // =========================================================================
    // PESTAÑA 1: NIVELES
    // =========================================================================
    private JPanel createLevelsTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        levelTableModel = new LevelTableModel();
        levelTable = new JTable(levelTableModel);
        levelTable.setRowHeight(THUMBNAIL_SIZE + 8);

        levelTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        levelTable.getColumnModel().getColumn(1).setPreferredWidth(80);
        levelTable.getColumnModel().getColumn(2).setPreferredWidth(90);
        levelTable.getColumnModel().getColumn(3).setPreferredWidth(90);

        levelTable.getColumnModel().getColumn(1).setCellRenderer(new ThumbnailRenderer());
        ActionButtonRenderer actionRenderer = new ActionButtonRenderer();
        levelTable.getColumnModel().getColumn(2).setCellRenderer(actionRenderer);
        levelTable.getColumnModel().getColumn(3).setCellRenderer(actionRenderer);

        levelTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                int column = levelTable.columnAtPoint(event.getPoint());
                int row = levelTable.rowAtPoint(event.getPoint());
                if (row < 0 || row >= levelTableModel.getRowCount()) return;

                long levelId = levelTableModel.getLevelId(row);
                if (column == 1) {
                    showImagePreview(row);
                } else if (column == 2) {
                    editLevel(levelId);
                } else if (column == 3) {
                    deleteLevel(levelId);
                }
            }
        });

        MaterialButton btnAdd = new MaterialButton("Agregar Nivel");
        btnAdd.setPreferredSize(new Dimension(180, 38));
        btnAdd.addActionListener(e -> createLevel());

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topBar.add(btnAdd);

        panel.add(topBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(levelTable), BorderLayout.CENTER);

        refreshLevelTable();
        return panel;
    }

    private void createLevel() {
        long nextId = levelTableModel.getMaxId() + 1;
        LevelManager manager = new LevelManager(nextId);

        manager.setOnSave(() -> {
            String bg = manager.getBackgroundImage();
            if (bg == null || bg.isBlank()) bg = DEFAULT_BACKGROUND_IMAGE;

            Level level = new Level(manager.getBlockSchema(), bg, manager.getBackgroundAudio());
            try {
                levelService.createLevel(level);
                refreshLevelTable();
                closeEditorWindow(manager);
                JOptionPane.showMessageDialog(this, "Nivel creado correctamente.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "No se pudo crear el nivel:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        openEditor(manager, "BrickBreak — Nuevo Nivel " + nextId);
    }

    private void editLevel(long levelId) {
        Level existing = levelService.getLevelById(levelId);
        LevelManager manager = new LevelManager(levelId);
        manager.loadBlockSchema(existing.getBlockSchema());
        manager.setBackgroundImage(existing.getBackgroundImage());
        manager.setBackgroundAudio(existing.getBackgroundAudio());

        manager.setOnSave(() -> {
            String bg = manager.getBackgroundImage();
            if (bg == null || bg.isBlank()) bg = DEFAULT_BACKGROUND_IMAGE;

            existing.setBlockSchema(manager.getBlockSchema());
            existing.setBackgroundImage(bg);
            existing.setBackgroundAudio(manager.getBackgroundAudio());

            try {
                levelService.updateLevel(existing);
                refreshLevelTable();
                closeEditorWindow(manager);
                JOptionPane.showMessageDialog(this, "Nivel actualizado correctamente.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "No se pudo actualizar el nivel:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        openEditor(manager, "BrickBreak — Editar Nivel " + levelId);
    }

    private void deleteLevel(long levelId) {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "¿Está seguro de que desea eliminar el nivel " + levelId + "?",
                "Eliminar Nivel",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            levelService.delete(levelId);
            refreshLevelTable();
            JOptionPane.showMessageDialog(this, "El nivel " + levelId + " ha sido eliminado.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "No se pudo eliminar el nivel:\n" + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    private void showImagePreview(int row) {
        Level level = levelTableModel.getLevel(row);
        ImageIcon raw = loadIconFromPath(level.getBackgroundImage());
        if (raw != null) {
            Image scaled = raw.getImage().getScaledInstance(320, 420, Image.SCALE_SMOOTH);
            JOptionPane.showMessageDialog(this, new JLabel(new ImageIcon(scaled)), "Vista Previa — Nivel " + level.getId(), JOptionPane.PLAIN_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "No se encontró la imagen: " + level.getBackgroundImage(), "Aviso", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void openEditor(LevelManager manager, String title) {
        JFrame editorFrame = new JFrame(title);
        editorFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        editorFrame.setContentPane(manager);
        editorFrame.pack();
        editorFrame.setLocationRelativeTo(this);
        editorFrame.setVisible(true);
    }

    private void closeEditorWindow(LevelManager manager) {
        Window win = SwingUtilities.getWindowAncestor(manager);
        if (win != null) win.dispose();
    }

    private void refreshLevelTable() {
        levelTableModel.setLevels(levelService.getAllLevels());
    }

    // =========================================================================
    // PESTAÑA 2: PUNTUACIONES
    // =========================================================================
    private JPanel createScoresTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        scoreTableModel = new ScoreTableModel();
        scoreTable = new JTable(scoreTableModel);
        scoreTable.setFillsViewportHeight(true);
        scoreTable.setRowHeight(28);

        MaterialButton btnTruncate = new MaterialButton("Vaciar Puntuaciones");
        btnTruncate.setPreferredSize(new Dimension(200, 38));
        btnTruncate.addActionListener(e -> truncateScores());

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomBar.add(btnTruncate);

        panel.add(new JScrollPane(scoreTable), BorderLayout.CENTER);
        panel.add(bottomBar, BorderLayout.SOUTH);

        refreshScoreTable();
        return panel;
    }

    private void refreshScoreTable() {
        scoreTableModel.setScores(scoreService.getAllScores());
    }

    private void truncateScores() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "¿Está seguro de que desea vaciar la tabla de puntuaciones?\nEsta acción no se puede deshacer.",
                "Vaciar Puntuaciones",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            scoreService.truncateScores();
            refreshScoreTable();
            JOptionPane.showMessageDialog(this, "La tabla de puntuaciones ha sido vaciada.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al vaciar la tabla de puntuaciones:\n" + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static ImageIcon loadIconFromPath(String path) {
        if (path == null || path.isBlank()) return null;
        URL url = LevelAdminPanel.class.getResource(path);
        if (url != null) return new ImageIcon(url);
        File file = new File(path);
        if (!file.exists()) {
            String clean = path.startsWith("/") ? path.substring(1) : path;
            file = new File("src/main/resources/" + clean);
        }
        return file.exists() ? new ImageIcon(file.getAbsolutePath()) : null;
    }

    // =========================================================================
    // MODELOS Y RENDERIZADORES DE TABLA
    // =========================================================================
    private static class LevelTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Nivel", "Imagen de Fondo", "Editar", "Eliminar"};
        private final List<Level> levels = new ArrayList<>();

        public void setLevels(List<Level> newLevels) {
            levels.clear();
            if (newLevels != null) levels.addAll(newLevels);
            fireTableDataChanged();
        }

        public long getLevelId(int row) { return levels.get(row).getId(); }
        public Level getLevel(int row) { return levels.get(row); }
        public long getMaxId() {
            return levels.stream().mapToLong(Level::getId).max().orElse(0L);
        }

        @Override public int getRowCount() { return levels.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int col) { return COLUMNS[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            Level l = levels.get(row);
            return switch (col) {
                case 0 -> l.getId();
                case 1 -> {
                    ImageIcon icon = loadIconFromPath(l.getBackgroundImage());
                    if (icon != null) {
                        yield new ImageIcon(icon.getImage().getScaledInstance(THUMBNAIL_SIZE, 30, Image.SCALE_SMOOTH));
                    }
                    yield null;
                }
                case 2 -> "Editar";
                case 3 -> "Eliminar";
                default -> null;
            };
        }
    }

    private static class ScoreTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"ID", "Jugador", "Puntuación", "Fecha"};
        private final List<Score> scores = new ArrayList<>();

        public void setScores(List<Score> newScores) {
            scores.clear();
            if (newScores != null) scores.addAll(newScores);
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return scores.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int col) { return COLUMNS[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            Score s = scores.get(row);
            return switch (col) {
                case 0 -> s.getId();
                case 1 -> s.getPlayerName();
                case 2 -> s.getScore();
                case 3 -> s.getFecha();
                default -> null;
            };
        }
    }

    private static class ActionButtonRenderer extends MaterialButton implements TableCellRenderer {
        public ActionButtonRenderer() { super(""); }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            setText(value != null ? value.toString() : "");
            return this;
        }
    }

    private static class ThumbnailRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel();

        public ThumbnailRenderer() {
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            if (value instanceof ImageIcon icon) {
                label.setIcon(icon);
                label.setText(null);
            } else {
                label.setIcon(null);
                label.setText("Sin imagen");
            }
            label.setBackground(isSelected ? table.getSelectionBackground() : new Color(240, 240, 240));
            return label;
        }
    }
}
