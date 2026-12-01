package main.com.breakbreak.service;

import main.com.breakbreak.dao.LevelDAO;
import main.com.breakbreak.entity.Level;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class LevelService {
    public static final int COLUMNS = 15;
    public static final int ROWS = 10;

    private static final Set<String> VALID_TYPES = Set.of(
            "AQUA", "CYAN", "GREEN", "YELLOW", "BLUE", "ORANGE", "RED", "GRAY"
    );

    private final LevelDAO levelDAO;

    public LevelService(LevelDAO levelDAO) {
        this.levelDAO = levelDAO;
    }

    public void createLevel(Level level) {
        validateLevel(level);
        levelDAO.insert(level);
    }

    public List<Level> getAllLevels() {
        List<Level> levels = levelDAO.getAllLevels();
        levels.sort(Comparator.comparingLong(Level::getId));
        return levels;
    }

    public Level getLevelById(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("El ID del nivel debe ser mayor a cero.");
        }
        Level level = levelDAO.getById(id);
        if (level == null) {
            throw new IllegalArgumentException("No se encontró un nivel con el ID: " + id);
        }
        return level;
    }

    public void updateLevel(Level level) {
        validateLevel(level);
        getLevelById(level.getId());
        levelDAO.update(level);
    }

    public void delete(long id) {
        getLevelById(id);
        levelDAO.delete(id);
    }

    public void renumberLevels() {
        levelDAO.renumberLevels();
    }

    public String[][] toBlockMatrix(String blockSchema) {
        if (blockSchema == null || blockSchema.isBlank()) {
            throw new IllegalArgumentException("El esquema de bloques (blockSchema) está vacío o es nulo.");
        }

        try {
            JSONObject root = new JSONObject(blockSchema);
            int cols = root.optInt("cols", COLUMNS);
            int rows = root.optInt("rows", ROWS);

            if (cols != COLUMNS || rows != ROWS) {
                throw new IllegalArgumentException(
                        "Dimensiones incompatibles en JSON: se esperaba " + COLUMNS + "x" + ROWS + " y se recibió " + cols + "x" + rows
                );
            }

            if (!root.has("grid") || root.isNull("grid")) {
                throw new IllegalArgumentException("El JSON del nivel no contiene la propiedad 'grid'.");
            }

            JSONArray gridArray = root.getJSONArray("grid");
            if (gridArray.length() != ROWS) {
                throw new IllegalArgumentException("La cuadrícula debe tener exactamente " + ROWS + " filas, pero tiene " + gridArray.length());
            }

            String[][] matrix = new String[COLUMNS][ROWS];
            int blockCount = 0;

            for (int r = 0; r < ROWS; r++) {
                JSONArray rowArray = gridArray.getJSONArray(r);
                if (rowArray.length() != COLUMNS) {
                    throw new IllegalArgumentException("La fila " + r + " debe tener " + COLUMNS + " columnas, pero tiene " + rowArray.length());
                }

                for (int c = 0; c < COLUMNS; c++) {
                    if (rowArray.isNull(c)) {
                        matrix[c][r] = null;
                    } else {
                        JSONObject cellObj = rowArray.getJSONObject(c);
                        if (!cellObj.has("type") || cellObj.isNull("type")) {
                            throw new IllegalArgumentException("Celda inválida en fila " + r + ", columna " + c + ": falta propiedad 'type'.");
                        }
                        String rawType = cellObj.getString("type").trim().toUpperCase(Locale.ROOT);
                        if (!VALID_TYPES.contains(rawType)) {
                            throw new IllegalArgumentException("Tipo de bloque desconocido en [" + c + "," + r + "]: '" + rawType + "'");
                        }
                        matrix[c][r] = rawType.toLowerCase(Locale.ROOT);
                        blockCount++;
                    }
                }
            }

            if (blockCount == 0) {
                throw new IllegalArgumentException("El nivel no contiene ningún bloque activo; debe tener al menos un bloque.");
            }

            return matrix;

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Error al parsear el JSON de blockSchema: " + e.getMessage(), e);
        }
    }

    private void validateLevel(Level level) {
        if (level == null) {
            throw new IllegalArgumentException("La entidad Level no puede ser nula.");
        }
        if (level.getBlockSchema() == null || level.getBlockSchema().isBlank()) {
            throw new IllegalArgumentException("El esquema de bloques es obligatorio.");
        }
        toBlockMatrix(level.getBlockSchema());

        if (level.getBackgroundImage() == null || level.getBackgroundImage().isBlank()) {
            throw new IllegalArgumentException("La imagen de fondo es obligatoria.");
        }
        if (level.getBackgroundAudio() == null || level.getBackgroundAudio().isBlank()) {
            throw new IllegalArgumentException("El audio de fondo es obligatorio.");
        }
    }
}
