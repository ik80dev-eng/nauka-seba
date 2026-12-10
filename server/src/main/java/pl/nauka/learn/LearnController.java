package pl.nauka.learn;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.nauka.app.StudentService;

import java.util.Map;

/**
 * Nauka i test przez REST (R-71) — dla innych klientów niż przeglądarka (aplikacja, konsola, automatyzacja).
 * Uczeń wskazany nagłówkiem X-Student (jak w aplikacjach); bez nagłówka — jedyny uczeń.
 * Przebieg: start → (poznaj → dalej)* → pytanie → odpowiedz → wynik → dalej → … → koniec.
 */
@RestController
@RequestMapping("/api/nauka/{goalId}")
@Tag(name = "Nauka", description = "Runda nauki i test liczone na serwerze, z tymi samymi zasadami co aplikacja „Ćwicz”")
public class LearnController {

    public record Odpowiedz(String odpowiedz) {}

    private final LearnService learn;
    private final StudentService students;

    public LearnController(LearnService learn, StudentService students) {
        this.learn = learn;
        this.students = students;
    }

    @PostMapping("/start")
    @Operation(summary = "Zacznij albo wznów rundę nauki lub test",
        description = "tryb=nauka (domyślnie) albo test. Przerwana runda (14 dni) i test (ten sam dzień) wracają — także zaczęte w przeglądarce. "
            + "Test jest zablokowany (409), dopóki cała pula nie jest poznana, gdy cel tego wymaga.")
    public LearnService.Ekran start(@Parameter(description = "Id ucznia") @RequestHeader(value = StudentService.HEADER, required = false) Long student,
                                    @PathVariable long goalId,
                                    @RequestParam(defaultValue = LearnService.NAUKA) String tryb) {
        return learn.start(students.require(student), goalId, tryb);
    }

    @GetMapping
    @Operation(summary = "Bieżący ekran", description = "Etap: poznaj, pytanie, wynik albo brak (nic nie zaczęte).")
    public LearnService.Ekran current(@RequestHeader(value = StudentService.HEADER, required = false) Long student,
                                      @PathVariable long goalId) {
        return learn.current(students.require(student), goalId);
    }

    @PostMapping("/odpowiedz")
    @Operation(summary = "Odpowiedz na bieżące pytanie",
        description = "Tekst odpowiedzi; przy wyborze — jedna z opcji; przy zegarze — godzina, np. 4:20. "
            + "Zła odpowiedź w nauce: wynik.poprawka = true i trzeba odpowiedzieć jeszcze raz (poprawka nie liczy się do postępu).")
    public LearnService.Ekran answer(@RequestHeader(value = StudentService.HEADER, required = false) Long student,
                                     @PathVariable long goalId, @RequestBody Odpowiedz body) {
        return learn.answer(students.require(student), goalId, body == null ? null : body.odpowiedz());
    }

    @PostMapping("/dalej")
    @Operation(summary = "Dalej", description = "Po „Poznaj” i po wyniku. Gdy runda lub test się kończy — etap koniec z podsumowaniem (sesja zapisana).")
    public LearnService.Ekran next(@RequestHeader(value = StudentService.HEADER, required = false) Long student,
                                   @PathVariable long goalId) {
        return learn.next(students.require(student), goalId);
    }

    @DeleteMapping
    @Operation(summary = "Przerwij", description = "Porzuca rozpoczętą rundę i test bez zapisu sesji (odpowiedzi już udzielone zostają w postępie).")
    public Map<String, Boolean> abandon(@RequestHeader(value = StudentService.HEADER, required = false) Long student,
                                        @PathVariable long goalId) {
        learn.abandon(students.require(student), goalId);
        return Map.of("abandoned", true);
    }
}
