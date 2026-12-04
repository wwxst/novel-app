import { readFileSync } from "node:fs";
const j = JSON.parse(readFileSync(process.argv[2], "utf8"));
console.log("top keys:", Object.keys(j).join(", "));
const n = j.normalized_result ?? j;
console.log("normalized keys:", Object.keys(n).join(", "));
for (const [k, v] of Object.entries(n)) {
  if (Array.isArray(v)) console.log(` ${k}: array(${v.length})`, typeof v[0] === "object" ? "first_keys=" + Object.keys(v[0]).join(",") : JSON.stringify(v.slice(0,3)));
  else if (v && typeof v === "object") console.log(` ${k}: object keys=${Object.keys(v).join(",")}`);
  else console.log(` ${k}: ${JSON.stringify(v)}`);
}
