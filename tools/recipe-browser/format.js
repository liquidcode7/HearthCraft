// tools/recipe-browser/format.js
const STAT_LABELS = { mig: 'Might', agi: 'Agility', vit: 'Vitality', wil: 'Will', fat: 'Fate' };
const HAZARD_LABELS = { warmth: 'Warmth', alert: 'Alert', hale: 'Hale', potency: 'Potency', radiance: 'Radiance' };
const WOUND_LABELS = { physical: 'Physical', will: 'Will', corruption: 'Corruption', poison: 'Poison', disease: 'Disease/Wasting' };

function formatEffect(recipe) {
  if (recipe.boosts && recipe.boosts.length > 0) {
    return recipe.boosts.map(stat => STAT_LABELS[stat] || stat).join(', ');
  }
  if (recipe.hazardEffect) {
    return HAZARD_LABELS[recipe.hazardEffect] || recipe.hazardEffect;
  }
  if (recipe.treatsWoundTypes && recipe.treatsWoundTypes.length > 0) {
    return recipe.treatsWoundTypes.map(t => WOUND_LABELS[t] || t).join(', ');
  }
  return '';
}

function formatIngredientList(recipe, byId) {
  const name = id => byId.get(id)?.name || id;
  const parts = (recipe.ingredients || []).map(line => `${name(line.id)} ×${line.qty}`);
  if (recipe.lead) parts.unshift(`Lead: ${name(recipe.lead)}`);
  if (recipe.staple) parts.push(name(recipe.staple));
  if (recipe.plain) parts.push('any other staple');
  return parts.join(', ');
}

function ingredientsById(ingredients) {
  return new Map(ingredients.map(i => [i.id, i]));
}

module.exports = { formatEffect, formatIngredientList, ingredientsById };
