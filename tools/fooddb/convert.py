"""Turns the slim USDA and Open Food Facts files into Woozy Fit food lists: id, name, brand, serving g, serving label, per-100 g nutrients."""
import csv, sys, os, collections, re
src = sys.argv[1]; out = sys.argv[2]; os.makedirs(out, exist_ok=True)
csv.field_size_limit(10**9)
def r(v, d=3):
    v = round(v, d); return int(v) if v == int(v) else v
def enc(n): return ";".join(f"{k}={r(v)}" for k, v in sorted(n.items()) if v is not None and v == v and v >= 0)

# ---------- USDA ----------
ID = {1003: "protein", 1005: "carbs", 1079: "fibre", 1009: "starch", 1004: "fat", 1258: "sat_fat", 1292: "mono_fat", 1293: "poly_fat", 1257: "trans_fat",
      1253: "cholesterol", 1093: "sodium", 1092: "potassium", 1087: "calcium", 1089: "iron", 1090: "magnesium", 1095: "zinc", 1091: "phosphorus", 1103: "selenium",
      1098: "copper", 1101: "manganese", 1100: "iodine", 1106: "vit_a", 1162: "vit_c", 1114: "vit_d", 1109: "vit_e", 1185: "vit_k", 1165: "thiamin", 1166: "riboflavin",
      1167: "niacin", 1170: "pantothenic", 1175: "vit_b6", 1178: "vit_b12", 1176: "biotin", 1057: "caffeine", 1018: "alcohol", 1051: "water"}
def usda():
    foods = {}
    for l in open(f"{src}/usda_foods.tsv", encoding="utf-8"):
        p = l.rstrip("\n").split("\t")
        if len(p) >= 3: foods[p[0]] = (p[1], p[2])
    vals = collections.defaultdict(dict)
    for l in open(f"{src}/usda_nutrients.tsv", encoding="utf-8"):
        f, n, a = l.rstrip("\n").split("\t")
        try: vals[f][int(n)] = float(a)
        except ValueError: pass
    por = {}
    units = {}
    if os.path.exists(f"{src}/usda_units.csv"):
        for row in csv.DictReader(open(f"{src}/usda_units.csv", encoding="utf-8")): units[row["id"]] = row["name"]
    if os.path.exists(f"{src}/usda_portions.csv"):
        for row in csv.DictReader(open(f"{src}/usda_portions.csv", encoding="utf-8")):
            try: g = float(row["gram_weight"])
            except (ValueError, KeyError): continue
            if g <= 0 or row["fdc_id"] in por: continue
            amt = row.get("amount") or "1"; u = units.get(row.get("measure_unit_id", ""), ""); desc = row.get("portion_description") or row.get("modifier") or ""
            if u in ("undetermined", ""): lab = desc or row.get("modifier", "")
            else: lab = f"{amt.rstrip('0').rstrip('.') if '.' in amt else amt} {u}" + (f" {row.get('modifier')}" if row.get("modifier") and not row.get("modifier").isdigit() else "")
            por[row["fdc_id"]] = (r(g, 1), lab.strip()[:40])
    rows = []
    for fid, (typ, name) in foods.items():
        v = vals.get(fid)
        if not v: continue
        n = {k: v[i] for i, k in ID.items() if i in v}
        kcal = v.get(1008) or v.get(2048) or v.get(2047)
        if kcal is None: continue
        n["energy"] = kcal
        sug = v.get(2000, v.get(1063)); 
        if sug is not None: n["sugars"] = sug
        fol = v.get(1177, v.get(1190))
        if fol is not None: n["folate"] = fol
        o3 = sum(v.get(i, 0) for i in (1404, 1278, 1272, 1280)) or v.get(1270)
        if o3: n["omega_3"] = o3
        o6 = (v.get(1316) or v.get(1269) or 0) + (v.get(1409) or v.get(1271) or 0)
        if o6: n["omega_6"] = o6
        if not (0 <= kcal <= 902): continue
        sg, sl = por.get(fid, ("", ""))
        tag = {"foundation_food": "USDA", "sr_legacy_food": "USDA", "survey_fndds_food": "USDA survey"}[typ]
        rows.append((f"u{fid}", name.strip(), tag, sg, sl, enc(n)))
    # One entry per name: Foundation and SR Legacy before survey foods.
    seen = set(); outr = []
    for x in sorted(rows, key=lambda x: (x[2] != "USDA", x[1].lower())):
        k = x[1].lower()
        if k in seen: continue
        seen.add(k); outr.append(x)
    return outr

# ---------- Open Food Facts (UK) ----------
OFF = {"proteins_100g": ("protein", 1), "carbohydrates_100g": ("carbs", 1), "fiber_100g": ("fibre", 1), "sugars_100g": ("sugars", 1), "starch_100g": ("starch", 1),
       "fat_100g": ("fat", 1), "saturated-fat_100g": ("sat_fat", 1), "monounsaturated-fat_100g": ("mono_fat", 1), "polyunsaturated-fat_100g": ("poly_fat", 1),
       "trans-fat_100g": ("trans_fat", 1), "omega-3-fat_100g": ("omega_3", 1), "omega-6-fat_100g": ("omega_6", 1), "cholesterol_100g": ("cholesterol", 1e3),
       "sodium_100g": ("sodium", 1e3), "caffeine_100g": ("caffeine", 1e3), "vitamin-a_100g": ("vit_a", 1e6), "vitamin-d_100g": ("vit_d", 1e6), "vitamin-e_100g": ("vit_e", 1e3),
       "vitamin-k_100g": ("vit_k", 1e6), "vitamin-c_100g": ("vit_c", 1e3), "vitamin-b1_100g": ("thiamin", 1e3), "vitamin-b2_100g": ("riboflavin", 1e3), "vitamin-pp_100g": ("niacin", 1e3),
       "vitamin-b6_100g": ("vit_b6", 1e3), "vitamin-b9_100g": ("folate", 1e6), "folates_100g": ("folate", 1e6), "vitamin-b12_100g": ("vit_b12", 1e6), "pantothenic-acid_100g": ("pantothenic", 1e3),
       "biotin_100g": ("biotin", 1e6), "potassium_100g": ("potassium", 1e3), "calcium_100g": ("calcium", 1e3), "phosphorus_100g": ("phosphorus", 1e3), "iron_100g": ("iron", 1e3),
       "magnesium_100g": ("magnesium", 1e3), "zinc_100g": ("zinc", 1e3), "copper_100g": ("copper", 1e3), "manganese_100g": ("manganese", 1e3), "selenium_100g": ("selenium", 1e6), "iodine_100g": ("iodine", 1e6)}
def num(s):
    try: return float(s)
    except (ValueError, TypeError): return None
def off(min_scans):
    rows = []; seen = set()
    with open(f"{src}/off_uk.tsv", encoding="utf-8", errors="replace") as fh:
        head = fh.readline().rstrip("\n").split("\t")
        for l in fh:
            p = dict(zip(head, l.rstrip("\n").split("\t")))
            name = (p.get("product_name_en") or p.get("product_name") or "").strip()
            kcal = num(p.get("energy-kcal_100g"))
            if not name or kcal is None or not (0 <= kcal <= 900) or len(name) > 90: continue
            if (num(p.get("unique_scans_n")) or 0) < min_scans: continue
            n = {"energy": kcal}
            for c, (k, m) in OFF.items():
                v = num(p.get(c))
                if v is not None and v >= 0 and k not in n: n[k] = v * m
            if n.get("sodium") is None and num(p.get("salt_100g")) is not None: n["sodium"] = num(p.get("salt_100g")) * 400
            if any(n.get(k, 0) > 100 for k in ("protein", "carbs", "fat")): continue
            # Some labels put kJ in the kcal field. Check against the macros and fix or drop.
            calc = n.get("protein", 0) * 4 + max(0, n.get("carbs", 0) - n.get("fibre", 0)) * 4 + n.get("fibre", 0) * 2 + n.get("fat", 0) * 9
            if "protein" in n and "carbs" in n and "fat" in n and abs(kcal - calc) > max(40, calc * 0.35):
                if abs(kcal / 4.184 - calc) <= max(25, calc * 0.2): n["energy"] = kcal / 4.184
                else: continue
            brand = (p.get("brands") or "").split(",")[0].strip()[:40]
            sg = num(p.get("serving_quantity")); sl = (p.get("serving_size") or "").strip()[:40]
            rows.append((p.get("code", ""), name, brand, r(sg, 1) if sg and 0 < sg < 2000 else "", sl if sg else "", enc(n), num(p.get("unique_scans_n")) or 0))
    return rows

if os.path.exists(f"{src}/usda_foods.tsv"):
    u = usda()
    with open(f"{out}/usda.tsv", "w", encoding="utf-8") as w:
        for x in u: w.write("\t".join(map(str, x)) + "\n")
    print("usda", len(u))
if os.path.exists(f"{src}/off_uk.tsv"):
    o = off(float(sys.argv[3]) if len(sys.argv) > 3 else 0)
    o.sort(key=lambda x: -x[6]); seen = set(); o2 = []
    for x in o:
        k = (x[1].lower(), x[2].lower())
        if k not in seen: seen.add(k); o2.append(x)
    o = o2
    with open(f"{out}/off_uk.tsv", "w", encoding="utf-8") as w:
        for x in o: w.write("\t".join(map(str, x[:6])) + "\n")
    print("off", len(o))
