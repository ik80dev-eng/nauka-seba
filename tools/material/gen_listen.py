"""Angielski: rozumienie ze słuchu.

Uruchom: python3 tools/material/gen_listen.py — nadpisuje swoje zestawy w material/ (pozostałych nie rusza)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import lib
import json, sys, random, re, shutil, os
random.seed(11)
TW = "/tmp/claude-0/s/294004155169/scratchpad/geo/x-twemoji-svg-15.0.0/package"
OUT = "/home/user/nauka-seba/apps/obrazy/ang"

def L(q, answers, wrong=(), hint=""):
    assert "=" not in q, q
    for x in list(answers) + list(wrong):
        assert not any(c in x for c in "=|;,/"), x
    assert ";" not in hint, hint
    w = [x for x in dict.fromkeys(wrong) if x not in answers][:3]
    assert len(w) == 3, (q, w)
    return f"{q} = {' / '.join(answers)}" + f" | {', '.join(w)}" + (f" ; {hint}" if hint else "")
def S(text, q):
    assert "]" not in text and "=" not in text, text
    return f"[słuchaj {text}] {q}"
P = lambda e: f"[ang {e}]"

# ---------- 1. słowa → obrazek ----------
W = {"a banana":"1f34c","an apple":"1f34e","a strawberry":"1f353","a carrot":"1f955","a cake":"1f382","a pizza":"1f355","a sandwich":"1f96a",
     "an egg":"1f95a","a cat":"1f408","a dog":"1f415","a horse":"1f40e","a fish":"1f41f","a bird":"1f426","a rabbit":"1f407","a frog":"1f438",
     "an elephant":"1f418","a ball":"26bd","a bike":"1f6b2","a car":"1f697","a bus":"1f68c","a plane":"2708","a train":"1f686",
     "an umbrella":"2602","a kite":"1fa81","a guitar":"1f3b8","a house":"1f3e0","a tree":"1f333","a watch":"231a","a key":"1f511","a book":"1f4d6"}
GROUPS = [["a banana","an apple","a strawberry","a carrot","a cake","a pizza","a sandwich","an egg"],
          ["a cat","a dog","a horse","a fish","a bird","a rabbit","a frog","an elephant"],
          ["a ball","a bike","a car","a bus","a plane","a train","a kite","a guitar"],
          ["an umbrella","a house","a tree","a watch","a key","a book"]]
PLW = {"a banana":"banan","an apple":"jabłko","a strawberry":"truskawka","a carrot":"marchewka","a cake":"tort","a pizza":"pizza",
 "a sandwich":"kanapka","an egg":"jajko","a cat":"kot","a dog":"pies","a horse":"koń","a fish":"ryba","a bird":"ptak","a rabbit":"królik",
 "a frog":"żaba","an elephant":"słoń","a ball":"piłka","a bike":"rower","a car":"samochód","a bus":"autobus","a plane":"samolot",
 "a train":"pociąg","an umbrella":"parasol","a kite":"latawiec","a guitar":"gitara","a house":"dom","a tree":"drzewo","a watch":"zegarek",
 "a key":"klucz","a book":"książka"}
slowa = []
for g in GROUPS:
    for w in g:
        others = [x for x in g if x != w] if len(g) > 4 else [x for x in W if x != w]
        wr = random.sample(others, 3)
        slowa.append(L(S(f"{w[0].upper()}{w[1:]}.", "Co słyszysz? Wybierz obrazek."), [P(W[w])], [P(W[x]) for x in wr], f"{w} — {PLW[w]}"))

# ---------- 2. krótkie zdania ----------
zd = [
 L(S("I'm riding my bike in the park.", "What is he doing? Wybierz obrazek."), [P("1f6b4")], [P("1f3ca"), P("1f3c3"), P("1f697")], "riding a bike — jazda na rowerze"),
 L(S("She is swimming in the sea.", "What is she doing? Wybierz obrazek."), [P("1f3ca")], [P("1f3c4"), P("1f3a3"), P("1f6b4")], "swimming — pływanie"),
 L(S("It's snowing today. Let's build a snowman!", "What's the weather like? Wybierz obrazek."), [P("2744")], [P("2600"), P("1f327"), P("2601")], "snowing — pada śnieg"),
 L(S("Take your umbrella. It's raining.", "What's the weather like? Wybierz obrazek."), [P("1f327")], [P("2744"), P("2600"), P("1f32c")], "raining — pada deszcz"),
 L(S("It's hot and sunny. Let's go to the beach.", "What's the weather like? Wybierz obrazek."), [P("2600")], [P("1f327"), P("2744"), P("2601")], "hot and sunny — gorąco i słonecznie"),
 L(S("For breakfast I usually have pancakes.", "What does he have for breakfast? Wybierz obrazek."), [P("1f95e")], [P("1f96a"), P("1f95a"), P("1f355")], "pancakes — naleśniki"),
 L(S("The cat is under the table.", "Where is the cat?"), ["under the table"], ["on the table", "next to the table", "in the box"], "under — pod"),
 L(S("The book is on the chair.", "Where is the book?"), ["on the chair"], ["under the chair", "in the bag", "behind the chair"], "on — na"),
 L(S("My brother is twelve years old.", "How old is her brother?"), ["12", "twelve"], ["11", "20", "2"], "twelve — dwanaście"),
 L(S("I get up at seven o'clock.", "What time does he get up?"), ["7:00", "at seven", "seven"], ["11:00", "7:30", "6:00"], "seven o'clock — siódma"),
 L(S("It's half past three.", "What time is it?"), ["3:30", "15:30"], ["3:15", "4:30", "2:30"], "half past three — wpół do czwartej"),
 L(S("It's quarter to nine.", "What time is it?"), ["8:45", "20:45"], ["9:15", "9:45", "8:15"], "quarter to nine — za kwadrans dziewiąta"),
 L(S("My favourite subject is maths.", "What is her favourite subject?"), ["maths", "math"], ["music", "art", "PE"], "maths — matematyka"),
 L(S("There are three apples on the plate.", "How many apples are there?"), ["3", "three"], ["2", "4", "13"], "three — trzy"),
 L(S("Tom has got a black dog.", "What colour is Tom's dog?"), ["black"], ["brown", "white", "grey"], "black — czarny"),
 L(S("I don't like milk, but I love orange juice.", "What does she love?"), ["orange juice"], ["milk", "apple juice", "tea"], "orange juice — sok pomarańczowy"),
 L(S("We go to school by bus.", "How do they go to school?"), ["by bus"], ["by car", "by bike", "on foot"], "by bus — autobusem"),
 L(S("My birthday is in May.", "When is his birthday?"), ["in May", "May"], ["in March", "in June", "in August"], "May — maj"),
 L(S("Can you close the window, please? It's cold.", "What does she want?"), ["close the window"], ["open the window", "close the door", "open the door"], "close — zamknąć"),
 L(S("The shop opens at nine and closes at five.", "When does the shop close?"), ["at five", "5:00", "five"], ["at nine", "at seven", "at four"], "closes — zamyka się"),
]

# ---------- 3. dialogi ----------
dia = [
 L(S("Tom: Hi Anna! Where are you going? Anna: To the library. I want to borrow a book about horses.", "Why is Anna going to the library?"),
   ["She wants to borrow a book."], ["She wants to buy a horse.", "She wants to meet Tom.", "She works there."], "borrow a book — wypożyczyć książkę"),
 L(S("Waiter: What would you like? Boy: A cheese sandwich and a glass of water, please.", "What does the boy want to drink?"),
   ["water", "a glass of water"], ["milk", "juice", "tea"], "a glass of water — szklanka wody"),
 L(S("Mum: Where's your jacket, Leo? Leo: I think it's in my bedroom, on the bed.", "Where is Leo's jacket?"),
   ["on the bed"], ["under the bed", "in the kitchen", "in the car"], "on the bed — na łóżku"),
 L(S("Girl: How much is this T-shirt? Man: It's eight pounds. Girl: OK, I'll take it.", "How much is the T-shirt?"),
   ["8 pounds", "eight pounds", "8"], ["18 pounds", "80 pounds", "9 pounds"], "eight — osiem"),
 L(S("Kate: Can you come to my party on Saturday? Ben: Sorry, I can't. I'm visiting my grandma.", "Why can't Ben go to the party?"),
   ["He is visiting his grandma."], ["He is ill.", "He has got a test.", "He doesn't like parties."], "visiting my grandma — odwiedzam babcię"),
 L(S("Dad: What time is the film? Son: It starts at half past six. Dad: OK, let's leave at six.", "When does the film start?"),
   ["6:30", "at half past six", "18:30"], ["6:00", "7:30", "5:30"], "half past six — wpół do siódmej"),
 L(S("Teacher: Open your books at page twenty-four, please. Pupil: Page fourteen? Teacher: No, twenty-four.", "Which page?"),
   ["24", "twenty-four"], ["14", "40", "4"], "twenty-four — dwadzieścia cztery"),
 L(S("Amy: What's your favourite animal? Jack: I love giraffes because they are so tall.", "What is Jack's favourite animal?"),
   [P("1f992")], [P("1f418"), P("1f981"), P("1f412")], "giraffe — żyrafa"),
 L(S("Lucy: Do you play any sports? Max: Yes, I play tennis on Mondays and I go swimming on Fridays.", "What does Max do on Fridays?"),
   ["He goes swimming."], ["He plays tennis.", "He plays football.", "He goes skiing."], "on Fridays — w piątki"),
 L(S("Mum: Is it cold outside? Sara: Yes, very cold and windy. Wear your hat and scarf!", "What's the weather like?"),
   ["cold and windy"], ["hot and sunny", "warm and rainy", "snowy"], "cold and windy — zimno i wietrznie"),
 L(S("Boy: Excuse me, where is the post office? Woman: Go straight on and turn left. It's next to the bank.", "Where is the post office?"),
   ["next to the bank"], ["behind the bank", "opposite the school", "next to the park"], "next to — obok"),
 L(S("Grandpa: What do you want for your birthday, Ola? Ola: A new skateboard, please! My old one is broken.", "What does Ola want?"),
   [P("1f6f9")], [P("1f6b2"), P("26bd"), P("1fa81")], "skateboard — deskorolka"),
]

# ---------- 4. dłuższe teksty ----------
MAX = ("Hello! My name is Max and I am eleven years old. I live in a small house near the river with my mum, my dad and my little sister Lily. "
       "Every morning I get up at seven o'clock and I have cereal with milk for breakfast. I go to school by bike because it isn't far. "
       "My favourite subject is science, but I don't like history. After school I play football with my friends in the park. "
       "In the evening I do my homework and read comics.")
EMMA = ("Last summer Emma went to the seaside with her grandparents. They stayed in a hotel next to the beach for two weeks. "
        "The weather was hot and sunny every day except one, when it rained all afternoon. "
        "Emma swam in the sea every morning and built sandcastles with her cousin Jack. In the evenings they ate ice cream and watched the boats. "
        "Emma's favourite day was a boat trip to a small island, where she saw dolphins.")
ZOE = ("My name is Zoe and I have got a pet rabbit called Snowy. Snowy is white with black ears and a short tail. "
       "She lives in a big cage in our garden. Every day I give her carrots, apples and fresh grass. "
       "Snowy likes jumping and running around the garden, but she is afraid of our neighbour's cat. On Saturdays I clean her cage with my dad.")
SAM = ("Tomorrow is Mia's birthday and her brother Sam wants to buy her a present. He has got fifteen pounds. "
       "First he goes to the bookshop, but the book about animals costs twenty pounds. "
       "Then he goes to the toy shop and sees a blue kite for twelve pounds. Mia loves flying kites, so Sam buys it. "
       "With the money he has got left, he buys a birthday card.")
SCHOOL = ("On Friday our class went on a school trip to the zoo. We left school at eight o'clock and travelled by coach. "
          "The journey took one hour. First we saw the lions. They were sleeping in the sun. "
          "Then we watched the penguins. It was feeding time and the zookeeper threw fish into the water. "
          "We had lunch in the picnic area at twelve o'clock. My best friend Olivia forgot her sandwiches, so I gave her one of mine. "
          "In the afternoon it started to rain, so we went to the reptile house and saw snakes and crocodiles. "
          "We got back to school at four o'clock. We were tired but happy.")
tek = [
 L(S(MAX, "How old is Max?"), ["eleven", "11"], ["twelve", "ten", "seven"], "I am eleven years old"),
 L(S(MAX, "What does Max have for breakfast? Wybierz obrazek."), [P("1f963")], [P("1f95e"), P("1f96a"), P("1f95a")], "cereal with milk — płatki z mlekiem"),
 L(S(MAX, "How does Max go to school?"), ["by bike"], ["by bus", "by car", "on foot"], "I go to school by bike"),
 L(S(MAX, "What is Max's favourite subject?"), ["science"], ["history", "maths", "art"], "science — przyroda, nauki ścisłe"),
 L(S(MAX, "What does Max do after school?"), ["He plays football."], ["He reads comics.", "He does his homework.", "He swims in the river."], "after school I play football"),
 L(S(EMMA, "Who did Emma go to the seaside with?"), ["her grandparents", "with her grandparents"], ["her parents", "her cousin", "her friends"], "grandparents — dziadkowie"),
 L(S(EMMA, "How long did they stay?"), ["two weeks", "2 weeks"], ["one week", "three weeks", "two days"], "for two weeks — przez dwa tygodnie"),
 L(S(EMMA, "What was the weather like on most days?"), ["hot and sunny"], ["cold and rainy", "windy", "cloudy"], "hot and sunny every day except one"),
 L(S(EMMA, "What did Emma see on the island? Wybierz obrazek."), [P("1f42c")], [P("1f988"), P("1f422"), P("1f419")], "dolphins — delfiny"),
 L(S(ZOE, "What pet has Zoe got? Wybierz obrazek."), [P("1f407")], [P("1f408"), P("1f439"), P("1f415")], "a pet rabbit — królik"),
 L(S(ZOE, "What colour are Snowy's ears?"), ["black"], ["white", "brown", "grey"], "white with black ears"),
 L(S(ZOE, "What is Snowy afraid of?"), ["the cat", "the neighbour's cat", "a cat"], ["the dog", "Zoe", "the rain"], "afraid of — boi się"),
 L(S(ZOE, "When does Zoe clean the cage?"), ["on Saturdays", "on Saturday", "Saturday"], ["on Sundays", "every day", "on Mondays"], "on Saturdays — w soboty"),
 L(S(SAM, "Who is the present for?"), ["Mia", "for Mia"], ["Sam", "his mum", "his friend"], "Mia's birthday"),
 L(S(SAM, "How much money has Sam got?"), ["15 pounds", "fifteen pounds", "15"], ["20 pounds", "12 pounds", "50 pounds"], "fifteen — piętnaście"),
 L(S(SAM, "What does Sam buy for Mia? Wybierz obrazek."), [P("1fa81")], [P("1f4d6"), P("26bd"), P("1f9f8")], "a blue kite — niebieski latawiec"),
 L(S(SAM, "Why doesn't Sam buy the book?"), ["It's too expensive."], ["Mia doesn't like books.", "The shop is closed.", "He hasn't got time."], "the book costs twenty pounds — za drogo"),
 L(S(SCHOOL, "Where did the class go?"), ["to the zoo", "the zoo"], ["to the museum", "to the cinema", "to the park"], "a school trip to the zoo"),
 L(S(SCHOOL, "How did they travel?"), ["by coach"], ["by train", "by bike", "on foot"], "coach — autokar"),
 L(S(SCHOOL, "What were the lions doing?"), ["sleeping"], ["eating", "swimming", "running"], "they were sleeping in the sun"),
 L(S(SCHOOL, "What did the zookeeper give the penguins? Wybierz obrazek."), [P("1f41f")], [P("1f34c"), P("1f955"), P("1f96a")], "fish — ryby"),
 L(S(SCHOOL, "Why did they go to the reptile house?"), ["It started to rain."], ["They were hungry.", "Olivia was ill.", "It was too hot."], "it started to rain — zaczęło padać"),
 L(S(SCHOOL, "What time did they get back to school?"), ["at four o'clock", "4:00", "16:00", "four"], ["at eight o'clock", "at twelve o'clock", "at five o'clock"], "four o'clock — czwarta"),
]

# obrazki potrzebne do odpowiedzi
need = set(re.findall(r"\[ang ([0-9a-f-]+)\]", "\n".join(slowa + zd + dia + tek)))
for e in sorted(need):
    src, dst = f"{TW}/{e}.svg", f"{OUT}/{e}.svg"
    assert os.path.exists(src), e
    if not os.path.exists(dst): shutil.copy(src, dst)

sets = [("sl-slowa","sluchanie","Słuchanie: słowa — wybierz obrazek",slowa),
        ("sl-zdania","sluchanie","Słuchanie: krótkie zdania",zd),
        ("sl-dialogi","sluchanie","Słuchanie: dialogi",dia),
        ("sl-teksty","sluchanie","Słuchanie: dłuższe teksty",tek)]
lib.write_sets(sets)
print("obrazki:", len(need))
