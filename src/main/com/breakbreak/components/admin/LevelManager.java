package main.com.breakbreak.components.admin;

import main.com.breakbreak.components.hud.MaterialButton;
import main.com.breakbreak.service.LevelService;
import org.json.JSONArray;
import org.json.JSONObject;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

public class LevelManager extends JPanel {

    public static final int COLUMNS = LevelService.COLUMNS; // 15
    public static final int ROWS = LevelService.ROWS;       // 10

    private static final Map<String, Color> PALETTE_COLORS = new LinkedHashMap<>();
    static {
        PALETTE_COLORS.put("aqua", new Color(0, 255, 255));
        PALETTE_COLORS.put("cyan", new Color(0, 180, 216));
        PALETTE_COLORS.put("green", new Color(50, 205, 50));
        PALETTE_COLORS.put("yellow", new Color(255, 215, 0));
        PALETTE_COLORS.put("blue", new Color(65, 105, 225));
        PALETTE_COLORS.put("orange", new Color(255, 140, 0));
        PALETTE_COLORS.put("red", new Color(220, 20, 60));
        PALETTE_COLORS.put("gray", new Color(128, 128, 128));
        PALETTE_COLORS.put("BORRAR", new Color(35, 38, 42));
    }

    private final long levelNumber;
    private final String[][] grid = new String[COLUMNS][ROWS];
    private String selectedType = "blue";
    private String backgroundImage = "/bg (1).png";
    private String backgroundAudio = "/sounds/game-1.mp3";
    private Runnable onSave;

    private final JPanel boardPanel;
    private final JLabel statusLabel;
    private final JTextField bgField;
    private final JComboBox<String> audioCombo;

    public LevelManager(long levelNumber) {
        this.levelNumber = levelNumber;
        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(22, 24, 28));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // 1. PALETA SUPERIOR DE BLOQUES
        JPanel palettePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 5));
        palettePanel.setBackground(new Color(30, 32, 36));
        palettePanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.GRAY), "Paleta de Bloques", 0, 0,
                new Font("Monospaced", Font.BOLD, 12), Color.WHITE));

        for (Map.Entry<String, Color> entry : PALETTE_COLORS.entrySet()) {
            JButton btnColor = new JButton(entry.getKey().toUpperCase());
            btnColor.setFont(new Font("Monospaced", Font.BOLD, 11));
            btnColor.setBackground(entry.getValue());
            btnColor.setForeground(entry.getKey().equals("yellow") || entry.getKey().equals("aqua") ? Color.BLACK : Color.WHITE);
            btnColor.setFocusPainted(false);
            btnColor.addActionListener(e -> {
                selectedType = entry.getKey().equals("BORRAR") ? null : entry.getKey();
                updateStatus();
            });
            palettePanel.add(btnColor);
        }
        add(palettePanel, BorderLayout.NORTH);

        // 2. TABLERO DE EDICIÓN (15x10)
        boardPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int cellW = getWidth() / COLUMNS;
                int cellH = getHeight() / ROWS;

                for (int c = 0; c < COLUMNS; c++) {
                    for (int r = 0; r < ROWS; r++) {
                        int x = c * cellW;
                        int y = r * cellH;
                        String type = grid[c][r];
                        if (type != null && PALETTE_COLORS.containsKey(type)) {
                            g.setColor(PALETTE_COLORS.get(type));
                            g.fillRect(x + 1, y + 1, cellW - 2, cellH - 2);
                        } else {
                            g.setColor(new Color(35, 38, 42));
                            g.fillRect(x + 1, y + 1, cellW - 2, cellH - 2);
                        }
                        g.setColor(new Color(60, 63, 68));
                        g.drawRect(x, y, cellW, cellH);
                    }
                }
            }
        };
        boardPanel.setPreferredSize(new Dimension(600, 300));
        boardPanel.setBackground(new Color(18, 20, 22));

        MouseAdapter boardMouse = new MouseAdapter() {
            private void paintCell(MouseEvent e) {
                int cellW = boardPanel.getWidth() / COLUMNS;
                int cellH = boardPanel.getHeight() / ROWS;
                int c = e.getX() / cellW;
                int r = e.getY() / cellH;
                if (c >= 0 && c < COLUMNS && r >= 0 && r < ROWS) {
                    grid[c][r] = selectedType;
                    boardPanel.repaint();
                    updateStatus();
                }
            }
            @Override public void mousePressed(MouseEvent e) { paintCell(e); }
            @Override public void mouseDragged(MouseEvent e) { paintCell(e); }
        };
        boardPanel.addMouseListener(boardMouse);
        boardPanel.addMouseMotionListener(boardMouse);
        add(boardPanel, BorderLayout.CENTER);
        // 3. PANEL INFERIOR DE RECURSOS Y GUARDADO
        JPanel bottomPanel = new JPanel(new GridLayout(3, 1, 6, 6));
        bottomPanel.setBackground(new Color(22, 24, 28));

        // Fila A: Selector de imagen de fondo
        JPanel bgPanel = new JPanel(new BorderLayout(6, 0));
        bgPanel.setOpaque(false);
        JLabel lblBg = new JLabel("Fondo (Classpath o Archivo):");
        lblBg.setForeground(Color.WHITE);
        bgField = new JTextField(backgroundImage);
        JButton btnBrowse = new JButton("Buscar...");
        btnBrowse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser("src/main/resources");
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File selected = chooser.getSelectedFile();
                String path = selected.getAbsolutePath().replace("\\", "/");
                int idx = path.indexOf("/resources/");
                if (idx != -1) {
                    bgField.setText(path.substring(idx + 10));
                } else {
                    bgField.setText(selected.getAbsolutePath());
                }
            }
        });
        bgPanel.add(lblBg, BorderLayout.WEST);
        bgPanel.add(bgField, BorderLayout.CENTER);
        bgPanel.add(btnBrowse, BorderLayout.EAST);

        // Fila B: Selector de audio y estado
        JPanel audioPanel = new JPanel(new BorderLayout(6, 0));
        audioPanel.setOpaque(false);
        JLabel lblAudio = new JLabel("Audio de Nivel:");
        lblAudio.setForeground(Color.WHITE);
        String[] tracks = {"/sounds/game-1.mp3", "/sounds/game-2.mp3", "/sounds/game-3.mp3", "/sounds/game-4.mp3", "/sounds/game-5.mp3", "NONE"};
        audioCombo = new JComboBox<>(tracks);
        statusLabel = new JLabel("Bloques: 0 | Herramienta: BLUE");
        statusLabel.setForeground(Color.CYAN);
        audioPanel.add(lblAudio, BorderLayout.WEST);
        audioPanel.add(audioCombo, BorderLayout.CENTER);
        audioPanel.add(statusLabel, BorderLayout.EAST);

        // Fila C: Botones Guardar / Cancelar
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionPanel.setOpaque(false);
        MaterialButton btnSave = new MaterialButton("GUARDAR");
        btnSave.setPreferredSize(new Dimension(130, 36));
        btnSave.addActionListener(e -> {
            this.backgroundImage = bgField.getText().trim();
            this.backgroundAudio = (String) audioCombo.getSelectedItem();
            if (onSave != null) onSave.run();
        });

        MaterialButton btnCancel = new MaterialButton("CANCELAR");
        btnCancel.setPreferredSize(new Dimension(130, 36));
        btnCancel.addActionListener(e -> {
            Window win = SwingUtilities.getWindowAncestor(this);
            if (win != null) win.dispose();
        });

        actionPanel.add(btnSave);
        actionPanel.add(btnCancel);

        bottomPanel.add(bgPanel);
        bottomPanel.add(audioPanel);
        bottomPanel.add(actionPanel);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    public String buildJson() {
        JSONObject root = new JSONObject();
        root.put("cols", COLUMNS);
        root.put("rows", ROWS);
        root.put("backgroundImage", backgroundImage);
        root.put("backgroundAudio", backgroundAudio);

        JSONArray gridArray = new JSONArray();
        for (int r = 0; r < ROWS; r++) {
            JSONArray rowArray = new JSONArray();
            for (int c = 0; c < COLUMNS; c++) {
                if (grid[c][r] == null) {
                    rowArray.put(JSONObject.NULL);
                } else {
                    JSONObject cell = new JSONObject();
                    cell.put("type", grid[c][r]);
                    rowArray.put(cell);
                }
            }
            gridArray.put(rowArray);
        }
        root.put("grid", gridArray);
        return root.toString();
    }

    public void loadBlockSchema(String jsonSchema) {
        if (jsonSchema == null || jsonSchema.isBlank()) return;
        JSONObject root = new JSONObject(jsonSchema);
        JSONArray gridArray = root.getJSONArray("grid");
        for (int r = 0; r < ROWS && r < gridArray.length(); r++) {
            JSONArray rowArray = gridArray.getJSONArray(r);
            for (int c = 0; c < COLUMNS && c < rowArray.length(); c++) {
                if (rowArray.isNull(c)) {
                    grid[c][r] = null;
                } else {
                    grid[c][r] = rowArray.getJSONObject(c).getString("type").toLowerCase();
                }
            }
        }
        boardPanel.repaint();
        updateStatus();
    }

    private void updateStatus() {
        int count = 0;
        for (int c = 0; c < COLUMNS; c++) {
            for (int r = 0; r < ROWS; r++) {
                if (grid[c][r] != null) count++;
            }
        }
        String tool = (selectedType == null) ? "BORRAR" : selectedType.toUpperCase();
        statusLabel.setText("Bloques: " + count + " | Herramienta: " + tool);
    }

    public String getBackgroundImage() { return backgroundImage; }
    public void setBackgroundImage(String img) { this.backgroundImage = img; bgField.setText(img); }
    public String getBackgroundAudio() { return backgroundAudio; }
    public void setBackgroundAudio(String audio) { this.backgroundAudio = audio; audioCombo.setSelectedItem(audio); }
    public String getBlockSchema() { return buildJson(); }
    public void setOnSave(Runnable onSave) { this.onSave = onSave; }
}
