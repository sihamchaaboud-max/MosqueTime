package com.mosquetime.util;

import static java.util.Map.entry;

import java.util.EnumMap;
import java.util.Map;

import com.mosquetime.model.Langue;

/**
 * Textes de la connexion, du menu et des écrans de l'utilisateur, en français, anglais et arabe.
 * Pour ajouter un texte : la même clé dans les trois langues, puis TextesUtilisateur.t("ma.cle").
 */
public final class TextesUtilisateur {

    private static final Map<Langue, Map<String, String>> TEXTES = new EnumMap<>(Langue.class);

    static {
        TEXTES.put(Langue.FR, Map.ofEntries(
                entry("commun.fermer", "Fermer"),
                entry("auth.titre_connexion", "Connexion"),
                entry("auth.titre_inscription", "Créer un compte"),
                entry("auth.login", "Identifiant"),
                entry("auth.mdp", "Mot de passe"),
                entry("auth.confirmer", "Confirmer le mot de passe"),
                entry("auth.bouton_connexion", "Se connecter"),
                entry("auth.bouton_inscription", "Créer mon compte"),
                entry("auth.lien_inscription", "Pas de compte ? Créer un compte"),
                entry("auth.lien_connexion", "J'ai déjà un compte"),
                entry("auth.premier_compte", "Premier compte : il sera administrateur"),
                entry("auth.erreur_identifiants", "Identifiant ou mot de passe incorrect"),
                entry("auth.erreur_bloque", "Trop d'essais. Réessayez dans {0} secondes"),
                entry("auth.erreur_desactive", "Ce compte est désactivé"),
                entry("auth.erreur_login", "L'identifiant doit avoir de 3 à 20 caractères (lettres, chiffres, . _ -)"),
                entry("auth.erreur_mdp_court", "Le mot de passe doit avoir au moins 6 caractères"),
                entry("auth.erreur_mdp_diff", "Les mots de passe ne sont pas identiques"),
                entry("auth.erreur_existe", "Cet identifiant existe déjà"),
                entry("auth.erreur_ecriture", "Enregistrement impossible"),
                entry("auth.erreur_droits", "Action réservée à l'administrateur"),
                entry("auth.erreur_un_seul_admin", "Il n'y a qu'un seul administrateur : on ne peut pas en promouvoir un autre"),
                entry("auth.erreur_connexion", "Connectez-vous d'abord"),
                entry("auth.erreur_introuvable", "Compte introuvable"),
                entry("auth.erreur_soi", "Vous ne pouvez pas modifier votre propre compte ici"),
                entry("menu.titre", "Menu"),
                entry("menu.compte", "Compte"),
                entry("menu.versets", "Tous les versets"),
                entry("menu.mosquees", "Mosquées"),
                entry("menu.langue", "Langue"),
                entry("menu.son", "Son de l'adhan"),
                entry("menu.fond", "Fond d'écran"),
                entry("menu.mon_compte", "Mon compte"),
                entry("menu.deconnexion", "Se déconnecter"),
                entry("menu.attente", "Temps d'attente (iqama)"),
                entry("menu.comptes", "Gérer les comptes"),
                entry("compte.titre", "Mon compte"),
                entry("compte.identifiant", "Identifiant : {0}"),
                entry("compte.role", "Rôle : {0}"),
                entry("compte.role_UTILISATEUR", "Utilisateur"),
                entry("compte.role_ADMIN", "Administrateur"),
                entry("compte.changer_mdp", "Changer le mot de passe"),
                entry("compte.ancien", "Mot de passe actuel"),
                entry("compte.nouveau", "Nouveau mot de passe"),
                entry("compte.confirmer", "Confirmer le nouveau mot de passe"),
                entry("compte.valider", "Modifier"),
                entry("compte.enregistre", "Mot de passe modifié"),
                entry("compte.erreur_ancien", "Mot de passe actuel incorrect"),
                entry("mosquees.titre", "Mosquées"),
                entry("mosquees.afficher", "Afficher cette mosquée"),
                entry("mosquees.vide", "Aucune mosquée"),
                entry("comptes.titre", "Gestion des comptes"),
                entry("comptes.passer_admin", "Passer administrateur"),
                entry("comptes.passer_utilisateur", "Passer utilisateur"),
                entry("comptes.desactiver", "Désactiver"),
                entry("comptes.activer", "Activer"),
                entry("comptes.actif", "actif"),
                entry("comptes.inactif", "désactivé"),
                entry("son.titre", "Son de l'adhan"),
                entry("son.defaut", "Adhan par défaut"),
                entry("son.ecouter", "Écouter"),
                entry("son.arreter", "Arrêter"),
                entry("son.enregistre", "Enregistré"),
                entry("langue.titre", "Langue")));

        TEXTES.put(Langue.EN, Map.ofEntries(
                entry("commun.fermer", "Close"),
                entry("auth.titre_connexion", "Sign in"),
                entry("auth.titre_inscription", "Create an account"),
                entry("auth.login", "Username"),
                entry("auth.mdp", "Password"),
                entry("auth.confirmer", "Confirm the password"),
                entry("auth.bouton_connexion", "Sign in"),
                entry("auth.bouton_inscription", "Create my account"),
                entry("auth.lien_inscription", "No account? Create one"),
                entry("auth.lien_connexion", "I already have an account"),
                entry("auth.premier_compte", "First account: it will be the administrator"),
                entry("auth.erreur_identifiants", "Incorrect username or password"),
                entry("auth.erreur_bloque", "Too many attempts. Try again in {0} seconds"),
                entry("auth.erreur_desactive", "This account is disabled"),
                entry("auth.erreur_login", "The username must have 3 to 20 characters (letters, digits, . _ -)"),
                entry("auth.erreur_mdp_court", "The password must have at least 6 characters"),
                entry("auth.erreur_mdp_diff", "The passwords do not match"),
                entry("auth.erreur_existe", "This username already exists"),
                entry("auth.erreur_ecriture", "Could not save"),
                entry("auth.erreur_droits", "Action reserved to the administrator"),
                entry("auth.erreur_un_seul_admin", "There is only one administrator: no other account can be promoted"),
                entry("auth.erreur_connexion", "Sign in first"),
                entry("auth.erreur_introuvable", "Account not found"),
                entry("auth.erreur_soi", "You cannot change your own account here"),
                entry("menu.titre", "Menu"),
                entry("menu.compte", "Account"),
                entry("menu.versets", "All verses"),
                entry("menu.mosquees", "Mosques"),
                entry("menu.langue", "Language"),
                entry("menu.son", "Adhan sound"),
                entry("menu.fond", "Background"),
                entry("menu.mon_compte", "My account"),
                entry("menu.deconnexion", "Sign out"),
                entry("menu.attente", "Waiting time (iqama)"),
                entry("menu.comptes", "Manage accounts"),
                entry("compte.titre", "My account"),
                entry("compte.identifiant", "Username: {0}"),
                entry("compte.role", "Role: {0}"),
                entry("compte.role_UTILISATEUR", "User"),
                entry("compte.role_ADMIN", "Administrator"),
                entry("compte.changer_mdp", "Change the password"),
                entry("compte.ancien", "Current password"),
                entry("compte.nouveau", "New password"),
                entry("compte.confirmer", "Confirm the new password"),
                entry("compte.valider", "Change"),
                entry("compte.enregistre", "Password changed"),
                entry("compte.erreur_ancien", "Current password is incorrect"),
                entry("mosquees.titre", "Mosques"),
                entry("mosquees.afficher", "Show this mosque"),
                entry("mosquees.vide", "No mosque"),
                entry("comptes.titre", "Account management"),
                entry("comptes.passer_admin", "Make administrator"),
                entry("comptes.passer_utilisateur", "Make user"),
                entry("comptes.desactiver", "Disable"),
                entry("comptes.activer", "Enable"),
                entry("comptes.actif", "active"),
                entry("comptes.inactif", "disabled"),
                entry("son.titre", "Adhan sound"),
                entry("son.defaut", "Default adhan"),
                entry("son.ecouter", "Play"),
                entry("son.arreter", "Stop"),
                entry("son.enregistre", "Saved"),
                entry("langue.titre", "Language")));

        TEXTES.put(Langue.AR, Map.ofEntries(
                entry("commun.fermer", "إغلاق"),
                entry("auth.titre_connexion", "تسجيل الدخول"),
                entry("auth.titre_inscription", "إنشاء حساب"),
                entry("auth.login", "اسم المستخدم"),
                entry("auth.mdp", "كلمة المرور"),
                entry("auth.confirmer", "تأكيد كلمة المرور"),
                entry("auth.bouton_connexion", "دخول"),
                entry("auth.bouton_inscription", "إنشاء حسابي"),
                entry("auth.lien_inscription", "ليس لديك حساب؟ أنشئ حسابا"),
                entry("auth.lien_connexion", "لدي حساب بالفعل"),
                entry("auth.premier_compte", "الحساب الأول سيكون مسؤولا"),
                entry("auth.erreur_identifiants", "اسم المستخدم أو كلمة المرور غير صحيحة"),
                entry("auth.erreur_bloque", "محاولات كثيرة. أعد المحاولة بعد {0} ثانية"),
                entry("auth.erreur_desactive", "هذا الحساب معطل"),
                entry("auth.erreur_login", "يجب أن يتكون اسم المستخدم من 3 إلى 20 حرفا (حروف أو أرقام أو . _ -)"),
                entry("auth.erreur_mdp_court", "يجب ألا تقل كلمة المرور عن 6 أحرف"),
                entry("auth.erreur_mdp_diff", "كلمتا المرور غير متطابقتين"),
                entry("auth.erreur_existe", "اسم المستخدم موجود بالفعل"),
                entry("auth.erreur_ecriture", "تعذر الحفظ"),
                entry("auth.erreur_droits", "إجراء مخصص للمسؤول"),
                entry("auth.erreur_un_seul_admin", "يوجد مسؤول واحد فقط : لا يمكن ترقية حساب آخر"),
                entry("auth.erreur_connexion", "سجّل الدخول أولا"),
                entry("auth.erreur_introuvable", "الحساب غير موجود"),
                entry("auth.erreur_soi", "لا يمكنك تعديل حسابك من هنا"),
                entry("menu.titre", "القائمة"),
                entry("menu.compte", "الحساب"),
                entry("menu.versets", "جميع الآيات"),
                entry("menu.mosquees", "المساجد"),
                entry("menu.langue", "اللغة"),
                entry("menu.son", "صوت الأذان"),
                entry("menu.fond", "الخلفية"),
                entry("menu.mon_compte", "حسابي"),
                entry("menu.deconnexion", "تسجيل الخروج"),
                entry("menu.attente", "مدة الانتظار (الإقامة)"),
                entry("menu.comptes", "إدارة الحسابات"),
                entry("compte.titre", "حسابي"),
                entry("compte.identifiant", "اسم المستخدم : {0}"),
                entry("compte.role", "الدور : {0}"),
                entry("compte.role_UTILISATEUR", "مستخدم"),
                entry("compte.role_ADMIN", "مسؤول"),
                entry("compte.changer_mdp", "تغيير كلمة المرور"),
                entry("compte.ancien", "كلمة المرور الحالية"),
                entry("compte.nouveau", "كلمة المرور الجديدة"),
                entry("compte.confirmer", "تأكيد كلمة المرور الجديدة"),
                entry("compte.valider", "تعديل"),
                entry("compte.enregistre", "تم تغيير كلمة المرور"),
                entry("compte.erreur_ancien", "كلمة المرور الحالية غير صحيحة"),
                entry("mosquees.titre", "المساجد"),
                entry("mosquees.afficher", "عرض هذا المسجد"),
                entry("mosquees.vide", "لا توجد مساجد"),
                entry("comptes.titre", "إدارة الحسابات"),
                entry("comptes.passer_admin", "ترقية إلى مسؤول"),
                entry("comptes.passer_utilisateur", "تحويل إلى مستخدم"),
                entry("comptes.desactiver", "تعطيل"),
                entry("comptes.activer", "تفعيل"),
                entry("comptes.actif", "نشط"),
                entry("comptes.inactif", "معطل"),
                entry("son.titre", "صوت الأذان"),
                entry("son.defaut", "الأذان الافتراضي"),
                entry("son.ecouter", "استماع"),
                entry("son.arreter", "إيقاف"),
                entry("son.enregistre", "تم الحفظ"),
                entry("langue.titre", "اللغة")));
    }

    private TextesUtilisateur() {
    }

    // Texte dans la langue courante (repli : français, puis la clé entre !...! pour voir l'oubli)
    public static String t(String cle) {
        String texte = TEXTES.get(I18n.getLangue()).get(cle);
        if (texte == null) {
            texte = TEXTES.get(Langue.FR).get(cle);
        }
        return (texte != null) ? texte : "!" + cle + "!";
    }

    // Remplace {0}, {1}... par les arguments
    public static String t(String cle, Object... arguments) {
        String texte = t(cle);
        for (int i = 0; i < arguments.length; i++) {
            texte = texte.replace("{" + i + "}", String.valueOf(arguments[i]));
        }
        return texte;
    }

    // Les clés d'une langue (pour vérifier que les trois langues sont complètes)
    public static java.util.Set<String> cles(Langue langue) {
        return TEXTES.get(langue).keySet();
    }
}
