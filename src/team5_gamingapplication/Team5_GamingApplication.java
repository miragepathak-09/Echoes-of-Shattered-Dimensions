/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package team5_gamingapplication;

import dao.UserDAO;
import java.awt.EventQueue;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import view.LoginFrame;

/**
 *
 * @author patha
 */
public class Team5_GamingApplication {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            try {
                // Creates the users table automatically on startup.
                UserDAO.ensureTable();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(null,
                        "Could not connect to the database:\n" + ex.getMessage(),
                        "Database", JOptionPane.ERROR_MESSAGE);
            }
            new LoginFrame().setVisible(true);
        });
    }

}
