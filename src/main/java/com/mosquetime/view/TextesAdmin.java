package com.mosquetime.view;

import com.mosquetime.model.Langue;
import com.mosquetime.util.I18n;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Textes des onglets d'administration (versets, annonces, thèmes) en français, anglais et arabe. */
public final class TextesAdmin {

    private static final Map<Langue, Map<String, String>> TEXTES = new EnumMap<>(Langue.class);

    static {
        TEXTES.put(Langue.FR, paires(
                "onglet.versets", "Versets",
                "onglet.annonces", "Annonces",
                "onglet.themes", "Thèmes",
                "onglet.comptes", "Comptes",
                "acces.refuse", "Accès réservé à l'administrateur : connectez-vous avec le compte administrateur.",
                "titre.versets", "Gestion des versets",
                "titre.annonces", "Gestion des annonces",
                "titre.themes", "Gestion des thèmes",
                "theme", "Thème",
                "verset", "Verset (en arabe)",
                "reference", "Référence",
                "annonce", "Texte de l'annonce",
                "nom", "Nom du thème",
                "ajouter", "Ajouter",
                "modifier", "Modifier",
                "supprimer", "Supprimer",
                "confirmer", "Supprimer l'élément sélectionné ?",
                "ok.ajoute", "Ajouté",
                "ok.modifie", "Modifié",
                "ok.supprime", "Supprimé",
                "erreur.selection", "Sélectionnez d'abord un élément dans la liste",
                "erreur.vide", "Le champ ne doit pas être vide",
                "erreur.existe", "Ce nom existe déjà",
                "erreur.theme_inconnu", "Aucun thème valide : créez d'abord un thème",
                "erreur.theme_utilise", "Ce thème contient des versets : supprimez-les d'abord",
                "erreur.ecriture", "Enregistrement impossible"));

        TEXTES.put(Langue.EN, paires(
                "onglet.versets", "Verses",
                "onglet.annonces", "Announcements",
                "onglet.themes", "Themes",
                "onglet.comptes", "Accounts",
                "acces.refuse", "Administrator only: sign in with the administrator account.",
                "titre.versets", "Manage verses",
                "titre.annonces", "Manage announcements",
                "titre.themes", "Manage themes",
                "theme", "Theme",
                "verset", "Verse (Arabic)",
                "reference", "Reference",
                "annonce", "Announcement text",
                "nom", "Theme name",
                "ajouter", "Add",
                "modifier", "Edit",
                "supprimer", "Delete",
                "confirmer", "Delete the selected item?",
                "ok.ajoute", "Added",
                "ok.modifie", "Updated",
                "ok.supprime", "Deleted",
                "erreur.selection", "Select an item in the list first",
                "erreur.vide", "The field must not be empty",
                "erreur.existe", "This name already exists",
                "erreur.theme_inconnu", "No valid theme: create a theme first",
                "erreur.theme_utilise", "This theme contains verses: delete them first",
                "erreur.ecriture", "Could not save"));

        TEXTES.put(Langue.AR, paires(
                "onglet.versets", "الآيات",
                "onglet.annonces", "الإعلانات",
                "onglet.themes", "المواضيع",
                "onglet.comptes", "الحسابات",
                "acces.refuse", "مخصص للمسؤول : سجّل الدخول بحساب المسؤول.",
                "titre.versets", "إدارة الآيات",
                "titre.annonces", "إدارة الإعلانات",
                "titre.themes", "إدارة المواضيع",
                "theme", "الموضوع",
                "verset", "الآية",
                "reference", "المرجع",
                "annonce", "نص الإعلان",
                "nom", "اسم الموضوع",
                "ajouter", "إضافة",
                "modifier", "تعديل",
                "supprimer", "حذف",
                "confirmer", "هل تريد حذف العنصر المحدد؟",
                "ok.ajoute", "تمت الإضافة",
                "ok.modifie", "تم التعديل",
                "ok.supprime", "تم الحذف",
                "erreur.selection", "اختر عنصرًا من القائمة أولًا",
                "erreur.vide", "لا يجوز ترك الحقل فارغًا",
                "erreur.existe", "هذا الاسم موجود مسبقًا",
                "erreur.theme_inconnu", "لا يوجد موضوع صالح : أنشئ موضوعًا أولًا",
                "erreur.theme_utilise", "هذا الموضوع يحتوي على آيات : احذفها أولًا",
                "erreur.ecriture", "تعذّر الحفظ"));
    }

    private TextesAdmin() {
    }

    // Construit une table à partir de paires « clé, texte, clé, texte, ... »
    private static Map<String, String> paires(String... elements) {
        Map<String, String> table = new HashMap<>();
        for (int i = 0; i < elements.length; i += 2) {
            table.put(elements[i], elements[i + 1]);
        }
        return table;
    }

    // Texte dans la langue courante (repli : français, puis la clé elle-même)
    public static String t(String cle) {
        Map<String, String> textes = TEXTES.get(I18n.getLangue());
        String texte = (textes == null) ? null : textes.get(cle);
        if (texte == null) {
            texte = TEXTES.get(Langue.FR).get(cle);
        }
        return (texte != null) ? texte : cle;
    }
}
