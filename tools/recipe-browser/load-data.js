// Reads the game's recipe and ingredient JSON. Read-only: never writes back.
const fs = require('fs');
const path = require('path');

function loadData(dataDir) {
  const read = name => JSON.parse(fs.readFileSync(path.join(dataDir, name), 'utf8'));
  return { recipes: read('recipes.json'), ingredients: read('ingredients.json') };
}

module.exports = { loadData };
