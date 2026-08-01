package Utils;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Representa un archivo de subtítulos del juego.
 *
 * El documento mantiene:
 *
 * - La ruta original. - La lista ordenada de subtítulos. - El estado de
 * modificación.
 */
public final class GameTextDocument {

    private final Path originalPath;
    private final List<String> subtitles;

    private boolean modified;

    public GameTextDocument(
            Path originalPath,
            List<String> subtitles
    ) {
        this.originalPath
                = originalPath == null
                        ? null
                        : originalPath
                                .toAbsolutePath()
                                .normalize();

        Objects.requireNonNull(
                subtitles,
                "The subtitle list cannot be null."
        );

        this.subtitles
                = new ArrayList<>(subtitles);

        this.modified = false;
    }

    public Path getOriginalPath() {
        return originalPath;
    }

    public String getOriginalFileName() {
        if (originalPath == null
                || originalPath.getFileName() == null) {

            return "Untitled";
        }

        return originalPath
                .getFileName()
                .toString();
    }

    public int getSubtitleCount() {
        return subtitles.size();
    }

    public String getSubtitle(
            int index
    ) {
        validateExistingIndex(index);

        return subtitles.get(index);
    }

    public void setSubtitle(
            int index,
            String subtitle
    ) {
        validateExistingIndex(index);

        String normalizedSubtitle
                = normalizeSubtitle(subtitle);

        String previousSubtitle
                = subtitles.get(index);

        if (previousSubtitle.equals(normalizedSubtitle)) {
            return;
        }

        subtitles.set(
                index,
                normalizedSubtitle
        );

        modified = true;
    }

    public void addSubtitle(
            String subtitle
    ) {
        subtitles.add(
                normalizeSubtitle(subtitle)
        );

        modified = true;
    }

    public void insertSubtitle(
            int index,
            String subtitle
    ) {
        validateInsertionIndex(index);

        subtitles.add(
                index,
                normalizeSubtitle(subtitle)
        );

        modified = true;
    }

    public String removeSubtitle(
            int index
    ) {
        validateExistingIndex(index);

        String removedSubtitle
                = subtitles.remove(index);

        modified = true;

        return removedSubtitle;
    }

    /**
     * Mueve un subtítulo de una posición a otra.
     *
     * Ejemplo:
     *
     * moveSubtitle(5, 2)
     *
     * mueve el subtítulo 5 a la posición 2.
     */
    public void moveSubtitle(
            int fromIndex,
            int toIndex
    ) {
        validateExistingIndex(fromIndex);
        validateExistingIndex(toIndex);

        if (fromIndex == toIndex) {
            return;
        }

        String subtitle
                = subtitles.remove(fromIndex);

        subtitles.add(
                toIndex,
                subtitle
        );

        modified = true;
    }

    public List<String> getSubtitles() {
        return Collections.unmodifiableList(
                subtitles
        );
    }

    public List<String> copySubtitles() {
        return new ArrayList<>(subtitles);
    }

    public boolean isModified() {
        return modified;
    }

    public void markSaved() {
        modified = false;
    }

    private String normalizeSubtitle(
            String subtitle
    ) {
        if (subtitle == null) {
            return "";
        }

        /*
     * No eliminamos U+0000.
     *
     * Algunos archivos del juego contienen códigos de control
     * dentro de las entradas, incluyendo 0000, antes del
     * terminador estructural final.
         */
        return subtitle;
    }

    private void validateExistingIndex(
            int index
    ) {
        if (index < 0
                || index >= subtitles.size()) {

            throw new IndexOutOfBoundsException(
                    "Subtitle index out of range: "
                    + index
                    + ". Current count: "
                    + subtitles.size()
            );
        }
    }

    private void validateInsertionIndex(
            int index
    ) {
        if (index < 0
                || index > subtitles.size()) {

            throw new IndexOutOfBoundsException(
                    "Subtitle insertion index out of range: "
                    + index
                    + ". Current count: "
                    + subtitles.size()
            );
        }
    }
}
