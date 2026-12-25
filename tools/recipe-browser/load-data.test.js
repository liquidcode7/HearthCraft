// tools/recipe-browser/load-data.test.js
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { loadData } = require('./load-data');

function makeFixtureDir() {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'recipe-browser-test-'));
  fs.writeFileSync(path.join(dir, 'recipes.json'), JSON.stringify([{ id: 'r1', band: 'greycloaks', class: 'food' }]));
  fs.writeFileSync(path.join(dir, 'ingredients.json'), JSON.stringify([{ id: 'i1', name: 'Test Grain', region: 'Bree-land' }]));
  return dir;
}

test('loadData reads and parses both JSON files', () => {
  const dir = makeFixtureDir();
  const { recipes, ingredients } = loadData(dir);
  assert.equal(recipes.length, 1);
  assert.equal(ingredients.length, 1);
  assert.equal(recipes[0].id, 'r1');
});
