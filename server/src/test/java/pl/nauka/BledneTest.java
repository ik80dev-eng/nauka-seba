package pl.nauka;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.nauka.goal.GoalService.PoolItem;
import pl.nauka.learn.LearnService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BledneTest {
    private static PoolItem p(String set, String q, String a, boolean rev, List<String> wrong) {
        return new PoolItem(set, q + "→" + a, q, List.of(a), wrong, "", rev);
    }

    @Test
    @DisplayName("[R-56] wybór także bez błędnych w materiale: odpowiedzi innych pytań zestawu, w tę samą stronę, bez dobrej")
    void zZestawu() {
        PoolItem kot = p("zw", "kot", "cat", false, List.of()), pies = p("zw", "pies", "dog", false, List.of()),
            krowa = p("zw", "krowa", "cow", false, List.of()), cow = p("zw", "cow", "krowa", true, List.of()),
            cat = p("zw", "cat", "kot", true, List.of()), dog = p("zw", "dog", "pies", true, List.of()),
            inny = p("ow", "jabłko", "apple", false, List.of());
        List<PoolItem> pula = List.of(kot, pies, krowa, cow, cat, dog, inny);
        assertThat(LearnService.bledne(cow, pula)).containsExactly("kot", "pies");
        assertThat(LearnService.bledne(krowa, pula)).containsExactly("cat", "dog");
        assertThat(LearnService.bledne(p("zw", "a", "b", false, List.of("x", "y")), pula)).containsExactly("x", "y");
        assertThat(LearnService.bledne(inny, pula)).containsExactly("cat", "dog", "cow");
    }
}
