// tools/recipe-browser/format.test.js
const test = require('node:test');
const assert = require('node:assert/strict');
const { formatEffect, formatIngredientList, ingredientsById } = require('./format');

test('formatEffect formats a food recipe with one stat', () => {
  const recipe = { class: 'food', boosts: ['vit'] };
  assert.equal(formatEffect(recipe), 'Vitality');
});

test('formatEffect formats a food recipe with two stats', () => {
  const recipe = { class: 'food', boosts: ['mig', 'vit'] };
  assert.equal(formatEffect(recipe), 'Might, Vitality');
});

test('formatEffect formats a HoH recipe by its treated wound types', () => {
  const recipe = { class: 'hoh', treatsWoundTypes: ['physical', 'disease'] };
  assert.equal(formatEffect(recipe), 'Physical, Disease/Wasting');
});

test('formatIngredientList looks up ingredient names by id and shows quantities', () => {
  const ingredients = [{ id: 'sloe', name: 'Sloe' }, { id: 'honey', name: 'Forest Honey' }];
  const byId = ingredientsById(ingredients);
  const recipe = { ingredients: [{ id: 'sloe', qty: 2 }, { id: 'honey', qty: 1 }] };
  assert.equal(formatIngredientList(recipe, byId), 'Sloe ×2, Forest Honey ×1');
});

test('formatIngredientList adds the staple, which never runs out', () => {
  const byId = ingredientsById([{ id: 'athelas', name: 'Athelas' }, { id: 'honey', name: 'Honey' }]);
  assert.equal(formatIngredientList({ ingredients: [{ id: 'athelas', qty: 2 }], staple: 'honey' }, byId), 'Athelas ×2, Honey');
});

test('formatIngredientList falls back to the raw id if an ingredient is not found', () => {
  const byId = ingredientsById([]);
  const recipe = { ingredients: [{ id: 'mystery_root', qty: 1 }] };
  assert.equal(formatIngredientList(recipe, byId), 'mystery_root ×1');
});
