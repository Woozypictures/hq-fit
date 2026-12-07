# Food lists

`usda.tsv` (USDA FoodData Central: Foundation, SR Legacy and survey foods) and `off_uk.tsv` (Open Food Facts, UK products scanned at least once) in core/data assets.

1. Download the FoodData Central full CSV and the Open Food Facts CSV export into one folder.
2. Put `slim-food-data.ps1` in that folder and run it. It writes a `slim` folder.
3. `python3 convert.py <slim folder> <out folder> 1` writes both lists. Copy them into core/data/src/main/assets and bump the keys in DatabaseProvider (`usda_...`, `offuk_...`) so phones reload them.

Columns: id, name, brand, serving g, serving label, per-100 g nutrients (key=value;...). Open Food Facts rows whose kcal look like kJ are corrected or dropped.
