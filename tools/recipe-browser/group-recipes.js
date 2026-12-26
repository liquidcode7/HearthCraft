const TABS = [
  { tabName: 'Food', isIn: r => r.class === 'food' },
  { tabName: 'Houses of Healing', isIn: r => r.class === 'hoh' },
];

function groupRecipesIntoTabs(recipes) {
  return TABS
    .map(({ tabName, isIn }) => ({ tabName, recipes: recipes.filter(isIn) }))
    .filter(tab => tab.recipes.length > 0);
}

module.exports = { groupRecipesIntoTabs };
