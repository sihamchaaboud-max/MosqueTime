package com.mosquetime.view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;

import com.mosquetime.util.Style;

/**
 * Petit bouton rond dessiné en Java 2D : un personnage (compte) ou trois barres (menu).
 * Sans texte : il ne dépend ni de la langue ni d'une police.
 */
class BoutonIcone extends JButton {

    enum Type { COMPTE, MENU }

    static final int TAILLE = 46;

    private final Type type;
    private boolean survol = false;
    private boolean actif = false;      // compte connecté : le personnage devient doré

    BoutonIcone(Type type) {
        this.type = type;
        setPreferredSize(new Dimension(TAILLE, TAILLE));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                survol = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                survol = false;
                repaint();
            }
        });
    }

    void setActif(boolean actif) {
        this.actif = actif;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0;

        g2.setColor(new Color(Style.CARTE.getRed(), Style.CARTE.getGreen(),
                Style.CARTE.getBlue(), survol ? 235 : 175));
        g2.fill(new Ellipse2D.Double(1, 1, getWidth() - 2, getHeight() - 2));

        if (actif || survol) {
            g2.setColor(Style.OR);
            g2.draw(new Ellipse2D.Double(1.5, 1.5, getWidth() - 3, getHeight() - 3));
        }

        g2.setColor(actif || survol ? Style.OR : Style.TEXTE);

        if (type == Type.COMPTE) {
            // tête + épaules
            g2.fill(new Ellipse2D.Double(cx - 5.5, cy - 12, 11, 11));
            Area epaules = new Area(new Ellipse2D.Double(cx - 11, cy + 1, 22, 22));
            epaules.intersect(new Area(new Rectangle2D.Double(cx - 11, cy + 1, 22, 10)));
            g2.fill(epaules);
        } else {
            // trois barres
            for (int i = -1; i <= 1; i++) {
                g2.fill(new RoundRectangle2D.Double(cx - 10, cy - 1.5 + i * 7, 20, 3, 3, 3));
            }
        }
        g2.dispose();
    }
}
