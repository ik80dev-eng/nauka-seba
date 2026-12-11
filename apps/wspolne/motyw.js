// R-79: motyw „klocki i bloki” (R-72) tylko dla ucznia, który go ma (ustawienie w panelu rodzica).
// Zwykły skrypt w <head> — klasa jest na <html> przed pierwszym rysowaniem, bez mignięcia.
(function () {
  try {
    var w = JSON.parse(localStorage.getItem("nauka-uczen") || "null");
    if (w && w.theme === "klocki") document.documentElement.classList.add("klocki");
  } catch (e) { /* bez motywu */ }
})();
