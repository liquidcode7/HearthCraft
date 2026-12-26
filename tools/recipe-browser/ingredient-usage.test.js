// tools/recipe-browser/ingredient-usage.test.js
const test = require('node:test');
const assert = require('node:assert/strict');
const { computeIngredientUsage } = require('./ingredient-usage');

const ingredients = [
  { id: 'grain', name: 'Hearthgrain', region: 'Bree-land', kind: 'farm' },
  { id: 'unused', name: 'Forgotten Root', region: 'Bree-land', kind: 'forage' },
  { id: 'sloe', name: 'Sloe', region: 'Bree-land', kind: 'forage' },
];

const recipes = [
  { ingredients: [{ id: 'grain', qty: 2 }, { id: 'sloe', qty: 1 }] },
  { ingredients: [{ id: 'sloe', qty: 2 }] },
];

test('sorts ascending by recipe count, unused ingredients first', () => {
  const usage = computeIngredientUsage(ingredients, recipes);
  assert.deepEqual(usage.map(u => u.id), ['unused', 'grain', 'sloe']);
});

test('ingredients never referenced by any recipe get a count of zero', () => {
  const usage = computeIngredientUsage(ingredients, recipes);
  const unused = usage.find(u => u.id === 'unused');
  assert.equal(unused.recipeCount, 0);
});

test('a staple counts as used', () => {
  const usage = computeIngredientUsage(ingredients, [{ staple: 'sloe' }]);
  assert.deepEqual(usage.filter(u => u.recipeCount === 1).map(u => u.id), ['sloe']);
});
