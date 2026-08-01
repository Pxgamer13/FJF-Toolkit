package Utils;

import java.awt.Image;
import java.net.URL;
import javax.swing.ImageIcon;
import javax.swing.JFrame;

public final class AppIcons {

    private AppIcons() {
        // Clase de utilidad.
    }

    public static void apply(
            JFrame frame
    ) {
        if (frame == null) {
            return;
        }

        URL iconUrl
                = AppIcons.class
                        .getClassLoader()
                        .getResource(
                                "icons/seiya.png"
                        );

        if (iconUrl == null) {
            System.err.println(
                    "Application icon not found: icons/seiya.png"
            );
            return;
        }

        Image sourceImage
                = new ImageIcon(
                        iconUrl
                ).getImage();

        java.util.List<Image> icons
                = java.util.List.of(
                        sourceImage.getScaledInstance(
                                16,
                                16,
                                Image.SCALE_SMOOTH
                        ),
                        sourceImage.getScaledInstance(
                                32,
                                32,
                                Image.SCALE_SMOOTH
                        ),
                        sourceImage.getScaledInstance(
                                48,
                                48,
                                Image.SCALE_SMOOTH
                        ),
                        sourceImage.getScaledInstance(
                                64,
                                64,
                                Image.SCALE_SMOOTH
                        ),
                        sourceImage.getScaledInstance(
                                128,
                                128,
                                Image.SCALE_SMOOTH
                        ),
                        sourceImage.getScaledInstance(
                                256,
                                256,
                                Image.SCALE_SMOOTH
                        )
                );

        frame.setIconImages(
                icons
        );
    }
}
