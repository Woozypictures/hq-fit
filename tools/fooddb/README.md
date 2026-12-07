# Food lists

`usda.tsv` (USDA FoodData Central: Foundation, SR Legacy and survey foods) and `off_uk.tsv` (Open Food Facts, UK products scanned at least once) in core/data assets.

1. Download the FoodData Central full CSV and the Open Food Facts CSV export into one folder.
2. Put `slim-food-data.ps1` in that folder and run it. It writes a `slim` folder.
3. `python3 convert.py <slim folder> <out folder> 1` writes both lists. Copy them into core/data/src/main/assets and bump the keys in DatabaseProvider (`usda_...`, `offuk_...`) so phones reload them.

Columns: id, name, brand, serving g, serving label, per-100 g nutrients (key=value;...). Open Food Facts rows whose kcal look like kJ are corrected or dropped.

## More lists (7 Dec 2026)
- `cnf.tsv`: Canadian Nutrient File, Health Canada, 2015 (`convert_more.py`, from cnf-fcen-csv.zip).
- `nevo.tsv`: based on data from NEVO online version 2025/9.0, RIVM, Bilthoven (`convert_more.py`). Values are unchanged apart from total carbs = available carbohydrate + fibre.
- `afcd.tsv`: Australian Food Composition Database Release 3, FSANZ (`convert_more.py`, energy converted from kJ).
- `branded.tsv`: USDA FoodData Central branded foods whose brand also has 15 or more UK products in Open Food Facts, US store brands left out, newest record per barcode (`slim-branded.ps1`, then `convert_branded.py`).
