// tools/recipe-browser/format.js
const STAT_LABELS = { mig: 'Might', agi: 'Agility', vit: 'Vitality', wil: 'Will', fat: 'Fate' };
const WOUND_LABELS = { physical: 'Physical', will: 'Will', corruption: 'Corruption', poison: 'Poison', disease: 'Disease/Wasting' };

function formatEffect(recipe) {
  if (recipe.boosts && recipe.boosts.length > 0) {
    return recipe.boosts.map(stat => STAT_LABELS[stat] || stat).join(', ');
  }
  if (recipe.treatsWoundTypes && recipe.treatsWoundTypes.length > 0) {
    return recipe.treatsWoundTypes.map(t => WOUND_LABELS[t] || t).join(', ');
  }
  return '';
}

function formatIngredientList(recipe, byId) {
  const name = id => byId.get(id)?.name || id;
  const parts = (recipe.ingredients || []).map(line => `${name(line.id)} ×${line.qty}`);
  if (recipe.staple) parts.push(name(recipe.staple));
  return parts.join(', ');
}

function ingredientsById(ingredients) {
  return new Map(ingredients.map(i => [i.id, i]));
}

module.exports = { formatEffect, formatIngredientList, ingredientsById };
