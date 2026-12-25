const TABS = [
  { tabName: 'Food', isIn: r => r.class === 'food' && !r.plain },
  { tabName: 'Plain suppers', isIn: r => r.plain === true },
  { tabName: 'Draughts', isIn: r => r.class === 'draught' },
  { tabName: 'Houses of Healing', isIn: r => r.class === 'hoh' },
];

function groupRecipesIntoTabs(recipes) {
  return TABS
    .map(({ tabName, isIn }) => ({ tabName, recipes: recipes.filter(isIn) }))
    .filter(tab => tab.recipes.length > 0);
}

module.exports = { groupRecipesIntoTabs };
