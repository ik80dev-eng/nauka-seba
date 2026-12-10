package pl.nauka.learn;

import pl.nauka.goal.GoalService;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sprawdzanie odpowiedzi jak w aplikacji „Ćwicz” (R-56, R-67), żeby API i przeglądarka oceniały tak samo.
 * Zawsze: odstępy i apostrofy, liczby 2 500 = 2500, 1,5 = 1.5, godziny 03:15 = 3.15 = 3:15.
 * Z ustawień celu: wielkość liter, znaki na końcu, odpowiedź bez polskich liter, jedna literówka.
 * Pytanie „ustaw zegar” ([ustaw]) porównuje godzinę na tarczy 12-godzinnej (16:20 = 4:20).
 */
public final class AnswerCheck {

    private static final String SPACE = "[\\s\\u00a0\\u2000-\\u200b\\u202f\\u3000]";
    private static final Pattern SPACES = Pattern.compile(SPACE + "+");
    private static final Pattern QUOTES = Pattern.compile("[’`´]");
    private static final Pattern TRAILING_PUNCT = Pattern.compile("[.!?,;:]+$");
    private static final Pattern THOUSANDS = Pattern.compile("(\\d)" + SPACE + "+(?=\\d{3}\\b)");
    private static final Pattern DECIMAL_COMMA = Pattern.compile("(\\d),(?=\\d)");
    private static final Pattern CLOCK = Pattern.compile("^0?(\\d{1,2})\\s*[:.]\\s*(\\d{2})$");
    private static final Pattern DIAL = Pattern.compile("^\\s*0?(\\d{1,2})\\s*[:.]\\s*(\\d{2})\\s*$");
    /** Pytanie, w którym uczeń ustawia wskazówki zegara (R-67). */
    public static final Pattern SET_CLOCK = Pattern.compile("\\[ustaw(?: (\\d{1,2}):(\\d{2}))?\\]");

    private final boolean ignoreCase, ignorePunct, acceptNoPolish, allowTypo;

    public AnswerCheck(GoalService.Options o) {
        this.ignoreCase = !Boolean.FALSE.equals(o.ignoreCase());
        this.ignorePunct = !Boolean.FALSE.equals(o.ignorePunct());
        this.acceptNoPolish = !Boolean.FALSE.equals(o.acceptNoPolish());
        this.allowTypo = Boolean.TRUE.equals(o.allowTypo());
    }

    public static boolean isSetClock(String question) {
        return SET_CLOCK.matcher(question).find();
    }

    /** Czy odpowiedź jest dobra. */
    public boolean isRight(String question, List<String> answers, String value) {
        if (isSetClock(question)) {
            Integer v = dial(value);
            return v != null && answers.stream().anyMatch(a -> v.equals(dial(a)));
        }
        return answers.stream().anyMatch(a -> same(a, value));
    }

    /** Dobra, ale napisana inaczej niż wzór (bez polskich liter, z literówką) → poprawna pisownia; inaczej null. */
    public String spelling(String question, List<String> answers, String value) {
        if (isSetClock(question) || answers.stream().anyMatch(a -> exact(a, value))) return null;
        return answers.stream().filter(a -> same(a, value)).findFirst().orElse(answers.get(0));
    }

    /** Podpowiedź, gdy odpowiedź odrzuciło tylko ustawienie rodzica (jak „Prawie!” w aplikacji); inaczej null. */
    public String almost(List<String> answers, String value) {
        for (String a : answers) {
            if (!ignoreCase && lo(a).equals(lo(value))) return "Prawie! Zwróć uwagę na wielkie i małe litery.";
            if (!ignorePunct && noPunct(lo(a)).equals(noPunct(lo(value)))) return "Prawie! Zwróć uwagę na znak na końcu.";
            if (!acceptNoPolish && strip(lo(a)).equals(strip(lo(value)))) return "Prawie! Zwróć uwagę na polskie litery.";
        }
        return null;
    }

    boolean same(String a, String v) {
        if (exact(a, v)) return true;
        if (acceptNoPolish && bare(a).equals(bare(v))) return true;
        return allowTypo && (acceptNoPolish ? oneTypo(bare(a), bare(v)) : oneTypo(canon(a), canon(v)));
    }

    boolean exact(String a, String v) {
        if (canon(a).equals(canon(v))) return true;
        String ca = clockOf(a);
        return a.contains(":") && ca != null && ca.equals(clockOf(v));
    }

    String normA(String s) {
        String t = SPACES.matcher(QUOTES.matcher(s).replaceAll("'")).replaceAll(" ").trim();
        if (ignoreCase) t = t.toLowerCase(Locale.ROOT);
        if (ignorePunct) t = TRAILING_PUNCT.matcher(t).replaceAll("").trim();
        return t;
    }

    String canon(String s) {
        return DECIMAL_COMMA.matcher(THOUSANDS.matcher(normA(s)).replaceAll("$1")).replaceAll("$1.");
    }

    String bare(String s) {
        return Normalizer.normalize(canon(s), Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace('ł', 'l');
    }

    private static String lo(String s) {
        return SPACES.matcher(s.toLowerCase(Locale.ROOT)).replaceAll(" ").trim();
    }

    private static String noPunct(String s) {
        return TRAILING_PUNCT.matcher(s).replaceAll("").trim();
    }

    private static String strip(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace('ł', 'l').replace('Ł', 'L');
    }

    static String clockOf(String s) {
        String n = TRAILING_PUNCT.matcher(SPACES.matcher(QUOTES.matcher(s.toLowerCase(Locale.ROOT)).replaceAll("'")).replaceAll(" ")).replaceAll("").trim();
        Matcher m = CLOCK.matcher(n);
        return m.matches() ? Integer.parseInt(m.group(1)) + ":" + m.group(2) : null;
    }

    /** Minuty na tarczy 12-godzinnej: „16:20” → 260; null, gdy to nie godzina. */
    static Integer dial(String s) {
        Matcher m = DIAL.matcher(s);
        return m.matches() ? (Integer.parseInt(m.group(1)) % 12) * 60 + Integer.parseInt(m.group(2)) % 60 : null;
    }

    /** Odległość edycyjna ≤ 1: jedna litera inna, brakująca, nadmiarowa albo dwie sąsiednie zamienione. */
    static boolean oneTypo(String a, String b) {
        if (a.equals(b)) return true;
        if (Math.abs(a.length() - b.length()) > 1 || Math.min(a.length(), b.length()) < 4) return false;
        int i = 0;
        while (i < a.length() && i < b.length() && a.charAt(i) == b.charAt(i)) i++;
        if (a.length() == b.length()) {
            if (a.substring(i + 1).equals(b.substring(i + 1))) return true;
            return i + 1 < a.length() && a.charAt(i) == b.charAt(i + 1) && a.charAt(i + 1) == b.charAt(i)
                && a.substring(i + 2).equals(b.substring(i + 2));
        }
        return a.length() > b.length() ? a.substring(i + 1).equals(b.substring(i)) : a.substring(i).equals(b.substring(i + 1));
    }
}
