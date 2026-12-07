"""Canadian Nutrient File, Dutch NEVO and Australian AFCD into Woozy Fit food lists (id, name, brand, serving g, serving label, per-100 g nutrients)."""
import csv, sys, os, collections, io
src, out = sys.argv[1], sys.argv[2]; os.makedirs(out, exist_ok=True)
def r(v): v = round(v, 3); return int(v) if v == int(v) else v
def enc(n): return ";".join(f"{k}={r(v)}" for k, v in sorted(n.items()) if v is not None and v == v and v >= 0)
def num(x):
    if x is None: return None
    try: return float(str(x).replace('"', '').replace(",", ".").strip())
    except ValueError: return None
def write(name, rows):
    seen = set(); keep = []
    for x in rows:
        k = x[1].lower()
        if k in seen or not x[5]: continue
        seen.add(k); keep.append(x)
    with open(f"{out}/{name}", "w", encoding="utf-8") as w:
        for x in keep: w.write("\t".join(map(str, x)) + "\n")
    print(name, len(keep))

# Same SR codes as USDA SR28
SR = {"203": "protein", "205": "carbs", "291": "fibre", "209": "starch", "204": "fat", "606": "sat_fat", "645": "mono_fat", "646": "poly_fat", "605": "trans_fat", "601": "cholesterol",
      "307": "sodium", "306": "potassium", "301": "calcium", "303": "iron", "304": "magnesium", "309": "zinc", "305": "phosphorus", "317": "selenium", "312": "copper", "315": "manganese",
      "320": "vit_a", "401": "vit_c", "328": "vit_d", "323": "vit_e", "430": "vit_k", "404": "thiamin", "405": "riboflavin", "406": "niacin", "410": "pantothenic", "415": "vit_b6",
      "416": "biotin", "417": "folate", "418": "vit_b12", "262": "caffeine", "221": "alcohol", "255": "water", "269": "sugars", "208": "energy"}

def cnf(d):
    rd = lambda f: csv.DictReader(io.open(f"{d}/{f}", encoding="latin-1"))
    code = {x["NutrientID"]: x["NutrientCode"] for x in rd("NUTRIENT NAME.csv")}
    vals = collections.defaultdict(dict)
    for x in rd("NUTRIENT AMOUNT.csv"):
        c = code.get(x["NutrientID"]); v = num(x["NutrientValue"])
        if c and v is not None: vals[x["FoodID"]][c] = v
    meas = {x["MeasureID"]: x["MeasureDescription"] for x in rd("MEASURE NAME.csv")}
    serv = {}
    for x in rd("CONVERSION FACTOR.csv"):
        if x["FoodID"] in serv: continue
        f = num(x["ConversionFactorValue"]); m = meas.get(x["MeasureID"], "")
        if f and 0 < f < 20 and m and not m.lower().startswith("100"): serv[x["FoodID"]] = (r(f * 100), m[:40])
    rows = []
    for x in rd("FOOD NAME.csv"):
        v = vals.get(x["FoodID"])
        if not v or "208" not in v: continue
        n = {k: v[c] for c, k in SR.items() if c in v}
        o3 = sum(v.get(c, 0) for c in ("851", "629", "621", "631")) or v.get("619")
        if o3: n["omega_3"] = o3
        o6 = (v.get("675") or v.get("618") or 0) + (v.get("855") or v.get("620") or 0)
        if o6: n["omega_6"] = o6
        sg, sl = serv.get(x["FoodID"], ("", ""))
        rows.append((f"c{x['FoodID']}", x["FoodDescription"].strip(), "Canada CNF", sg, sl, enc(n)))
    write("cnf.tsv", rows)

NV = {"ENERCC (kcal)": "energy", "WATER (g)": "water", "PROT (g)": "protein", "FAT (g)": "fat", "FASAT (g)": "sat_fat", "FAMSCIS (g)": "mono_fat", "FAPU (g)": "poly_fat", "FAPUN3 (g)": "omega_3",
      "FAPUN6 (g)": "omega_6", "FATRS (g)": "trans_fat", "CHO (g)": "carbs", "SUGAR (g)": "sugars", "STARCH (g)": "starch", "FIBT (g)": "fibre", "ALC (g)": "alcohol", "CHORL (mg)": "cholesterol",
      "NA (mg)": "sodium", "K (mg)": "potassium", "CA (mg)": "calcium", "P (mg)": "phosphorus", "MG (mg)": "magnesium", "FE (mg)": "iron", "CU (mg)": "copper", "SE (µg)": "selenium", "ZN (mg)": "zinc",
      "ID (µg)": "iodine", "VITA_RAE (µg)": "vit_a", "VITD (µg)": "vit_d", "VITE (mg)": "vit_e", "VITK (µg)": "vit_k", "THIA (mg)": "thiamin", "RIBF (mg)": "riboflavin", "VITB6 (mg)": "vit_b6",
      "VITB12 (µg)": "vit_b12", "NIA (mg)": "niacin", "FOL (µg)": "folate", "VITC (mg)": "vit_c"}
def nevo(f):
    rows = []
    with io.open(f, encoding="utf-8-sig") as fh:
        rd = csv.reader(fh, delimiter="|")
        head = [h.strip('"') for h in next(rd)]
        idx = {h: i for i, h in enumerate(head)}
        for p in rd:
            name = p[idx["Engelse naam/Food name"]].strip().strip('"')
            if not name: continue
            n = {}
            for h, k in NV.items():
                if h in idx and idx[h] < len(p):
                    v = num(p[idx[h]])
                    if v is not None: n[k] = v
            if "energy" not in n: continue
            # NEVO carbs exclude fibre already (available carbohydrate), so add it back for total carbs.
            if "carbs" in n: n["carbs"] = n["carbs"] + n.get("fibre", 0)
            q = p[idx["Hoeveelheid/Quantity"]].strip('"')
            rows.append((f"n{p[idx['NEVO-code']]}", name[0].upper() + name[1:] + (" (per 100 ml)" if "100ml" in q.replace(" ", "") else ""), "Dutch NEVO", "", "", enc(n)))
    write("nevo.tsv", rows)

AF = {7: "protein", 9: "fat", 11: "fibre", 12: "alcohol", 19: "sugars", 22: "starch", 6: "water", 55: "calcium", 59: "copper", 61: "iodine", 62: "iron", 64: "magnesium", 65: "manganese", 69: "phosphorus",
      70: "potassium", 71: "selenium", 72: "sodium", 75: "zinc", 81: "vit_a", 85: "thiamin", 86: "riboflavin", 87: "niacin", 90: "pantothenic", 91: "vit_b6", 92: "biotin", 93: "vit_b12", 96: "folate",
      98: "vit_c", 103: "vit_d", 112: "vit_e", 191: "sat_fat", 204: "mono_fat", 230: "poly_fat", 234: "caffeine", 235: "cholesterol"}
def afcd(f):
    import openpyxl
    wb = openpyxl.load_workbook(f, read_only=True); ws = wb["All solids & liquids per 100 g"]
    rows = []
    for p in ws.iter_rows(min_row=4, values_only=True):
        if not p or not p[0] or not p[3]: continue
        kj = num(p[4]); 
        if kj is None: continue
        n = {"energy": kj / 4.184}
        for i, k in AF.items():
            v = num(p[i]) if i < len(p) else None
            if v is not None: n[k] = v
        carb = num(p[39]) if len(p) > 39 else None
        if carb is not None: n["carbs"] = carb + n.get("fibre", 0)
        o3 = num(p[231]); tr = num(p[233])
        if o3 is not None: n["omega_3"] = o3 / 1000
        if tr is not None: n["trans_fat"] = tr / 1000
        rows.append((f"a{p[0]}", str(p[3]).strip(), "Australia AFCD", "", "", enc(n)))
    write("afcd.tsv", rows)

cnf(f"{src}/cnf"); nevo(f"{src}/nevo/NEVO2025_v9.0.csv"); afcd("/mnt/user-data/uploads/FoodData/AFCD Release 3 - Nutrient profiles.xlsx")
