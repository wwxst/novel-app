import { readFileSync, writeFileSync } from "node:fs";
const b = readFileSync(process.argv[2]);
let txt = b[0] === 0xff && b[1] === 0xfe ? b.toString("utf16le") : b.toString("utf8");
if (txt.charCodeAt(0) === 0xfeff) txt = txt.slice(1);
const j = JSON.parse(txt);
writeFileSync(process.argv[3], JSON.stringify(j, null, 1), "utf8");
const n = j.normalized_result ?? j;
console.log("keys:", Object.keys(n).join(","));
for (const [k, v] of Object.entries(n)) {
  if (Array.isArray(v)) console.log(` ${k}: array(${v.length})`);
  else if (v && typeof v === "object") console.log(` ${k}: object{${Object.keys(v).join(",")}}`);
  else console.log(` ${k}: ${JSON.stringify(v)}`);
}
const pkg = n.package ?? n.package_identity ?? {};
console.log("package fields:", JSON.stringify(pkg).slice(0, 1200));
console.log("manifest summary:", JSON.stringify(n.manifest_summary ?? n.manifest ?? {}).slice(0, 2500));
