package com.mosquetime.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;

import com.mosquetime.model.Langue;
import com.mosquetime.service.HoraireSyncService;
import com.mosquetime.service.MosqueeService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Style;

/**
 * Fenêtre admin « Synchroniser les horaires » : un bouton qui récupère les horaires du mois
 * en cours et du mois suivant depuis l'API, puis les enregistre dans horaires.json.
 * L'appel à internet se fait dans un SwingWorker (arrière-plan) pour ne pas figer l'écran.
 * Ses textes sont dans ce fichier (français, anglais, arabe).
 */
public class SynchroHorairesPanel extends JPanel {

    private static final Color ERREUR = new Color(0xFF6B5B);
    private static final Set<String> ERREURS_CONNUES = Set.of("erreur_droits", "erreur_mosquee", "erreur_ville");

    private static final Map<Langue, Map<String, String>> TEXTES = new EnumMap<>(Langue.class);

    static {
        TEXTES.put(Langue.FR, Map.of(
                "titre", "Synchroniser les horaires",
                "info", "Récupère sur internet (Aladhan) les horaires du mois en cours et du mois suivant, puis les enregistre sur cet ordinateur.",
                "lieu", "Lieu : {0}",
                "bouton", "Synchroniser",
                "encours", "Synchronisation en cours...",
                "ok", "{0} jours enregistrés",
                "erreur_reseau", "Impossible de joindre le service. Les horaires actuels sont conservés.",
                "erreur_ville", "Renseignez la ville de la mosquée affichée.",
                "erreur_mosquee", "Aucune mosquée n'est affichée.",
                "erreur_droits", "Action réservée à l'administrateur."));
        TEXTES.put(Langue.EN, Map.of(
                "titre", "Sync prayer times",
                "info", "Downloads this month's and next month's prayer times from the internet (Aladhan) and saves them on this computer.",
                "lieu", "Place: {0}",
                "bouton", "Synchronize",
                "encours", "Synchronizing...",
                "ok", "{0} days saved",
                "erreur_reseau", "Could not reach the service. The current times are kept.",
                "erreur_ville", "Enter the city of the displayed mosque.",
                "erreur_mosquee", "No mosque is displayed.",
                "erreur_droits", "Reserved for the administrator."));
        TEXTES.put(Langue.AR, Map.of(
                "titre", "مزامنة أوقات الصلاة",
                "info", "تجلب أوقات الصلاة للشهر الحالي والشهر المقبل من الإنترنت (Aladhan) وتحفظها على هذا الحاسوب.",
                "lieu", "المكان : {0}",
                "bouton", "مزامنة",
                "encours", "جارٍ المزامنة...",
                "ok", "تم حفظ {0} يومًا",
                "erreur_reseau", "تعذر الاتصال بالخدمة. تم الاحتفاظ بالأوقات الحالية.",
                "erreur_ville", "أدخل مدينة المسجد المعروض.",
                "erreur_mosquee", "لا يوجد مسجد معروض.",
                "erreur_droits", "هذا الإجراء مخصص للمشرف."));
    }

    private final HoraireSyncService service;

    private final JLabel titre = new JLabel(" ");
    private final JLabel info = new JLabel(" ");
    private final JLabel lieu = new JLabel(" ");
    private final BoutonArrondi bouton = new BoutonArrondi(" ");
    private final JLabel statut = new JLabel(" ");

    private String cleStatut = null;
    private String argStatut = null;
    private boolean statutErreur = false;

    public SynchroHorairesPanel(MosqueeService mosquees) {
        this(new HoraireSyncService(mosquees));
    }

    public SynchroHorairesPanel(HoraireSyncService service) {
        this.service = service;

        setLayout(new GridBagLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        titre.setFont(Style.MOYEN);
        titre.setForeground(Style.TEXTE);
        info.setFont(Style.PETIT);
        info.setForeground(Style.TEXTE);
        lieu.setFont(Style.PETIT);
        lieu.setForeground(Style.OR);
        statut.setFont(Style.PETIT);

        bouton.setPreferredSize(new Dimension(260, 46));
        bouton.addActionListener(e -> synchroniser());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;

        c.gridy = 0; c.insets = new Insets(0, 0, 12, 0); add(titre, c);
        c.gridy = 1; c.insets = new Insets(0, 0, 12, 0); add(info, c);
        c.gridy = 2; c.insets = new Insets(0, 0, 16, 0); add(lieu, c);
        c.gridy = 3; c.fill = GridBagConstraints.NONE; c.insets = new Insets(0, 0, 14, 0); add(bouton, c);
        c.gridy = 4; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(0, 0, 0, 0); add(statut, c);

        appliquerLangue();
        I18n.ajouterEcouteur(this::appliquerLangue);
    }

    // ---------- Action ----------

    private void synchroniser() {
        bouton.setSelected(false);
        bouton.setEnabled(false);
        afficherStatut("encours", null, false);

        new SwingWorker<Integer, Void>() {

            // En arrière-plan : l'interface reste fluide pendant l'appel à internet
            @Override
            protected Integer doInBackground() throws Exception {
                return service.synchroniser();
            }

            // Ensuite, dans le thread de l'interface : on peut modifier les composants
            @Override
            protected void done() {
                try {
                    afficherStatut("ok", String.valueOf(get()), false);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherStatut("erreur_reseau", null, true);
                } catch (ExecutionException e) {
                    afficherStatut(cleErreur(e.getCause()), null, true);
                } finally {
                    bouton.setEnabled(true);
                }
            }
        }.execute();
    }

    private static String cleErreur(Throwable cause) {
        if (cause instanceof IllegalStateException && ERREURS_CONNUES.contains(cause.getMessage())) {
            return cause.getMessage();
        }
        return "erreur_reseau";   // internet coupé, API en panne, réponse illisible...
    }

    // ---------- Affichage ----------

    private void afficherStatut(String cle, String argument, boolean erreur) {
        cleStatut = cle;
        argStatut = argument;
        statutErreur = erreur;
        majStatut();
    }

    private void majStatut() {
        String texte = (cleStatut == null) ? " " : t(cleStatut);
        if (argStatut != null) {
            texte = texte.replace("{0}", argStatut);
        }
        statut.setText(texte);
        statut.setForeground(statutErreur ? ERREUR : Style.OR);
    }

    private void appliquerLangue() {
        applyComponentOrientation(I18n.orientation());

        titre.setText(t("titre"));
        info.setText("<html><body style='width:420px'>" + t("info") + "</body></html>");
        String endroit = service.lieu();
        lieu.setText(endroit == null ? " " : t("lieu").replace("{0}", endroit));
        bouton.setText(t("bouton"));
        majStatut();

        revalidate();
        repaint();
    }

    private static String t(String cle) {
        Map<String, String> textes = TEXTES.get(I18n.getLangue());
        String texte = (textes == null) ? null : textes.get(cle);
        return (texte != null) ? texte : TEXTES.get(Langue.FR).get(cle);
    }
}