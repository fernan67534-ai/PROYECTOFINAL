package main.com.breakbreak.components.gameplay;

import main.com.breakbreak.components.GameComponent;
import main.com.breakbreak.util.ImageCache;
import javax.swing.ImageIcon;
import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class BackgroundComponent extends GameComponent {
    private int frameActual;
    private long ultimoTiempoFrame;
    private final int delayPorFrameMs;

    private final List<ImageIcon> framesNivel1;
    private final List<ImageIcon> framesNivel2;
    private List<ImageIcon> framesActivos;
    private ImageIcon customBackground;

    public BackgroundComponent(int width, int height) {
        super(0, 0, width, height);
        this.frameActual = 0;
        this.ultimoTiempoFrame = System.currentTimeMillis();
        this.delayPorFrameMs = 100;

        this.framesNivel1 = new ArrayList<>();
        this.framesNivel2 = new ArrayList<>();

        String[] pathsToTest = {
                "src/main/resources/",
                "resources/",
                "src/resources/"
        };

        String hashBase = "96ea36be2206410ffc5204f668253b7a4Ht8oNM3F7Fkbm7f-";
        String folderName = "background_frames.png/";

        for (int i = 0; i <= 54; i++) {
            String filename = hashBase + i + ".png";
            ImageIcon loadedIcon = null;

            try {
                URL resourceUrl = getClass().getResource("/" + folderName + filename);
                if (resourceUrl == null) resourceUrl = getClass().getResource("/image/" + folderName + filename);
                if (resourceUrl != null) {
                    loadedIcon = new ImageIcon(resourceUrl);
                }
            } catch (Exception ignored) {}

            if (loadedIcon == null || loadedIcon.getIconWidth() == -1) {
                for (String basePath : pathsToTest) {
                    File file = new File(basePath + folderName + filename);
                    if (file.exists() && file.isFile()) {
                        loadedIcon = new ImageIcon(file.getAbsolutePath());
                        if (loadedIcon.getIconWidth() != -1) break;
                    }
                }
            }

            if (loadedIcon != null) {
                framesNivel1.add(loadedIcon);
            }
        }

        for (int i = 1; i <= 22; i++) {
            String filename = "bg (" + i + ").png";
            ImageIcon loadedIcon = null;

            try {
                URL resourceUrl = getClass().getResource("/" + filename);
                if (resourceUrl == null) resourceUrl = getClass().getResource("/image/" + filename);
                if (resourceUrl != null) {
                    loadedIcon = new ImageIcon(resourceUrl);
                }
            } catch (Exception ignored) {}

            if (loadedIcon == null || loadedIcon.getIconWidth() == -1) {
                for (String basePath : pathsToTest) {
                    File file = new File(basePath + filename);
                    if (!file.exists()) file = new File(basePath + "image/" + filename);
                    if (file.exists() && file.isFile()) {
                        loadedIcon = new ImageIcon(file.getAbsolutePath());
                        if (loadedIcon.getIconWidth() != -1) break;
                    }
                }
            }

            if (loadedIcon != null) {
                framesNivel2.add(loadedIcon);
            }
        }

        this.framesActivos = framesNivel1;
        actualizarImagenEnCache();
    }

    /**
     * Carga y aplica la imagen de fondo definida en la entidad Level de SQLite.
     * Si la ruta no existe o es inválida, limpia la anterior y usa el fondo predeterminado.
     */
    public void setBackgroundImage(String resourcePath) {
        this.customBackground = null; // Limpia primero el fondo del nivel previo

        if (resourcePath != null && !resourcePath.isBlank()) {
            try {
                URL url = getClass().getResource(resourcePath);
                if (url != null) {
                    this.customBackground = new ImageIcon(url);
                } else {
                    File file = new File(resourcePath);
                    if (!file.exists()) {
                        String clean = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
                        file = new File("src/main/resources/" + clean);
                    }
                    if (file.exists() && file.isFile()) {
                        this.customBackground = new ImageIcon(file.getAbsolutePath());
                    } else {
                        System.err.println("[BackgroundComponent] Ruta de imagen no encontrada: " + resourcePath + ". Usando fondo predeterminado.");
                    }
                }
            } catch (Exception e) {
                System.err.println("[BackgroundComponent] Error al cargar imagen de nivel: " + e.getMessage());
            }
        }

        if (this.customBackground != null && this.customBackground.getIconWidth() > 0) {
            ImageCache.getInstance().addImage("background", this.customBackground);
        } else {
            this.customBackground = null;
            this.framesActivos = framesNivel1;
            this.frameActual = 0;
            actualizarImagenEnCache();
        }

        this.repaint();
        if (getParent() != null) {
            getParent().repaint();
        }
    }

    public void cambiarFondoPorNivel(int nivelActual) {
        this.customBackground = null;
        if (nivelActual % 2 != 0) {
            this.framesActivos = framesNivel1;
        } else {
            this.framesActivos = framesNivel2;
        }
        this.frameActual = 0;
        this.ultimoTiempoFrame = System.currentTimeMillis();
        actualizarImagenEnCache();
        this.repaint();
    }

    public void actualizarAnimacion() {
        // Si el nivel de BD tiene una imagen fija personalizada, no la sobrescribe con los frames
        if (customBackground != null) return;
        if (framesActivos == null || framesActivos.isEmpty()) return;

        long tiempoActual = System.currentTimeMillis();
        if (tiempoActual - ultimoTiempoFrame >= delayPorFrameMs) {
            frameActual = (frameActual + 1) % framesActivos.size();
            ultimoTiempoFrame = tiempoActual;

            actualizarImagenEnCache();

            this.repaint();
            if (getParent() != null) {
                getParent().repaint();
            }
        }
    }

    private void actualizarImagenEnCache() {
        if (customBackground != null) {
            ImageCache.getInstance().addImage("background", customBackground);
            return;
        }
        if (framesActivos != null && !framesActivos.isEmpty() && frameActual < framesActivos.size()) {
            ImageIcon frameIcon = framesActivos.get(frameActual);
            if (frameIcon != null) {
                ImageCache.getInstance().addImage("background", frameIcon);
            }
        }
    }

    @Override
    public ImageIcon getImage() {
        return ImageCache.getInstance().getImage("background");
    }
}
