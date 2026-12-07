# Keeps the USDA branded foods whose brand is also sold in the UK (brands listed in uk_brands.txt) and writes them to the slim folder.
# Reads only. Takes about 10 minutes.
$ErrorActionPreference = "Stop"
try {
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$out = Join-Path $here "slim"; New-Item -ItemType Directory -Force -Path $out | Out-Null
$usda = Get-ChildItem -Path $here -Directory -Filter "FoodData_Central_csv*" | Select-Object -First 1
Add-Type -Language CSharp -TypeDefinition @"
using System; using System.IO; using System.Text; using System.Collections.Generic;
public static class Br {
  static List<string> Csv(string l) {
    var r = new List<string>(); var sb = new StringBuilder(); bool q = false;
    for (int i = 0; i < l.Length; i++) { char c = l[i];
      if (q && c == '"' && i + 1 < l.Length && l[i + 1] == '"') { sb.Append('"'); i++; }
      else if (c == '"') q = !q; else if (c == ',' && !q) { r.Add(sb.ToString()); sb.Clear(); } else sb.Append(c); }
    r.Add(sb.ToString()); return r; }
  public static int Branded(string path, string outPath, HashSet<string> brands, HashSet<string> ids) {
    int n = 0; using (var w = new StreamWriter(outPath, false, new UTF8Encoding(false))) using (var r = new StreamReader(path, Encoding.UTF8, false, 1 << 20)) {
      var head = Csv(r.ReadLine()); int iId = head.IndexOf("fdc_id"), iOwner = head.IndexOf("brand_owner"), iName = head.IndexOf("brand_name"), iSs = head.IndexOf("serving_size"), iSu = head.IndexOf("serving_size_unit"), iH = head.IndexOf("household_serving_fulltext"), iG = head.IndexOf("gtin_upc");
      string l; while ((l = r.ReadLine()) != null) {
        var f = Csv(l); if (f.Count <= Math.Max(iH, iName)) continue;
        string b = (iName >= 0 && f[iName].Length > 0 ? f[iName] : f[iOwner]).Trim().ToLowerInvariant();
        if (!brands.Contains(b) && !brands.Contains(f[iOwner].Trim().ToLowerInvariant())) continue;
        ids.Add(f[iId]);
        w.Write(f[iId] + "\t" + (iName >= 0 && f[iName].Length > 0 ? f[iName] : f[iOwner]).Replace("\t", " ") + "\t" + f[iSs] + "\t" + f[iSu] + "\t" + f[iH].Replace("\t", " ") + "\t" + (iG >= 0 ? f[iG] : "") + "\n"); n++; } }
    return n; }
  public static int Names(string foodCsv, string outPath, HashSet<string> ids) {
    int n = 0; using (var w = new StreamWriter(outPath, false, new UTF8Encoding(false))) using (var r = new StreamReader(foodCsv, Encoding.UTF8, false, 1 << 20)) {
      string l = r.ReadLine(); while ((l = r.ReadLine()) != null) {
        int a = l.IndexOf(','); if (a < 0) continue; string id = l.Substring(0, a).Trim('"'); if (!ids.Contains(id)) continue;
        var f = Csv(l); if (f.Count < 3) continue; w.Write(f[0] + "\t" + f[2].Replace("\t", " ") + "\n"); n++; } }
    return n; }
  public static int Nutrients(string nutCsv, string outPath, HashSet<string> ids, HashSet<string> want) {
    int n = 0; using (var w = new StreamWriter(outPath, false, new UTF8Encoding(false))) using (var r = new StreamReader(nutCsv, Encoding.UTF8, false, 1 << 20)) {
      string l = r.ReadLine(); while ((l = r.ReadLine()) != null) {
        int a = l.IndexOf(','), b = l.IndexOf(',', a + 1), c = l.IndexOf(',', b + 1), d = l.IndexOf(',', c + 1); if (d < 0) d = l.Length; if (c < 0) continue;
        string fid = l.Substring(a + 1, b - a - 1).Trim('"'); if (!ids.Contains(fid)) continue;
        string nid = l.Substring(b + 1, c - b - 1).Trim('"'); if (!want.Contains(nid)) continue;
        w.Write(fid + "\t" + nid + "\t" + l.Substring(c + 1, d - c - 1).Trim('"') + "\n"); n++; } }
    return n; }
}
"@
$brands = New-Object 'System.Collections.Generic.HashSet[string]'
Get-Content (Join-Path $here "uk_brands.txt") | ForEach-Object { if ($_.Trim()) { [void]$brands.Add($_.Trim()) } }
$ids = New-Object 'System.Collections.Generic.HashSet[string]'
Write-Host "Branded: matching brands..."
$nb = [Br]::Branded((Join-Path $usda.FullName "branded_food.csv"), (Join-Path $out "branded_keep.tsv"), $brands, $ids)
Write-Host "  $nb products. Names..."
[void][Br]::Names((Join-Path $usda.FullName "food.csv"), (Join-Path $out "branded_names.tsv"), $ids)
Write-Host "  Nutrients (the big file)..."
$want = New-Object 'System.Collections.Generic.HashSet[string]'
"1008 2047 2048 1003 1005 1079 2000 1063 1009 1004 1258 1292 1293 1257 1253 1093 1092 1087 1089 1090 1095 1091 1103 1098 1101 1100 1106 1104 1162 1114 1110 1109 1185 1165 1166 1167 1170 1175 1177 1190 1178 1176 1057 1018 1051".Split(" ") | ForEach-Object { [void]$want.Add($_) }
$nn = [Br]::Nutrients((Join-Path $usda.FullName "food_nutrient.csv"), (Join-Path $out "branded_nutrients.tsv"), $ids, $want)
Write-Host "  $nn values."
Write-Host "Done. Tell Claude it has finished."
} catch { Write-Host "Something went wrong:" -ForegroundColor Red; Write-Host $_ }
Read-Host "Press Enter to close"
