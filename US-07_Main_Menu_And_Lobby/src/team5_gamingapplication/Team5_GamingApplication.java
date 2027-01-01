package team5_gamingapplication;

import controller.ScreenController;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Team5_GamingApplication {

    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ignored) { }

        SwingUtilities.invokeLater(() -> new ScreenController().start());
    }
}
