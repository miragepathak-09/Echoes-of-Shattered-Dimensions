package view;

import java.awt.CardLayout;
import javax.swing.JPanel;

/**
 * Top-level application window. Hosts all screens inside a CardLayout
 * container, so navigation is simply swapping the visible card by name.
 */
public class MainFrame extends javax.swing.JFrame {

    public MainFrame() {
        initComponents();
        getContentPane().setBackground(ThemePalette.BG_OBSIDIAN);
    }

    public void addScreen(String name, JPanel panel) {
        cardContainerPanel.add(panel, name);
    }

    /** Shows the screen registered under {@code name} and forces a repaint. */
    public void showScreen(String name) {
        CardLayout cl = (CardLayout) cardContainerPanel.getLayout();
        cl.show(cardContainerPanel, name);
        cardContainerPanel.revalidate();
        cardContainerPanel.repaint();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        cardContainerPanel = new javax.swing.JPanel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Echoes of Shattered Dimensions");
        setMinimumSize(new java.awt.Dimension(1180, 720));
        setPreferredSize(new java.awt.Dimension(1220, 740));

        cardContainerPanel.setBackground(new java.awt.Color(11, 10, 14));
        cardContainerPanel.setLayout(new java.awt.CardLayout());
        getContentPane().add(cardContainerPanel, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel cardContainerPanel;
    // End of variables declaration//GEN-END:variables
}
