// Przed testami: czysty katalog pokrycia; po testach: raport (pokrycie-js/coverage-summary.json, index.html).
const fs = require("fs");
const { mcr, OUT } = require("./pokrycie-js");

module.exports = async () => {
  fs.rmSync(OUT, { recursive: true, force: true });
  return async () => { await mcr().generate(); };
};
