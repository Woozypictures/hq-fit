# Slims the USDA FoodData Central and Open Food Facts downloads in this folder into small files for Woozy Fit and HQ.
# Reads only, writes three files into a "slim" folder next to this script. Takes about 10 to 20 minutes.
# Run: right-click this file, "Run with PowerShell" (or: powershell -ExecutionPolicy Bypass -File slim-food-data.ps1)
$ErrorActionPreference = "Stop"
try {
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$out = Join-Path $here "slim"; New-Item -ItemType Directory -Force -Path $out | Out-Null
$usda = Get-ChildItem -Path $here -Directory -Filter "FoodData_Central_csv*" | Select-Object -First 1
Add-Type -Language CSharp -TypeDefinition @"
using System; using System.IO; using System.Text; using System.Collections.Generic;
public static class Slim {
  static List<string> Csv(string l) {
    var r = new List<string>(); var sb = new StringBuilder(); bool q = false;
    for (int i = 0; i < l.Length; i++) { char c = l[i];
      if (q && c == '"' && i + 1 < l.Length && l[i + 1] == '"') { sb.Append('"'); i++; }
      else if (c == '"') q = !q; else if (c == ',' && !q) { r.Add(sb.ToString()); sb.Clear(); } else sb.Append(c); }
    r.Add(sb.ToString()); return r; }
  public static int Foods(string foodCsv, string outPath, HashSet<string> ids) {
    int n = 0; using (var w = new StreamWriter(outPath, false, new UTF8Encoding(false))) using (var r = new StreamReader(foodCsv)) {
      string l = r.ReadLine(); while ((l = r.ReadLine()) != null) {
        if (l.IndexOf("branded_food", StringComparison.Ordinal) >= 0) continue;
        var f = Csv(l); if (f.Count < 3) continue;
        if (f[1] == "foundation_food" || f[1] == "sr_legacy_food" || f[1] == "survey_fndds_food") {
          ids.Add(f[0]); w.Write(f[0] + "\t" + f[1] + "\t" + f[2].Replace("\t", " ") + "\t" + (f.Count > 3 ? f[3] : "") + "\n"); n++; } } }
    return n; }
  public static int Nutrients(string nutCsv, string outPath, HashSet<string> ids, HashSet<string> want) {
    int n = 0; using (var w = new StreamWriter(outPath, false, new UTF8Encoding(false))) using (var r = new StreamReader(nutCsv, Encoding.UTF8, false, 1 << 20)) {
      string l = r.ReadLine(); while ((l = r.ReadLine()) != null) {
        int a = l.IndexOf(','), b = l.IndexOf(',', a + 1), c = l.IndexOf(',', b + 1), d = l.IndexOf(',', c + 1); if (d < 0) d = l.Length; if (c < 0) continue;
        string fid = l.Substring(a + 1, b - a - 1).Trim('"'); if (!ids.Contains(fid)) continue;
        string nid = l.Substring(b + 1, c - b - 1).Trim('"'); if (!want.Contains(nid)) continue;
        w.Write(fid + "\t" + nid + "\t" + l.Substring(c + 1, d - c - 1).Trim('"') + "\n"); n++; } }
    return n; }
  public static int Off(string offCsv, string outPath, string[] cols) {
    int n = 0; using (var w = new StreamWriter(outPath, false, new UTF8Encoding(false))) using (var r = new StreamReader(offCsv, Encoding.UTF8, false, 1 << 20)) {
      var head = r.ReadLine().Split('\t'); var idx = new int[cols.Length];
      for (int i = 0; i < cols.Length; i++) idx[i] = Array.IndexOf(head, cols[i]);
      int ci = Array.IndexOf(head, "countries_en");
      w.Write(string.Join("\t", cols) + "\n"); string l;
      while ((l = r.ReadLine()) != null) {
        if (l.IndexOf("United Kingdom", StringComparison.Ordinal) < 0) continue;
        var f = l.Split('\t'); if (ci < 0 || ci >= f.Length || f[ci].IndexOf("United Kingdom", StringComparison.Ordinal) < 0) continue;
        var o = new string[cols.Length]; for (int i = 0; i < cols.Length; i++) o[i] = idx[i] >= 0 && idx[i] < f.Length ? f[idx[i]].Replace("\r", "") : "";
        w.Write(string.Join("\t", o) + "\n"); n++; } }
    return n; }
}
"@
if ($usda) {
  Write-Host "USDA: reading food list..."
  $ids = New-Object 'System.Collections.Generic.HashSet[string]'
  $nf = [Slim]::Foods((Join-Path $usda.FullName "food.csv"), (Join-Path $out "usda_foods.tsv"), $ids)
  Write-Host "  $nf foods. Reading nutrients (the big file)..."
  $want = New-Object 'System.Collections.Generic.HashSet[string]'
  "1008 2047 2048 1003 1005 1079 2000 1063 1009 1004 1258 1292 1293 1257 1253 1093 1092 1087 1089 1090 1095 1091 1103 1098 1101 1100 1106 1162 1114 1109 1185 1165 1166 1167 1170 1175 1177 1190 1178 1176 1057 1018 1051 1404 1270 1278 1272 1280 1316 1269 1271 1409".Split(" ") | ForEach-Object { [void]$want.Add($_) }
  $nn = [Slim]::Nutrients((Join-Path $usda.FullName "food_nutrient.csv"), (Join-Path $out "usda_nutrients.tsv"), $ids, $want)
  Write-Host "  $nn values."
  Copy-Item (Join-Path $usda.FullName "food_portion.csv") (Join-Path $out "usda_portions.csv")
  Copy-Item (Join-Path $usda.FullName "measure_unit.csv") (Join-Path $out "usda_units.csv")
}
$offFile = Join-Path $here "en.openfoodfacts.org.products.csv"
if (Test-Path $offFile) {
  Write-Host "Open Food Facts: keeping UK products (this is the slow part)..."
  $cols = @("code","product_name","product_name_en","brands","serving_quantity","serving_size","unique_scans_n","energy-kcal_100g","proteins_100g","carbohydrates_100g","fiber_100g","sugars_100g","starch_100g","fat_100g","saturated-fat_100g","monounsaturated-fat_100g","polyunsaturated-fat_100g","trans-fat_100g","cholesterol_100g","omega-3-fat_100g","omega-6-fat_100g","sodium_100g","salt_100g","caffeine_100g","vitamin-a_100g","vitamin-d_100g","vitamin-e_100g","vitamin-k_100g","vitamin-c_100g","vitamin-b1_100g","vitamin-b2_100g","vitamin-pp_100g","vitamin-b6_100g","vitamin-b9_100g","folates_100g","vitamin-b12_100g","pantothenic-acid_100g","biotin_100g","potassium_100g","calcium_100g","phosphorus_100g","iron_100g","magnesium_100g","zinc_100g","copper_100g","manganese_100g","selenium_100g","iodine_100g")
  $no = [Slim]::Off($offFile, (Join-Path $out "off_uk.tsv"), $cols)
  Write-Host "  $no UK products."
}
Write-Host "Done. Tell Claude it has finished."
} catch { Write-Host "Something went wrong:" -ForegroundColor Red; Write-Host $_ }
Read-Host "Press Enter to close"
