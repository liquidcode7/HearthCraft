const test = require('node:test');
const assert = require('node:assert/strict');
const { groupRecipesIntoTabs } = require('./group-recipes');

const recipes = [
  { id: 'poultice', class: 'hoh' },
  { id: 'pie', class: 'food' },
  { id: 'supper', class: 'food', plain: true },
];

test('each recipe is in one tab, with healing last and empty tabs left out', () => {
  const tabs = groupRecipesIntoTabs(recipes).map(t => [t.tabName, t.recipes.map(r => r.id)]);
  assert.deepEqual(tabs, [
    ['Food', ['pie']],
    ['Plain suppers', ['supper']],
    ['Houses of Healing', ['poultice']],
  ]);
});
