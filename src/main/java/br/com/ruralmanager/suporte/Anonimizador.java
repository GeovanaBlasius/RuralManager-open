package br.com.ruralmanager.suporte;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tira dados pessoais de um texto antes de ele sair do sistema (por exemplo, virar issue publica).
 * Remove e-mails, links, CPF, CNPJ, CEP, telefones, sequencias longas de numeros e os nomes
 * conhecidos de quem abriu o chamado. Nao e perfeito: por isso chamados que parecem sensiveis
 * nem chegam aqui (ver {@link ClassificadorDeChamado}).
 */
public final class Anonimizador {

    private static final Pattern EMAIL = Pattern.compile("[\\p{L}0-9._%+-]+@[\\p{L}0-9.-]+\\.[\\p{L}]{2,}");
    private static final Pattern LINK = Pattern.compile("(?i)\\b(?:https?://|www\\.)\\S+");
    private static final Pattern CNPJ = Pattern.compile("\\b\\d{2}\\.?\\d{3}\\.?\\d{3}/?\\d{4}-?\\d{2}\\b");
    private static final Pattern CPF = Pattern.compile("\\b\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}\\b");
    private static final Pattern CEP = Pattern.compile("\\b\\d{5}-\\d{3}\\b");
    private static final Pattern TELEFONE = Pattern.compile(
            "(?:\\+?55[\\s-]?)?(?:\\(?\\d{2}\\)?[\\s-]?)?9?\\d{4}[\\s.-]?\\d{4}\\b");
    private static final Pattern NUMERO_LONGO = Pattern.compile("\\d[\\d\\s./-]{5,}\\d");
    /** "@usuario" notificaria alguem no GitHub. */
    private static final Pattern MENCAO = Pattern.compile("@(?=[\\p{L}0-9_-])");

    private Anonimizador() {
    }

    /**
     * @param texto      texto livre do usuario
     * @param conhecidos nomes, e-mails e documentos ligados a quem escreveu; cada palavra de 3 letras
     *                   ou mais de um nome tambem e removida
     */
    public static String limpar(String texto, Collection<String> conhecidos) {
        if (texto == null || texto.isBlank()) {
            return "";
        }
        String t = texto;
        t = EMAIL.matcher(t).replaceAll("[e-mail removido]");
        t = LINK.matcher(t).replaceAll("[link removido]");
        t = CNPJ.matcher(t).replaceAll("[documento removido]");
        t = CPF.matcher(t).replaceAll("[documento removido]");
        t = CEP.matcher(t).replaceAll("[CEP removido]");
        t = TELEFONE.matcher(t).replaceAll("[telefone removido]");
        t = NUMERO_LONGO.matcher(t).replaceAll("[número removido]");
        for (String termo : termos(conhecidos)) {
            t = Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])" + Pattern.quote(termo) + "(?![\\p{L}\\p{N}])")
                    .matcher(t).replaceAll(Matcher.quoteReplacement("[nome removido]"));
        }
        t = MENCAO.matcher(t).replaceAll("@\u200b");
        return t.trim();
    }

    /** Valores inteiros e, dos nomes, cada palavra com 3 letras ou mais; os mais longos primeiro. */
    private static List<String> termos(Collection<String> conhecidos) {
        if (conhecidos == null) {
            return List.of();
        }
        return conhecidos.stream()
                .filter(s -> s != null && !s.isBlank())
                .flatMap(s -> java.util.stream.Stream.concat(
                        java.util.stream.Stream.of(s.trim()),
                        java.util.Arrays.stream(s.trim().split("\\s+")).filter(p -> p.length() >= 3)))
                .map(s -> s.toLowerCase(Locale.ROOT))
                .filter(s -> !PALAVRAS_COMUNS.contains(s))
                .distinct()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .toList();
    }

    /** Partes de nome que tambem sao palavras comuns e nao identificam ninguem sozinhas. */
    private static final java.util.Set<String> PALAVRAS_COMUNS = java.util.Set.of(
            "dos", "das", "de", "da", "do", "e", "sitio", "sítio", "fazenda", "chacara", "chácara");
}
