// tools/recipe-browser/ingredient-usage.js
function computeIngredientUsage(ingredients, recipes) {
  const counts = new Map();
  for (const ing of ingredients) counts.set(ing.id, 0);

  for (const recipe of recipes) {
    // Counts what makes a recipe what it is. Every pot also holds one of each main ingredient.
    const ids = new Set([recipe.heroIngredient, recipe.lead, recipe.staple].filter(Boolean));
    for (const line of recipe.ingredients || []) ids.add(line.id);
    for (const id of ids) {
      if (counts.has(id)) counts.set(id, counts.get(id) + 1);
    }
  }

  return ingredients
    .map(ing => ({
      id: ing.id,
      name: ing.name,
      region: ing.region,
      kind: ing.kind,
      recipeCount: counts.get(ing.id) || 0,
    }))
    .sort((a, b) => a.recipeCount - b.recipeCount || a.name.localeCompare(b.name));
}

module.exports = { computeIngredientUsage };
