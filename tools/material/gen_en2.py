"""Angielski: phrasal verbs, conditionals, czasy na osi, słownictwo IT/AI, słowa o podobnej wymowie.

Uruchom: python3 tools/material/gen_en2.py — nadpisuje swoje zestawy w material/ (pozostałych nie rusza)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import lib
import json, sys, random, shutil, os
random.seed(11)
BAD = set(",/|;=")
def L(q, ans, wrong=(), hint=""):
    ans = ans if isinstance(ans, list) else [ans]
    fix = lambda x: x.replace(" / ", " albo ").replace("/", " albo ").replace(", ", " albo ")
    ans = [fix(x) for x in ans]
    wrong = [w for w in dict.fromkeys(fix(x) for x in wrong) if w not in ans][:3]
    for x in ans + wrong: assert x and not (set(x) & BAD), x
    assert " = " not in q and "=" not in q and ";" not in q and "|" not in q, q
    hint = hint.replace(" = ", " – ")
    assert ";" not in hint and "=" not in hint and "|" not in hint, hint
    s = q + " = " + " / ".join(ans)
    if wrong: s += " | " + ", ".join(wrong)
    if hint: s += " ; " + hint
    return s

# ================= 1. Phrasal verbs w zdaniach =================
# (zdanie z ___, odpowiedź, błędne, podpowiedź)
pvz = [
 ("Please ___ the light. It's too dark here.", "turn on", ["turn off", "turn up", "put on"], "turn on = włączyć"),
 ("Don't forget to ___ the TV before you go to bed.", "turn off", ["turn on", "turn up", "take off"], "turn off = wyłączyć"),
 ("I can't hear the music. Can you ___ the volume?", "turn up", ["turn down", "turn off", "look up"], "turn up = podgłośnić"),
 ("Tom said he would come, but he didn't ___ until ten.", "turn up", ["turn on", "turn off", "give up"], "turn up = pojawić się, przyjść (inne znaczenie!)"),
 ("The music is too loud. Please ___ the volume.", "turn down", ["turn up", "turn off", "put down"], "turn down = ściszyć"),
 ("She ___ the job offer because it was too far away.", "turned down", ["turned up", "turned on", "put down"], "turn down = odrzucić propozycję (inne znaczenie)"),
 ("It's cold outside. ___ your jacket.", "Put on", ["Take off", "Put off", "Turn on"], "put on = założyć (ubranie)"),
 ("Please ___ your shoes before you come in.", "take off", ["put on", "take out", "turn off"], "take off = zdjąć (ubranie)"),
 ("The plane will ___ in ten minutes.", "take off", ["take out", "get off", "set up"], "take off = wystartować (samolot) — inne znaczenie"),
 ("We had to ___ the picnic because of the rain.", "put off", ["put on", "call on", "give up"], "put off = przełożyć na później"),
 ("I'm ___ my glasses. Have you seen them?", "looking for", ["looking after", "looking up", "looking at"], "look for = szukać"),
 ("Can you ___ my cat while I'm on holiday?", "look after", ["look for", "look up", "look into"], "look after = opiekować się"),
 ("If you don't know a word, ___ the word in a dictionary.", "look up", ["look for", "look after", "pick up"], "look up = sprawdzić (w słowniku)"),
 ("I'm ___ to the holidays!", "looking forward", ["looking for", "looking after", "looking up"], "look forward to = cieszyć się na coś, nie móc się doczekać"),
 ("Don't ___! You can solve this puzzle.", "give up", ["give back", "give in", "get up"], "give up = poddać się"),
 ("My dad ___ smoking last year.", "gave up", ["gave back", "gave away", "got up"], "give up = rzucić (nałóg), przestać"),
 ("Please ___ my book when you finish reading it.", "give back", ["give up", "give away", "take back"], "give back = oddać"),
 ("I usually ___ at seven o'clock and have breakfast.", "get up", ["wake up", "get on", "give up"], "get up = wstać (z łóżka)"),
 ("My alarm clock didn't ring and I didn't ___ on time.", "wake up", ["get on", "look up", "turn up"], "wake up = obudzić się"),
 ("Hurry! ___ the bus, it's leaving!", "Get on", ["Get off", "Get up", "Go on"], "get on = wsiąść (do autobusu, pociągu)"),
 ("We ___ the train at the last station.", "got off", ["got on", "got up", "took off"], "get off = wysiąść"),
 ("Do you ___ with your sister?", "get on", ["get off", "get up", "go on"], "get on with sb = dogadywać się z kimś — inne znaczenie"),
 ("I'll ___ the kids from school at three.", "pick up", ["pick out", "put up", "look up"], "pick up = odebrać kogoś"),
 ("Can you ___ that paper from the floor?", "pick up", ["put down", "take off", "look up"], "pick up = podnieść"),
 ("He ___ some Spanish words on holiday.", "picked up", ["put up", "looked for", "gave up"], "pick up = złapać, nauczyć się mimochodem — trzecie znaczenie"),
 ("We have ___ milk. Can you buy some?", "run out of", ["run into", "run away", "look out"], "run out of = skończyć się (zapas)"),
 ("I ___ my teacher at the supermarket yesterday.", "ran into", ["ran out of", "ran away", "looked after"], "run into = wpaść na kogoś, spotkać przypadkiem"),
 ("The dog ___ when it saw the big cat.", "ran away", ["ran into", "ran out", "went on"], "run away = uciec"),
 ("Our car ___ on the way to the mountains.", "broke down", ["broke up", "put down", "fell over"], "break down = zepsuć się (maszyna)"),
 ("Anna and Mark ___ after two years together.", "broke up", ["broke down", "made up", "gave up"], "break up = rozstać się"),
 ("They had a fight, but they ___ the next day.", "made up", ["broke up", "made out", "gave up"], "make up = pogodzić się"),
 ("That story isn't true. He ___ the whole story.", "made up", ["broke down", "gave up", "picked up"], "make up = zmyślić, wymyślić"),
 ("___ the new words in your notebook.", "Write down", ["Write up", "Put down", "Look up"], "write down = zapisać"),
 ("Please ___ this form with your name and address.", "fill in", ["fill up", "find out", "write up"], "fill in = wypełnić (formularz)"),
 ("Let's ___ the tank before the long trip.", "fill up", ["fill in", "set up", "pick up"], "fill up = zatankować do pełna, napełnić"),
 ("I want to ___ what happened.", "find out", ["fill in", "look after", "work out"], "find out = dowiedzieć się"),
 ("I can't ___ the answer to this maths problem.", "work out", ["find in", "turn out", "look after"], "work out = rozwiązać, rozgryźć"),
 ("My mum ___ at the gym three times a week.", "works out", ["works up", "turns out", "gets on"], "work out = ćwiczyć (trening) — inne znaczenie"),
 ("___! A car is coming!", "Look out", ["Look up", "Look for", "Go out"], "look out = uważaj!"),
 ("Let's ___ and play in the park.", "go out", ["go off", "go on", "come out"], "go out = wyjść (z domu)"),
 ("Sorry for interrupting. Please ___.", "go on", ["go out", "go off", "give up"], "go on = kontynuować, mów dalej"),
 ("The alarm ___ at six in the morning.", "went off", ["went on", "went out", "turned up"], "go off = zadzwonić, włączyć się (alarm)"),
 ("Dad will ___ home from work at five.", "come back", ["come in", "go back", "come out"], "come back = wrócić"),
 ("Knock before you ___ to my room.", "come in", ["come back", "go out", "come on"], "come in = wejść"),
 ("___! You can run faster!", "Come on", ["Come in", "Go off", "Calm down"], "come on = no dalej! dawaj!"),
 ("I want to be a doctor when I ___.", "grow up", ["get up", "give up", "set up"], "grow up = dorosnąć"),
 ("My grandparents ___ five children on a farm.", "brought up", ["grew up", "picked up", "gave up"], "bring up = wychowywać"),
 ("The match was ___ because of the storm.", "called off", ["called up", "put on", "set off"], "call off = odwołać"),
 ("We ___ early in the morning to catch the plane.", "set off", ["set up", "took on", "got off"], "set off = wyruszyć"),
 ("They ___ a new company in Kraków.", "set up", ["set off", "put off", "look up"], "set up = założyć (firmę), skonfigurować"),
 ("___! Take a deep breath.", "Calm down", ["Hurry up", "Come on", "Give up"], "calm down = uspokój się"),
 ("___! We're going to be late!", "Hurry up", ["Calm down", "Slow down", "Look out"], "hurry up = pośpiesz się"),
 ("Can I ___ these jeans before I buy them?", "try on", ["put off", "take on", "try out"], "try on = przymierzyć"),
 ("It's your turn to ___ the rubbish.", "take out", ["take off", "put on", "turn off"], "take out = wynieść (śmieci)"),
 ("Don't ___ that box. It's still useful.", "throw away", ["throw up", "give back", "put away"], "throw away = wyrzucić"),
 ("Please ___ your toys after playing.", "put away", ["throw away", "put off", "take off"], "put away = odłożyć na miejsce, sprzątnąć"),
 ("I ___ an old photo of my mum in the drawer.", "came across", ["came back", "ran out of", "looked after"], "come across = natknąć się, znaleźć przypadkiem"),
 ("She ___ the same old dress every year.", "wears out", ["wears off", "puts away", "takes out"], "wear out = zniszczyć noszeniem"),
 ("Let's ___ at Jake's house after school.", "hang out", ["hang up", "hang on", "go off"], "hang out = spędzać czas, kumplować się"),
 ("He got angry and ___ the phone.", "hung up", ["hung out", "picked out", "turned up"], "hang up = rozłączyć się"),
 ("___ a minute, I'm coming!", "Hang on", ["Hang up", "Go off", "Get on"], "hang on = poczekaj chwilę"),
]
pv_sent = [L(q, a, w, h) for q, a, w, h in pvz]

# znaczenia: angielski → polski
pvm = [("give up", "poddać się"), ("turn on", "włączyć"), ("turn off", "wyłączyć"), ("put on", "założyć ubranie"),
       ("take off", "zdjąć ubranie / wystartować"), ("look for", "szukać"), ("look after", "opiekować się"),
       ("look up", "sprawdzić w słowniku"), ("get up", "wstać z łóżka"), ("wake up", "obudzić się"), ("get on", "wsiąść"),
       ("get off", "wysiąść"), ("pick up", "podnieść / odebrać kogoś"), ("run out of", "wyczerpać zapas"),
       ("run into", "spotkać przypadkiem"), ("break down", "zepsuć się"), ("break up", "rozstać się"), ("make up", "pogodzić się / zmyślić"),
       ("write down", "zapisać"), ("fill in", "wypełnić formularz"), ("find out", "dowiedzieć się"), ("work out", "rozwiązać / ćwiczyć"),
       ("look out", "uważać"), ("go on", "kontynuować"), ("come back", "wrócić"), ("grow up", "dorosnąć"), ("bring up", "wychowywać"),
       ("call off", "odwołać"), ("set off", "wyruszyć"), ("put off", "przełożyć na później"), ("calm down", "uspokoić się"),
       ("hurry up", "pośpieszyć się"), ("try on", "przymierzyć"), ("throw away", "wyrzucić"), ("hang out", "spędzać czas razem"),
       ("hang up", "rozłączyć się"), ("look forward to", "cieszyć się na coś"), ("give back", "oddać"), ("come across", "natknąć się"),
       ("turn down", "ściszyć / odrzucić")]
pl_all = [p for _, p in pvm]
en_all = [e for e, _ in pvm]
pv_mean = [L(f"„{p}” — po angielsku?".replace(" / ", " albo "), e, random.sample([x for x in en_all if x != e], 3), f"{e} = {p}") for e, p in pvm]

# ================= 2. Phrasal verbs z obrazkami =================
pvo = [
 ("23f0", "Ring, ring! It's seven o'clock. Time to ___!", "wake up", ["give up", "go out", "sit down"], "wake up = obudzić się"),
 ("1f4a1", "It's dark. Please ___ the light.", "turn on", ["turn off", "take off", "give up"], "turn on = włączyć"),
 ("1f4f4", "We're in the cinema. Please ___ your phone.", "turn off", ["turn on", "pick up", "turn up"], "turn off = wyłączyć"),
 ("1f9e5", "It's freezing! ___ your coat.", "Put on", ["Take off", "Throw away", "Look for"], "put on = założyć"),
 ("1f45f", "Please ___ your shoes at the door.", "take off", ["put on", "try on", "pick up"], "take off = zdjąć"),
 ("2708", "The plane is going to ___ now.", "take off", ["get off", "put on", "sit down"], "take off = wystartować"),
 ("1f50d", "Where are my keys? I'm ___ them.", "looking for", ["looking after", "giving up", "turning on"], "look for = szukać"),
 ("1f476", "Grandma ___ the baby when Mum is at work.", "looks after", ["looks for", "picks up", "gives up"], "look after = opiekować się"),
 ("1f3f3", "Don't ___! Try again!", "give up", ["wake up", "turn on", "come back"], "give up = poddać się"),
 ("1fa91", "Please ___ on the chair.", "sit down", ["stand up", "get off", "take off"], "sit down = usiąść"),
 ("1f9cd", "___ when the teacher comes in.", "Stand up", ["Sit down", "Calm down", "Give up"], "stand up = wstać (z krzesła)"),
 ("1f4de", "The phone is ringing. Can you ___ ?", "pick up", ["hang out", "put on", "give back"], "pick up = odebrać (telefon), podnieść"),
 ("1f5d1", "___ the old banana skin.", "Throw away", ["Put on", "Pick up", "Look after"], "throw away = wyrzucić"),
 ("1f9f9", "Your room is a mess! ___ it now.", "Clean up", ["Wake up", "Give up", "Turn up"], "clean up = posprzątać"),
 ("270d", "___ your phone number, please.", "Write down", ["Turn down", "Sit down", "Calm down"], "write down = zapisać"),
 ("1f4dd", "Please ___ this form.", "fill in", ["find out", "give up", "turn off"], "fill in = wypełnić"),
 ("1f6aa", "It's sunny! Let's ___ and play.", "go out", ["come in", "sit down", "give up"], "go out = wyjść"),
 ("1f519", "Wait for me. I'll ___ in five minutes.", "come back", ["take off", "go out", "give up"], "come back = wrócić"),
 ("1f697", "Oh no! Our car ___ on the motorway.", "broke down", ["broke up", "sat down", "took off"], "break down = zepsuć się"),
 ("1f95b", "There's no milk. We've ___ milk.", "run out of", ["run into", "looked for", "picked up"], "run out of = skończył się zapas"),
 ("1f331", "I want to be a pilot when I ___.", "grow up", ["get up", "pick up", "give up"], "grow up = dorosnąć"),
 ("1f68c", "Quick! ___ the bus!", "Get on", ["Get off", "Take off", "Put on"], "get on = wsiąść"),
 ("1f68f", "This is our stop. Let's ___.", "get off", ["get on", "put on", "sit down"], "get off = wysiąść"),
 ("1f915", "He slipped on the ice and ___.", "fell over", ["got up", "came back", "turned on"], "fall over = przewrócić się"),
 ("1f3c3", "___! The train is leaving!", "Hurry up", ["Calm down", "Sit down", "Give up"], "hurry up = pośpiesz się"),
 ("1f9d8", "___ and breathe slowly.", "Calm down", ["Hurry up", "Wake up", "Turn up"], "calm down = uspokój się"),
 ("1f50a", "I can't hear it. ___ the music!", "Turn up", ["Turn down", "Turn off", "Take off"], "turn up = podgłośnij"),
 ("1f509", "It's too loud! ___ the TV, please.", "Turn down", ["Turn up", "Put on", "Pick up"], "turn down = ścisz"),
 ("1f575", "Let's ___ who ate the cake!", "find out", ["fill in", "take off", "look after"], "find out = dowiedzieć się"),
 ("1f457", "Can I ___ this dress, please?", "try on", ["take off", "throw away", "look for"], "try on = przymierzyć"),
 ("1f3cb", "My brother ___ at the gym every day.", "works out", ["gives up", "falls over", "wakes up"], "work out = ćwiczyć"),
]
pv_pics = [L(f"[obraz ang/{e}.svg] {q}", a, w, h) for e, q, a, w, h in pvo]
PV_EMOJI = [e for e, *_ in pvo]

# ================= 3. Zdania warunkowe =================
def C(n, q, a, w, h): return L(f"[warunek {n}] {q}", a, w, h)
c0 = [
 ("If you heat ice, it ___.", "melts", ["will melt", "melted", "would melt"], "fakt: lód się topi zawsze"),
 ("If you mix red and white, you ___ pink.", "get", ["will get", "got", "would get"], "fakt: zawsze tak wychodzi"),
 ("Water ___ if you heat it to 100 degrees.", "boils", ["will boil", "boiled", "would boil"], "prawo natury"),
 ("If it rains, the grass ___ wet.", "gets", ["will get", "got", "would get"], "zawsze tak jest"),
 ("If you don't water plants, they ___.", "die", ["will die", "died", "would die"], "fakt"),
 ("If I eat too much, I ___ sick.", "feel", ["will feel", "felt", "would feel"], "zawsze tak mam — nawyk, fakt"),
 ("If you press this button, the light ___ on.", "goes", ["will go", "went", "would go"], "tak działa urządzenie"),
 ("Plants ___ if they get no sun.", "die", ["will die", "would die", "died"], "fakt"),
 ("If you ___ 2 and 2, you get 4.", "add", ["will add", "added", "would add"], "If + Present Simple"),
 ("If my cat is hungry, it ___ loudly.", "meows", ["will meow", "meowed", "would meow"], "zawsze tak robi"),
 ("If people don't sleep, they ___ tired.", "get", ["will get", "got", "would get"], "fakt"),
 ("If you drop a stone, it ___.", "falls", ["will fall", "fell", "would fall"], "grawitacja — zawsze"),
 ("If it ___ below zero, water freezes.", "is", ["will be", "was", "would be"], "If + Present Simple"),
 ("Ice cream ___ if you leave it in the sun.", "melts", ["will melt", "would melt", "melted"], "fakt"),
 ("If my dad is tired, he ___ asleep on the sofa.", "falls", ["will fall", "fell", "would fall"], "zawsze tak się dzieje"),
]
c1 = [
 ("If it rains tomorrow, we ___ at home.", "will stay", ["stay", "would stay", "stayed"], "realne: może jutro padać"),
 ("If you study hard, you ___ the test.", "will pass", ["pass", "would pass", "passed"], "realna szansa w przyszłości"),
 ("If I ___ time, I will help you.", "have", ["will have", "had", "would have"], "po If — Present Simple, nie will!"),
 ("If you don't hurry, you ___ the bus.", "will miss", ["miss", "would miss", "missed"], "realne zagrożenie"),
 ("If we ___ now, we'll be there by six.", "leave", ["will leave", "left", "would leave"], "po If — Present Simple"),
 ("If she calls me, I ___ you.", "will tell", ["tell", "would tell", "told"], "realne"),
 ("If it's sunny on Sunday, we ___ to the beach.", "will go", ["go", "would go", "went"], "plan zależny od pogody"),
 ("If you eat all that cake, you ___ sick.", "will feel", ["feel", "would feel", "felt"], "realny skutek"),
 ("If Mum ___ the mess, she will be angry.", "sees", ["will see", "saw", "would see"], "po If — Present Simple"),
 ("If you touch the dog, it ___ you.", "will bite", ["bites", "would bite", "bit"], "realne ostrzeżenie"),
 ("I'll buy a new bike if I ___ enough money.", "save", ["will save", "saved", "would save"], "If może być w środku zdania"),
 ("If you don't wear a coat, you ___ cold.", "will be", ["are", "would be", "were"], "realne"),
 ("If I see Tom, I ___ him your message.", "will give", ["give", "would give", "gave"], "realne"),
 ("We won't go out if it ___.", "snows", ["will snow", "snowed", "would snow"], "po If — Present Simple"),
 ("If the shop is open, I ___ some bread.", "will buy", ["buy", "would buy", "bought"], "realne"),
 ("If you lose your key, you ___ get in.", "won't", ["don't", "wouldn't", "didn't"], "won't = will not"),
 ("If they win the match, they ___ very happy.", "will be", ["are", "would be", "were"], "realna szansa"),
 ("If you ask nicely, she ___ you.", "will help", ["helps", "would help", "helped"], "realne"),
]
c2 = [
 ("If I ___ a bird, I would fly to Africa.", "were", ["am", "will be", "had been"], "nierealne: nie jestem ptakiem — were dla wszystkich osób"),
 ("If I had a million dollars, I ___ a big house.", "would buy", ["will buy", "buy", "would have bought"], "nierealne teraz"),
 ("If I ___ you, I would say sorry.", "were", ["am", "was been", "will be"], "rada: If I were you"),
 ("If she lived near the sea, she ___ every day.", "would swim", ["will swim", "swims", "would have swum"], "nie mieszka nad morzem"),
 ("If we ___ a dog, we would walk it every day.", "had", ["have", "will have", "had had"], "nie mamy psa — Past Simple"),
 ("If I could fly, I ___ to school.", "would fly", ["will fly", "fly", "flew"], "nierealne"),
 ("What ___ you do if you saw a ghost?", "would", ["will", "do", "did"], "wyobrażenie"),
 ("If he ___ harder, he would get better marks.", "studied", ["studies", "will study", "had studied"], "nie uczy się — Past Simple po If"),
 ("If it ___ so cold, we would go outside.", "weren't", ["isn't", "won't be", "hadn't been"], "jest zimno — nierealne przeciwieństwo"),
 ("I would call him if I ___ his number.", "knew", ["know", "will know", "had known"], "nie znam numeru"),
 ("If I were taller, I ___ play basketball better.", "could", ["can", "will", "could have"], "could = mógłbym"),
 ("If dogs could talk, what ___ they say?", "would", ["will", "do", "did"], "wyobrażenie"),
 ("If I ___ a superpower, I would be invisible.", "had", ["have", "will have", "had had"], "nierealne"),
 ("She would be happier if she ___ more friends.", "had", ["has", "will have", "had had"], "nierealne teraz"),
 ("If you won the lottery, ___ you share it with me?", "would", ["will", "do", "did"], "wyobrażenie"),
 ("If I lived in Paris, I ___ the Eiffel Tower every day.", "would see", ["will see", "see", "would have seen"], "nie mieszkam w Paryżu"),
 ("If we didn't have phones, we ___ more letters.", "would write", ["will write", "write", "wrote"], "nierealne"),
 ("If cats ___ English, they would be my best friends.", "spoke", ["speak", "will speak", "had spoken"], "nierealne"),
]
c3 = [
 ("If I had studied, I ___ the test.", "would have passed", ["would pass", "will pass", "passed"], "nie uczyłem się i nie zdałem — już po wszystkim"),
 ("If we ___ earlier, we would have caught the train.", "had left", ["left", "would leave", "have left"], "po If — Past Perfect"),
 ("If she had known, she ___ you.", "would have helped", ["would help", "will help", "helped"], "nie wiedziała — przeszłość"),
 ("If it hadn't rained, we ___ the match.", "would have played", ["would play", "will play", "played"], "padało — nie zagraliśmy"),
 ("If you ___ me, I would have come.", "had asked", ["asked", "would ask", "have asked"], "nie zapytałeś"),
 ("If I hadn't eaten so much, I ___ sick.", "wouldn't have felt", ["wouldn't feel", "won't feel", "didn't feel"], "zjadłem za dużo — było mi niedobrze"),
 ("If he had set the alarm, he ___ late.", "wouldn't have been", ["wouldn't be", "won't be", "wasn't"], "nie nastawił budzika i się spóźnił"),
 ("If we had taken a map, we ___ lost.", "wouldn't have got", ["wouldn't get", "won't get", "didn't get"], "zgubiliśmy się"),
 ("If you ___ the door, the cat wouldn't have run away.", "had closed", ["closed", "would close", "have closed"], "drzwi były otwarte"),
 ("She would have won if she ___ faster.", "had run", ["ran", "would run", "has run"], "biegła za wolno"),
 ("If I had seen you, I ___ hello.", "would have said", ["would say", "will say", "said"], "nie widziałem cię"),
 ("If they had invited me, I ___ to the party.", "would have gone", ["would go", "will go", "went"], "nie zaprosili mnie"),
 ("If Tom ___ his homework, the teacher wouldn't have been angry.", "had done", ["did", "would do", "has done"], "nie odrobił"),
 ("We would have bought ice cream if we ___ money.", "had had", ["had", "would have", "have had"], "had had — to nie błąd! Past Perfect od have"),
 ("If you had listened, you ___ what to do.", "would have known", ["would know", "will know", "knew"], "nie słuchałeś"),
]
cmix = [
 ("If you heat butter, it melts.", "Zero Conditional"), ("If water reaches 0 degrees, it freezes.", "Zero Conditional"),
 ("If I mix blue and yellow, I get green.", "Zero Conditional"), ("If it rains, the streets get wet.", "Zero Conditional"),
 ("If it's sunny tomorrow, we'll have a picnic.", "First Conditional"), ("If you help me, I'll help you.", "First Conditional"),
 ("If we miss the bus, we'll walk.", "First Conditional"), ("I'll call you if I need help.", "First Conditional"),
 ("If I were rich, I'd travel the world.", "Second Conditional"), ("If I had wings, I would fly.", "Second Conditional"),
 ("If he knew the answer, he would tell us.", "Second Conditional"), ("If I were you, I'd go to bed.", "Second Conditional"),
 ("If I had known, I would have come.", "Third Conditional"), ("If we had run, we would have won.", "Third Conditional"),
 ("If she hadn't fallen, she wouldn't have cried.", "Third Conditional"), ("If you had told me, I'd have helped.", "Third Conditional"),
]
NAMES = ["Zero Conditional", "First Conditional", "Second Conditional", "Third Conditional"]
WHY = {"Zero Conditional": "fakt: Present Simple + Present Simple", "First Conditional": "realna przyszłość: Present Simple + will",
       "Second Conditional": "nierealne teraz: Past Simple + would", "Third Conditional": "nierealna przeszłość: Past Perfect + would have"}
cond_mix = [L(f"Jaki to tryb? „{q}”", a, [n for n in NAMES if n != a], WHY[a]) for q, a in cmix]
cond_sets = [[C(n, *x) for x in xs] for n, xs in ((0, c0), (1, c1), (2, c2), (3, c3))]

# ================= 4. Czasy na osi czasu =================
def T(k, q, a, w, h): return L(f"[os {k}] {q}", a, w, h)
t_pres = [
 ("prs", "I ___ to school every day.", "go", ["am going", "goes", "went"], "codziennie — Present Simple"),
 ("prc", "Look! I ___ to school now.", "am going", ["go", "goes", "went"], "teraz, w tej chwili — Present Continuous"),
 ("prs", "My dad ___ coffee every morning.", "drinks", ["is drinking", "drink", "drank"], "zwyczaj — he/she/it + s"),
 ("prc", "Shh! Dad ___ coffee in the kitchen.", "is drinking", ["drinks", "drink", "drank"], "właśnie teraz"),
 ("prs", "The sun ___ in the east.", "rises", ["is rising", "rise", "rose"], "fakt — Present Simple"),
 ("prc", "It ___ at the moment. Take an umbrella.", "is raining", ["rains", "rain", "rained"], "at the moment = teraz"),
 ("prs", "We usually ___ pizza on Fridays.", "eat", ["are eating", "eats", "ate"], "usually = zwykle"),
 ("prc", "We ___ pizza right now.", "are eating", ["eat", "eats", "ate"], "right now = teraz"),
 ("prs", "She ___ the piano very well.", "plays", ["is playing", "play", "played"], "umiejętność, stała cecha"),
 ("prc", "Listen! She ___ the piano.", "is playing", ["plays", "play", "played"], "Listen! — dzieje się teraz"),
 ("prs", "Cats ___ milk.", "like", ["are liking", "likes", "liked"], "fakt — like zwykle nie ma formy -ing"),
 ("prc", "What ___ you doing now?", "are", ["do", "does", "is"], "pytanie o teraz"),
 ("prs", "___ you often play football?", "Do", ["Are", "Does", "Is"], "often = często → Present Simple"),
 ("prs", "He never ___ his homework late.", "does", ["is doing", "do", "did"], "never = nigdy (zwyczaj)"),
 ("prc", "Be quiet! The baby ___.", "is sleeping", ["sleeps", "sleep", "slept"], "teraz"),
 ("prs", "Trains to Warsaw ___ every hour.", "leave", ["are leaving", "leaves", "left"], "rozkład, regularnie"),
]
t_past = [
 ("ps", "I ___ a film yesterday.", "watched", ["was watching", "watch", "have watched"], "yesterday — skończone"),
 ("pc", "At 8 pm yesterday I ___ a film.", "was watching", ["watched", "watch", "am watching"], "o konkretnej godzinie trwało"),
 ("pci", "I was watching TV when the phone ___.", "rang", ["was ringing", "rings", "has rung"], "długa czynność przerwana krótką"),
 ("pci", "She ___ when she fell over.", "was running", ["ran", "runs", "has run"], "trwała, gdy coś się stało"),
 ("ps", "We ___ to Spain last summer.", "went", ["were going", "go", "have gone"], "last summer — skończone"),
 ("pc", "It ___ all morning.", "was raining", ["rained", "rains", "has rained"], "trwało przez cały ranek"),
 ("pci", "While we were eating, the lights ___ off.", "went", ["were going", "go", "have gone"], "while = podczas gdy"),
 ("ps", "Columbus ___ America in 1492.", "discovered", ["was discovering", "discovers", "has discovered"], "data w przeszłości"),
 ("pc", "What ___ you doing at 10 o'clock last night?", "were", ["did", "was", "are"], "you → were"),
 ("ps", "___ you see Tom last week?", "Did", ["Were", "Do", "Have"], "pytanie w Past Simple: Did + czasownik"),
 ("ps", "He ___ his leg two years ago.", "broke", ["was breaking", "breaks", "has broken"], "ago — Past Simple"),
 ("pci", "When I arrived, my friends ___ a game.", "were playing", ["played", "play", "have played"], "już trwała gra, gdy przyszedłem"),
 ("ps", "I ___ my keys, so I called Mum.", "lost", ["was losing", "lose", "have lost"], "po kolei, skończone"),
 ("pc", "The birds ___ and the sun was shining.", "were singing", ["sang", "sing", "have sung"], "opis tła w opowiadaniu"),
 ("pp", "When we got to the cinema, the film ___ already started.", "had", ["has", "was", "did"], "wcześniej niż inna przeszłość — had + 3. forma"),
 ("pp", "I couldn't open the door because I ___ my key.", "had lost", ["lost", "have lost", "was losing"], "zgubił wcześniej, niż próbował otworzyć"),
 ("pp", "She was happy because she ___ the test.", "had passed", ["passed", "has passed", "was passing"], "zdanie było wcześniej"),
 ("pp", "By the time Mum came home, we ___ the dinner.", "had cooked", ["cooked", "have cooked", "were cooking"], "by the time — zanim"),
]
t_perf = [
 ("prp", "I ___ my homework. Can I go out now?", "have done", ["did", "do", "had done"], "skutek teraz — Present Perfect"),
 ("ps", "I ___ my homework yesterday.", "did", ["have done", "do", "had done"], "yesterday — Past Simple"),
 ("prp", "___ you ever been to London?", "Have", ["Did", "Were", "Do"], "ever = kiedykolwiek (w życiu)"),
 ("prp", "She has never ___ sushi.", "eaten", ["ate", "eat", "eating"], "has + 3. forma"),
 ("prp", "Oh no! I ___ my phone. I can't find it.", "have lost", ["lost", "lose", "had lost"], "skutek widać teraz"),
 ("ps", "I ___ my phone last week, but I found it.", "lost", ["have lost", "lose", "had lost"], "last week — skończone"),
 ("prp", "We ___ here since 2020.", "have lived", ["lived", "live", "are living"], "since — od (punktu w czasie) do teraz"),
 ("prp", "I have known Ola ___ five years.", "for", ["since", "ago", "from"], "for = przez (okres)"),
 ("prp", "He has been ill ___ Monday.", "since", ["for", "ago", "from"], "since = od (punktu)"),
 ("ps", "I met Ola five years ___.", "ago", ["for", "since", "before"], "ago = temu → Past Simple"),
 ("prp", "Have you finished ___?", "yet", ["already", "ago", "since"], "yet = już (w pytaniach), jeszcze (w przeczeniach)"),
 ("prp", "I've ___ eaten. I'm not hungry.", "already", ["yet", "ago", "since"], "already = już"),
 ("prp", "Tom ___ just arrived.", "has", ["have", "is", "did"], "just = właśnie"),
 ("prpc", "I ___ for an hour! Where are you?", "have been waiting", ["waited", "am waiting", "had waited"], "trwa od godziny do teraz"),
 ("prpc", "It has ___ raining all day.", "been", ["be", "being", "was"], "has been + -ing"),
 ("prpc", "You look tired. ___ you been running?", "Have", ["Did", "Are", "Were"], "czynność trwała do teraz, widać skutek"),
 ("prpc", "She has been learning English ___ three years.", "for", ["since", "ago", "from"], "for = przez okres"),
 ("prp", "How many books ___ you read this year?", "have", ["did", "are", "do"], "ten rok jeszcze trwa"),
]
t_fut = [
 ("fs", "I think it ___ rain tomorrow.", "will", ["is going to", "is", "would"], "przewidywanie, opinia: I think … will"),
 ("gt", "Look at those black clouds! It ___ rain.", "is going to", ["will", "rains", "would"], "widać, że się stanie → going to"),
 ("gt", "We ___ visit Grandma next weekend. We've bought the tickets.", "are going to", ["will", "visit", "would"], "zaplanowane wcześniej"),
 ("fs", "The phone is ringing. I ___ answer it!", "will", ["am going to", "answer", "would"], "decyzja w tej chwili → will"),
 ("fs", "I'm thirsty. — I ___ get you some water.", "will", ["am going to", "get", "would"], "spontaniczna oferta"),
 ("gt", "She ___ be a doctor. She's studying medicine.", "is going to", ["will", "is", "would"], "plan, zamiar"),
 ("fs", "Maybe I ___ buy a new bike.", "will", ["am going to", "buy", "would"], "maybe, probably → will"),
 ("fs", "In 2050 people ___ live on Mars.", "will", ["are going to", "live", "would"], "przewidywanie o dalekiej przyszłości"),
 ("gt", "What ___ you going to do after school?", "are", ["will", "do", "is"], "pytanie o plan"),
 ("fc", "This time tomorrow I ___ on the beach.", "will be lying", ["will lie", "lie", "am lying"], "będzie trwało w tej chwili jutro"),
 ("fc", "At 9 tonight we ___ dinner.", "will be having", ["will have had", "have", "had"], "w trakcie o tej godzinie"),
 ("fp", "By 6 pm I ___ my homework.", "will have finished", ["will finish", "finish", "will be finishing"], "by = do (zanim minie termin)"),
 ("fp", "By next year she ___ the book.", "will have written", ["will write", "writes", "is writing"], "skończone przed terminem"),
 ("fs", "I promise I ___ tell anyone.", "won't", ["am not going to", "don't", "wouldn't"], "obietnica → will / won't"),
 ("gt", "Be careful! You ___ fall!", "are going to", ["will", "fall", "would"], "widać, że zaraz upadniesz"),
 ("fc", "Don't call at 8. I ___ football.", "will be playing", ["will have played", "play", "played"], "w trakcie w przyszłości"),
]
KINDS = ["ps", "pc", "pci", "pp", "prs", "prc", "prp", "prpc", "fs", "gt", "fc", "fp"]
KN = {"ps": "Past Simple", "pc": "Past Continuous", "pci": "Past Continuous + Past Simple", "pp": "Past Perfect", "prs": "Present Simple",
      "prc": "Present Continuous", "prp": "Present Perfect", "prpc": "Present Perfect Continuous", "fs": "Future Simple (will)",
      "gt": "going to", "fc": "Future Continuous", "fp": "Future Perfect"}
EX = {"ps": "I visited Rome last year.", "pc": "At 7 pm I was reading.", "pci": "I was sleeping when the alarm rang.",
      "pp": "The film had started before we arrived.", "prs": "I play tennis every Monday.", "prc": "I am writing now.",
      "prp": "I have broken my arm.", "prpc": "I have been waiting for an hour.", "fs": "I will help you.",
      "gt": "I'm going to visit Grandma.", "fc": "Tomorrow at 5 I will be flying.", "fp": "By Friday I will have finished."}
# obrazek → nazwa czasu; zdanie → obrazek
t_os = [L(f"[os {k} ?] Jaki czas pokazuje oś?", KN[k], random.sample([KN[x] for x in KINDS if x != k and x != "pci"], 3), "np. " + EX[k]) for k in KINDS if k != "pci"]
t_os += [L(f"Która oś pasuje? „{EX[k]}”", f"[os {k}]", [f"[os {x}]" for x in random.sample([x for x in KINDS if x not in (k, "pci", "pc") or x == "pc" and k != "pc"], 3)], KN[k]) for k in KINDS if k != "pci"]

# ================= 5. Słownictwo IT, AI, Java, Spring =================
def V(pairs):
    pls = [p for _, p, _ in pairs]
    ens = [e for e, _, _ in pairs]
    alt = lambda e: [e, e[3:]] if e.startswith("to ") else [e]   # „to deploy” — wystarczy też „deploy”
    return [L(f"„{p}” — po angielsku?", alt(e), random.sample([x for x in ens if x != e], 3), f"{e} — {ex}") for e, p, ex in pairs]
it_gen = [
 ("software", "oprogramowanie", "This software helps you edit photos."), ("hardware", "sprzęt komputerowy", "We need new hardware: a faster computer."),
 ("bug", "błąd w programie", "There is a bug: the app crashes when I click save."), ("to debug", "szukać i usuwać błędy", "I spent all day debugging the code."),
 ("to deploy", "wdrożyć na serwer", "We deploy the new version every Friday."), ("release", "wydanie (wersja programu)", "The new release has dark mode."),
 ("to commit", "zatwierdzić zmiany (w Git)", "Commit your changes before you push."), ("branch", "gałąź (w Git)", "I work on my own branch."),
 ("to merge", "scalić", "Let's merge the branch into main."), ("pull request", "prośba o włączenie zmian", "Please review my pull request."),
 ("repository", "repozytorium", "The code is in a Git repository."), ("database", "baza danych", "User data is stored in the database."),
 ("server", "serwer", "The app runs on a Raspberry Pi server."), ("network", "sieć", "The network is slow today."),
 ("password", "hasło", "Never share your password."), ("to log in", "zalogować się", "Log in with your email."),
 ("to download", "pobrać", "Download the file to your computer."), ("to upload", "wysłać na serwer", "Upload your photo here."),
 ("screen", "ekran", "My screen is broken."), ("keyboard", "klawiatura", "Type on the keyboard."),
 ("folder", "katalog", "Save the file in this folder."), ("backup", "kopia zapasowa", "Make a backup every night."),
 ("to install", "zainstalować", "Install the app on your tablet."), ("update", "aktualizacja", "There's a new update for your phone."),
 ("feature", "funkcja (możliwość programu)", "The new feature lets you share photos."), ("requirement", "wymaganie", "The first requirement is a login page."),
 ("test", "test (sprawdzenie programu)", "All tests passed."), ("to crash", "zawiesić się, paść (o programie)", "The game crashed again."),
]
it_ai = [
 ("artificial intelligence", "sztuczna inteligencja", "Artificial intelligence can translate texts."), ("machine learning", "uczenie maszynowe", "Machine learning finds patterns in data."),
 ("model", "model (wytrenowany program AI)", "This model can recognise cats."), ("training", "trenowanie (uczenie modelu)", "Training a big model takes weeks."),
 ("dataset", "zbiór danych", "We need a bigger dataset."), ("neural network", "sieć neuronowa", "A neural network has many layers."),
 ("prompt", "polecenie dla AI", "Write a clear prompt to get a good answer."), ("token", "token (kawałek tekstu)", "The text has 500 tokens."),
 ("chatbot", "czatbot", "I asked the chatbot about dinosaurs."), ("hallucination", "zmyślenie (błędna odpowiedź AI)", "Check the facts — it could be a hallucination."),
 ("accuracy", "trafność, dokładność", "The model's accuracy is 95%."), ("prediction", "przewidywanie, prognoza", "The prediction was correct."),
 ("to recognise", "rozpoznawać", "The app can recognise faces."), ("image recognition", "rozpoznawanie obrazów", "Image recognition finds dogs in photos."),
 ("speech recognition", "rozpoznawanie mowy", "Speech recognition turns your voice into text."), ("algorithm", "algorytm", "An algorithm is a list of steps."),
 ("bias", "stronniczość, uprzedzenie (w danych)", "Bias in data makes the model unfair."), ("fine-tuning", "dostrajanie modelu", "Fine-tuning teaches the model a new task."),
 ("embedding", "osadzenie (liczby opisujące znaczenie)", "Similar words have similar embeddings."), ("inference", "wnioskowanie (działanie modelu)", "Inference is fast on this GPU."),
 ("robot", "robot", "The robot cleans the floor."), ("agent", "agent (AI wykonujący zadania)", "The agent booked a table for us."),
 ("to generate", "generować, tworzyć", "AI can generate pictures."), ("overfitting", "przeuczenie modelu", "Overfitting means the model only remembers the training data."),
]
it_java = [
 ("class", "klasa", "Every Java program has at least one class."), ("object", "obiekt", "A dog object has a name and an age."),
 ("method", "metoda", "The method returns the sum."), ("variable", "zmienna", "Store the score in a variable."),
 ("interface", "interfejs", "The class implements an interface."), ("inheritance", "dziedziczenie", "Inheritance lets a class reuse code."),
 ("exception", "wyjątek (błąd w czasie działania)", "The method throws an exception."), ("to compile", "skompilować", "Compile the code before you run it."),
 ("loop", "pętla", "Use a for loop to count to ten."), ("array", "tablica", "The array holds five numbers."),
 ("string", "napis, łańcuch znaków", "\"Hello\" is a string."), ("integer", "liczba całkowita", "int stores an integer."),
 ("boolean", "wartość logiczna (prawda/fałsz)", "A boolean is true or false."), ("constructor", "konstruktor", "The constructor sets the name."),
 ("package", "pakiet", "Put the classes in one package."), ("to return", "zwracać (wynik)", "The method returns a number."),
 ("parameter", "parametr", "The method takes two parameters."), ("null", "brak wartości (null)", "Check if the value is null."),
 ("static", "statyczny (należy do klasy)", "main is a static method."), ("private", "prywatny", "Make the field private."),
 ("generic type", "typ generyczny", "List<String> uses a generic type."), ("stream", "strumień (danych)", "Use a stream to filter the list."),
 ("garbage collector", "odśmiecacz pamięci", "The garbage collector frees memory."), ("thread", "wątek", "This task runs in a separate thread."),
 ("annotation", "adnotacja", "@Override is an annotation."),
]
it_spring = [
 ("bean", "bean (obiekt zarządzany przez Springa)", "Spring creates the bean for you."), ("dependency injection", "wstrzykiwanie zależności", "Dependency injection gives the class what it needs."),
 ("controller", "kontroler (obsługuje żądania)", "The controller handles GET /api/home."), ("service", "serwis (logika biznesowa)", "Put the logic in a service."),
 ("repository", "repozytorium (dostęp do danych)", "The repository reads users from the database."), ("endpoint", "punkt końcowy API", "This endpoint returns the list of goals."),
 ("request", "żądanie", "The browser sends a request."), ("response", "odpowiedź", "The server sends a JSON response."),
 ("configuration", "konfiguracja", "The configuration is in application.properties."), ("property", "właściwość (ustawienie)", "Set the property server.port."),
 ("dependency", "zależność (biblioteka)", "Add the dependency to pom.xml."), ("security", "bezpieczeństwo", "Spring Security protects the admin page."),
 ("authentication", "uwierzytelnianie (kim jesteś)", "Authentication checks your password."), ("authorization", "autoryzacja (co ci wolno)", "Authorization decides if you can see the page."),
 ("to autowire", "wstrzyknąć automatycznie", "Spring autowires the repository."), ("scheduler", "harmonogram zadań", "The scheduler makes a backup at 3 am."),
 ("transaction", "transakcja", "The transaction saves both records or none."), ("query", "zapytanie (do bazy)", "This query counts students."),
 ("to map", "mapować, przypisać", "Map the URL to a method."), ("starter", "starter (gotowy zestaw zależności)", "Add the web starter."),
 ("context", "kontekst aplikacji", "The application context holds all beans."), ("profile", "profil (zestaw ustawień)", "Use the test profile for tests."),
 ("health check", "sprawdzenie stanu", "The health check returns ok."), ("to inject", "wstrzyknąć", "Inject the service into the controller."),
]

# ================= 6. Podobna wymowa =================
pairs = [("ship", "sheep", "statek", "owca", "I can see a {}."), ("live", "leave", "mieszkać", "wyjeżdżać", "I want to {} here."),
         ("sit", "seat", "siedzieć", "miejsce", "Where is my {}?"), ("bed", "bad", "łóżko", "zły", "That's a {} bed."),
         ("cat", "cut", "kot", "skaleczenie", "Look at that {}."), ("hat", "hut", "kapelusz", "chatka", "It's a small {}."),
         ("three", "tree", "trzy", "drzewo", "I can see {}."), ("think", "sink", "myśleć", "zlew / tonąć", "I {} so."),
         ("walk", "work", "spacerować", "pracować", "I {} every day."), ("full", "fool", "pełny", "głupiec", "He is {}."),
         ("pull", "pool", "ciągnąć", "basen", "Look at the {}."), ("fifteen", "fifty", "piętnaście", "pięćdziesiąt", "I have {} sweets."),
         ("thirteen", "thirty", "trzynaście", "trzydzieści", "She is {}."), ("thin", "tin", "chudy", "puszka", "It's a {} one."),
         ("chip", "cheap", "frytka / czip", "tani", "This is {}."), ("hill", "heel", "wzgórze", "pięta", "My {} hurts."),
         ("van", "fan", "furgonetka", "wentylator / fan", "It's a big {}."), ("berry", "very", "jagoda", "bardzo", "It's {} good."),
         ("desert", "dessert", "pustynia", "deser", "I love the {}."), ("coat", "caught", "płaszcz", "złapał", "He {} it.")]
lis = []
for a, b, pa, pb, tpl in pairs:
    for w, o in ((a, b), (b, a)):
        sent = tpl.format(w)
        lis.append(L(f"[słuchaj {sent}] Które słowo słyszysz?", w, [o], f"{a} = {pa}, {b} = {pb}"))
homo = [
 ("I can ___ the music.", "hear", ["here"], "hear = słyszeć, here = tutaj"), ("Come ___, please.", "here", ["hear"], "here = tutaj"),
 ("Please ___ your name.", "write", ["right"], "write = pisać, right = prawy / dobrze"), ("Turn ___ at the shop.", "right", ["write"], "right = w prawo"),
 ("I have ___ brothers.", "two", ["too", "to"], "two = dwa"), ("I want to go ___.", "too", ["two", "to"], "too = też"),
 ("I'm going ___ school.", "to", ["two", "too"], "to = do"), ("___ dog is very big.", "Their", ["There", "They're"], "their = ich"),
 ("Look over ___!", "there", ["their", "they're"], "there = tam"), ("___ my best friends.", "They're", ["There", "Their"], "they're = they are"),
 ("I want to ___ a new bike.", "buy", ["by", "bye"], "buy = kupić"), ("We swam in the ___.", "sea", ["see"], "sea = morze, see = widzieć"),
 ("I can't ___ without my glasses.", "see", ["sea"], "see = widzieć"), ("The ___ is very hot today.", "sun", ["son"], "sun = słońce, son = syn"),
 ("Their ___ is ten years old.", "son", ["sun"], "son = syn"), ("Do you ___ the answer?", "know", ["no"], "know = wiedzieć, no = nie"),
 ("I've got a ___ phone.", "new", ["knew"], "new = nowy, knew = wiedział"), ("She ___ the answer.", "knew", ["new"], "knew = wiedziała"),
 ("Nice to ___ you!", "meet", ["meat"], "meet = poznać, meat = mięso"), ("I don't eat ___.", "meat", ["meet"], "meat = mięso"),
 ("There are seven days in a ___.", "week", ["weak"], "week = tydzień, weak = słaby"), ("___ are you going?", "Where", ["Wear"], "where = gdzie, wear = nosić"),
 ("I ___ a uniform to school.", "wear", ["where"], "wear = nosić (ubranie)"), ("Wait for an ___.", "hour", ["our"], "hour = godzina, our = nasz"),
 ("This is ___ house.", "our", ["hour"], "our = nasz"), ("___ one do you want?", "Which", ["Witch"], "which = który, witch = czarownica"),
 ("I'd like a ___ and an apple.", "pear", ["pair"], "pear = gruszka, pair = para"), ("I need a new ___ of shoes.", "pair", ["pear"], "pair = para"),
 ("Can I have a ___ of cake?", "piece", ["peace"], "piece = kawałek, peace = pokój (spokój)"), ("I ___ eight sandwiches!", "ate", ["eight"], "ate = zjadłem, eight = osiem"),
 ("I ate the ___ pizza.", "whole", ["hole"], "whole = cała, hole = dziura"), ("We ___ the match!", "won", ["one"], "won = wygraliśmy, one = jeden"),
 ("The wind ___ my hat away.", "blew", ["blue"], "blew = zdmuchnął, blue = niebieski"), ("I ___ that book last week.", "read", ["red"], "read (czytaj: red) = przeczytałem"),
]
sets = [
 ("pv-zdania", "phrasal", "Phrasal verbs w zdaniach (różne znaczenia)", pv_sent),
 ("pv-znaczenia", "phrasal", "Phrasal verbs: co znaczy?", pv_mean),
 ("pv-obrazki", "phrasal", "Phrasal verbs z obrazkami", pv_pics),
 ("wr-0", "warunkowe", "Zero Conditional: zawsze prawda", cond_sets[0]),
 ("wr-1", "warunkowe", "First Conditional: realna przyszłość", cond_sets[1]),
 ("wr-2", "warunkowe", "Second Conditional: wymyślone teraz", cond_sets[2]),
 ("wr-3", "warunkowe", "Third Conditional: wymyślona przeszłość", cond_sets[3]),
 ("wr-ktory", "warunkowe", "Który to tryb warunkowy?", cond_mix),
 ("cz-teraz", "czasy", "Present Simple czy Continuous", [T(*x) for x in t_pres]),
 ("cz-przeszlosc", "czasy", "Past Simple, Continuous, Perfect", [T(*x) for x in t_past]),
 ("cz-perfect", "czasy", "Present Perfect (i Continuous)", [T(*x) for x in t_perf]),
 ("cz-przyszlosc", "czasy", "Przyszłość: will, going to, Continuous, Perfect", [T(*x) for x in t_fut]),
 ("cz-osie", "czasy", "Oś czasu: który to czas?", t_os),
 ("it-ogolne", "it", "IT: słówka ogólne", V(it_gen)),
 ("it-ai", "it", "AI: sztuczna inteligencja", V(it_ai)),
 ("it-java", "it", "Java", V(it_java)),
 ("it-spring", "it", "Spring", V(it_spring)),
 ("wy-sluch", "wymowa", "Podobna wymowa: posłuchaj i wybierz", lis),
 ("wy-homofony", "wymowa", "Brzmią tak samo, piszą się inaczej", [L(q, a, w, h) for q, a, w, h in homo]),
]
lib.write_sets(sets)
# obrazki do phrasal verbs (Twemoji, CC-BY 4.0): python3 gen_en2.py <katalog z rozpakowanym twemoji/assets/svg>
if len(sys.argv) > 1:
    import shutil
    dst_dir = os.path.join(os.path.dirname(lib.ROOT), "apps", "obrazy", "ang")
    for e in PV_EMOJI:
        dst = os.path.join(dst_dir, e + ".svg")
        if not os.path.exists(dst): shutil.copy(os.path.join(sys.argv[1], e + ".svg"), dst); print("obrazek", e)
