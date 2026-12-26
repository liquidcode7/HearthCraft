const test = require('node:test');
const assert = require('node:assert/strict');
const { groupRecipesIntoTabs } = require('./group-recipes');

const recipes = [
  { id: 'poultice', class: 'hoh' },
  { id: 'pie', class: 'food' },
];

test('each recipe is in one tab, with healing last', () => {
  const tabs = groupRecipesIntoTabs(recipes).map(t => [t.tabName, t.recipes.map(r => r.id)]);
  assert.deepEqual(tabs, [
    ['Food', ['pie']],
    ['Houses of Healing', ['poultice']],
  ]);
});
