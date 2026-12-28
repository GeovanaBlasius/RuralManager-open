package br.com.ruralmanager.comum;

/** Esconde dado pessoal antes de ir para o log: o log da hospedagem nao e lugar de e-mail de usuario. */
public final class Mascara {

    private Mascara() {
    }

    /** "maria.silva@exemplo.com" vira "m***@exemplo.com". */
    public static String email(String email) {
        if (email == null || email.isBlank()) return "(vazio)";
        int arroba = email.indexOf('@');
        if (arroba <= 0) return "***";
        return email.charAt(0) + "***" + email.substring(arroba);
    }
}
